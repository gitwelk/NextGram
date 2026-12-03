package dev.nextgram.plugin.repository;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import dev.nextgram.plugin.host.JsonStrict;
import dev.nextgram.plugin.host.PluginFormatException;
import dev.nextgram.plugin.host.Semver;

public final class RepositoryIndexParser {

    public static final String FORMAT = "ngp-index";
    public static final int FORMAT_VERSION = 1;
    public static final int MAX_ENTRIES = 512;
    public static final int MAX_TAGS = 10;
    public static final int MAX_AUTHORS = 10;
    public static final int MAX_VERSIONS = 64;

    private static final Pattern ID = Pattern.compile("^[a-z][a-z0-9]*(\\.[a-z0-9][a-z0-9_-]*)+$");
    private static final Pattern TAG = Pattern.compile("^[a-z0-9][a-z0-9-]*$");
    private static final Pattern COMMIT = Pattern.compile("^[0-9a-f]{40}$");
    private static final Pattern ACCENT = Pattern.compile("^#[0-9A-Fa-f]{6}$");
    private static final Pattern FINGERPRINT = Pattern.compile("^[0-9a-fA-F:]{32,}$");

    private static final Set<String> ROOT_FIELDS = allowed(
            "format", "formatVersion", "repository", "generatedAt", "commit", "plugins"
    );
    private static final Set<String> ENTRY_FIELDS = allowed(
            "id", "name", "summary", "category", "tags", "license", "source",
            "homepage", "support", "authors", "iconUrl", "coverUrl", "accent",
            "latest", "versions"
    );
    private static final Set<String> RELEASE_FIELDS = allowed(
            "version", "versionCode", "api", "minHost", "downloadUrl", "sha256",
            "size", "signatureFingerprint", "publishedAt", "changelog", "verified"
    );
    private static final Set<String> AUTHOR_FIELDS = allowed("name", "url");

    private RepositoryIndexParser() {
    }

    public static RepositoryIndex parse(String json) throws RepositoryException {
        JsonElement element;
        try {
            element = JsonStrict.parse(json);
        } catch (PluginFormatException error) {
            throw new RepositoryException(RepositoryException.E_FORMAT, error.getMessage(), error);
        }
        if (!element.isJsonObject()) {
            throw error("Index root must be an object");
        }
        JsonObject object = element.getAsJsonObject();
        fields(object, ROOT_FIELDS);

        String format = string(object, "format");
        if (!FORMAT.equals(format)) {
            throw error("Unsupported index format");
        }
        int formatVersion = integer(object, "formatVersion");
        if (formatVersion != FORMAT_VERSION) {
            throw error("Unsupported index format version " + formatVersion);
        }

        String repository = string(object, "repository");
        https(repository, "repository");
        String generatedAt = string(object, "generatedAt");
        if (!isDateTime(generatedAt)) {
            throw error("generatedAt must be an ISO-8601 date-time");
        }
        String commit = string(object, "commit");
        if (!COMMIT.matcher(commit).matches()) {
            throw error("commit must be 40 lowercase hexadecimal characters");
        }

        JsonArray plugins = array(object, "plugins");
        if (plugins.size() > MAX_ENTRIES) {
            throw error("Index has too many plugins");
        }
        List<RepositoryEntry> entries = new ArrayList<>(plugins.size());
        Set<String> ids = new HashSet<>();
        for (JsonElement plugin : plugins) {
            if (!plugin.isJsonObject()) {
                throw error("Plugin entry must be an object");
            }
            RepositoryEntry entry = entry(plugin.getAsJsonObject());
            if (!ids.add(entry.id())) {
                throw error("Duplicate plugin id: " + entry.id());
            }
            entries.add(entry);
        }
        return new RepositoryIndex(formatVersion, repository, generatedAt, commit, entries);
    }

    private static RepositoryEntry entry(JsonObject object) throws RepositoryException {
        fields(object, ENTRY_FIELDS);

        String id = string(object, "id");
        if (id.length() < 3 || id.length() > 128 || !ID.matcher(id).matches()) {
            throw error("Invalid plugin id: " + id);
        }
        String name = limitedString(object, "name", 1, 64);
        String summary = limitedString(object, "summary", 1, 200);
        String category = limitedString(object, "category", 1, 32);

        List<String> tags = new ArrayList<>();
        JsonArray tagArray = optionalArray(object, "tags");
        if (tagArray != null) {
            if (tagArray.size() > MAX_TAGS) {
                throw error("Too many tags for " + id);
            }
            Set<String> uniqueTags = new LinkedHashSet<>();
            for (JsonElement tag : tagArray) {
                String value = string(tag, "tag");
                if (value.length() > 24 || !TAG.matcher(value).matches()) {
                    throw error("Invalid tag: " + value);
                }
                if (!uniqueTags.add(value)) {
                    throw error("Duplicate tag: " + value);
                }
                tags.add(value);
            }
        }

        String license = limitedString(object, "license", 1, 64);
        String source = string(object, "source");
        https(source, "source");
        String homepage = optionalHttps(object, "homepage");
        String support = optionalHttps(object, "support");

        JsonArray authorArray = array(object, "authors");
        if (authorArray.size() == 0 || authorArray.size() > MAX_AUTHORS) {
            throw error("Plugin " + id + " must have 1-" + MAX_AUTHORS + " authors");
        }
        List<RepositoryAuthor> authors = new ArrayList<>(authorArray.size());
        for (JsonElement authorElement : authorArray) {
            if (!authorElement.isJsonObject()) {
                throw error("Author must be an object");
            }
            JsonObject author = authorElement.getAsJsonObject();
            fields(author, AUTHOR_FIELDS);
            String authorName = limitedString(author, "name", 1, 128);
            String authorUrl = optionalHttps(author, "url");
            authors.add(new RepositoryAuthor(authorName, authorUrl));
        }

        String iconUrl = optionalHttps(object, "iconUrl");
        if (iconUrl == null) {
            throw error("Missing field: iconUrl");
        }
        String coverUrl = optionalHttps(object, "coverUrl");
        String accent = optionalString(object, "accent");
        if (accent != null && !ACCENT.matcher(accent).matches()) {
            throw error("accent must be #RRGGBB");
        }

        JsonObject latestObject = object(object, "latest");
        RepositoryRelease latest = release(latestObject);

        List<RepositoryRelease> versions = new ArrayList<>();
        JsonArray versionArray = optionalArray(object, "versions");
        if (versionArray != null) {
            if (versionArray.size() > MAX_VERSIONS) {
                throw error("Too many versions for " + id);
            }
            Set<Integer> versionCodes = new HashSet<>();
            versionCodes.add(latest.versionCode());
            for (JsonElement versionElement : versionArray) {
                if (!versionElement.isJsonObject()) {
                    throw error("Version must be an object");
                }
                RepositoryRelease version = release(versionElement.getAsJsonObject());
                if (!versionCodes.add(version.versionCode())) {
                    throw error("Duplicate versionCode for " + id + ": " + version.versionCode());
                }
                if (version.versionCode() > latest.versionCode()) {
                    throw error("latest must be the highest versionCode for " + id);
                }
                versions.add(version);
            }
        }

        return new RepositoryEntry(
                id, name, summary, category, tags, license, source, homepage, support,
                authors, iconUrl, coverUrl, accent, latest, versions
        );
    }

    private static RepositoryRelease release(JsonObject object) throws RepositoryException {
        fields(object, RELEASE_FIELDS);

        String version = string(object, "version");
        if (!Semver.isVersion(version)) {
            throw error("Invalid version: " + version);
        }
        int versionCode = integer(object, "versionCode");
        if (versionCode <= 0) {
            throw error("versionCode must be positive");
        }
        int api = integer(object, "api");
        if (api <= 0) {
            throw error("api must be positive");
        }
        String minHost = optionalString(object, "minHost");
        if (minHost != null && !Semver.isValidRange(minHost)) {
            throw error("minHost is not a valid semver range");
        }
        String downloadUrl = string(object, "downloadUrl");
        https(downloadUrl, "downloadUrl");
        String sha256 = string(object, "sha256");
        if (!RepositoryHashes.isSha256(sha256)) {
            throw error("sha256 must be 64 lowercase hexadecimal characters");
        }
        long size = longInteger(object, "size");
        if (!RepositoryArtifactVerifier.isValidDownloadSize(size)) {
            throw error("size is outside the allowed range");
        }
        String signatureFingerprint = string(object, "signatureFingerprint");
        if (signatureFingerprint.length() > 128 || !FINGERPRINT.matcher(signatureFingerprint).matches()) {
            throw error("Invalid signatureFingerprint");
        }
        String publishedAt = string(object, "publishedAt");
        if (!isDateTime(publishedAt)) {
            throw error("publishedAt must be an ISO-8601 date-time");
        }
        String changelog = optionalString(object, "changelog");
        if (changelog != null && changelog.length() > 4096) {
            throw error("changelog is too long");
        }
        boolean verified = bool(object, "verified");
        return new RepositoryRelease(
                version, versionCode, api, minHost, downloadUrl, sha256, size,
                signatureFingerprint, publishedAt, changelog, verified
        );
    }

    private static void fields(JsonObject object, Set<String> allowed) throws RepositoryException {
        for (String name : object.keySet()) {
            if (!allowed.contains(name)) {
                throw error("Unknown field: " + name);
            }
        }
    }

    private static boolean isDateTime(String value) {
        if (value.length() > 64) {
            return false;
        }
        try {
            OffsetDateTime.parse(value);
            return true;
        } catch (DateTimeParseException error) {
            return false;
        }
    }

    private static void https(String value, String name) throws RepositoryException {
        if (value.length() > 2048 || !RepositoryUrls.isHttps(value)) {
            throw error("Field " + name + " must be an HTTPS URL");
        }
    }

    private static String string(JsonObject object, String name) throws RepositoryException {
        JsonElement element = required(object, name);
        return string(element, name);
    }

    private static String string(JsonElement element, String name) throws RepositoryException {
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
            throw error("Field " + name + " must be a string");
        }
        return element.getAsString();
    }

    private static String limitedString(JsonObject object, String name, int min, int max)
            throws RepositoryException {
        String value = string(object, name);
        int length = value.codePointCount(0, value.length());
        if (length < min || length > max) {
            throw error("Field " + name + " must be " + min + "-" + max + " characters");
        }
        return value;
    }

    private static String optionalString(JsonObject object, String name) throws RepositoryException {
        if (!object.has(name) || object.get(name).isJsonNull()) {
            return null;
        }
        return string(object, name);
    }

    private static String optionalHttps(JsonObject object, String name) throws RepositoryException {
        String value = optionalString(object, name);
        if (value != null) {
            https(value, name);
        }
        return value;
    }

    private static int integer(JsonObject object, String name) throws RepositoryException {
        long value = longInteger(object, name);
        if (value < Integer.MIN_VALUE || value > Integer.MAX_VALUE) {
            throw error("Field " + name + " is out of range");
        }
        return (int) value;
    }

    private static long longInteger(JsonObject object, String name) throws RepositoryException {
        JsonElement element = required(object, name);
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
            throw error("Field " + name + " must be an integer");
        }
        try {
            BigDecimal value = ((JsonPrimitive) element).getAsBigDecimal();
            if (value.stripTrailingZeros().scale() > 0) {
                throw error("Field " + name + " must be an integer");
            }
            return value.longValueExact();
        } catch (ArithmeticException | NumberFormatException failure) {
            throw error("Field " + name + " must be an integer");
        }
    }

    private static boolean bool(JsonObject object, String name) throws RepositoryException {
        JsonElement element = required(object, name);
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isBoolean()) {
            throw error("Field " + name + " must be a boolean");
        }
        return element.getAsBoolean();
    }

    private static JsonObject object(JsonObject object, String name) throws RepositoryException {
        JsonElement element = required(object, name);
        if (!element.isJsonObject()) {
            throw error("Field " + name + " must be an object");
        }
        return element.getAsJsonObject();
    }

    private static JsonArray array(JsonObject object, String name) throws RepositoryException {
        JsonElement element = required(object, name);
        if (!element.isJsonArray()) {
            throw error("Field " + name + " must be an array");
        }
        return element.getAsJsonArray();
    }

    private static JsonArray optionalArray(JsonObject object, String name) throws RepositoryException {
        if (!object.has(name) || object.get(name).isJsonNull()) {
            return null;
        }
        JsonElement element = object.get(name);
        if (!element.isJsonArray()) {
            throw error("Field " + name + " must be an array");
        }
        return element.getAsJsonArray();
    }

    private static JsonElement required(JsonObject object, String name) throws RepositoryException {
        if (!object.has(name) || object.get(name).isJsonNull()) {
            throw error("Missing field: " + name);
        }
        return object.get(name);
    }

    private static RepositoryException error(String message) {
        return new RepositoryException(RepositoryException.E_FORMAT, message);
    }

    private static Set<String> allowed(String... names) {
        return Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList(names)));
    }
}
