package dev.nextgram.plugin.repository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class RepositoryEntry {

    private final String id;
    private final String name;
    private final String summary;
    private final String category;
    private final List<String> tags;
    private final String license;
    private final String source;
    private final String homepage;
    private final String support;
    private final List<RepositoryAuthor> authors;
    private final String iconUrl;
    private final String coverUrl;
    private final String accent;
    private final RepositoryRelease latest;
    private final List<RepositoryRelease> versions;

    RepositoryEntry(
            String id,
            String name,
            String summary,
            String category,
            List<String> tags,
            String license,
            String source,
            String homepage,
            String support,
            List<RepositoryAuthor> authors,
            String iconUrl,
            String coverUrl,
            String accent,
            RepositoryRelease latest,
            List<RepositoryRelease> versions
    ) {
        this.id = id;
        this.name = name;
        this.summary = summary;
        this.category = category;
        this.tags = Collections.unmodifiableList(new ArrayList<>(tags));
        this.license = license;
        this.source = source;
        this.homepage = homepage;
        this.support = support;
        this.authors = Collections.unmodifiableList(new ArrayList<>(authors));
        this.iconUrl = iconUrl;
        this.coverUrl = coverUrl;
        this.accent = accent;
        this.latest = latest;
        this.versions = Collections.unmodifiableList(new ArrayList<>(versions));
    }

    public String id() {
        return id;
    }

    public String name() {
        return name;
    }

    public String summary() {
        return summary;
    }

    public String category() {
        return category;
    }

    public List<String> tags() {
        return tags;
    }

    public String license() {
        return license;
    }

    public String source() {
        return source;
    }

    public String homepage() {
        return homepage;
    }

    public String support() {
        return support;
    }

    public List<RepositoryAuthor> authors() {
        return authors;
    }

    public String iconUrl() {
        return iconUrl;
    }

    public String coverUrl() {
        return coverUrl;
    }

    public String accent() {
        return accent;
    }

    public RepositoryRelease latest() {
        return latest;
    }

    public List<RepositoryRelease> versions() {
        return versions;
    }
}
