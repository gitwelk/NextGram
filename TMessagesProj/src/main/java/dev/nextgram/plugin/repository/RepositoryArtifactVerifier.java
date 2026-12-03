package dev.nextgram.plugin.repository;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;

public final class RepositoryArtifactVerifier {

    public static final long MAX_ARTIFACT_SIZE = 64L * 1024 * 1024;

    private RepositoryArtifactVerifier() {
    }

    public static boolean isValidDownloadSize(long size) {
        return size > 0 && size <= MAX_ARTIFACT_SIZE;
    }

    public static void verify(File file, long expectedSize, String expectedSha256)
            throws RepositoryException {
        if (file == null || !file.isFile()) {
            throw new RepositoryException(RepositoryException.E_IO, "Downloaded file is missing");
        }
        if (!isValidDownloadSize(expectedSize)) {
            throw new RepositoryException(RepositoryException.E_SIZE, "Expected size is invalid");
        }
        long actualSize = file.length();
        if (actualSize != expectedSize) {
            throw new RepositoryException(
                    RepositoryException.E_SIZE,
                    "Downloaded size does not match the index"
            );
        }
        String actualSha256;
        try {
            actualSha256 = sha256(file);
        } catch (IOException error) {
            throw new RepositoryException(RepositoryException.E_IO, "Cannot read the download", error);
        }
        if (!RepositoryHashes.isSha256(expectedSha256) || !actualSha256.equals(expectedSha256)) {
            throw new RepositoryException(
                    RepositoryException.E_CHECKSUM,
                    "Downloaded file checksum does not match the index"
            );
        }
    }

    public static String sha256(File file) throws IOException {
        try (InputStream input = new FileInputStream(file)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[8192];
            int read;
            while ((read = input.read(buffer)) != -1) {
                digest.update(buffer, 0, read);
            }
            byte[] hash = digest.digest();
            StringBuilder builder = new StringBuilder(hash.length * 2);
            for (byte value : hash) {
                builder.append(String.format(Locale.US, "%02x", value & 0xff));
            }
            return builder.toString();
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException(error);
        }
    }
}
