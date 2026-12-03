package dev.nextgram.plugin.host;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class PluginRevocationStore {

    private static final int FORMAT_VERSION = 1;

    private final File file;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private final List<PluginRevocation> entries = new ArrayList<>();
    private final List<Override> overrides = new ArrayList<>();
    private String issuedAt;

    public PluginRevocationStore(File file) {
        this.file = file;
        load();
    }

    public synchronized PluginRevocationFeed feed() {
        return new PluginRevocationFeed(issuedAt, entries);
    }

    public synchronized PluginRevocationStatus status(InstalledPlugin plugin) {
        if (plugin == null || plugin.builtIn()) {
            return null;
        }
        PluginRevocationStatus warning = null;
        for (PluginRevocation entry : entries) {
            if (!entry.matches(plugin.id(), plugin.fingerprint(), plugin.versionCode())) {
                continue;
            }
            if (entry.critical()) {
                return new PluginRevocationStatus(entry, false);
            }
            if (warning == null) {
                warning = new PluginRevocationStatus(entry, hasOverride(entry));
            }
        }
        return warning;
    }

    public synchronized boolean apply(PluginRevocationFeed feed) {
        issuedAt = feed.issuedAt();
        entries.clear();
        entries.addAll(feed.entries());
        pruneOverrides();
        return save();
    }

    public synchronized boolean override(InstalledPlugin plugin) {
        PluginRevocationStatus status = status(plugin);
        if (status == null || status.critical() || status.overridden()) {
            return false;
        }
        Override override = new Override(
                status.revocation().id(),
                status.revocation().fingerprint(),
                status.revocation().maxVersionCode()
        );
        overrides.add(override);
        if (!save()) {
            overrides.remove(override);
            return false;
        }
        return true;
    }

    private boolean hasOverride(PluginRevocation entry) {
        for (Override override : overrides) {
            if (override.matches(entry)) {
                return true;
            }
        }
        return false;
    }

    private void pruneOverrides() {
        List<Override> valid = new ArrayList<>();
        for (Override override : overrides) {
            for (PluginRevocation entry : entries) {
                if (override.matches(entry)) {
                    valid.add(override);
                    break;
                }
            }
        }
        overrides.clear();
        overrides.addAll(valid);
    }

    private void load() {
        if (!file.isFile() || file.length() > 4L * 1024 * 1024) {
            return;
        }
        try (Reader reader = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)) {
            Payload payload = gson.fromJson(reader, Payload.class);
            if (payload == null || payload.formatVersion != FORMAT_VERSION) {
                return;
            }
            List<PluginRevocation> parsed = new ArrayList<>();
            if (payload.entries != null) {
                for (StoredEntry entry : payload.entries) {
                    PluginRevocation revocation = entry != null ? entry.toRevocation() : null;
                    if (revocation == null) {
                        return;
                    }
                    parsed.add(revocation);
                }
            }
            List<Override> parsedOverrides = new ArrayList<>();
            if (payload.overrides != null) {
                for (StoredOverride override : payload.overrides) {
                    Override parsedOverride = override != null ? override.toOverride() : null;
                    if (parsedOverride == null) {
                        return;
                    }
                    parsedOverrides.add(parsedOverride);
                }
            }
            issuedAt = payload.issuedAt;
            entries.clear();
            entries.addAll(parsed);
            overrides.clear();
            overrides.addAll(parsedOverrides);
            pruneOverrides();
        } catch (IOException | RuntimeException ignored) {
            entries.clear();
            overrides.clear();
            issuedAt = null;
        }
    }

    private boolean save() {
        Payload payload = new Payload();
        payload.formatVersion = FORMAT_VERSION;
        payload.issuedAt = issuedAt;
        payload.entries = new ArrayList<>();
        for (PluginRevocation entry : entries) {
            payload.entries.add(new StoredEntry(entry));
        }
        payload.overrides = new ArrayList<>();
        for (Override override : overrides) {
            payload.overrides.add(new StoredOverride(override));
        }
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            return false;
        }
        File temp = new File(file.getAbsolutePath() + ".tmp");
        try (FileOutputStream output = new FileOutputStream(temp)) {
            Writer writer = new OutputStreamWriter(output, StandardCharsets.UTF_8);
            gson.toJson(payload, writer);
            writer.flush();
            output.getFD().sync();
        } catch (IOException error) {
            temp.delete();
            return false;
        }
        if (!temp.renameTo(file)) {
            if (!file.delete() || !temp.renameTo(file)) {
                temp.delete();
                return false;
            }
        }
        return true;
    }

    private static final class Payload {
        int formatVersion;
        String issuedAt;
        List<StoredEntry> entries = new ArrayList<>();
        List<StoredOverride> overrides = new ArrayList<>();
    }

    private static final class StoredEntry {
        String id;
        String fingerprint;
        int maxVersionCode;
        String reason;
        String severity;

        StoredEntry() {
        }

        StoredEntry(PluginRevocation entry) {
            id = entry.id();
            fingerprint = entry.fingerprint();
            maxVersionCode = entry.maxVersionCode();
            reason = entry.reason();
            severity = entry.severity().manifestValue();
        }

        PluginRevocation toRevocation() {
            if (id == null || fingerprint == null || reason == null || maxVersionCode < 1) {
                return null;
            }
            PluginRevocation.Severity parsed = PluginRevocation.Severity.fromManifest(severity);
            if (parsed == null || !PluginFingerprints.isNormalized(fingerprint)) {
                return null;
            }
            return new PluginRevocation(id, fingerprint, maxVersionCode, reason, parsed);
        }
    }

    private static final class StoredOverride {
        String id;
        String fingerprint;
        int maxVersionCode;

        StoredOverride() {
        }

        StoredOverride(Override override) {
            id = override.id;
            fingerprint = override.fingerprint;
            maxVersionCode = override.maxVersionCode;
        }

        Override toOverride() {
            if (id == null || fingerprint == null || maxVersionCode < 1
                    || !PluginFingerprints.isNormalized(fingerprint)) {
                return null;
            }
            return new Override(id, fingerprint, maxVersionCode);
        }
    }

    private static final class Override {
        final String id;
        final String fingerprint;
        final int maxVersionCode;

        Override(String id, String fingerprint, int maxVersionCode) {
            this.id = id;
            this.fingerprint = fingerprint;
            this.maxVersionCode = maxVersionCode;
        }

        boolean matches(PluginRevocation entry) {
            return id.equals(entry.id())
                    && fingerprint.equals(entry.fingerprint())
                    && maxVersionCode == entry.maxVersionCode();
        }
    }
}
