package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.List;

public class PluginMediaCacheTest {

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void deletesFilesOlderThanADay() throws Exception {
        File directory = folder.newFolder("cache");
        file(directory, "playback-1.bin", PluginMediaCache.MAX_AGE_MS + 60_000, 32);
        file(directory, "voice-1.m4a", PluginMediaCache.MAX_AGE_MS + 60_000, 32);
        file(directory, "pick-1.bin", PluginMediaCache.MAX_AGE_MS + 60_000, 32);
        file(directory, "photo-1.jpg", PluginMediaCache.MAX_AGE_MS + 60_000, 32);
        file(directory, "keep.txt", PluginMediaCache.MAX_AGE_MS + 60_000, 32);

        PluginMediaCache.cleanup(directory);

        assertFalse(new File(directory, "playback-1.bin").exists());
        assertFalse(new File(directory, "voice-1.m4a").exists());
        assertFalse(new File(directory, "pick-1.bin").exists());
        assertFalse(new File(directory, "photo-1.jpg").exists());
        assertTrue(new File(directory, "keep.txt").exists());
    }

    @Test
    public void enforcesCountAfterAgeDeletion() throws Exception {
        File directory = folder.newFolder("count");
        for (int index = 0; index < 12; index++) {
            file(directory, "voice-" + index + ".m4a", 6 * 60_000 - index * 1_000, 8);
        }
        for (int index = 0; index < 5; index++) {
            file(directory, "pick-old-" + index + ".bin", PluginMediaCache.MAX_AGE_MS + 60_000, 8);
        }

        PluginMediaCache.cleanup(directory);

        List<String> remaining = names(directory);
        assertEquals(PluginMediaCache.MAX_FILES, remaining.size());
        assertFalse(remaining.contains("pick-old-0.bin"));
        assertFalse(remaining.toString(), remaining.contains("voice-0.m4a"));
        assertTrue(remaining.contains("voice-11.m4a"));
    }

    @Test
    public void enforcesByteBudget() throws Exception {
        File directory = folder.newFolder("budget");
        long size = 30L * 1024 * 1024;
        for (int index = 0; index < 4; index++) {
            file(directory, "playback-" + index + ".bin", 6 * 60_000 - index * 1_000, size);
        }

        PluginMediaCache.cleanup(directory);

        List<String> remaining = names(directory);
        assertEquals(2, remaining.size());
        assertFalse(remaining.contains("playback-0.bin"));
        assertFalse(remaining.contains("playback-1.bin"));
    }

    @Test
    public void protectsActiveFiles() throws Exception {
        File directory = folder.newFolder("active");
        for (int index = 0; index < 10; index++) {
            file(directory, "voice-active-" + index + ".m4a", 0, 8);
        }

        PluginMediaCache.cleanup(directory);

        assertEquals(10, names(directory).size());
    }

    private static File file(File directory, String name, long ageMs, long size) throws Exception {
        File file = new File(directory, name);
        try (RandomAccessFile output = new RandomAccessFile(file, "rw")) {
            output.setLength(size);
        }
        assertTrue(file.setLastModified(System.currentTimeMillis() - ageMs));
        return file;
    }

    private static List<String> names(File directory) {
        File[] files = directory.listFiles();
        List<String> names = new ArrayList<>();
        if (files != null) {
            for (File file : files) {
                names.add(file.getName());
            }
        }
        return names;
    }
}
