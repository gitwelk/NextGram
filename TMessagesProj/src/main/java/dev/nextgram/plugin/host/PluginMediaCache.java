package dev.nextgram.plugin.host;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

final class PluginMediaCache {

    static final long MAX_AGE_MS = 24L * 60 * 60 * 1000;
    static final long PROTECTED_AGE_MS = 60L * 1000;
    static final int MAX_FILES = 8;
    static final long MAX_BYTES = 64L * 1024 * 1024;

    private static final String[] MANAGED_PREFIXES = {
            "pick-",
            "playback-",
            "voice-",
            "photo-"
    };

    private PluginMediaCache() {
    }

    static void cleanup(File directory) {
        File[] files = directory.listFiles(
                (dir, name) -> isManaged(name));
        if (files == null || files.length == 0) {
            return;
        }
        List<File> ordered = new ArrayList<>(Arrays.asList(files));
        ordered.sort(Comparator.comparingLong(File::lastModified));
        long now = System.currentTimeMillis();
        List<File> kept = new ArrayList<>(ordered.size());
        long bytes = 0;
        for (File file : ordered) {
            if (file.lastModified() < now - MAX_AGE_MS) {
                file.delete();
                continue;
            }
            kept.add(file);
            bytes += file.length();
        }
        while (kept.size() > MAX_FILES) {
            File oldest = kept.get(0);
            if (oldest.lastModified() > now - PROTECTED_AGE_MS) {
                break;
            }
            kept.remove(0);
            bytes -= oldest.length();
            oldest.delete();
        }
        while (!kept.isEmpty() && bytes > MAX_BYTES) {
            File oldest = kept.get(0);
            if (oldest.lastModified() > now - PROTECTED_AGE_MS) {
                break;
            }
            kept.remove(0);
            bytes -= oldest.length();
            oldest.delete();
        }
    }

    static boolean isManaged(String name) {
        for (String prefix : MANAGED_PREFIXES) {
            if (name.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }
}
