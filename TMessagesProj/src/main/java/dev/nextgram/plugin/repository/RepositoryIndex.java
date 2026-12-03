package dev.nextgram.plugin.repository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class RepositoryIndex {

    private final int formatVersion;
    private final String repository;
    private final String generatedAt;
    private final String commit;
    private final List<RepositoryEntry> entries;

    RepositoryIndex(
            int formatVersion,
            String repository,
            String generatedAt,
            String commit,
            List<RepositoryEntry> entries
    ) {
        this.formatVersion = formatVersion;
        this.repository = repository;
        this.generatedAt = generatedAt;
        this.commit = commit;
        this.entries = Collections.unmodifiableList(new ArrayList<>(entries));
    }

    public String format() {
        return RepositoryIndexParser.FORMAT;
    }

    public int formatVersion() {
        return formatVersion;
    }

    public String repository() {
        return repository;
    }

    public String generatedAt() {
        return generatedAt;
    }

    public String commit() {
        return commit;
    }

    public List<RepositoryEntry> entries() {
        return entries;
    }
}
