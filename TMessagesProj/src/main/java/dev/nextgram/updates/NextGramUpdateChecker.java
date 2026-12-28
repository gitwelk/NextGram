package dev.nextgram.updates;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

import dev.nextgram.plugin.host.Semver;

public final class NextGramUpdateChecker {

    public static final String LATEST_RELEASE_URL =
            "https://api.github.com/repos/gitwelk/NextGram/releases/latest";

    private static final int CONNECT_TIMEOUT_MS = 15000;
    private static final int READ_TIMEOUT_MS = 30000;
    private static final int MAX_REDIRECTS = 5;
    private static final int MAX_JSON_BYTES = 2 * 1024 * 1024;
    private static final long MAX_APK_BYTES = 512L * 1024L * 1024L;
    private static final long PROGRESS_INTERVAL_MS = 35L;
    private static final String USER_AGENT = "NextGram-Android";
    private static final String[] KNOWN_ABIS = {"arm64-v8a", "arm64", "armeabi-v7a", "armeabi", "armv7", "x86_64", "x86"};

    public interface ProgressListener {
        void onProgress(long downloaded, long total);
    }

    public static final class CheckException extends Exception {
        public final int httpCode;

        public CheckException(int httpCode, String message) {
            super(message);
            this.httpCode = httpCode;
        }

        public CheckException(String message, Throwable cause) {
            super(message, cause);
            this.httpCode = 0;
        }
    }

    public static final class CancelledException extends Exception {
    }

    private static final class ApkAsset {
        final String name;
        final String url;
        final long size;

        ApkAsset(String name, String url, long size) {
            this.name = name;
            this.url = url;
            this.size = size;
        }
    }

    private NextGramUpdateChecker() {
    }

    public static NextGramUpdateInfo fetchLatestRelease(String[] supportedAbis) throws CheckException {
        HttpURLConnection connection = null;
        try {
            connection = openHttpsFollowingRedirects(LATEST_RELEASE_URL, true);
            int code = connection.getResponseCode();
            if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                return null;
            }
            if (code != HttpURLConnection.HTTP_OK) {
                throw new CheckException(code, "HTTP " + code);
            }
            byte[] body;
            try (InputStream input = connection.getInputStream()) {
                body = readLimited(input, MAX_JSON_BYTES);
            }
            return parseReleaseJson(new String(body, StandardCharsets.UTF_8), supportedAbis);
        } catch (CheckException e) {
            throw e;
        } catch (IOException | JSONException e) {
            throw new CheckException(e.getMessage() != null ? e.getMessage() : "Network error", e);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    public static NextGramUpdateInfo parseReleaseJson(String json, String[] supportedAbis) throws JSONException {
        JSONObject root = new JSONObject(json);
        if (root.optBoolean("draft", false)) {
            return null;
        }
        String tagName = root.optString("tag_name", "").trim();
        String version = normalizeVersion(tagName);
        if (version.isEmpty()) {
            return null;
        }
        String title = root.optString("name", "").trim();
        if (title.isEmpty()) {
            title = tagName;
        }
        String changelog = root.optString("body", "");
        String publishedAt = root.optString("published_at", "");
        ApkAsset asset = selectApkAsset(root.optJSONArray("assets"), supportedAbis);
        return new NextGramUpdateInfo(
                tagName,
                version,
                title,
                changelog,
                publishedAt,
                asset != null ? asset.name : "",
                asset != null ? asset.url : "",
                asset != null ? asset.size : 0L
        );
    }

    public static File downloadApk(
            String url,
            File target,
            long expectedSize,
            AtomicBoolean cancelled,
            ProgressListener listener
    ) throws CheckException, CancelledException {
        if (!isHttpsUrl(url)) {
            throw new CheckException(0, "HTTPS required");
        }
        File parent = target.getAbsoluteFile().getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new CheckException(0, "Cannot create download directory");
        }
        File partial = new File(parent, target.getName() + ".part");
        deleteQuietly(partial);
        deleteQuietly(target);

        HttpURLConnection connection = null;
        try {
            connection = openHttpsFollowingRedirects(url, false);
            int code = connection.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) {
                throw new CheckException(code, "HTTP " + code);
            }
            long contentLength = contentLength(connection);
            long totalSize = contentLength > 0 ? contentLength : Math.max(0L, expectedSize);
            if (totalSize > MAX_APK_BYTES) {
                throw new CheckException(0, "File exceeds size limit");
            }

            long downloaded = 0L;
            long lastReport = 0L;
            if (listener != null) {
                listener.onProgress(0L, totalSize);
            }

            try (InputStream input = connection.getInputStream();
                 OutputStream output = new FileOutputStream(partial)) {
                byte[] buffer = new byte[16 * 1024];
                int read;
                while ((read = input.read(buffer)) != -1) {
                    if (cancelled != null && cancelled.get()) {
                        throw new CancelledException();
                    }
                    downloaded += read;
                    if (downloaded > MAX_APK_BYTES) {
                        throw new CheckException(0, "File exceeds size limit");
                    }
                    output.write(buffer, 0, read);
                    if (listener != null) {
                        long now = System.currentTimeMillis();
                        if (now - lastReport >= PROGRESS_INTERVAL_MS || (totalSize > 0 && downloaded >= totalSize)) {
                            lastReport = now;
                            listener.onProgress(downloaded, totalSize);
                        }
                    }
                }
                output.flush();
            }

            if (cancelled != null && cancelled.get()) {
                throw new CancelledException();
            }
            if (downloaded <= 0L) {
                throw new CheckException(0, "Empty response");
            }
            if (contentLength > 0L && downloaded != contentLength) {
                throw new CheckException(0, "Incomplete download");
            }
            if (listener != null) {
                listener.onProgress(downloaded, totalSize > 0 ? totalSize : downloaded);
            }
            if (!partial.renameTo(target)) {
                throw new CheckException(0, "Cannot save APK file");
            }
            return target;
        } catch (CancelledException e) {
            deleteQuietly(partial);
            deleteQuietly(target);
            throw e;
        } catch (CheckException e) {
            deleteQuietly(partial);
            deleteQuietly(target);
            throw e;
        } catch (IOException e) {
            deleteQuietly(partial);
            deleteQuietly(target);
            if (cancelled != null && cancelled.get()) {
                throw new CancelledException();
            }
            throw new CheckException(e.getMessage() != null ? e.getMessage() : "Download failed", e);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    public static String normalizeVersion(String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim();
        if (trimmed.startsWith("v") || trimmed.startsWith("V")) {
            trimmed = trimmed.substring(1).trim();
        }
        return trimmed;
    }

    public static boolean isNewerVersion(String candidate, String current) {
        String normCandidate = normalizeVersion(candidate);
        String normCurrent = normalizeVersion(current);
        if (normCandidate.isEmpty()) {
            return false;
        }
        if (normCurrent.isEmpty()) {
            return true;
        }
        if (normCandidate.equals(normCurrent)) {
            return false;
        }
        Semver semCandidate = Semver.parse(normCandidate);
        Semver semCurrent = Semver.parse(normCurrent);
        if (semCandidate != null && semCurrent != null) {
            return semCandidate.compareTo(semCurrent) > 0;
        }
        int[] left = parseNumericParts(normCandidate);
        int[] right = parseNumericParts(normCurrent);
        int len = Math.max(left.length, right.length);
        for (int i = 0; i < len; i++) {
            int l = i < left.length ? left[i] : 0;
            int r = i < right.length ? right[i] : 0;
            if (l != r) {
                return l > r;
            }
        }
        return false;
    }

    public static String formatPercent(long downloaded, long total) {
        if (total <= 0L) {
            return "0.00%";
        }
        double value = Math.min(100.0, Math.max(0.0, (downloaded * 100.0) / total));
        return String.format(Locale.US, "%.2f%%", value);
    }

    public static String sanitizeFileName(String name) {
        if (name == null || name.isEmpty()) {
            return "nextgram-update.apk";
        }
        String cleaned = name.replaceAll("[^A-Za-z0-9._-]", "_");
        if (!cleaned.toLowerCase(Locale.US).endsWith(".apk")) {
            cleaned = cleaned + ".apk";
        }
        return cleaned;
    }

    private static int[] parseNumericParts(String version) {
        String base = version;
        int plus = base.indexOf('+');
        if (plus >= 0) {
            base = base.substring(0, plus);
        }
        int dash = base.indexOf('-');
        if (dash >= 0) {
            base = base.substring(0, dash);
        }
        String[] tokens = base.split("\\.");
        int[] result = new int[tokens.length];
        for (int i = 0; i < tokens.length; i++) {
            try {
                result[i] = Integer.parseInt(tokens[i].trim());
            } catch (NumberFormatException ignored) {
                result[i] = 0;
            }
        }
        return result;
    }

    private static ApkAsset selectApkAsset(JSONArray assets, String[] supportedAbis) {
        if (assets == null || assets.length() == 0) {
            return null;
        }
        List<ApkAsset> candidates = new ArrayList<>();
        for (int i = 0; i < assets.length(); i++) {
            JSONObject obj = assets.optJSONObject(i);
            if (obj == null) {
                continue;
            }
            String name = obj.optString("name", "").trim();
            String url = obj.optString("browser_download_url", "").trim();
            long size = Math.max(0L, obj.optLong("size", 0L));
            if (name.toLowerCase(Locale.US).endsWith(".apk") && isHttpsUrl(url)) {
                candidates.add(new ApkAsset(name, url, size));
            }
        }
        if (candidates.isEmpty()) {
            return null;
        }
        if (supportedAbis != null) {
            for (String abi : supportedAbis) {
                if (abi == null) {
                    continue;
                }
                for (ApkAsset asset : candidates) {
                    if (matchesAbi(asset.name, abi)) {
                        return asset;
                    }
                }
            }
        }
        for (ApkAsset asset : candidates) {
            String lower = asset.name.toLowerCase(Locale.US);
            if (lower.contains("universal") || lower.contains("fat") || !containsAnyAbi(lower)) {
                return asset;
            }
        }
        return candidates.get(0);
    }

    private static boolean matchesAbi(String assetName, String abi) {
        String lowerName = assetName.toLowerCase(Locale.US);
        String lowerAbi = abi.toLowerCase(Locale.US);
        if (lowerAbi.equals("arm64-v8a")) {
            return lowerName.contains("arm64-v8a") || lowerName.contains("arm64");
        }
        if (lowerAbi.equals("armeabi-v7a")) {
            return lowerName.contains("armeabi-v7a") || lowerName.contains("armeabi") || lowerName.contains("armv7");
        }
        if (lowerAbi.equals("x86_64")) {
            return lowerName.contains("x86_64");
        }
        if (lowerAbi.equals("x86")) {
            return lowerName.contains("x86") && !lowerName.contains("x86_64");
        }
        return lowerName.contains(lowerAbi);
    }

    private static boolean containsAnyAbi(String lowerName) {
        for (String abi : KNOWN_ABIS) {
            if (lowerName.contains(abi)) {
                return true;
            }
        }
        return false;
    }

    private static HttpURLConnection openHttpsFollowingRedirects(String initialUrl, boolean jsonApi)
            throws IOException, CheckException {
        String currentUrl = initialUrl;
        for (int redirect = 0; redirect <= MAX_REDIRECTS; redirect++) {
            if (!isHttpsUrl(currentUrl)) {
                throw new CheckException(0, "HTTPS required");
            }
            HttpURLConnection connection = (HttpURLConnection) new URL(currentUrl).openConnection();
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
            connection.setReadTimeout(READ_TIMEOUT_MS);
            connection.setRequestProperty("User-Agent", USER_AGENT);
            if (jsonApi) {
                connection.setRequestProperty("Accept", "application/vnd.github+json");
                connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28");
            }
            int code = connection.getResponseCode();
            if (code == HttpURLConnection.HTTP_MOVED_PERM
                    || code == HttpURLConnection.HTTP_MOVED_TEMP
                    || code == HttpURLConnection.HTTP_SEE_OTHER
                    || code == 307
                    || code == 308) {
                String location = connection.getHeaderField("Location");
                connection.disconnect();
                if (location == null || location.isEmpty()) {
                    throw new CheckException(code, "Redirect missing Location");
                }
                currentUrl = new URL(new URL(currentUrl), location).toString();
                continue;
            }
            return connection;
        }
        throw new CheckException(0, "Too many redirects");
    }

    private static byte[] readLimited(InputStream input, int limit) throws IOException, CheckException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int total = 0;
        int read;
        while ((read = input.read(buffer)) != -1) {
            total += read;
            if (total > limit) {
                throw new CheckException(0, "Response too large");
            }
            out.write(buffer, 0, read);
        }
        return out.toByteArray();
    }

    private static long contentLength(HttpURLConnection connection) {
        String header = connection.getHeaderField("Content-Length");
        if (header == null || header.isEmpty()) {
            return -1L;
        }
        try {
            return Long.parseLong(header.trim());
        } catch (NumberFormatException ignored) {
            return -1L;
        }
    }

    private static boolean isHttpsUrl(String url) {
        return url != null && url.toLowerCase(Locale.US).startsWith("https://");
    }

    private static void deleteQuietly(File file) {
        if (file != null && file.exists()) {
            file.delete();
        }
    }
}
