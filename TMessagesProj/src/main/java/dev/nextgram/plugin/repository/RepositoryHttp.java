package dev.nextgram.plugin.repository;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

final class RepositoryHttp {

    interface ProgressListener {
        void onProgress(long downloaded, long total);
    }

    private static final int CONNECT_TIMEOUT_MS = 15000;
    private static final int READ_TIMEOUT_MS = 20000;
    private static final int MAX_REDIRECTS = 2;
    private static final String USER_AGENT = "NextGram-Android";

    private RepositoryHttp() {
    }

    static Response get(String url, String etag, long limit) throws RepositoryException {
        return get(url, etag, limit, false);
    }

    static Response getOptional(String url, String etag, long limit) throws RepositoryException {
        return get(url, etag, limit, true);
    }

    private static Response get(String url, String etag, long limit, boolean allowNotFound)
            throws RepositoryException {
        HttpURLConnection connection = openFollowingRedirects(url, etag);
        try {
            int code = responseCode(connection);
            if (code == 304) {
                return new Response(code, null, connection.getHeaderField("ETag"));
            }
            if (code == 404 && allowNotFound) {
                return new Response(code, null, null);
            }
            if (code != 200) {
                throw new RepositoryException(
                        RepositoryException.E_NETWORK,
                        "Repository request failed with HTTP " + code
                );
            }
            long length = connection.getContentLength();
            if (length > limit) {
                throw new RepositoryException(
                        RepositoryException.E_TOO_LARGE,
                        "Repository response exceeds the size limit"
                );
            }
            byte[] body;
            try (InputStream input = connection.getInputStream()) {
                body = readLimited(input, limit);
            }
            return new Response(code, body, connection.getHeaderField("ETag"));
        } catch (IOException error) {
            throw new RepositoryException(RepositoryException.E_NETWORK, "Network request failed", error);
        } finally {
            connection.disconnect();
        }
    }

    static long downloadTo(String url, File target, long limit, ProgressListener listener)
            throws RepositoryException {
        HttpURLConnection connection = openFollowingRedirects(url, null);
        try {
            int code = responseCode(connection);
            if (code != 200) {
                throw new RepositoryException(
                        RepositoryException.E_NETWORK,
                        "Download failed with HTTP " + code
                );
            }
            long length = connection.getContentLength();
            if (length > limit) {
                throw new RepositoryException(
                        RepositoryException.E_TOO_LARGE,
                        "Download exceeds the size limit"
                );
            }
            long total = 0;
            try (InputStream input = connection.getInputStream();
                 OutputStream output = new FileOutputStream(target)) {
                byte[] buffer = new byte[8192];
                int read;
                while ((read = input.read(buffer)) != -1) {
                    total += read;
                    if (total > limit) {
                        throw new RepositoryException(
                                RepositoryException.E_TOO_LARGE,
                                "Download exceeds the size limit"
                        );
                    }
                    output.write(buffer, 0, read);
                    if (listener != null) {
                        listener.onProgress(total, length);
                    }
                }
            }
            return total;
        } catch (IOException error) {
            throw new RepositoryException(RepositoryException.E_NETWORK, "Download failed", error);
        } finally {
            connection.disconnect();
        }
    }

    private static HttpURLConnection openFollowingRedirects(String url, String etag)
            throws RepositoryException {
        String current = url;
        int redirects = 0;
        while (true) {
            HttpURLConnection connection = open(current, etag);
            int code;
            try {
                code = responseCode(connection);
            } catch (RepositoryException error) {
                connection.disconnect();
                throw error;
            }
            if (!isRedirect(code)) {
                return connection;
            }
            String location = connection.getHeaderField("Location");
            connection.disconnect();
            if (location == null || location.isEmpty()) {
                throw new RepositoryException(
                        RepositoryException.E_NETWORK,
                        "Repository redirect has no location"
                );
            }
            if (redirects >= MAX_REDIRECTS) {
                throw new RepositoryException(
                        RepositoryException.E_NETWORK,
                        "Repository redirected too many times"
                );
            }
            try {
                current = new URL(new URL(current), location).toString();
            } catch (IOException error) {
                throw new RepositoryException(
                        RepositoryException.E_NETWORK,
                        "Repository redirect is not a valid URL",
                        error
                );
            }
            if (!RepositoryUrls.isHttps(current)) {
                throw new RepositoryException(
                        RepositoryException.E_NETWORK,
                        "Repository redirect is not HTTPS"
                );
            }
            redirects++;
        }
    }

    private static HttpURLConnection open(String url, String etag) throws RepositoryException {
        if (!RepositoryUrls.isHttps(url)) {
            throw new RepositoryException(
                    RepositoryException.E_NETWORK,
                    "Repository URL must use HTTPS"
            );
        }
        try {
            URL parsed = new URL(url);
            if (!(parsed.openConnection() instanceof HttpURLConnection)) {
                throw new RepositoryException(
                        RepositoryException.E_NETWORK,
                        "Repository URL must use HTTPS"
                );
            }
            HttpURLConnection connection = (HttpURLConnection) parsed.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
            connection.setReadTimeout(READ_TIMEOUT_MS);
            connection.setUseCaches(false);
            connection.setInstanceFollowRedirects(false);
            connection.setRequestProperty("User-Agent", USER_AGENT);
            connection.setRequestProperty("Accept-Encoding", "identity");
            if (etag != null && !etag.isEmpty()) {
                connection.setRequestProperty("If-None-Match", etag);
            }
            return connection;
        } catch (IOException | IllegalArgumentException error) {
            throw new RepositoryException(
                    RepositoryException.E_NETWORK,
                    "Cannot open the repository URL",
                    error
            );
        }
    }

    private static int responseCode(HttpURLConnection connection) throws RepositoryException {
        try {
            return connection.getResponseCode();
        } catch (IOException error) {
            throw new RepositoryException(RepositoryException.E_NETWORK, "Network request failed", error);
        }
    }

    private static boolean isRedirect(int code) {
        return code == 301 || code == 302 || code == 303 || code == 307 || code == 308;
    }

    private static byte[] readLimited(InputStream input, long limit)
            throws IOException, RepositoryException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        long total = 0;
        int read;
        while ((read = input.read(buffer)) != -1) {
            total += read;
            if (total > limit) {
                throw new RepositoryException(
                        RepositoryException.E_TOO_LARGE,
                        "Repository response exceeds the size limit"
                );
            }
            output.write(buffer, 0, read);
        }
        return output.toByteArray();
    }

    static final class Response {

        private final int code;
        private final byte[] body;
        private final String etag;

        Response(int code, byte[] body, String etag) {
            this.code = code;
            this.body = body;
            this.etag = etag;
        }

        int code() {
            return code;
        }

        byte[] body() {
            return body;
        }

        String etag() {
            return etag;
        }
    }
}
