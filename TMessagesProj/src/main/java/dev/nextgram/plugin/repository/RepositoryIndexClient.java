package dev.nextgram.plugin.repository;

import android.util.Log;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class RepositoryIndexClient {

    public static final String DEFAULT_BASE_URL =
            "https://raw.githubusercontent.com/gitwelk/nextgram-plugins/main/catalog/";
    private static final long MAX_INDEX_SIZE = 4L * 1024 * 1024;
    private static final long MAX_SIGNATURE_SIZE = 16L * 1024;

    private final File cacheDir;
    private final RepositoryTrust trust;
    private final ExecutorService executor;
    private final String baseUrl;

    public RepositoryIndexClient(File cacheRoot, RepositoryTrust trust) {
        this.cacheDir = new File(cacheRoot, "nextgram-repository");
        this.trust = trust;
        this.baseUrl = RepositoryEndpoints.baseUrl();
        this.executor = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "ngp-repository");
            thread.setDaemon(true);
            return thread;
        });
    }

    public void load(boolean developerMode, Callback callback) {
        executor.execute(() -> {
            Result result;
            if (!trust.isConfigured() && !developerMode) {
                result = new Result(
                        null,
                        false,
                        false,
                        new RepositoryException(
                                RepositoryException.E_NOT_CONFIGURED,
                                "Repository is not configured"
                        )
                );
            } else {
                try {
                    result = fetch(developerMode);
                } catch (Exception error) {
                    result = fallback(developerMode, error);
                }
            }
            callback.onResult(result);
        });
    }

    public void shutdown() {
        executor.shutdownNow();
    }

    private Result fetch(boolean developerMode) throws RepositoryException {
        Result cached = loadCached(developerMode);
        String etag = cached != null ? readEtag() : null;
        RepositoryHttp.Response indexResponse = RepositoryHttp.get(
                baseUrl + "index.json",
                etag,
                MAX_INDEX_SIZE
        );
        byte[] indexBytes;
        if (indexResponse.code() == 304) {
            indexBytes = cached != null
                    ? RepositoryCache.read(new File(cacheDir, "index.json"), MAX_INDEX_SIZE)
                    : null;
            if (indexBytes == null) {
                throw new RepositoryException(
                        RepositoryException.E_NETWORK,
                        "Cached repository index is missing"
                );
            }
        } else {
            indexBytes = indexResponse.body();
        }

        RepositoryHttp.Response signatureResponse = RepositoryHttp.getOptional(
                baseUrl + "index.sig",
                null,
                MAX_SIGNATURE_SIZE
        );
        byte[] signatureBytes = signatureResponse.code() == 200 ? signatureResponse.body() : null;
        RepositoryTrust.Decision decision = trust.decide(indexBytes, signatureBytes, developerMode);
        RepositoryIndex index = RepositoryIndexParser.parse(
                new String(indexBytes, StandardCharsets.UTF_8)
        );
        if (decision.unsigned()) {
            Log.w("ngp/repository", "Unsigned repository index accepted in developer mode");
        }
        String nextEtag = indexResponse.code() == 304 ? etag : indexResponse.etag();
        writeCache(indexBytes, signatureBytes, nextEtag);
        return new Result(index, false, decision.unsigned(), null);
    }

    private Result loadCached(boolean developerMode) {
        try {
            byte[] indexBytes = RepositoryCache.read(new File(cacheDir, "index.json"), MAX_INDEX_SIZE);
            if (indexBytes == null) {
                return null;
            }
            byte[] signatureBytes = RepositoryCache.read(
                    new File(cacheDir, "index.sig"),
                    MAX_SIGNATURE_SIZE
            );
            RepositoryTrust.Decision decision = trust.decide(indexBytes, signatureBytes, developerMode);
            RepositoryIndex index = RepositoryIndexParser.parse(
                    new String(indexBytes, StandardCharsets.UTF_8)
            );
            return new Result(index, false, decision.unsigned(), null);
        } catch (RepositoryException error) {
            return null;
        }
    }

    private Result fallback(boolean developerMode, Exception error) {
        Result cached = loadCached(developerMode);
        RepositoryException failure = error instanceof RepositoryException
                ? (RepositoryException) error
                : new RepositoryException(
                        RepositoryException.E_NETWORK,
                        "Repository refresh failed",
                        error
                );
        if (cached != null) {
            return new Result(cached.index(), true, cached.unsigned(), failure);
        }
        return new Result(null, false, false, failure);
    }

    private String readEtag() {
        try {
            byte[] bytes = RepositoryCache.read(new File(cacheDir, "index.etag"), 1024);
            return bytes != null ? new String(bytes, StandardCharsets.UTF_8) : null;
        } catch (RepositoryException error) {
            return null;
        }
    }

    private void writeCache(byte[] index, byte[] signature, String etag) {
        try {
            if (!cacheDir.exists() && !cacheDir.mkdirs()) {
                return;
            }
            RepositoryCache.write(new File(cacheDir, "index.json"), index);
            RepositoryCache.write(
                    new File(cacheDir, "index.sig"),
                    signature != null ? signature : new byte[0]
            );
            File etagFile = new File(cacheDir, "index.etag");
            if (etag != null && !etag.isEmpty()) {
                RepositoryCache.write(etagFile, etag.getBytes(StandardCharsets.UTF_8));
            } else if (etagFile.exists()) {
                etagFile.delete();
            }
        } catch (IOException ignored) {
        }
    }

    public interface Callback {
        void onResult(Result result);
    }

    public static final class Result {

        private final RepositoryIndex index;
        private final boolean stale;
        private final boolean unsigned;
        private final RepositoryException error;

        Result(RepositoryIndex index, boolean stale, boolean unsigned, RepositoryException error) {
            this.index = index;
            this.stale = stale;
            this.unsigned = unsigned;
            this.error = error;
        }

        public boolean hasIndex() {
            return index != null;
        }

        public RepositoryIndex index() {
            return index;
        }

        public boolean stale() {
            return stale;
        }

        public boolean unsigned() {
            return unsigned;
        }

        public RepositoryException error() {
            return error;
        }
    }
}
