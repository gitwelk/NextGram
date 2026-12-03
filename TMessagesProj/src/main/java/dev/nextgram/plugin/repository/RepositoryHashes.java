package dev.nextgram.plugin.repository;

import java.util.regex.Pattern;

import dev.nextgram.plugin.host.PluginFingerprints;

public final class RepositoryHashes {

    private static final Pattern SHA256 = Pattern.compile("^[0-9a-f]{64}$");

    private RepositoryHashes() {
    }

    public static boolean isSha256(String value) {
        return value != null && SHA256.matcher(value).matches();
    }

    public static String normalizeFingerprint(String value) {
        return PluginFingerprints.normalize(value);
    }
}
