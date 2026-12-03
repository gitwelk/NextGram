package dev.nextgram.plugin.host;

import java.util.Locale;
import java.util.regex.Pattern;

public final class PluginFingerprints {

    private static final Pattern NORMALIZED = Pattern.compile("^[0-9a-f]{64}$");
    private static final Pattern SEPARATED = Pattern.compile("^[0-9a-fA-F:]+$");

    private PluginFingerprints() {
    }

    public static boolean isNormalized(String value) {
        return value != null && NORMALIZED.matcher(value).matches();
    }

    public static String normalize(String value) {
        if (value == null || !SEPARATED.matcher(value).matches()) {
            return null;
        }
        String normalized = value.replace(":", "").toLowerCase(Locale.US);
        return isNormalized(normalized) ? normalized : null;
    }
}
