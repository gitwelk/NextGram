package dev.nextgram.plugin.repository;

public final class RepositoryRelease {

    private final String version;
    private final int versionCode;
    private final int api;
    private final String minHost;
    private final String downloadUrl;
    private final String sha256;
    private final long size;
    private final String signatureFingerprint;
    private final String publishedAt;
    private final String changelog;
    private final boolean verified;

    RepositoryRelease(
            String version,
            int versionCode,
            int api,
            String minHost,
            String downloadUrl,
            String sha256,
            long size,
            String signatureFingerprint,
            String publishedAt,
            String changelog,
            boolean verified
    ) {
        this.version = version;
        this.versionCode = versionCode;
        this.api = api;
        this.minHost = minHost;
        this.downloadUrl = downloadUrl;
        this.sha256 = sha256;
        this.size = size;
        this.signatureFingerprint = signatureFingerprint;
        this.publishedAt = publishedAt;
        this.changelog = changelog;
        this.verified = verified;
    }

    public String version() {
        return version;
    }

    public int versionCode() {
        return versionCode;
    }

    public int api() {
        return api;
    }

    public String minHost() {
        return minHost;
    }

    public String downloadUrl() {
        return downloadUrl;
    }

    public String sha256() {
        return sha256;
    }

    public long size() {
        return size;
    }

    public String signatureFingerprint() {
        return signatureFingerprint;
    }

    public String publishedAt() {
        return publishedAt;
    }

    public String changelog() {
        return changelog;
    }

    public boolean verified() {
        return verified;
    }
}
