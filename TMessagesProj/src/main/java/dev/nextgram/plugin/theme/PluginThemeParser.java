package dev.nextgram.plugin.theme;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import dev.nextgram.plugin.host.JsonStrict;
import dev.nextgram.plugin.host.PluginFormatException;

public final class PluginThemeParser {

    public static final int MAX_SIZE = 256 * 1024;
    private static final int MAX_COLORS = 256;
    private static final int MAX_ICONS = 64;

    private static final Set<String> ALLOWED_ROOT = Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList(
            "formatVersion", "base", "colors", "wallpaper", "fonts", "icons"
    )));
    private static final Set<String> BANNED_ROOT = Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList(
            "code", "script", "scripts", "javascript", "js", "dex", "xml", "svg",
            "drawables", "layout", "layouts", "resources", "entrypoints", "native"
    )));
    private static final Set<String> FONT_WEIGHTS = Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList(
            "regular", "medium", "bold"
    )));
    private static final Set<String> WALLPAPER_MODES = Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList(
            "cover", "tile", "fill"
    )));
    private static final Pattern COLOR_TOKEN = Pattern.compile("^[a-z][a-zA-Z0-9]*(\\.[a-zA-Z0-9]+)*$");
    private static final Pattern ICON_NAME = Pattern.compile("^[a-zA-Z][a-zA-Z0-9]*$");

    private PluginThemeParser() {
    }

    public static PluginTheme parse(String json, String id, String name, String sourcePath)
            throws PluginFormatException {
        if (json == null) {
            throw new PluginFormatException("E_THEME", "Theme JSON is missing");
        }
        if (json.getBytes(StandardCharsets.UTF_8).length > MAX_SIZE) {
            throw new PluginFormatException("E_TOO_LARGE", "Theme JSON exceeds 256 KB");
        }
        JsonElement element;
        try {
            element = JsonStrict.parse(json);
        } catch (PluginFormatException error) {
            throw new PluginFormatException("E_THEME", "Malformed theme JSON: " + error.getMessage(), error);
        }
        if (!element.isJsonObject()) {
            throw new PluginFormatException("E_THEME", "Theme root must be an object");
        }
        JsonObject root = element.getAsJsonObject();
        validateRootFields(root);

        int formatVersion = integer(root, "formatVersion");
        if (formatVersion != 1) {
            throw new PluginFormatException("E_THEME", "Unsupported theme format version " + formatVersion);
        }

        ThemeBase base = ThemeBase.fromValue(requiredString(root, "base"));
        if (base == null) {
            throw new PluginFormatException("E_THEME", "Unknown theme base: " + root.get("base").getAsString());
        }

        List<String> warnings = new ArrayList<>();
        Map<String, String> colors = colors(root, warnings);
        PluginTheme.Wallpaper wallpaper = wallpaper(root);
        Map<String, String> fonts = fonts(root);
        Map<String, String> icons = icons(root);

        return new PluginTheme(id, name, base, colors, wallpaper, fonts, icons, sourcePath, warnings);
    }

    private static void validateRootFields(JsonObject root) throws PluginFormatException {
        for (String field : root.keySet()) {
            if (BANNED_ROOT.contains(field)) {
                throw new PluginFormatException("E_THEME", "Theme package cannot declare " + field);
            }
            if (!ALLOWED_ROOT.contains(field)) {
                throw new PluginFormatException("E_THEME", "Unknown theme field: " + field);
            }
        }
    }

    private static Map<String, String> colors(JsonObject root, List<String> warnings) throws PluginFormatException {
        JsonObject colors = object(root, "colors");
        if (colors.size() > MAX_COLORS) {
            throw new PluginFormatException("E_TOO_LARGE", "Theme declares too many colors");
        }
        Map<String, String> result = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : colors.entrySet()) {
            String token = entry.getKey();
            if (!COLOR_TOKEN.matcher(token).matches()) {
                throw new PluginFormatException("E_THEME", "Invalid color token: " + token);
            }
            if (!ThemeTokens.isKnown(token)) {
                warnings.add("Unknown color token ignored: " + token);
                continue;
            }
            JsonElement value = entry.getValue();
            if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
                throw new PluginFormatException("E_THEME", "Color value must be a string: " + token);
            }
            result.put(token, ThemeColorUtil.normalize(value.getAsString()));
        }
        return result;
    }

    private static PluginTheme.Wallpaper wallpaper(JsonObject root) throws PluginFormatException {
        JsonObject wallpaper = optionalObject(root, "wallpaper");
        if (wallpaper == null) {
            return null;
        }
        for (String field : wallpaper.keySet()) {
            if (!field.equals("asset") && !field.equals("mode") && !field.equals("dim")) {
                throw new PluginFormatException("E_THEME", "Unknown wallpaper field: " + field);
            }
        }
        String asset = ThemeAssetPath.validate(requiredString(wallpaper, "asset"));
        String extension = ThemeAssetPath.extension(asset);
        if (!extension.equals("png") && !extension.equals("webp") && !extension.equals("jpg") && !extension.equals("jpeg")) {
            throw new PluginFormatException("E_THEME", "Unsupported wallpaper format");
        }
        String mode = "cover";
        if (wallpaper.has("mode") && !wallpaper.get("mode").isJsonNull()) {
            mode = requiredString(wallpaper, "mode").toLowerCase(Locale.US);
            if (!WALLPAPER_MODES.contains(mode)) {
                throw new PluginFormatException("E_THEME", "Unknown wallpaper mode: " + mode);
            }
        }
        float dim = 0f;
        if (wallpaper.has("dim") && !wallpaper.get("dim").isJsonNull()) {
            dim = number(wallpaper, "dim");
            if (dim < 0f || dim > 0.8f) {
                throw new PluginFormatException("E_THEME", "Wallpaper dim must be between 0.0 and 0.8");
            }
        }
        return new PluginTheme.Wallpaper(asset, mode, dim);
    }

    private static Map<String, String> fonts(JsonObject root) throws PluginFormatException {
        JsonObject fonts = optionalObject(root, "fonts");
        if (fonts == null) {
            return Collections.emptyMap();
        }
        Map<String, String> result = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : fonts.entrySet()) {
            if (!FONT_WEIGHTS.contains(entry.getKey())) {
                throw new PluginFormatException("E_THEME", "Unknown font weight: " + entry.getKey());
            }
            String path = ThemeAssetPath.validate(stringValue(entry.getValue(), "font path"));
            String extension = ThemeAssetPath.extension(path);
            if (!extension.equals("ttf") && !extension.equals("otf")) {
                throw new PluginFormatException("E_THEME", "Unsupported font format");
            }
            result.put(entry.getKey(), path);
        }
        return result;
    }

    private static Map<String, String> icons(JsonObject root) throws PluginFormatException {
        JsonObject icons = optionalObject(root, "icons");
        if (icons == null) {
            return Collections.emptyMap();
        }
        if (icons.size() > MAX_ICONS) {
            throw new PluginFormatException("E_TOO_LARGE", "Theme declares too many icons");
        }
        Map<String, String> result = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : icons.entrySet()) {
            if (!ICON_NAME.matcher(entry.getKey()).matches()) {
                throw new PluginFormatException("E_THEME", "Invalid icon name: " + entry.getKey());
            }
            String path = ThemeAssetPath.validate(stringValue(entry.getValue(), "icon path"));
            String extension = ThemeAssetPath.extension(path);
            if (!extension.equals("png") && !extension.equals("webp")) {
                throw new PluginFormatException("E_THEME", "Unsupported icon format");
            }
            result.put(entry.getKey(), path);
        }
        return result;
    }

    private static String requiredString(JsonObject object, String name) throws PluginFormatException {
        if (!object.has(name) || object.get(name).isJsonNull()) {
            throw new PluginFormatException("E_THEME", "Missing theme field: " + name);
        }
        return stringValue(object.get(name), name);
    }

    private static String stringValue(JsonElement element, String name) throws PluginFormatException {
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
            throw new PluginFormatException("E_THEME", "Field must be a string: " + name);
        }
        return element.getAsString();
    }

    private static JsonObject object(JsonObject object, String name) throws PluginFormatException {
        if (!object.has(name) || object.get(name).isJsonNull()) {
            throw new PluginFormatException("E_THEME", "Missing theme field: " + name);
        }
        JsonElement element = object.get(name);
        if (!element.isJsonObject()) {
            throw new PluginFormatException("E_THEME", "Field must be an object: " + name);
        }
        return element.getAsJsonObject();
    }

    private static JsonObject optionalObject(JsonObject object, String name) throws PluginFormatException {
        if (!object.has(name) || object.get(name).isJsonNull()) {
            return null;
        }
        JsonElement element = object.get(name);
        if (!element.isJsonObject()) {
            throw new PluginFormatException("E_THEME", "Field must be an object: " + name);
        }
        return element.getAsJsonObject();
    }

    private static int integer(JsonObject object, String name) throws PluginFormatException {
        if (!object.has(name) || object.get(name).isJsonNull()) {
            throw new PluginFormatException("E_THEME", "Missing theme field: " + name);
        }
        JsonElement element = object.get(name);
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
            throw new PluginFormatException("E_THEME", "Field must be an integer: " + name);
        }
        try {
            BigDecimal value = element.getAsBigDecimal();
            return value.intValueExact();
        } catch (ArithmeticException | NumberFormatException error) {
            throw new PluginFormatException("E_THEME", "Field must be an integer: " + name, error);
        }
    }

    private static float number(JsonObject object, String name) throws PluginFormatException {
        JsonElement element = object.get(name);
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
            throw new PluginFormatException("E_THEME", "Field must be a number: " + name);
        }
        try {
            return element.getAsBigDecimal().floatValue();
        } catch (NumberFormatException error) {
            throw new PluginFormatException("E_THEME", "Field must be a number: " + name, error);
        }
    }
}
