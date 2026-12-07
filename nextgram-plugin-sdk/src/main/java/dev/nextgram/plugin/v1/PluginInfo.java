/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1;

import java.util.Objects;

public final class PluginInfo {

    private final String id;
    private final String name;
    private final String version;
    private final int versionCode;
    private final PluginKind kind;
    private final String author;
    private final String description;
    private final String license;
    private final boolean builtIn;
    private final boolean developer;
    private final boolean unsigned;

    private PluginInfo(Builder builder) {
        this.id = Objects.requireNonNull(builder.id, "id");
        this.name = Objects.requireNonNull(builder.name, "name");
        this.version = Objects.requireNonNull(builder.version, "version");
        this.versionCode = builder.versionCode;
        this.kind = Objects.requireNonNull(builder.kind, "kind");
        this.author = builder.author != null ? builder.author : "";
        this.description = builder.description != null ? builder.description : "";
        this.license = builder.license != null ? builder.license : "";
        this.builtIn = builder.builtIn;
        this.developer = builder.developer;
        this.unsigned = builder.unsigned;
    }

    public String id() {
        return id;
    }

    public String name() {
        return name;
    }

    public String version() {
        return version;
    }

    public int versionCode() {
        return versionCode;
    }

    public PluginKind kind() {
        return kind;
    }

    public String author() {
        return author;
    }

    public String description() {
        return description;
    }

    public String license() {
        return license;
    }

    public boolean builtIn() {
        return builtIn;
    }

    public boolean developer() {
        return developer;
    }

    public boolean unsigned() {
        return unsigned;
    }

    public static Builder builder(String id, String name, String version, int versionCode, PluginKind kind) {
        return new Builder(id, name, version, versionCode, kind);
    }

    public static final class Builder {
        private final String id;
        private final String name;
        private final String version;
        private final int versionCode;
        private final PluginKind kind;
        private String author;
        private String description;
        private String license;
        private boolean builtIn;
        private boolean developer;
        private boolean unsigned;

        private Builder(String id, String name, String version, int versionCode, PluginKind kind) {
            this.id = id;
            this.name = name;
            this.version = version;
            this.versionCode = versionCode;
            this.kind = kind;
        }

        public Builder author(String author) {
            this.author = author;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder license(String license) {
            this.license = license;
            return this;
        }

        public Builder builtIn(boolean builtIn) {
            this.builtIn = builtIn;
            return this;
        }

        public Builder developer(boolean developer) {
            this.developer = developer;
            return this;
        }

        public Builder unsigned(boolean unsigned) {
            this.unsigned = unsigned;
            return this;
        }

        public PluginInfo build() {
            return new PluginInfo(this);
        }
    }
}
