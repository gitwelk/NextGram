package dev.nextgram.plugin.host;

import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.UnknownHostException;
import java.util.Locale;

public final class HttpPolicy {

    public static final int MAX_REQUEST_BYTES = 1024 * 1024;
    public static final int MAX_RESPONSE_BYTES = 5 * 1024 * 1024;
    public static final int MAX_HEADERS = 50;
    public static final int MAX_HEADER_VALUE = 4 * 1024;
    public static final int MAX_REDIRECTS = 5;
    public static final int CONNECT_TIMEOUT_MS = 10_000;
    public static final int READ_TIMEOUT_MS = 30_000;
    public static final int TOTAL_TIMEOUT_MS = 60_000;

    private HttpPolicy() {
    }

    public static URI validateUrl(String url) throws PluginFormatException {
        return validate(url, "https", "Only HTTPS requests are allowed");
    }

    public static URI validateWebSocketUrl(String url) throws PluginFormatException {
        return validate(url, "wss", "Only WSS connections are allowed");
    }

    private static URI validate(String url, String scheme, String schemeError)
            throws PluginFormatException {
        if (url == null || url.isEmpty() || url.length() > 2048) {
            throw new PluginFormatException("E_INVALID_ARGUMENT", "Invalid request URL");
        }
        URI uri;
        try {
            uri = new URI(url);
        } catch (URISyntaxException error) {
            throw new PluginFormatException("E_INVALID_ARGUMENT", "Invalid request URL", error);
        }
        if (!scheme.equalsIgnoreCase(uri.getScheme())) {
            throw new PluginFormatException("E_INVALID_ARGUMENT", schemeError);
        }
        if (uri.getHost() == null || uri.getHost().isEmpty() || uri.getUserInfo() != null) {
            throw new PluginFormatException("E_INVALID_ARGUMENT", "Invalid request host");
        }
        return uri;
    }

    public static InetAddress resolvePublic(URI uri) throws PluginFormatException {
        InetAddress address;
        try {
            address = InetAddress.getByName(uri.getHost());
        } catch (UnknownHostException error) {
            throw new PluginFormatException("E_NETWORK_POLICY", "Cannot resolve request host", error);
        }
        if (!isPublic(address)) {
            throw new PluginFormatException("E_NETWORK_POLICY", "Private or local addresses are not allowed");
        }
        return address;
    }

    public static boolean isPublic(InetAddress address) {
        if (address == null || address.isAnyLocalAddress() || address.isLoopbackAddress()
                || address.isLinkLocalAddress() || address.isSiteLocalAddress()
                || address.isMulticastAddress()) {
            return false;
        }
        byte[] bytes = address.getAddress();
        if (bytes.length == 4) {
            int first = bytes[0] & 0xff;
            int second = bytes[1] & 0xff;
            if (first == 0 || first == 10 || first == 127) {
                return false;
            }
            if (first == 169 && second == 254) {
                return false;
            }
            if (first == 172 && second >= 16 && second <= 31) {
                return false;
            }
            if (first == 192 && second == 168) {
                return false;
            }
            if (first == 100 && second >= 64 && second <= 127) {
                return false;
            }
            return first < 224;
        }
        if (bytes.length == 16) {
            int first = bytes[0] & 0xff;
            if ((first & 0xfe) == 0xfc) {
                return false;
            }
            boolean mapped = true;
            for (int index = 0; index < 10; index++) {
                if (bytes[index] != 0) {
                    mapped = false;
                    break;
                }
            }
            if (mapped && (bytes[10] & 0xff) == 0xff && (bytes[11] & 0xff) == 0xff) {
                return isPublic(ipv4(bytes, 12));
            }
        }
        return true;
    }

    public static String normalizeHost(String host) {
        return host == null ? "" : host.toLowerCase(Locale.US);
    }

    public static boolean isSameHost(URI first, URI second) {
        return normalizeHost(first.getHost()).equals(normalizeHost(second.getHost()));
    }

    public static void validateResponseSize(long size) throws PluginFormatException {
        if (size > MAX_RESPONSE_BYTES) {
            throw new PluginFormatException("E_NETWORK_POLICY", "Response exceeds 5 MB");
        }
    }

    private static InetAddress ipv4(byte[] source, int offset) {
        try {
            return InetAddress.getByAddress(new byte[]{
                    source[offset], source[offset + 1], source[offset + 2], source[offset + 3]
            });
        } catch (UnknownHostException impossible) {
            throw new IllegalStateException(impossible);
        }
    }
}
