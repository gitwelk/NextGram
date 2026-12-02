package dev.nextgram.plugin.host;

import android.content.Context;

import java.io.File;

import dev.nextgram.plugin.v1.PluginPreferences;
import dev.nextgram.plugin.v1.PluginStorage;

public final class PluginStorageImpl implements PluginStorage {

    private final Context context;
    private final String pluginId;
    private final File filesDir;
    private final File cacheDir;

    public PluginStorageImpl(Context context, String pluginId) {
        this.context = context;
        this.pluginId = pluginId;
        File dataRoot = new File(context.getNoBackupFilesDir(), "plugins/data");
        this.filesDir = new File(dataRoot, pluginId);
        this.cacheDir = new File(context.getCacheDir(), "plugins/" + pluginId);
    }

    @Override
    public PluginPreferences global() {
        return new PluginPreferencesImpl(
                context.getSharedPreferences(prefsName(null), Context.MODE_PRIVATE));
    }

    @Override
    public PluginPreferences account(int account) {
        return new PluginPreferencesImpl(
                context.getSharedPreferences(prefsName(account), Context.MODE_PRIVATE));
    }

    @Override
    public File filesDir() {
        ensure(filesDir);
        return filesDir;
    }

    @Override
    public File cacheDir() {
        ensure(cacheDir);
        return cacheDir;
    }

    @Override
    public File accountFilesDir(int account) {
        File dir = new File(filesDir, "accounts/" + account);
        ensure(dir);
        return dir;
    }

    private String prefsName(Integer account) {
        String base = "nextgram_plugin_" + pluginId.replace('.', '_');
        return account != null ? base + "_account_" + account : base;
    }

    private static void ensure(File dir) {
        if (!dir.exists()) {
            dir.mkdirs();
        }
    }
}
