package dev.nextgram.plugin.v1;

import java.io.File;

public interface PluginStorage {

    PluginPreferences global();

    PluginPreferences account(int account);

    File filesDir();

    File cacheDir();

    File accountFilesDir(int account);
}
