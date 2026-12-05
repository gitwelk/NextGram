package dev.nextgram.plugin.host;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginKind;

public final class PluginManifest {

    public static final int FORMAT_VERSION = 1;
    public static final int API_VERSION = 1;

    private static final Pattern ID = Pattern.compile("^[a-z][a-z0-9]*(\\.[a-z0-9][a-z0-9_-]*)+$");
    private static final Pattern CLASS_NAME = Pattern.compile("^[a-zA-Z_$][a-zA-Z0-9_$]*(\\.[a-zA-Z_$][a-zA-Z0-9_$]*)*$");
    private static final Pattern LOCALE = Pattern.compile("^[a-z]{2,3}(-[A-Za-z0-9]{2,8})*$");
    private static final Pattern SEMVER = Pattern.compile(
            "^(0|[1-9]\\d*)\\.(0|[1-9]\\d*)\\.(0|[1-9]\\d*)(?:-[0-9A-Za-z.-]+)?(?:\\+[0-9A-Za-z.-]+)?$");
    private static final Pattern NATIVE_METHOD = Pattern.compile("^[a-zA-Z][a-zA-Z0-9_]{0,63}$");
    private static final Set<String> RESOURCE_KINDS = new LinkedHashSet<>(List.of(
            "font", "sound", "wallpaper", "icon", "strings", "haptics", "motion", "chrome"));
    static boolean isValidId(String id) {
        return id != null && ID.matcher(id).matches();
    }

    private static final Set<String> RESERVED_CLASS_PREFIXES = new LinkedHashSet<>();

    static {
        RESERVED_CLASS_PREFIXES.add("java.");
        RESERVED_CLASS_PREFIXES.add("javax.");
        RESERVED_CLASS_PREFIXES.add("android.");
        RESERVED_CLASS_PREFIXES.add("dalvik.");
        RESERVED_CLASS_PREFIXES.add("org.telegram.");
        RESERVED_CLASS_PREFIXES.add("dev.nextgram.plugin.");
        RESERVED_CLASS_PREFIXES.add("dev.nextgram.builtin.");
    }

    private final String id;
    private final String name;
    private final String version;
    private final int versionCode;
    private final PluginKind kind;
    private final int api;
    private final List<String> platforms;
    private final String description;
    private final String authorName;
    private final String authorTelegram;
    private final String authorUrl;
    private final String license;
    private final String icon;
    private final List<String> permissions;
    private final String entryPoint;
    private final String scriptPath;
    private final List<String> nativeMethods;
    private final List<String> resources;
    private final String minHost;
    private final String maxHost;
    private final String homepage;
    private final String source;
    private final String support;
    private final String changelogPath;
    private final List<String> screenshots;
    private final List<Dependency> dependencies;
    private final List<String> conflicts;
    private final List<String> provides;
    private final String updateUrl;
    private final Map<String, LocalizedEntry> localization;
    private final boolean experimental;
    private final boolean deprecated;

    private PluginManifest(JsonObject json, Set<String> entries, String hostVersion) throws PluginFormatException {
        require(json, "format");
        if (!"ngp".equals(string(json, "format"))) {
            throw error("Unsupported package format");
        }
        int formatVersion = integer(json, "formatVersion");
        if (formatVersion != FORMAT_VERSION) {
            throw new PluginFormatException("E_FORMAT", "Unsupported format version " + formatVersion);
        }

        id = string(json, "id");
        if (id.length() < 3 || id.length() > 128 || !ID.matcher(id).matches()) {
            throw error("Invalid plugin id");
        }
        if (id.startsWith("app.nextgram.")) {
            throw error("The app.nextgram namespace is reserved");
        }

        name = limitedString(json, "name", 1, 64);
        version = string(json, "version");
        if (version.length() > 128 || !SEMVER.matcher(version).matches()) {
            throw error("Invalid version");
        }
        versionCode = integer(json, "versionCode");
        if (versionCode <= 0) {
            throw error("versionCode must be positive");
        }

        String kindValue = string(json, "kind");
        if ("theme".equals(kindValue)) {
            throw new PluginFormatException(
                    "E_UNSUPPORTED_KIND",
                    "Theme packages are no longer supported. Ship a code plugin with the ui.appearance permission."
            );
        }
        kind = PluginKind.fromManifest(kindValue);
        if (kind == null) {
            throw error("Unknown plugin kind");
        }
        api = integer(json, "api");
        if (api != API_VERSION) {
            throw new PluginFormatException("E_UNSUPPORTED_API", "Plugin requires API " + api);
        }

        platforms = stringList(json, "platforms");
        if (platforms.isEmpty()) {
            throw error("platforms must not be empty");
        }
        for (String platform : platforms) {
            if (!platform.equals("android") && !platform.equals("desktop") && !platform.equals("*")) {
                throw error("Unknown platform: " + platform);
            }
        }
        if (kind.isTrustedCode() && !platforms.contains("android")) {
            throw new PluginFormatException("E_PLATFORM", "Code plugin does not support Android");
        }

        description = limitedString(json, "description", 1, 2000);
        JsonObject author = object(json, "author");
        authorName = limitedString(author, "name", 1, 128);
        authorTelegram = optionalString(author, "telegram");
        authorUrl = optionalHttps(author, "url");

        license = limitedString(json, "license", 1, 128);
        icon = path(json, "icon", entries);
        if (!icon.startsWith("assets/")) {
            throw error("Icon must live under assets/");
        }
        String iconLower = icon.toLowerCase(Locale.US);
        if (!iconLower.endsWith(".png") && !iconLower.endsWith(".webp")) {
            throw error("Icon must be a PNG or WebP image");
        }

        permissions = stringList(json, "permissions");
        Set<String> uniquePermissions = new LinkedHashSet<>();
        for (String permission : permissions) {
            if (Permissions.isBlocked(permission)) {
                throw new PluginFormatException("E_PERMISSION", "Blocked permission: " + permission);
            }
            if (!Permissions.isKnown(permission)) {
                throw new PluginFormatException("E_PERMISSION", "Unknown permission: " + permission);
            }
            if (!uniquePermissions.add(permission)) {
                throw error("Duplicate permission: " + permission);
            }
        }
        if (kind == PluginKind.SCRIPT && uniquePermissions.contains(Permissions.INTERNAL_ACCESS)) {
            throw new PluginFormatException(
                    "E_PERMISSION", "Script packages cannot request internal.access");
        }

        if (kind.hasDexPayload()) {
            JsonObject entrypoints = object(json, "entrypoints");
            entryPoint = limitedString(entrypoints, "android", 1, 256);
            if (!CLASS_NAME.matcher(entryPoint).matches()) {
                throw error("Invalid entry class name");
            }
            for (String prefix : RESERVED_CLASS_PREFIXES) {
                if (entryPoint.startsWith(prefix)) {
                    throw error("Entry class uses a reserved package");
                }
            }
            requireEntry(entries, "android/dex/classes.dex", "Code payload is missing");
        } else {
            entryPoint = null;
        }
        if (kind.hasScriptPayload()) {
            scriptPath = path(json, "script", entries);
            if (!scriptPath.equals("script/main.js")) {
                throw new PluginFormatException("E_PAYLOAD", "Script must be script/main.js");
            }
        } else {
            scriptPath = null;
        }
        if (kind == PluginKind.CODE && entries.contains("script/main.js")) {
            throw new PluginFormatException("E_PAYLOAD", "A code package must not contain a script payload");
        }
        if (kind == PluginKind.SCRIPT && entries.contains("android/dex/classes.dex")) {
            throw new PluginFormatException("E_PAYLOAD", "A script package must not contain a DEX payload");
        }

        nativeMethods = stringList(json, "nativeMethods");
        if (!nativeMethods.isEmpty() && kind != PluginKind.HYBRID) {
            throw error("nativeMethods is only valid for hybrid packages");
        }
        Set<String> uniqueMethods = new LinkedHashSet<>();
        for (String method : nativeMethods) {
            if (!NATIVE_METHOD.matcher(method).matches()) {
                throw error("Invalid native method name: " + method);
            }
            if (!uniqueMethods.add(method)) {
                throw error("Duplicate native method: " + method);
            }
        }

        resources = stringList(json, "resources");
        Set<String> uniqueResources = new LinkedHashSet<>();
        for (String resource : resources) {
            if (!RESOURCE_KINDS.contains(resource)) {
                throw error("Unknown resource kind: " + resource);
            }
            if (!uniqueResources.add(resource)) {
                throw error("Duplicate resource kind: " + resource);
            }
        }

        minHost = optionalRange(json, "minHost");
        maxHost = optionalRange(json, "maxHost");
        if (minHost == null && requiresMinHost()) {
            throw new PluginFormatException(
                    "E_UNSUPPORTED_API", "This package must declare minHost for its capabilities");
        }
        if (hostVersion != null && minHost != null && !Semver.matchesRange(hostVersion, minHost)) {
            throw new PluginFormatException("E_UNSUPPORTED_API", "Plugin requires NextGram " + minHost);
        }
        if (hostVersion != null && maxHost != null && !Semver.matchesRange(hostVersion, maxHost)) {
            throw new PluginFormatException("E_UNSUPPORTED_API", "Plugin does not support this NextGram version");
        }

        homepage = optionalHttps(json, "homepage");
        source = optionalHttps(json, "source");
        support = optionalHttps(json, "support");
        changelogPath = optionalPath(json, "changelog", entries);
        screenshots = stringList(json, "screenshots");
        if (screenshots.size() > 6) {
            throw error("Too many screenshots");
        }
        for (String screenshot : screenshots) {
            checkPath(screenshot, entries);
        }

        dependencies = dependencies(json);
        conflicts = stringList(json, "conflicts");
        for (String conflict : conflicts) {
            if (!ID.matcher(conflict).matches()) {
                throw error("Invalid conflict id: " + conflict);
            }
        }
        provides = stringList(json, "provides");

        JsonObject update = optionalObject(json, "update");
        updateUrl = update != null ? optionalHttps(update, "url") : null;

        localization = localization(json);
        experimental = optionalBoolean(json, "experimental", false);
        deprecated = optionalBoolean(json, "deprecated", false);
    }

    public static PluginManifest parse(String json, Set<String> entries, String hostVersion) throws PluginFormatException {
        JsonElement element = JsonStrict.parse(json);
        if (!element.isJsonObject()) {
            throw error("Manifest root must be an object");
        }
        return new PluginManifest(element.getAsJsonObject(), entries, hostVersion);
    }

    private static PluginFormatException error(String message) {
        return new PluginFormatException("E_MANIFEST", message);
    }

    private static void require(JsonObject object, String name) throws PluginFormatException {
        if (!object.has(name) || object.get(name).isJsonNull()) {
            throw error("Missing field: " + name);
        }
    }

    private static String string(JsonObject object, String name) throws PluginFormatException {
        require(object, name);
        JsonElement element = object.get(name);
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
            throw error("Field " + name + " must be a string");
        }
        return element.getAsString();
    }

    private static String limitedString(JsonObject object, String name, int min, int max) throws PluginFormatException {
        String value = string(object, name);
        int length = value.codePointCount(0, value.length());
        if (length < min || length > max) {
            throw error("Field " + name + " must be " + min + "-" + max + " characters");
        }
        return value;
    }

    private static String optionalString(JsonObject object, String name) throws PluginFormatException {
        if (!object.has(name) || object.get(name).isJsonNull()) {
            return null;
        }
        JsonElement element = object.get(name);
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
            throw error("Field " + name + " must be a string");
        }
        return element.getAsString();
    }

    private static String optionalHttps(JsonObject object, String name) throws PluginFormatException {
        String value = optionalString(object, name);
        if (value != null && (value.length() > 2048 || !value.startsWith("https://"))) {
            throw error("Field " + name + " must be an HTTPS URL");
        }
        return value;
    }

    private static int integer(JsonObject object, String name) throws PluginFormatException {
        require(object, name);
        JsonElement element = object.get(name);
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
            throw error("Field " + name + " must be an integer");
        }
        try {
            return element.getAsInt();
        } catch (NumberFormatException e) {
            throw error("Field " + name + " must be an integer");
        }
    }

    private static boolean optionalBoolean(JsonObject object, String name, boolean fallback) throws PluginFormatException {
        if (!object.has(name) || object.get(name).isJsonNull()) {
            return fallback;
        }
        JsonElement element = object.get(name);
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isBoolean()) {
            throw error("Field " + name + " must be a boolean");
        }
        return element.getAsBoolean();
    }

    private static JsonObject object(JsonObject object, String name) throws PluginFormatException {
        require(object, name);
        JsonElement element = object.get(name);
        if (!element.isJsonObject()) {
            throw error("Field " + name + " must be an object");
        }
        return element.getAsJsonObject();
    }

    private static JsonObject optionalObject(JsonObject object, String name) throws PluginFormatException {
        if (!object.has(name) || object.get(name).isJsonNull()) {
            return null;
        }
        JsonElement element = object.get(name);
        if (!element.isJsonObject()) {
            throw error("Field " + name + " must be an object");
        }
        return element.getAsJsonObject();
    }

    private static List<String> stringList(JsonObject object, String name) throws PluginFormatException {
        if (!object.has(name) || object.get(name).isJsonNull()) {
            return Collections.emptyList();
        }
        JsonElement element = object.get(name);
        if (!element.isJsonArray()) {
            throw error("Field " + name + " must be an array");
        }
        JsonArray array = element.getAsJsonArray();
        List<String> values = new ArrayList<>(array.size());
        for (JsonElement item : array) {
            if (!item.isJsonPrimitive() || !item.getAsJsonPrimitive().isString()) {
                throw error("Field " + name + " must contain strings");
            }
            values.add(item.getAsString());
        }
        return values;
    }

    private static String optionalRange(JsonObject object, String name) throws PluginFormatException {
        String value = optionalString(object, name);
        if (value != null && !Semver.isValidRange(value)) {
            throw error("Field " + name + " is not a valid semver range");
        }
        return value;
    }

    private static String path(JsonObject object, String name, Set<String> entries) throws PluginFormatException {
        String value = string(object, name);
        checkPath(value, entries);
        return value;
    }

    private static String optionalPath(JsonObject object, String name, Set<String> entries) throws PluginFormatException {
        String value = optionalString(object, name);
        if (value == null) {
            return null;
        }
        checkPath(value, entries);
        return value;
    }

    private static void checkPath(String value, Set<String> entries) throws PluginFormatException {
        if (value.isEmpty() || value.length() > 256) {
            throw error("Invalid asset path");
        }
        if (value.startsWith("/") || value.contains("\\") || value.contains("//")) {
            throw error("Unsafe asset path: " + value);
        }
        String normalized = Normalizer.normalize(value, Normalizer.Form.NFC);
        if (!normalized.equals(value)) {
            throw error("Asset path is not NFC-normalized");
        }
        for (String segment : value.split("/")) {
            if (segment.isEmpty() || segment.equals(".") || segment.equals("..")) {
                throw error("Unsafe asset path: " + value);
            }
        }
        if (!entries.contains(value)) {
            throw new PluginFormatException("E_PAYLOAD", "Missing package entry: " + value);
        }
    }

    private static void requireEntry(Set<String> entries, String path, String message) throws PluginFormatException {
        if (!entries.contains(path)) {
            throw new PluginFormatException("E_PAYLOAD", message);
        }
    }

    private static List<Dependency> dependencies(JsonObject object) throws PluginFormatException {
        if (!object.has("dependencies") || object.get("dependencies").isJsonNull()) {
            return Collections.emptyList();
        }
        JsonElement element = object.get("dependencies");
        if (!element.isJsonArray()) {
            throw error("dependencies must be an array");
        }
        List<Dependency> result = new ArrayList<>();
        for (JsonElement item : element.getAsJsonArray()) {
            if (!item.isJsonObject()) {
                throw error("Dependency must be an object");
            }
            JsonObject dependency = item.getAsJsonObject();
            String dependencyId = string(dependency, "id");
            if (!ID.matcher(dependencyId).matches()) {
                throw error("Invalid dependency id");
            }
            String minVersion = optionalString(dependency, "minVersion");
            if (minVersion != null && !Semver.isVersion(minVersion)) {
                throw error("Invalid dependency version");
            }
            String maxVersion = optionalString(dependency, "maxVersion");
            if (maxVersion != null && !Semver.isVersion(maxVersion)) {
                throw error("Invalid dependency version");
            }
            boolean optional = optionalBoolean(dependency, "optional", false);
            result.add(new Dependency(dependencyId, minVersion, maxVersion, optional));
        }
        return Collections.unmodifiableList(result);
    }

    private static Map<String, LocalizedEntry> localization(JsonObject object) throws PluginFormatException {
        JsonObject localization = optionalObject(object, "localization");
        if (localization == null || localization.size() == 0) {
            return Collections.emptyMap();
        }
        Map<String, LocalizedEntry> result = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : localization.entrySet()) {
            String locale = entry.getKey();
            if (!LOCALE.matcher(locale).matches()) {
                throw error("Invalid locale: " + locale);
            }
            if (!entry.getValue().isJsonObject()) {
                throw error("Localization must be an object");
            }
            JsonObject value = entry.getValue().getAsJsonObject();
            String localizedName = optionalString(value, "name");
            String localizedDescription = optionalString(value, "description");
            if (localizedName != null && (localizedName.isEmpty() || localizedName.length() > 64)) {
                throw error("Invalid localized name");
            }
            if (localizedDescription != null && (localizedDescription.isEmpty() || localizedDescription.length() > 2000)) {
                throw error("Invalid localized description");
            }
            result.put(locale, new LocalizedEntry(localizedName, localizedDescription));
        }
        return Collections.unmodifiableMap(result);
    }

    private boolean requiresMinHost() {
        if (kind == PluginKind.SCRIPT || kind == PluginKind.HYBRID) {
            return true;
        }
        if (!nativeMethods.isEmpty() || !resources.isEmpty()) {
            return true;
        }
        for (String permission : permissions) {
            if (Permissions.requiresMinHost(permission)) {
                return true;
            }
        }
        return false;
    }

    public String id() {
        return id;
    }

    public String name() {
        return name;
    }

    public String version() {
        return version;
    }

    public int versionCode() {
        return versionCode;
    }

    public PluginKind kind() {
        return kind;
    }

    public int api() {
        return api;
    }

    public List<String> platforms() {
        return platforms;
    }

    public String description() {
        return description;
    }

    public String authorName() {
        return authorName;
    }

    public String authorTelegram() {
        return authorTelegram;
    }

    public String authorUrl() {
        return authorUrl;
    }

    public String license() {
        return license;
    }

    public String icon() {
        return icon;
    }

    public List<String> permissions() {
        return permissions;
    }

    public String entryPoint() {
        return entryPoint;
    }

    public String scriptPath() {
        return scriptPath;
    }

    public List<String> nativeMethods() {
        return nativeMethods;
    }

    public List<String> resources() {
        return resources;
    }

    public String minHost() {
        return minHost;
    }

    public String maxHost() {
        return maxHost;
    }

    public String homepage() {
        return homepage;
    }

    public String source() {
        return source;
    }

    public String support() {
        return support;
    }

    public String changelogPath() {
        return changelogPath;
    }

    public List<String> screenshots() {
        return screenshots;
    }

    public List<Dependency> dependencies() {
        return dependencies;
    }

    public List<String> conflicts() {
        return conflicts;
    }

    public List<String> provides() {
        return provides;
    }

    public String updateUrl() {
        return updateUrl;
    }

    public Map<String, LocalizedEntry> localization() {
        return localization;
    }

    public boolean experimental() {
        return experimental;
    }

    public boolean deprecated() {
        return deprecated;
    }

    public String localizedName(String locale) {
        LocalizedEntry entry = localization.get(locale);
        return entry != null && entry.name != null ? entry.name : name;
    }

    public String localizedDescription(String locale) {
        LocalizedEntry entry = localization.get(locale);
        return entry != null && entry.description != null ? entry.description : description;
    }

    public static final class LocalizedEntry {
        private final String name;
        private final String description;

        LocalizedEntry(String name, String description) {
            this.name = name;
            this.description = description;
        }

        public String name() {
            return name;
        }

        public String description() {
            return description;
        }
    }

    public static final class Dependency {
        private final String id;
        private final String minVersion;
        private final String maxVersion;
        private final boolean optional;

        Dependency(String id, String minVersion, String maxVersion, boolean optional) {
            this.id = id;
            this.minVersion = minVersion;
            this.maxVersion = maxVersion;
            this.optional = optional;
        }

        public String id() {
            return id;
        }

        public String minVersion() {
            return minVersion;
        }

        public String maxVersion() {
            return maxVersion;
        }

        public boolean optional() {
            return optional;
        }
    }
}
