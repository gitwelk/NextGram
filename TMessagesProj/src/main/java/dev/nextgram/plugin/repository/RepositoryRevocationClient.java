package dev.nextgram.plugin.repository;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import dev.nextgram.plugin.host.PluginRevocationFeed;

public final class RepositoryRevocationClient {

    private static final long MAX_FEED_SIZE = 4L * 1024 * 1024;
    private static final long MAX_SIGNATURE_SIZE = 16L * 1024;

    private final File cacheDir;
    private final RepositoryTrust trust;
    private final ExecutorService executor;
    private final String baseUrl;

    public RepositoryRevocationClient(File cacheRoot, RepositoryTrust trust) {
        this.cacheDir = new File(cacheRoot, "nextgram-repository");
        this.trust = trust;
        this.baseUrl = RepositoryEndpoints.baseUrl();
        this.executor = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "ngp-revocations");
            thread.setDaemon(true);
            return thread;
        });
    }

    public void load(Callback callback) {
        executor.execute(() -> {
            Result result;
            try {
                result = fetch();
            } catch (Exception error) {
                result = fallback(error);
            }
            callback.onResult(result);
        });
    }

    public void shutdown() {
        executor.shutdownNow();
    }

    private Result fetch() throws RepositoryException {
        Cached cached = loadCached();
        String etag = cached != null ? readEtag() : null;
        RepositoryHttp.Response feedResponse = RepositoryHttp.getOptional(
                baseUrl + "revocations.json",
                etag,
                MAX_FEED_SIZE
        );
        if (feedResponse.code() == 404) {
            return new Result(cached != null ? cached.feed() : null, null);
        }
        byte[] feedBytes;
        if (feedResponse.code() == 304) {
            if (cached == null) {
                throw new RepositoryException(
                        RepositoryException.E_NETWORK,
                        "Cached revocations are missing"
                );
            }
            return new Result(cached.feed(), null);
        }
        feedBytes = feedResponse.body();

        RepositoryHttp.Response signatureResponse = RepositoryHttp.getOptional(
                baseUrl + "revocations.sig",
                null,
                MAX_SIGNATURE_SIZE
        );
        byte[] signatureBytes = signatureResponse.code() == 200 ? signatureResponse.body() : null;
        trust.decide(feedBytes, signatureBytes, false);
        PluginRevocationFeed feed = RepositoryRevocationParser.parse(
                new String(feedBytes, StandardCharsets.UTF_8)
        );
        String nextEtag = feedResponse.etag();
        writeCache(feedBytes, signatureBytes, nextEtag);
        return new Result(feed, null);
    }

    private Result fallback(Exception error) {
        Cached cached = loadCached();
        RepositoryException failure = error instanceof RepositoryException
                ? (RepositoryException) error
                : new RepositoryException(
                        RepositoryException.E_NETWORK,
                        "Revocations refresh failed",
                        error
                );
        if (cached != null) {
            return new Result(cached.feed(), failure);
        }
        return new Result(null, failure);
    }

    private Cached loadCached() {
        try {
            byte[] feedBytes = RepositoryCache.read(new File(cacheDir, "revocations.json"), MAX_FEED_SIZE);
            if (feedBytes == null) {
                return null;
            }
            byte[] signatureBytes = RepositoryCache.read(
                    new File(cacheDir, "revocations.sig"),
                    MAX_SIGNATURE_SIZE
            );
            trust.decide(feedBytes, signatureBytes, false);
            PluginRevocationFeed feed = RepositoryRevocationParser.parse(
                    new String(feedBytes, StandardCharsets.UTF_8)
            );
            return new Cached(feed);
        } catch (RepositoryException error) {
            return null;
        }
    }

    private String readEtag() {
        try {
            byte[] bytes = RepositoryCache.read(new File(cacheDir, "revocations.etag"), 1024);
            return bytes != null ? new String(bytes, StandardCharsets.UTF_8) : null;
        } catch (RepositoryException error) {
            return null;
        }
    }

    private void writeCache(byte[] feed, byte[] signature, String etag) {
        try {
            if (!cacheDir.exists() && !cacheDir.mkdirs()) {
                return;
            }
            RepositoryCache.write(new File(cacheDir, "revocations.json"), feed);
            RepositoryCache.write(
                    new File(cacheDir, "revocations.sig"),
                    signature != null ? signature : new byte[0]
            );
            File etagFile = new File(cacheDir, "revocations.etag");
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

        private final PluginRevocationFeed feed;
        private final RepositoryException error;

        Result(PluginRevocationFeed feed, RepositoryException error) {
            this.feed = feed;
            this.error = error;
        }

        public PluginRevocationFeed feed() {
            return feed;
        }

        public RepositoryException error() {
            return error;
        }
    }

    private static final class Cached {

        private final PluginRevocationFeed feed;

        Cached(PluginRevocationFeed feed) {
            this.feed = feed;
        }

        PluginRevocationFeed feed() {
            return feed;
        }
    }
}
