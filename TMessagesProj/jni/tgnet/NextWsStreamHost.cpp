/*
 * This is the source code of tgnet library v. 1.1
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 */

#include <fcntl.h>
#include <netdb.h>
#include <netinet/in.h>
#include <netinet/tcp.h>
#include <poll.h>
#include <sys/eventfd.h>
#include <sys/socket.h>
#include <unistd.h>
#include <openssl/ssl.h>
#include <algorithm>
#include <atomic>
#include <cerrno>
#include <cstring>
#include <ctime>
#include <memory>
#include <mutex>
#include <string>
#include <thread>
#include <unordered_map>
#include <vector>
#include "NextWsStreamHost.h"
#include "EngineHost.h"
#include "FileLog.h"

namespace {

const int64_t NEXT_WS_CONNECT_TIMEOUT = 10000;
const int64_t NEXT_WS_TLS_TIMEOUT = 10000;
const size_t NEXT_WS_OUTBOUND_LIMIT = 4 * 1024 * 1024;
const size_t NEXT_WS_IO_CHUNK = 32 * 1024;

std::atomic<bool> &nextWsEnabled() {
    static std::atomic<bool> value{false};
    return value;
}

struct NextWsStream {
    MTEngine *engine = nullptr;
    uint64_t id = 0;
    std::string host;
    std::string serverName;
    std::vector<std::string> alpn;
    uint16_t port = 0;
    bool tls = false;

    int wakeFd = -1;
    std::atomic<int> socketFd{-1};
    SSL *ssl = nullptr;

    std::atomic<bool> stopped{false};
    std::atomic<bool> paused{false};
    std::atomic<uint64_t> resumeCount{0};

    // Held while the stream's end is reported: the engine's close call and the report must not cross.
    std::mutex closeMutex;
    bool closed = false;

    std::mutex queueMutex;
    std::vector<uint8_t> outbound;
    size_t outboundOffset = 0;
    bool overflow = false;
};

struct NextWsRegistry {
    std::mutex mutex;
    std::unordered_map<uint64_t, std::shared_ptr<NextWsStream>> streams;
};

NextWsRegistry &registry() {
    static NextWsRegistry instance;
    return instance;
}

MTString mtText(const char *value) {
    return MTString{value, std::strlen(value)};
}

std::string fromMtString(MTString value) {
    if (value.data == nullptr || value.length == 0) {
        return std::string();
    }
    return std::string(value.data, value.length);
}

MTEngine *engineOf(void *context) {
    auto host = (EngineHost *) context;
    return host != nullptr ? host->engine() : nullptr;
}

int64_t monotonicMillis() {
    struct timespec now;
    clock_gettime(CLOCK_MONOTONIC, &now);
    return (int64_t) now.tv_sec * 1000 + (int64_t) now.tv_nsec / 1000000;
}

void signalWake(NextWsStream &stream) {
    if (stream.wakeFd < 0) {
        return;
    }
    uint64_t one = 1;
    (void) write(stream.wakeFd, &one, sizeof(one));
}

void drainWake(NextWsStream &stream) {
    uint64_t value;
    while (read(stream.wakeFd, &value, sizeof(value)) == (ssize_t) sizeof(value)) {
    }
}

void splitAlpn(MTString list, std::vector<std::string> &result) {
    std::string value = fromMtString(list);
    size_t start = 0;
    while (start < value.size()) {
        size_t comma = value.find(',', start);
        if (comma == std::string::npos) {
            comma = value.size();
        }
        if (comma > start) {
            result.push_back(value.substr(start, comma - start));
        }
        start = comma + 1;
    }
}

// No certificate check by design: TLS only makes the stream look like a browser's, MTProto protects what it carries.
SSL_CTX *sslContext() {
    static SSL_CTX *context = []() -> SSL_CTX * {
        SSL_CTX *created = SSL_CTX_new(TLS_client_method());
        if (created != nullptr) {
            SSL_CTX_set_verify(created, SSL_VERIFY_NONE, nullptr);
        }
        return created;
    }();
    return context;
}

std::string sslErrorText(int code) {
    if (code == SSL_ERROR_SYSCALL) {
        return errno != 0 ? std::strerror(errno) : std::string("connection reset");
    }
    return "tls failure";
}

// 1 ready, 0 timed out, -1 failed, -2 stopped.
int waitFor(NextWsStream &stream, int descriptor, short events, int64_t deadline) {
    for (;;) {
        int64_t remaining = deadline - monotonicMillis();
        if (remaining <= 0) {
            return 0;
        }
        struct pollfd descriptors[2];
        descriptors[0].fd = descriptor;
        descriptors[0].events = events;
        descriptors[0].revents = 0;
        descriptors[1].fd = stream.wakeFd;
        descriptors[1].events = POLLIN;
        descriptors[1].revents = 0;
        int result = poll(descriptors, 2, (int) std::min<int64_t>(remaining, 1000));
        if (result < 0) {
            if (errno == EINTR) {
                continue;
            }
            return -1;
        }
        if (descriptors[1].revents & POLLIN) {
            drainWake(stream);
        }
        if (stream.stopped.load()) {
            return -2;
        }
        if (descriptors[0].revents != 0) {
            return 1;
        }
    }
}

int connectStream(NextWsStream &stream, std::string &error) {
    struct addrinfo hints = {};
    hints.ai_family = AF_UNSPEC;
    hints.ai_socktype = SOCK_STREAM;
    hints.ai_flags = AI_NUMERICSERV;
    std::string service = std::to_string((unsigned) stream.port);
    struct addrinfo *addresses = nullptr;
    int status = getaddrinfo(stream.host.c_str(), service.c_str(), &hints, &addresses);
    if (status != 0) {
        error = gai_strerror(status);
        return -1;
    }
    int64_t deadline = monotonicMillis() + NEXT_WS_CONNECT_TIMEOUT;
    std::string reason = "unreachable";
    int connected = -1;
    for (struct addrinfo *address = addresses; address != nullptr && !stream.stopped.load(); address = address->ai_next) {
        int descriptor = socket(address->ai_family, address->ai_socktype | SOCK_CLOEXEC, address->ai_protocol);
        if (descriptor < 0) {
            reason = std::strerror(errno);
            continue;
        }
        int flags = fcntl(descriptor, F_GETFL);
        fcntl(descriptor, F_SETFL, flags | O_NONBLOCK);
        int nodelay = 1;
        setsockopt(descriptor, IPPROTO_TCP, TCP_NODELAY, &nodelay, sizeof(nodelay));
        if (connect(descriptor, address->ai_addr, address->ai_addrlen) == 0) {
            connected = descriptor;
            break;
        }
        if (errno != EINPROGRESS) {
            reason = std::strerror(errno);
            close(descriptor);
            continue;
        }
        int ready = waitFor(stream, descriptor, POLLOUT, deadline);
        if (ready != 1) {
            int waitError = errno;
            close(descriptor);
            if (ready == 0) {
                reason = "connection timed out";
            } else if (ready == -1) {
                reason = std::strerror(waitError);
            }
            break;
        }
        int failure = 0;
        socklen_t length = sizeof(failure);
        if (getsockopt(descriptor, SOL_SOCKET, SO_ERROR, &failure, &length) == 0 && failure == 0) {
            connected = descriptor;
            break;
        }
        reason = failure != 0 ? std::strerror(failure) : std::string("connection failed");
        close(descriptor);
    }
    freeaddrinfo(addresses);
    if (connected < 0) {
        if (!stream.stopped.load()) {
            error = reason;
        }
        return -1;
    }
    stream.socketFd.store(connected);
    return connected;
}

bool startTls(NextWsStream &stream, std::string &error) {
    SSL_CTX *context = sslContext();
    if (context == nullptr) {
        error = "no tls context";
        return false;
    }
    SSL *ssl = SSL_new(context);
    if (ssl == nullptr) {
        error = "no tls session";
        return false;
    }
    stream.ssl = ssl;
    if (SSL_set_fd(ssl, stream.socketFd.load()) == 0) {
        error = "no tls socket";
        return false;
    }
    SSL_set_mode(ssl, SSL_MODE_ACCEPT_MOVING_WRITE_BUFFER);
    if (!stream.serverName.empty()) {
        SSL_set_tlsext_host_name(ssl, stream.serverName.c_str());
    }
    if (!stream.alpn.empty()) {
        std::string protocols;
        for (const std::string &protocol : stream.alpn) {
            if (protocol.size() > 255) {
                continue;
            }
            protocols.push_back((char) (uint8_t) protocol.size());
            protocols.append(protocol);
        }
        if (!protocols.empty()) {
            SSL_set_alpn_protos(ssl, (const uint8_t *) protocols.data(), (unsigned) protocols.size());
        }
    }
    int64_t deadline = monotonicMillis() + NEXT_WS_TLS_TIMEOUT;
    for (;;) {
        int result = SSL_connect(ssl);
        if (result == 1) {
            return true;
        }
        int code = SSL_get_error(ssl, result);
        if (code != SSL_ERROR_WANT_READ && code != SSL_ERROR_WANT_WRITE) {
            error = sslErrorText(code);
            return false;
        }
        short events = code == SSL_ERROR_WANT_READ ? POLLIN : POLLOUT;
        int ready = waitFor(stream, stream.socketFd.load(), events, deadline);
        if (ready == 0) {
            error = "tls handshake timed out";
            return false;
        }
        if (ready == -1) {
            error = std::strerror(errno);
            return false;
        }
        if (ready == -2) {
            return false;
        }
    }
}

bool openTransport(NextWsStream &stream, std::string &error) {
    if (connectStream(stream, error) < 0) {
        return false;
    }
    if (stream.stopped.load()) {
        return false;
    }
    if (stream.tls && !startTls(stream, error)) {
        return false;
    }
    return !stream.stopped.load();
}

bool reportReceived(NextWsStream &stream, const uint8_t *data, size_t length) {
    std::lock_guard<std::mutex> lock(stream.closeMutex);
    if (stream.closed) {
        return false;
    }
    return mt_stream_received(stream.engine, stream.id, MTBytes{data, length}) != 0;
}

void reportSent(NextWsStream &stream, size_t count) {
    std::lock_guard<std::mutex> lock(stream.closeMutex);
    if (stream.closed) {
        return;
    }
    mt_stream_sent(stream.engine, stream.id, count);
}

bool readSome(NextWsStream &stream, std::vector<uint8_t> &buffer, bool hungUp, std::string &error) {
    for (;;) {
        if (stream.stopped.load()) {
            return false;
        }
        ssize_t count;
        if (stream.ssl != nullptr) {
            int result = SSL_read(stream.ssl, buffer.data(), (int) buffer.size());
            if (result <= 0) {
                int code = SSL_get_error(stream.ssl, result);
                if (code == SSL_ERROR_ZERO_RETURN) {
                    return false;
                }
                if (code == SSL_ERROR_WANT_READ) {
                    if (hungUp) {
                        error = "connection reset";
                        return false;
                    }
                    return true;
                }
                if (code == SSL_ERROR_WANT_WRITE) {
                    return true;
                }
                error = sslErrorText(code);
                return false;
            }
            count = result;
        } else {
            count = recv(stream.socketFd.load(), buffer.data(), buffer.size(), 0);
            if (count == 0) {
                return false;
            }
            if (count < 0) {
                if (errno == EAGAIN || errno == EWOULDBLOCK || errno == EINTR) {
                    if (hungUp) {
                        error = "connection reset";
                        return false;
                    }
                    return true;
                }
                error = std::strerror(errno);
                return false;
            }
        }
        const uint64_t resumeMark = stream.resumeCount.load();
        if (!reportReceived(stream, buffer.data(), (size_t) count)) {
            stream.paused.store(true);
            // A resume that slipped in between the callback and the flag must not leave the stream stalled.
            if (stream.resumeCount.load() != resumeMark) {
                stream.paused.store(false);
            }
        }
        if (stream.paused.load()) {
            return true;
        }
    }
}

bool writeSome(NextWsStream &stream, std::vector<uint8_t> &chunk, std::string &error) {
    for (;;) {
        {
            std::lock_guard<std::mutex> lock(stream.queueMutex);
            size_t available = stream.outbound.size() - stream.outboundOffset;
            if (available == 0) {
                return true;
            }
            size_t take = std::min(available, NEXT_WS_IO_CHUNK);
            chunk.assign(stream.outbound.begin() + stream.outboundOffset, stream.outbound.begin() + stream.outboundOffset + take);
        }
        ssize_t count;
        if (stream.ssl != nullptr) {
            int result = SSL_write(stream.ssl, chunk.data(), (int) chunk.size());
            if (result <= 0) {
                int code = SSL_get_error(stream.ssl, result);
                if (code == SSL_ERROR_WANT_READ || code == SSL_ERROR_WANT_WRITE) {
                    return true;
                }
                error = sslErrorText(code);
                return false;
            }
            count = result;
        } else {
            count = send(stream.socketFd.load(), chunk.data(), chunk.size(), MSG_NOSIGNAL);
            if (count < 0) {
                if (errno == EAGAIN || errno == EWOULDBLOCK || errno == EINTR) {
                    return true;
                }
                error = std::strerror(errno);
                return false;
            }
        }
        {
            std::lock_guard<std::mutex> lock(stream.queueMutex);
            stream.outboundOffset += (size_t) count;
            if (stream.outboundOffset == stream.outbound.size()) {
                stream.outbound.clear();
                stream.outboundOffset = 0;
            }
        }
        reportSent(stream, (size_t) count);
    }
}

void pump(NextWsStream &stream, std::string &error) {
    std::vector<uint8_t> buffer(NEXT_WS_IO_CHUNK);
    std::vector<uint8_t> chunk;
    while (!stream.stopped.load()) {
        bool pending;
        {
            std::lock_guard<std::mutex> lock(stream.queueMutex);
            pending = stream.outboundOffset < stream.outbound.size();
        }
        struct pollfd descriptors[2];
        descriptors[0].fd = stream.socketFd.load();
        descriptors[0].events = (short) ((stream.paused.load() ? 0 : POLLIN) | (pending ? POLLOUT : 0));
        descriptors[0].revents = 0;
        descriptors[1].fd = stream.wakeFd;
        descriptors[1].events = POLLIN;
        descriptors[1].revents = 0;
        int result = poll(descriptors, 2, 1000);
        if (result < 0) {
            if (errno == EINTR) {
                continue;
            }
            error = std::strerror(errno);
            return;
        }
        if (descriptors[1].revents & POLLIN) {
            drainWake(stream);
        }
        if (stream.stopped.load()) {
            return;
        }
        if (descriptors[0].revents & POLLNVAL) {
            error = "socket closed";
            return;
        }
        bool hungUp = (descriptors[0].revents & (POLLHUP | POLLERR)) != 0;
        if (!stream.paused.load() && (hungUp || (descriptors[0].revents & POLLIN))) {
            if (!readSome(stream, buffer, hungUp, error)) {
                return;
            }
        }
        if (descriptors[0].revents & POLLOUT) {
            if (!writeSome(stream, chunk, error)) {
                return;
            }
        }
    }
}

void reportEnd(NextWsStream &stream, const std::string &error) {
    std::lock_guard<std::mutex> lock(stream.closeMutex);
    if (stream.closed) {
        return;
    }
    stream.closed = true;
    if (LOGS_ENABLED) {
        if (error.empty()) {
            DEBUG_D("next-ws: %s:%u closed", stream.host.c_str(), (unsigned) stream.port);
        } else {
            DEBUG_E("next-ws: %s:%u closed: %s", stream.host.c_str(), (unsigned) stream.port, error.c_str());
        }
    }
    MTString text = error.empty() ? MTString{nullptr, 0} : MTString{error.data(), error.size()};
    mt_stream_closed(stream.engine, stream.id, text);
}

void release(NextWsStream &stream) {
    if (stream.ssl != nullptr) {
        SSL_free(stream.ssl);
        stream.ssl = nullptr;
    }
    std::lock_guard<std::mutex> lock(registry().mutex);
    registry().streams.erase(stream.id);
    int descriptor = stream.socketFd.exchange(-1);
    if (descriptor >= 0) {
        close(descriptor);
    }
    int wake = stream.wakeFd;
    stream.wakeFd = -1;
    if (wake >= 0) {
        close(wake);
    }
}

void runStream(std::shared_ptr<NextWsStream> entry) {
    std::string error;
    bool opened = openTransport(*entry, error);
    if (opened) {
        {
            std::lock_guard<std::mutex> lock(entry->closeMutex);
            if (!entry->closed) {
                mt_stream_opened(entry->engine, entry->id);
            }
        }
        if (!entry->stopped.load()) {
            pump(*entry, error);
        }
        if (error.empty()) {
            std::lock_guard<std::mutex> lock(entry->queueMutex);
            if (entry->overflow) {
                error = "outbound queue overflow";
            }
        }
    }
    reportEnd(*entry, error);
    release(*entry);
}

}

const MTStreamHost *NextWsStreamHost::callbacks() {
    static const MTStreamHost host{onOpen, onWrite, onClose, onResume};
    return &host;
}

bool NextWsStreamHost::enabled() {
    return nextWsEnabled().load();
}

void NextWsStreamHost::setEnabled(bool value) {
    nextWsEnabled().store(value);
}

void NextWsStreamHost::onOpen(void *context, uint64_t stream, const MTStreamTarget *target) {
    MTEngine *engine = engineOf(context);
    if (engine == nullptr || target == nullptr) {
        return;
    }
    if (!enabled()) {
        mt_stream_closed(engine, stream, mtText("web route disabled"));
        return;
    }
    if (target->carrier != 0) {
        mt_stream_closed(engine, stream, mtText("web proxy carrier unsupported"));
        return;
    }
    auto entry = std::make_shared<NextWsStream>();
    entry->engine = engine;
    entry->id = stream;
    entry->host = fromMtString(target->host);
    entry->port = target->port;
    entry->tls = target->tls != 0;
    entry->serverName = fromMtString(target->server_name);
    splitAlpn(target->alpn, entry->alpn);
    entry->wakeFd = eventfd(0, EFD_NONBLOCK | EFD_CLOEXEC);
    if (entry->wakeFd < 0) {
        if (LOGS_ENABLED) DEBUG_E("next-ws: %s:%u: no wake handle", entry->host.c_str(), (unsigned) entry->port);
        mt_stream_closed(engine, stream, mtText("no wake handle"));
        return;
    }
    if (LOGS_ENABLED) DEBUG_D("next-ws: %s:%u%s", entry->host.c_str(), (unsigned) entry->port, entry->tls ? " tls" : "");
    {
        std::lock_guard<std::mutex> lock(registry().mutex);
        registry().streams[stream] = entry;
    }
    bool started = true;
    try {
        std::thread(runStream, entry).detach();
    } catch (...) {
        started = false;
    }
    if (!started) {
        release(*entry);
        if (LOGS_ENABLED) DEBUG_E("next-ws: %s:%u: no thread", entry->host.c_str(), (unsigned) entry->port);
        mt_stream_closed(engine, stream, mtText("no thread"));
    }
}

void NextWsStreamHost::onWrite(void *context, uint64_t stream, MTBytes bytes) {
    if (bytes.length == 0) {
        return;
    }
    std::lock_guard<std::mutex> lock(registry().mutex);
    auto iter = registry().streams.find(stream);
    if (iter == registry().streams.end()) {
        return;
    }
    NextWsStream &entry = *iter->second;
    if (entry.stopped.load()) {
        return;
    }
    {
        std::lock_guard<std::mutex> queueLock(entry.queueMutex);
        if (entry.outbound.size() - entry.outboundOffset + bytes.length > NEXT_WS_OUTBOUND_LIMIT) {
            entry.overflow = true;
            entry.stopped.store(true);
            signalWake(entry);
            return;
        }
        entry.outbound.insert(entry.outbound.end(), bytes.data, bytes.data + bytes.length);
    }
    signalWake(entry);
}

void NextWsStreamHost::onClose(void *context, uint64_t stream) {
    std::lock_guard<std::mutex> lock(registry().mutex);
    auto iter = registry().streams.find(stream);
    if (iter == registry().streams.end()) {
        return;
    }
    NextWsStream &entry = *iter->second;
    {
        std::lock_guard<std::mutex> closeLock(entry.closeMutex);
        entry.closed = true;
    }
    entry.stopped.store(true);
    int descriptor = entry.socketFd.load();
    if (descriptor >= 0) {
        shutdown(descriptor, SHUT_RDWR);
    }
    signalWake(entry);
}

void NextWsStreamHost::onResume(void *context, uint64_t stream) {
    std::lock_guard<std::mutex> lock(registry().mutex);
    auto iter = registry().streams.find(stream);
    if (iter == registry().streams.end()) {
        return;
    }
    NextWsStream &entry = *iter->second;
    entry.resumeCount.fetch_add(1);
    entry.paused.store(false);
    signalWake(entry);
}
