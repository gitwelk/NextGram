package dev.nextgram.plugin.repository;

public final class RepositoryAuthor {

    private final String name;
    private final String url;

    RepositoryAuthor(String name, String url) {
        this.name = name;
        this.url = url;
    }

    public String name() {
        return name;
    }

    public String url() {
        return url;
    }
}
