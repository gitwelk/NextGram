package dev.nextgram.plugin.repository;

import java.io.File;

public final class RepositoryArtifactDownloader {

    public interface ProgressListener {
        void onProgress(long downloaded, long total);
    }

    public File download(String url, File target, long expectedSize, String expectedSha256)
            throws RepositoryException {
        return download(url, target, expectedSize, expectedSha256, null);
    }

    public File download(String url, File target, long expectedSize, String expectedSha256,
                         ProgressListener listener) throws RepositoryException {
        if (!RepositoryUrls.isHttps(url)) {
            throw new RepositoryException(
                    RepositoryException.E_NETWORK,
                    "Download URL must use HTTPS"
            );
        }
        if (!RepositoryArtifactVerifier.isValidDownloadSize(expectedSize)) {
            throw new RepositoryException(RepositoryException.E_SIZE, "Expected size is invalid");
        }
        File parent = target.getAbsoluteFile().getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new RepositoryException(RepositoryException.E_IO, "Cannot create the download directory");
        }
        File partial = new File(parent, target.getName() + ".part");
        delete(partial);
        delete(target);
        try {
            long downloaded = RepositoryHttp.downloadTo(
                    url,
                    partial,
                    RepositoryArtifactVerifier.MAX_ARTIFACT_SIZE,
                    listener != null
                            ? (value, total) -> listener.onProgress(value, expectedSize)
                            : null
            );
            if (downloaded != expectedSize) {
                throw new RepositoryException(
                        RepositoryException.E_SIZE,
                        "Downloaded size does not match the index"
                );
            }
            RepositoryArtifactVerifier.verify(partial, expectedSize, expectedSha256);
            if (!partial.renameTo(target)) {
                throw new RepositoryException(
                        RepositoryException.E_IO,
                        "Cannot store the downloaded plugin"
                );
            }
            return target;
        } catch (RepositoryException error) {
            delete(partial);
            delete(target);
            throw error;
        } catch (RuntimeException error) {
            delete(partial);
            delete(target);
            throw error;
        }
    }

    private static void delete(File file) {
        if (file != null && file.exists()) {
            file.delete();
        }
    }
}
