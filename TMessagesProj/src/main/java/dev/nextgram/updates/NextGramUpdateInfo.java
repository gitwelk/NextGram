package dev.nextgram.updates;

public final class NextGramUpdateInfo {

    private final String tagName;
    private final String version;
    private final String title;
    private final String changelog;
    private final String publishedAt;
    private final String assetName;
    private final String downloadUrl;
    private final long sizeBytes;

    public NextGramUpdateInfo(
            String tagName,
            String version,
            String title,
            String changelog,
            String publishedAt,
            String assetName,
            String downloadUrl,
            long sizeBytes
    ) {
        this.tagName = tagName != null ? tagName : "";
        this.version = version != null ? version : "";
        this.title = title != null ? title : "";
        this.changelog = changelog != null ? changelog : "";
        this.publishedAt = publishedAt != null ? publishedAt : "";
        this.assetName = assetName != null ? assetName : "";
        this.downloadUrl = downloadUrl != null ? downloadUrl : "";
        this.sizeBytes = Math.max(0L, sizeBytes);
    }

    public String tagName() {
        return tagName;
    }

    public String version() {
        return version;
    }

    public String title() {
        return title;
    }

    public String changelog() {
        return changelog;
    }

    public String publishedAt() {
        return publishedAt;
    }

    public String assetName() {
        return assetName;
    }

    public String downloadUrl() {
        return downloadUrl;
    }

    public long sizeBytes() {
        return sizeBytes;
    }

    public boolean hasApk() {
        return !downloadUrl.isEmpty() && !assetName.isEmpty();
    }
}
