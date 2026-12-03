package dev.nextgram.plugin.repository;

import org.telegram.messenger.BuildVars;

import java.net.URI;
import java.net.URISyntaxException;

public final class RepositoryUrls {

    private RepositoryUrls() {
    }

    public static boolean isHttps(String value) {
        if (value == null || value.isEmpty()) {
            return false;
        }
        for (int i = 0; i < value.length(); i++) {
            if (value.charAt(i) <= 0x20 || value.charAt(i) == 0x7f) {
                return false;
            }
        }
        try {
            URI uri = new URI(value);
            return isSecureScheme(uri)
                    && uri.getHost() != null
                    && !uri.getHost().isEmpty()
                    && uri.getUserInfo() == null;
        } catch (URISyntaxException error) {
            return false;
        }
    }

    private static boolean isSecureScheme(URI uri) {
        String scheme = uri.getScheme();
        if ("https".equalsIgnoreCase(scheme)) {
            return true;
        }
        if (!BuildVars.DEBUG_VERSION || !"http".equalsIgnoreCase(scheme)) {
            return false;
        }
        String host = uri.getHost();
        return "127.0.0.1".equals(host) || "localhost".equals(host) || "::1".equals(host);
    }
}
