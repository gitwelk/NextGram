package dev.nextgram.plugin.repository;

import android.util.LruCache;

import org.telegram.messenger.AndroidUtilities;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class RepositoryIconLoader {

    private static final int MAX_ICON_SIZE = 2 * 1024 * 1024;
    private static final char[] HEX = "0123456789abcdef".toCharArray();
    private static final LruCache<String, byte[]> MEMORY = new LruCache<>(4 * 1024 * 1024) {
        @Override
        protected int sizeOf(String key, byte[] value) {
            return value.length;
        }
    };
    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(2, runnable -> {
        Thread thread = new Thread(runnable, "ngp-repository-icon");
        thread.setDaemon(true);
        return thread;
    });

    private final File cacheDir;

    public RepositoryIconLoader(File cacheDir) {
        this.cacheDir = new File(cacheDir, "nextgram-repository-icons");
    }

    public void load(String url, Callback callback) {
        if (url == null || url.isEmpty() || callback == null) {
            return;
        }
        byte[] cached = MEMORY.get(url);
        if (cached != null) {
            callback.onLoaded(cached);
            return;
        }
        EXECUTOR.execute(() -> {
            byte[] bytes = read(cacheFile(url));
            if (bytes == null) {
                try {
                    bytes = RepositoryHttp.get(url, null, MAX_ICON_SIZE).body();
                    if (bytes != null && bytes.length > 0) {
                        write(cacheFile(url), bytes);
                    }
                } catch (RepositoryException ignored) {
                    bytes = null;
                }
            }
            if (bytes != null && bytes.length > 0) {
                MEMORY.put(url, bytes);
            }
            final byte[] result = bytes;
            AndroidUtilities.runOnUIThread(() -> callback.onLoaded(result));
        });
    }

    private File cacheFile(String url) {
        return new File(cacheDir, sha256(url) + ".img");
    }

    private static byte[] read(File file) {
        if (!file.isFile() || file.length() <= 0 || file.length() > MAX_ICON_SIZE) {
            return null;
        }
        try (InputStream input = new FileInputStream(file)) {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
            return output.toByteArray();
        } catch (IOException ignored) {
            return null;
        }
    }

    private static void write(File file, byte[] bytes) {
        File parent = file.getParentFile();
        if (parent == null || (!parent.isDirectory() && !parent.mkdirs())) {
            return;
        }
        File temp;
        try {
            temp = File.createTempFile("icon", ".tmp", parent);
        } catch (IOException ignored) {
            return;
        }
        try (OutputStream output = new FileOutputStream(temp)) {
            output.write(bytes);
        } catch (IOException ignored) {
            temp.delete();
            return;
        }
        if (!temp.renameTo(file)) {
            temp.delete();
        }
    }

    private static String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder(hash.length * 2);
            for (byte item : hash) {
                builder.append(HEX[(item >> 4) & 0xf]).append(HEX[item & 0xf]);
            }
            return builder.toString();
        } catch (Exception ignored) {
            return Integer.toHexString(value.hashCode());
        }
    }

    public interface Callback {
        void onLoaded(byte[] icon);
    }
}
