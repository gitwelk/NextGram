package dev.nextgram.plugin.host;

import java.net.URI;
import java.net.URISyntaxException;

final class PluginMediaUris {

    static final String PLUGIN_CACHE_SEGMENT = "plugin_media";

    private PluginMediaUris() {
    }

    static String providerAuthority(String packageName) {
        return packageName + ".provider";
    }

    static boolean isOwnProviderUri(String providerAuthority, String value) {
        if (value == null) {
            return false;
        }
        try {
            URI uri = new URI(value);
            return "content".equals(uri.getScheme())
                    && providerAuthority.equals(uri.getAuthority());
        } catch (URISyntaxException error) {
            return false;
        }
    }

    static boolean isPluginMediaUri(String providerAuthority, String value) {
        if (!isOwnProviderUri(providerAuthority, value)) {
            return false;
        }
        try {
            URI uri = new URI(value);
            String path = uri.getPath();
            if (path == null || path.isEmpty()) {
                return false;
            }
            String[] segments = path.split("/");
            if (segments.length < 2 || !PLUGIN_CACHE_SEGMENT.equals(segments[1])) {
                return false;
            }
            for (int index = 1; index < segments.length; index++) {
                if (".".equals(segments[index]) || "..".equals(segments[index])) {
                    return false;
                }
            }
            return true;
        } catch (URISyntaxException error) {
            return false;
        }
    }
}
