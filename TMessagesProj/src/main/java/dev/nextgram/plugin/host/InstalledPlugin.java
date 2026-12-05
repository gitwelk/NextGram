package dev.nextgram.plugin.host;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import dev.nextgram.plugin.v1.PluginKind;

public final class InstalledPlugin {

    String id;
    String name;
    String version;
    int versionCode;
    String kind;
    int api;
    String author;
    String description;
    String license;
    String iconEntry;
    String fingerprint;
    String signerSubject;
    boolean unsigned;
    boolean enabled = true;
    boolean builtIn;
    boolean developer;
    boolean core;
    boolean pendingRestart;
    String packagePath;
    String payloadPath;
    String entryPoint;
    String source;
    String sha256;
    long installedAt;
    long size;
    int crashCount;
    int loadTimeMs;
    String lastError;
    String lastFailureKind;
    Set<String> permissions = new LinkedHashSet<>();
    Set<String> granted = new LinkedHashSet<>();
    List<String> conflicts = new ArrayList<>();
    List<String> nativeMethods = new ArrayList<>();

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
        return PluginKind.fromManifest(kind);
    }

    public int api() {
        return api;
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

    public String iconEntry() {
        return iconEntry;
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

    public boolean enabled() {
        return enabled;
    }

    public boolean builtIn() {
        return builtIn;
    }

    public boolean developer() {
        return developer;
    }

    public boolean core() {
        return core;
    }

    public boolean pendingRestart() {
        return pendingRestart;
    }

    public String packagePath() {
        return packagePath;
    }

    public String payloadPath() {
        return payloadPath;
    }

    public String entryPoint() {
        return entryPoint;
    }

    public String source() {
        return source;
    }

    public String sha256() {
        return sha256;
    }

    public List<String> conflicts() {
        return conflicts;
    }

    public long installedAt() {
        return installedAt;
    }

    public long size() {
        return size;
    }

    public int crashCount() {
        return crashCount;
    }

    public int loadTimeMs() {
        return loadTimeMs;
    }

    public String lastError() {
        return lastError;
    }

    public String lastFailureKind() {
        return lastFailureKind;
    }

    public Set<String> permissions() {
        return permissions;
    }

    public Set<String> granted() {
        return granted;
    }

    public List<String> nativeMethods() {
        return nativeMethods;
    }

    public String iconPath() {
        return assetPath(iconEntry);
    }

    public String assetPath(String entry) {
        if (entry == null || payloadPath == null) {
            return null;
        }
        return new java.io.File(payloadPath, entry).getAbsolutePath();
    }

    public InstalledPlugin copy() {
        InstalledPlugin copy = new InstalledPlugin();
        copy.id = id;
        copy.name = name;
        copy.version = version;
        copy.versionCode = versionCode;
        copy.kind = kind;
        copy.api = api;
        copy.author = author;
        copy.description = description;
        copy.license = license;
        copy.iconEntry = iconEntry;
        copy.fingerprint = fingerprint;
        copy.signerSubject = signerSubject;
        copy.unsigned = unsigned;
        copy.enabled = enabled;
        copy.builtIn = builtIn;
        copy.developer = developer;
        copy.core = core;
        copy.pendingRestart = pendingRestart;
        copy.packagePath = packagePath;
        copy.payloadPath = payloadPath;
        copy.entryPoint = entryPoint;
        copy.source = source;
        copy.sha256 = sha256;
        copy.installedAt = installedAt;
        copy.size = size;
        copy.crashCount = crashCount;
        copy.loadTimeMs = loadTimeMs;
        copy.lastError = lastError;
        copy.lastFailureKind = lastFailureKind;
        copy.permissions = new LinkedHashSet<>(permissions);
        copy.granted = new LinkedHashSet<>(granted);
        copy.conflicts = new ArrayList<>(conflicts);
        copy.nativeMethods = new ArrayList<>(nativeMethods);
        return copy;
    }

    public List<String> grantedList() {
        return new ArrayList<>(granted);
    }
}
