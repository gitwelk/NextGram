package dev.nextgram.plugin.host;

import android.content.Context;

import java.io.File;
import java.io.IOException;

public final class PluginDevInbox {

    public static final String DIRECTORY = "plugin-inbox";
    public static final String EXTENSION = ".ngp";

    private PluginDevInbox() {
    }

    public static File directory(Context context) {
        return context.getExternalFilesDir(DIRECTORY);
    }

    public static boolean isEnabled(boolean debugBuild, boolean developerMode) {
        return debugBuild && developerMode;
    }

    public static File resolve(File directory, String pluginId) {
        if (directory == null || !isValidPluginId(pluginId)) {
            return null;
        }
        return new File(directory, pluginId + EXTENSION);
    }

    public static boolean isValidInboxFile(File directory, File file) {
        if (directory == null || file == null || !file.isFile()) {
            return false;
        }
        if (!file.getName().endsWith(EXTENSION)) {
            return false;
        }
        File parent = file.getParentFile();
        if (parent == null) {
            return false;
        }
        try {
            String rootPath = directory.getCanonicalPath();
            String parentPath = parent.getCanonicalPath();
            String filePath = file.getCanonicalPath();
            return rootPath.equals(parentPath) && filePath.startsWith(rootPath + File.separator);
        } catch (IOException error) {
            return false;
        }
    }

    static boolean isAllowedSender(int uid, String packageName) {
        if (uid == 0 || uid == 2000) {
            return true;
        }
        return uid < 0 && packageName == null;
    }

    static boolean isValidPluginId(String pluginId) {
        return pluginId != null && pluginId.length() <= 128 && PluginManifest.isValidId(pluginId);
    }
}
