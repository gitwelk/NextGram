package dev.nextgram.plugin.host;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;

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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class PluginRegistry {

    private static final int FORMAT_VERSION = 1;

    private final File indexFile;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private final Map<String, InstalledPlugin> plugins = new LinkedHashMap<>();

    public PluginRegistry(File indexFile) {
        this.indexFile = indexFile;
        load();
    }

    public synchronized List<InstalledPlugin> list() {
        List<InstalledPlugin> result = new ArrayList<>(plugins.size());
        for (InstalledPlugin plugin : plugins.values()) {
            result.add(plugin.copy());
        }
        return result;
    }

    public synchronized InstalledPlugin get(String id) {
        InstalledPlugin plugin = plugins.get(id);
        return plugin != null ? plugin.copy() : null;
    }

    public synchronized boolean contains(String id) {
        return plugins.containsKey(id);
    }

    public synchronized void put(InstalledPlugin plugin) {
        plugins.put(plugin.id(), plugin.copy());
    }

    public synchronized void remove(String id) {
        plugins.remove(id);
    }

    public synchronized void save() throws IOException {
        Index index = new Index();
        index.formatVersion = FORMAT_VERSION;
        index.plugins = new ArrayList<>(plugins.values());
        File parent = indexFile.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IOException("Cannot create plugin registry directory");
        }
        File temp = new File(indexFile.getAbsolutePath() + ".tmp");
        try (FileOutputStream output = new FileOutputStream(temp)) {
            Writer writer = new OutputStreamWriter(output, StandardCharsets.UTF_8);
            gson.toJson(index, writer);
            writer.flush();
            output.getFD().sync();
        }
        if (!temp.renameTo(indexFile)) {
            if (indexFile.exists() && !indexFile.delete()) {
                throw new IOException("Cannot replace plugin registry");
            }
            if (!temp.renameTo(indexFile)) {
                throw new IOException("Cannot rename plugin registry");
            }
        }
    }

    private synchronized void load() {
        if (!indexFile.isFile() || indexFile.length() > 4L * 1024 * 1024) {
            return;
        }
        try (Reader reader = new InputStreamReader(new FileInputStream(indexFile), StandardCharsets.UTF_8)) {
            Index index = gson.fromJson(reader, Index.class);
            if (index == null || index.plugins == null || index.formatVersion != FORMAT_VERSION) {
                return;
            }
            for (InstalledPlugin plugin : index.plugins) {
                if (plugin != null && PluginManifest.isValidId(plugin.id())) {
                    if (plugin.permissions == null) {
                        plugin.permissions = new java.util.LinkedHashSet<>();
                    }
                    if (plugin.granted == null) {
                        plugin.granted = new java.util.LinkedHashSet<>();
                    }
                    if (plugin.nativeMethods == null) {
                        plugin.nativeMethods = new java.util.ArrayList<>();
                    }
                    plugins.put(plugin.id(), plugin);
                }
            }
        } catch (IOException | JsonSyntaxException ignored) {
            File corrupt = new File(indexFile.getAbsolutePath() + ".corrupt");
            if (indexFile.renameTo(corrupt)) {
                plugins.clear();
            }
        }
    }

    private static final class Index {
        int formatVersion;
        List<InstalledPlugin> plugins = new ArrayList<>();
    }
}
