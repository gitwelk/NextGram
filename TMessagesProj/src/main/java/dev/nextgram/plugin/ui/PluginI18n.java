package dev.nextgram.plugin.ui;

import android.content.Context;
import android.content.res.Configuration;
import android.os.Build;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import dev.nextgram.plugin.host.InstalledPlugin;
import dev.nextgram.plugin.host.PluginRuntime;

/**
 * Resolves declarative text values against a plugin's flat i18n maps.
 *
 * <p>A leading {@code @} marks a lookup key. {@code @@} is the escape for a literal
 * {@code @}. Missing keys fall back to {@code i18n/default.json} and then to the key
 * text without the marker.</p>
 */
public final class PluginI18n {

    public static final String DEFAULT_FILE = "default.json";
    public static final String DIRECTORY = "i18n";

    private static final int MAX_FILE_BYTES = 128 * 1024;
    private static final PluginI18n EMPTY =
            new PluginI18n(Collections.emptyMap(), Collections.emptyMap(), "en");
    private static final Map<String, PluginI18n> CACHE = new ConcurrentHashMap<>();

    private final Map<String, String> defaults;
    private final Map<String, String> localized;
    private final String localeTag;

    private PluginI18n(
            Map<String, String> defaults,
            Map<String, String> localized,
            String localeTag
    ) {
        this.defaults = defaults;
        this.localized = localized;
        this.localeTag = localeTag;
    }

    static PluginI18n of(
            Map<String, String> defaults,
            Map<String, String> localized,
            String localeTag
    ) {
        return new PluginI18n(
                Collections.unmodifiableMap(new HashMap<>(defaults)),
                Collections.unmodifiableMap(new HashMap<>(localized)),
                localeTag != null ? localeTag : "en");
    }

    public static PluginI18n empty() {
        return EMPTY;
    }

    public static PluginI18n load(File directory, String localeTag) {
        String tag = normalizeTag(localeTag);
        Map<String, String> defaults = readFile(new File(directory, DEFAULT_FILE));
        File localeFile = findLocaleFile(directory, tag);
        Map<String, String> localized = localeFile != null ? readFile(localeFile) : Collections.emptyMap();
        return new PluginI18n(defaults, localized, tag);
    }

    public static PluginI18n forPlugin(String pluginId, Context context) {
        if (pluginId == null || context == null) {
            return EMPTY;
        }
        PluginRuntime runtime = PluginRuntime.peek();
        InstalledPlugin plugin = runtime != null ? runtime.installedPlugin(pluginId) : null;
        if (plugin == null || plugin.payloadPath() == null) {
            return EMPTY;
        }
        String tag = localeTag(context);
        String cacheKey = plugin.payloadPath() + '|' + tag;
        PluginI18n cached = CACHE.get(cacheKey);
        if (cached != null) {
            return cached;
        }
        PluginI18n loaded = load(new File(plugin.payloadPath(), DIRECTORY), tag);
        CACHE.put(cacheKey, loaded);
        return loaded;
    }

    public String localeTag() {
        return localeTag;
    }

    public String resolve(String value) {
        if (value == null || value.isEmpty() || value.charAt(0) != '@') {
            return value;
        }
        if (value.startsWith("@@")) {
            return value.substring(1);
        }
        String key = value.substring(1);
        if (key.isEmpty()) {
            return value;
        }
        String translated = localized.get(key);
        if (translated == null) {
            translated = defaults.get(key);
        }
        return translated != null ? translated : key;
    }

    public static String localeTag(Context context) {
        if (context == null) {
            return "en";
        }
        return localeTag(context.getResources().getConfiguration());
    }

    public static String localeTag(Configuration configuration) {
        if (configuration == null) {
            return "en";
        }
        Locale locale = Build.VERSION.SDK_INT >= 24
                ? configuration.getLocales().get(0)
                : configuration.locale;
        if (locale == null || locale.getLanguage().isEmpty()) {
            return "en";
        }
        String tag = locale.toLanguageTag();
        return tag == null || tag.isEmpty() || "und".equals(tag) ? "en" : tag;
    }

    private static File findLocaleFile(File directory, String tag) {
        if (directory == null || !directory.isDirectory()) {
            return null;
        }
        String normalized = normalizeTag(tag);
        File exact = new File(directory, normalized + ".json");
        if (exact.isFile()) {
            return exact;
        }
        int separator = normalized.indexOf('-');
        if (separator > 0) {
            File language = new File(directory, normalized.substring(0, separator) + ".json");
            if (language.isFile()) {
                return language;
            }
        }
        String requested = normalized + ".json";
        String language = (separator > 0 ? normalized.substring(0, separator) : normalized) + ".json";
        File[] files = directory.listFiles();
        if (files == null) {
            return null;
        }
        for (File file : files) {
            if (!file.isFile()) {
                continue;
            }
            String name = file.getName().toLowerCase(Locale.ROOT);
            if (name.equals(requested) || name.equals(language)) {
                return file;
            }
        }
        return null;
    }

    private static String normalizeTag(String tag) {
        if (tag == null || tag.trim().isEmpty()) {
            return "en";
        }
        return tag.trim().replace('_', '-').toLowerCase(Locale.ROOT);
    }

    private static Map<String, String> readFile(File file) {
        if (file == null || !file.isFile() || file.length() > MAX_FILE_BYTES) {
            return Collections.emptyMap();
        }
        try {
            String source = readString(file);
            return FlatJson.parse(source);
        } catch (IOException | IllegalArgumentException error) {
            return Collections.emptyMap();
        }
    }

    private static String readString(File file) throws IOException {
        try (FileInputStream input = new FileInputStream(file);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int read;
            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
            return output.toString(StandardCharsets.UTF_8.name());
        }
    }

    private static final class FlatJson {

        private final String source;
        private int index;

        private FlatJson(String source) {
            this.source = source;
        }

        private static Map<String, String> parse(String source) {
            FlatJson parser = new FlatJson(source);
            return parser.object();
        }

        private Map<String, String> object() {
            if (index < source.length() && source.charAt(index) == '\uFEFF') {
                index++;
            }
            skipWhitespace();
            expect('{');
            Map<String, String> values = new HashMap<>();
            skipWhitespace();
            if (peek('}')) {
                index++;
                finish();
                return values;
            }
            while (true) {
                skipWhitespace();
                String key = string();
                skipWhitespace();
                expect(':');
                skipWhitespace();
                values.put(key, string());
                skipWhitespace();
                if (peek(',')) {
                    index++;
                    continue;
                }
                expect('}');
                finish();
                return values;
            }
        }

        private void finish() {
            skipWhitespace();
            if (index != source.length()) {
                throw new IllegalArgumentException("Trailing characters");
            }
        }

        private String string() {
            expect('"');
            StringBuilder value = new StringBuilder();
            while (index < source.length()) {
                char character = source.charAt(index++);
                if (character == '"') {
                    return value.toString();
                }
                if (character != '\\') {
                    value.append(character);
                    continue;
                }
                if (index >= source.length()) {
                    throw new IllegalArgumentException("Unterminated escape");
                }
                char escaped = source.charAt(index++);
                switch (escaped) {
                    case '"':
                    case '\\':
                    case '/':
                        value.append(escaped);
                        break;
                    case 'b':
                        value.append('\b');
                        break;
                    case 'f':
                        value.append('\f');
                        break;
                    case 'n':
                        value.append('\n');
                        break;
                    case 'r':
                        value.append('\r');
                        break;
                    case 't':
                        value.append('\t');
                        break;
                    case 'u':
                        value.append((char) unicode());
                        break;
                    default:
                        throw new IllegalArgumentException("Unknown escape");
                }
            }
            throw new IllegalArgumentException("Unterminated string");
        }

        private int unicode() {
            if (index + 4 > source.length()) {
                throw new IllegalArgumentException("Short unicode escape");
            }
            int value = 0;
            for (int offset = 0; offset < 4; offset++) {
                int digit = Character.digit(source.charAt(index++), 16);
                if (digit < 0) {
                    throw new IllegalArgumentException("Bad unicode escape");
                }
                value = (value << 4) | digit;
            }
            return value;
        }

        private void skipWhitespace() {
            while (index < source.length() && Character.isWhitespace(source.charAt(index))) {
                index++;
            }
        }

        private boolean peek(char character) {
            return index < source.length() && source.charAt(index) == character;
        }

        private void expect(char character) {
            if (index >= source.length() || source.charAt(index) != character) {
                throw new IllegalArgumentException("Expected " + character);
            }
            index++;
        }
    }
}
