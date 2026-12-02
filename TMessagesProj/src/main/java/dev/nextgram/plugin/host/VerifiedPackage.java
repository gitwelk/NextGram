package dev.nextgram.plugin.host;

import java.io.File;
import java.util.Arrays;

public final class VerifiedPackage {

    private final File file;
    private final PluginManifest manifest;
    private final String sha256;
    private final long size;
    private final String fingerprint;
    private final String signerSubject;
    private final boolean unsigned;
    private final byte[] icon;
    private final byte[] readme;
    private final byte[] changelog;

    VerifiedPackage(
            File file,
            PluginManifest manifest,
            String sha256,
            long size,
            String fingerprint,
            String signerSubject,
            boolean unsigned,
            byte[] icon,
            byte[] readme,
            byte[] changelog
    ) {
        this.file = file;
        this.manifest = manifest;
        this.sha256 = sha256;
        this.size = size;
        this.fingerprint = fingerprint;
        this.signerSubject = signerSubject;
        this.unsigned = unsigned;
        this.icon = icon;
        this.readme = readme;
        this.changelog = changelog;
    }

    public File file() {
        return file;
    }

    public PluginManifest manifest() {
        return manifest;
    }

    public String sha256() {
        return sha256;
    }

    public long size() {
        return size;
    }

    public String fingerprint() {
        return fingerprint;
    }

    public String signerSubject() {
        return signerSubject;
    }

    public boolean unsigned() {
        return unsigned;
    }

    public byte[] icon() {
        return icon != null ? Arrays.copyOf(icon, icon.length) : null;
    }

    public byte[] readme() {
        return readme != null ? Arrays.copyOf(readme, readme.length) : null;
    }

    public byte[] changelog() {
        return changelog != null ? Arrays.copyOf(changelog, changelog.length) : null;
    }
}
