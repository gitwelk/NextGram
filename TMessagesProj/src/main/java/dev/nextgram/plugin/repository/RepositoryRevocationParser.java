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
import dev.nextgram.plugin.host.PluginFingerprints;
import dev.nextgram.plugin.host.PluginFormatException;
import dev.nextgram.plugin.host.PluginRevocation;
import dev.nextgram.plugin.host.PluginRevocationFeed;

public final class RepositoryRevocationParser {

    public static final String FORMAT = "ngp-revocations";
    public static final int FORMAT_VERSION = 1;
    public static final int MAX_ENTRIES = 10000;

    private static final Pattern ID = Pattern.compile("^[a-z][a-z0-9]*(\\.[a-z0-9][a-z0-9_-]*)+$");

    private static final Set<String> ROOT_FIELDS = allowed(
            "format", "formatVersion", "issuedAt", "entries"
    );
    private static final Set<String> ENTRY_FIELDS = allowed(
            "id", "fingerprint", "maxVersionCode", "reason", "severity"
    );

    private RepositoryRevocationParser() {
    }

    public static PluginRevocationFeed parse(String json) throws RepositoryException {
        JsonElement element;
        try {
            element = JsonStrict.parse(json);
        } catch (PluginFormatException error) {
            throw new RepositoryException(RepositoryException.E_FORMAT, error.getMessage(), error);
        }
        if (!element.isJsonObject()) {
            throw error("Revocations root must be an object");
        }
        JsonObject object = element.getAsJsonObject();
        fields(object, ROOT_FIELDS);

        if (!FORMAT.equals(string(object, "format"))) {
            throw error("Unsupported revocations format");
        }
        int formatVersion = integer(object, "formatVersion");
        if (formatVersion != FORMAT_VERSION) {
            throw error("Unsupported revocations format version " + formatVersion);
        }
        String issuedAt = string(object, "issuedAt");
        if (!isDateTime(issuedAt)) {
            throw error("issuedAt must be an ISO-8601 date-time");
        }

        JsonArray entries = array(object, "entries");
        if (entries.size() > MAX_ENTRIES) {
            throw error("Revocations list has too many entries");
        }
        List<PluginRevocation> result = new ArrayList<>(entries.size());
        Set<String> ids = new HashSet<>();
        for (JsonElement entry : entries) {
            if (!entry.isJsonObject()) {
                throw error("Revocation entry must be an object");
            }
            PluginRevocation revocation = entry(entry.getAsJsonObject());
            if (!ids.add(revocation.id())) {
                throw error("Duplicate revocation id: " + revocation.id());
            }
            result.add(revocation);
        }
        return new PluginRevocationFeed(issuedAt, result);
    }

    private static PluginRevocation entry(JsonObject object) throws RepositoryException {
        fields(object, ENTRY_FIELDS);
        String id = string(object, "id");
        if (id.length() < 3 || id.length() > 128 || !ID.matcher(id).matches()) {
            throw error("Invalid plugin id: " + id);
        }
        String fingerprint = string(object, "fingerprint");
        if (fingerprint.length() != 64 || !PluginFingerprints.isNormalized(fingerprint)) {
            throw error("fingerprint must be 64 lowercase hexadecimal characters");
        }
        int maxVersionCode = integer(object, "maxVersionCode");
        if (maxVersionCode < 1) {
            throw error("maxVersionCode must be positive");
        }
        String reason = string(object, "reason");
        int length = reason.codePointCount(0, reason.length());
        if (length < 1 || length > 512) {
            throw error("reason must be 1-512 characters");
        }
        String severityValue = string(object, "severity");
        PluginRevocation.Severity severity = PluginRevocation.Severity.fromManifest(severityValue);
        if (severity == null) {
            throw error("severity must be critical or warning");
        }
        return new PluginRevocation(id, fingerprint, maxVersionCode, reason, severity);
    }

    private static void fields(JsonObject object, Set<String> allowed) throws RepositoryException {
        for (String name : object.keySet()) {
            if (!allowed.contains(name)) {
                throw error("Unknown field: " + name);
            }
        }
    }

    private static void require(JsonObject object, String name) throws RepositoryException {
        if (!object.has(name) || object.get(name).isJsonNull()) {
            throw error("Missing field: " + name);
        }
    }

    private static String string(JsonObject object, String name) throws RepositoryException {
        require(object, name);
        JsonElement element = object.get(name);
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
            throw error("Field " + name + " must be a string");
        }
        return element.getAsString();
    }

    private static JsonArray array(JsonObject object, String name) throws RepositoryException {
        require(object, name);
        JsonElement element = object.get(name);
        if (!element.isJsonArray()) {
            throw error("Field " + name + " must be an array");
        }
        return element.getAsJsonArray();
    }

    private static int integer(JsonObject object, String name) throws RepositoryException {
        require(object, name);
        JsonElement element = object.get(name);
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
            throw error("Field " + name + " must be an integer");
        }
        try {
            BigDecimal value = ((JsonPrimitive) element).getAsBigDecimal();
            if (value.stripTrailingZeros().scale() > 0) {
                throw error("Field " + name + " must be an integer");
            }
            return value.intValueExact();
        } catch (ArithmeticException | NumberFormatException failure) {
            throw error("Field " + name + " must be an integer");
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

    private static RepositoryException error(String message) {
        return new RepositoryException(RepositoryException.E_FORMAT, message);
    }

    private static Set<String> allowed(String... names) {
        return Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList(names)));
    }
}
