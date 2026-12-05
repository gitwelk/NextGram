# Integrations: files, clipboard, location, contacts and WebSocket

The P8 integrations extend v1 additively. Java plugins reach them through
`PluginContext.files()` and `PluginContext.integrations()`; TypeScript plugins use the
matching `ctx.files`, `ctx.clipboard`, `ctx.location`, `ctx.contacts` and
`ctx.webSockets` objects. Both runtimes call the same host implementations. Every host
call enforces the plugin permission at call time, so a revoked grant blocks the next
call immediately.

## 1. Permissions

| API | Permission | Risk | Default |
| --- | --- | --- | --- |
| `Files.list/read/stat/usage` | `files.read` | low | granted |
| `Files.write/mkdir/delete` | `files.write` | high | off |
| `Clipboard.read` | `clipboard.read` | high | off |
| `Clipboard.write` | `clipboard.write` | low | granted |
| `Location.lastKnown/requestCurrent` | `location` | high | off |
| `Contacts.list` | `contacts.read` | high | off |
| `WebSockets.connect` | `network` | medium | off |

The new `files.read`, `files.write`, `clipboard.read`, `clipboard.write` and `location`
permissions require `minHost`; `contacts.read` and `network` already exist in v1, so a
package that uses only those keeps the old manifest rules. The install consent uses the
existing risk-group UI: high-risk grants are off by default, `clipboard.read`, `location`
and `contacts.read` show their dedicated warnings, and `files.write` warns that a plugin
can create and erase its own sandbox data. Revoking `network` closes all live sockets.
Revoking `location` or `contacts.read` blocks the next plugin call even if the Android
runtime grant remains; granting the plugin permission again reuses that runtime grant
without a second system prompt.

The host never grants an Android runtime permission silently. A plugin permission is a
necessary but not sufficient condition: `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`
or `READ_CONTACTS` must also be granted by the user in the system dialog.

## 2. Sandbox files

Each plugin owns one directory:

```text
<noBackupFilesDir>/plugins/data/<plugin-id>/files/
```

The directory is created on first use. Uninstalling the plugin deletes
`plugins/data/<plugin-id>` unless the user chooses to keep plugin data; reinstalling a
plugin therefore starts with an empty sandbox by default.

```java
Files files = context.files();
FileStat stat = files.write("notes/today.txt", bytes).get();
byte[] data = files.read("notes/today.txt").get();
FileUsage usage = files.usage().get();
```

Rules:

- Paths are relative to the sandbox root. `""` and `"./x"`-style aliases are rejected;
  absolute paths, drive letters, backslashes, null bytes, empty segments, `.` and `..`
  are rejected. A path is limited to 512 characters, 8 segments and 128 characters per
  segment.
- Symlinks are rejected. Every path is canonicalized and must stay inside the sandbox;
  an existing symlink that points elsewhere fails with `E_INVALID_ARGUMENT`.
- A single file is limited to 1 MB. The whole sandbox is limited to 20 MB, 512 files
  and 256 directories. A write over the 1 MB per-file cap fails with
  `E_INVALID_ARGUMENT`; file-count, directory-count and total-size overages fail with
  `E_QUOTA`. A failed write leaves the
  previous content intact.
- Writes are atomic: the host writes a temporary file in the same directory, syncs it
  and renames it over the target. A crash never exposes a half-written target; a crash
  during the write can leave an unreferenced temporary file that counts toward the quota
  and can be deleted through the API. The host re-checks that the plugin is still loaded
  immediately before the rename and deletes the temporary file instead of committing it.
- `list` is paged: at most 200 entries per call, 100 by default, offsets are clamped to
  10 000 and the host scans at most 2 000 directory entries for one call. Entries are
  sorted by name and symlinks are omitted.
- `delete("")` is rejected; deleting the root is deliberately not an API operation.
- `read` of a directory fails with `E_INVALID_ARGUMENT`; missing paths fail with
  `E_IO`. `stat` returns name, relative path, directory flag, size and modification
  time. `usage` returns used bytes, quota and file count.
- All operations run on a dedicated serial executor per plugin. The future fails with
  `E_UNSUPPORTED` after the plugin is unloaded.

A Java plugin already owns `PluginStorage.filesDir()`, which points at the parent
`plugins/data/<plugin-id>` directory. The quota, atomic-write and path rules above are
enforced by the `Files` API; trusted DEX code that writes through the storage directory
can bypass them, exactly as it can bypass every other host API. Script plugins cannot.

Import and export through the system picker are not implemented in P8. `Media.pickFile`
returns a content URI and metadata, not bytes, and the host does not add a second
document picker in this release. A plugin that needs to import a user file must get its
bytes through its own code (for example an HTTP download) and then call `Files.write`.
The sandbox therefore never receives a path from outside the plugin directory.

## 3. Clipboard

```java
String text = context.integrations().clipboard().read().get();
context.integrations().clipboard().write("hello").get();
```

- Text only, capped at 64 KB. A larger write fails with `E_INVALID_ARGUMENT`; a larger
  clipboard value fails the read instead of being truncated.
- Both calls run on the main thread. A call from a plugin thread is posted to the main
  looper, not executed on the caller.
- Reads and writes require a focused NextGram window. A background read fails with
  `E_UNSUPPORTED`; this is stricter than the platform because Android 10 and later hide
  clipboard data from unfocused apps anyway.
- Android 12 and later shows the system clipboard-access toast every time an app reads
  the clipboard. The host cannot suppress it; the permission description says that the
  plugin reads the clipboard through NextGram.
- Only `text/plain` and `text/html` clips are coerced to text. An image or URI clip
  fails with `E_UNSUPPORTED`.
- Writes use the label `NextGram`; the previous clip is replaced.

## 4. Location

```java
LocationSnapshot fix = context.integrations().location().lastKnown().get();
LocationSnapshot current = context.integrations().location()
        .requestCurrent(LocationRequest.builder()
                .highAccuracy(true)
                .timeoutMs(15_000)
                .build())
        .get();
```

- Two modes only: the last known fix and a single current fix. There is no continuous
  tracking, no background updates and no geofencing.
- The Android runtime permission is requested through
  `PluginPermissionActivity`, the same pattern as the media microphone request. Denial
  returns `E_PERMISSION`; the plugin may ask again later. Only one location prompt per
  plugin is in flight at a time; concurrent calls share it.
- The plugin-level `location` grant is checked again after the Android prompt, so a grant
  revoked while the system dialog is open blocks the backend call. Unloading the plugin
  while the prompt is pending completes the returned future with `E_UNSUPPORTED` instead
  of leaving it pending.
- `requestCurrent` clamps the timeout to 1–30 seconds (15 seconds by default), chooses
  GPS when `highAccuracy` is true and GPS is enabled, otherwise network, and removes its
  listener after the first fix or timeout (`E_TIMEOUT`).
- `lastKnown` returns the newest value among the enabled GPS, network and passive
  providers and fails with `E_UNSUPPORTED` when none is cached.
- Accuracy is whatever the platform reports in `accuracyMeters`; the host does not
  estimate or improve it. A last-known fix may be stale; check `time`. Mock providers are
  not filtered out by the host, so debug builds can return mocked coordinates. The host
  does not store or log coordinates.

## 5. Contacts

```java
ContactsPage page = context.integrations().contacts().list(0, 50).get();
for (ContactSnapshot contact : page.contacts()) {
    long id = contact.id();
    String name = contact.displayName();
    List<String> phones = contact.phoneNumbers();
}
```

- Read-only. There is no write, update, delete or raw query API.
- Paged: at most 100 contacts per call, 50 by default, offset capped at 10 000. The host
  scans at most 5 000 provider rows per call and sets `hasMore` when it stopped early.
- Fields are bounded to the contact id, display name (256 characters) and at most eight
  normalized phone numbers (32 characters each). Normalization keeps digits and a
  leading `+`, converts a `00` prefix to `+` and drops spaces, dashes, dots, parentheses
  and letters.
- `READ_CONTACTS` is requested through `PluginPermissionActivity`; denial returns
  `E_PERMISSION`. Contacts from all accounts visible to the system provider are
  returned; the host does not resolve them to Telegram users and never sends them over
  the network. Only one contacts prompt per plugin is in flight at a time.
- `contacts.read` is checked again after the Android prompt, and unloading the plugin
  while the prompt is pending completes the returned future with `E_UNSUPPORTED`.
- Names and numbers are personal data. A plugin that stores or transmits them is
  responsible for that decision; the host audit log records only the call result, never
  the values.

## 6. WebSocket and streaming

```java
WebSocketConnection socket = context.integrations().webSockets()
        .connect(WebSocketRequest.builder()
                .url("wss://example.com/stream")
                .listener(new WebSocketListener() {
                    @Override
                    public void onText(WebSocketConnection connection, String text) {
                        // handle one message
                    }
                })
                .build())
        .get();
socket.sendText("{\"subscribe\":\"ticks\"}");
```

- `wss://` only. The URL must be absolute, at most 2 048 characters, without user info.
  The host resolves the host on the plugin executor, rejects loopback, link-local,
  private, multicast and unspecified addresses with `E_NETWORK_POLICY`, and passes the
  validated `InetAddress` to the transport. nv-websocket still performs its own lookup
  to build an address list, but the transport's socket factory ignores that list and
  connects only to the validated address, so a DNS rebind between validation and connect
  cannot redirect the socket. The library lookup is therefore redundant bookkeeping, not
  a second trust decision; if the validated address is unreachable the connect fails even
  if another address of the same host would have worked.
- The future resolves once the transport has accepted the connection attempt, not after
  the handshake. Handshake, open, message, close and failure outcomes arrive through the
  listener and `state()` (`CONNECTING`, `OPEN`, `CLOSING`, `CLOSED`, `FAILED`). DNS
  resolution runs on the plugin executor, so `connect()` never blocks its caller and a
  resolution failure completes the future with `E_NETWORK_POLICY`.
- At most two sockets per plugin. A third `connect` fails with `E_LIMIT`; close a socket
  before opening another.
- A text or binary message is capped at 1 MB. Oversized sends fail with
  `E_INVALID_ARGUMENT` before anything is queued. On receive, the transport wraps the TLS
  input stream in a frame limiter that parses server frame headers and rejects a frame or
  fragmented message over 1 MB with `E_LIMIT` and close code 1009 before nv-websocket
  allocates the payload buffer. `WebSocket.setMaxPayloadSize` is also set, but
  nv-websocket 2.14 does not enforce it, so the frame limiter is the effective transport
  bound; the callback length check remains a final guard.
- Every send, including while the socket is already `OPEN`, goes through one bounded
  queue drained on the plugin executor. The queue is bounded at 64 messages and 4 MB,
  after which `sendText`/`sendBinary` fail with `E_RATE_LIMIT`. Queued futures fail with
  `E_UNSUPPORTED` when the socket closes.
- Timeouts: 10 s connect, 60 s socket read and a 30 s ping interval. A failed transport
  reports `E_NETWORK`; a closed transport reports the close code and reason.
- Closing: `close()`, plugin unload, `onAppEvent(STOP)` and revocation of `network` all
  close every socket. Background closes are unconditional because the host does not keep
  a foreground service for plugins; reconnect from `onAppEvent(START)`. A close code must
  be 1000 or 3000–4999 and the reason at most 123 bytes; anything else fails with
  `E_INVALID_ARGUMENT` without changing the socket state. If the transport close throws,
  the host still marks the socket `CLOSED`, fails queued sends, removes it from the
  connection count and completes the close future, so the slot cannot wedge.
- Header names must be RFC 7230 tokens of at most 256 bytes; values reject CR, LF, NUL
  and every other control character and are limited to 4 KB; protocol names are tokens
  of at most 128 bytes. An invalid name or value rejects `connect` with
  `E_INVALID_ARGUMENT` before any socket work.
- Listener callbacks run on the transport thread, never on the main thread. A plugin that
  needs to touch UI must hop to the main thread itself. Exceptions thrown by a listener
  are contained and audited; they do not crash the app.
- The host does not buffer, replay or persist messages. There is no automatic
  reconnection; a plugin decides its own backoff and subscription strategy.

## 7. Errors

| Code | Meaning |
| --- | --- |
| `E_PERMISSION` | Plugin grant or Android runtime permission missing or revoked |
| `E_INVALID_ARGUMENT` | Path, type, size or request is invalid |
| `E_QUOTA` | Sandbox quota, file-count or directory-count limit reached |
| `E_IO` | Sandbox path is missing or cannot be read/written |
| `E_TIMEOUT` | A single location fix did not arrive in time |
| `E_NETWORK` | WebSocket transport failed |
| `E_NETWORK_POLICY` | URL or resolved address is not public |
| `E_LIMIT` | Socket count or inbound message size limit |
| `E_RATE_LIMIT` | WebSocket send queue is full |
| `E_UNSUPPORTED` | Capability is unavailable: unloaded plugin, no foreground window, no location provider |

## 8. Example and tests

`nextgram-plugin-ts/examples/ts-integrations` exercises a file round-trip, clipboard
write/read, a WebSocket echo, a location fix and a contacts page. JVM tests cover path
traversal, symlinks, quota, listing bounds, clipboard bounds, WebSocket state and limits,
and the permission gates:

```sh
./gradlew :TMessagesProj:testDebugUnitTest --offline \
  --tests 'dev.nextgram.plugin.host.PluginSandboxFilesTest' \
  --tests 'dev.nextgram.plugin.host.PluginClipboardBoundsTest' \
  --tests 'dev.nextgram.plugin.host.PluginWebSocketPolicyTest' \
  --tests 'dev.nextgram.plugin.host.PluginLocationPermissionTest' \
  --tests 'dev.nextgram.plugin.host.PluginContactsPermissionTest'
```
