package dev.nextgram.plugin.repository;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

final class RepositoryCache {

    private RepositoryCache() {
    }

    static byte[] read(File file, long limit) throws RepositoryException {
        if (!file.isFile() || file.length() > limit) {
            return null;
        }
        try (InputStream input = new FileInputStream(file)) {
            long total = 0;
            byte[] buffer = new byte[8192];
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            int read;
            while ((read = input.read(buffer)) != -1) {
                total += read;
                if (total > limit) {
                    return null;
                }
                output.write(buffer, 0, read);
            }
            return output.toByteArray();
        } catch (IOException error) {
            throw new RepositoryException(
                    RepositoryException.E_IO,
                    "Cannot read the repository cache",
                    error
            );
        }
    }

    static synchronized void write(File file, byte[] bytes) throws IOException {
        File temp = new File(file.getParentFile(), file.getName() + ".tmp");
        try (FileOutputStream output = new FileOutputStream(temp)) {
            output.write(bytes);
        }
        if (file.exists() && !file.delete()) {
            temp.delete();
            throw new IOException("Cannot replace the repository cache");
        }
        if (!temp.renameTo(file)) {
            temp.delete();
            throw new IOException("Cannot write the repository cache");
        }
    }
}
