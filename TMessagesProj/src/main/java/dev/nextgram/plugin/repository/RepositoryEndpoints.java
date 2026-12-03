package dev.nextgram.plugin.repository;

public final class RepositoryEndpoints {

    private static volatile String override;

    private RepositoryEndpoints() {
    }

    public static String baseUrl() {
        String value = override;
        return value != null ? value : defaultBaseUrl();
    }

    public static String defaultBaseUrl() {
        return RepositoryIndexClient.DEFAULT_BASE_URL;
    }

    public static void setBaseUrl(String url) {
        override = url == null || url.trim().isEmpty() ? null : normalize(url);
    }

    public static String normalize(String url) {
        String value = url.trim();
        return value.endsWith("/") ? value : value + "/";
    }
}
