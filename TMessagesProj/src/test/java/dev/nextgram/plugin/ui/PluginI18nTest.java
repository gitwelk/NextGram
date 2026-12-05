package dev.nextgram.plugin.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

public class PluginI18nTest {

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void resolvesCurrentLocaleThenDefaultThenKey() throws IOException {
        write("default.json", "{\"title\":\"Canvas\",\"fallback\":\"Default text\"}");
        write("ru.json", "{\"title\":\"Холст\"}");

        PluginI18n i18n = PluginI18n.load(folder.getRoot(), "ru");

        assertEquals("Холст", i18n.resolve("@title"));
        assertEquals("Default text", i18n.resolve("@fallback"));
        assertEquals("missing.key", i18n.resolve("@missing.key"));
    }

    @Test
    public void escapesLiteralAtSigns() {
        PluginI18n i18n = PluginI18n.of(
                java.util.Map.of("title", "Canvas"),
                java.util.Map.of("title", "Холст"),
                "ru");

        assertEquals("@title", i18n.resolve("@@title"));
        assertEquals("@", i18n.resolve("@@"));
        assertEquals("@", i18n.resolve("@"));
        assertEquals("Canvas", i18n.resolve("Canvas"));
        assertEquals("", i18n.resolve(""));
        assertNull(i18n.resolve(null));
    }

    @Test
    public void localizedValuesAreNotResolvedAgain() {
        PluginI18n i18n = PluginI18n.of(
                java.util.Map.of("title", "Canvas"),
                java.util.Map.of("title", "@someone"),
                "ru");

        assertEquals("@someone", i18n.resolve("@title"));
    }

    @Test
    public void regionTagFallsBackToTheLanguageFile() throws IOException {
        write("default.json", "{\"title\":\"Canvas\"}");
        write("ru.json", "{\"title\":\"Холст\"}");

        PluginI18n i18n = PluginI18n.load(folder.getRoot(), "ru-RU");

        assertEquals("Холст", i18n.resolve("@title"));
    }

    @Test
    public void missingLocaleFileUsesTheDefaultMap() throws IOException {
        write("default.json", "{\"title\":\"Canvas\"}");

        PluginI18n i18n = PluginI18n.load(folder.getRoot(), "de");

        assertEquals("Canvas", i18n.resolve("@title"));
    }

    @Test
    public void emptyTranslationIsValid() throws IOException {
        write("default.json", "{\"title\":\"Canvas\"}");
        write("ru.json", "{\"title\":\"\"}");

        PluginI18n i18n = PluginI18n.load(folder.getRoot(), "ru");

        assertEquals("", i18n.resolve("@title"));
    }

    @Test
    public void malformedFilesFallBackToEmptyMaps() throws IOException {
        write("default.json", "{\"title\":");
        write("ru.json", "{\"title\":\"Холст\"}");

        PluginI18n i18n = PluginI18n.load(folder.getRoot(), "ru");

        assertEquals("Холст", i18n.resolve("@title"));
    }

    private void write(String name, String content) throws IOException {
        File file = new File(folder.getRoot(), name);
        try (FileOutputStream output = new FileOutputStream(file)) {
            output.write(content.getBytes(StandardCharsets.UTF_8));
        }
    }
}
