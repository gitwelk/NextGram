package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public class PluginRegistryTest {

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void rejectsUnsupportedFormatVersion() throws Exception {
        PluginRegistry registry = registryWith("{\"formatVersion\":2,\"plugins\":["
                + "{\"id\":\"dev.example.good\",\"enabled\":true}]}");

        assertTrue(registry.list().isEmpty());
    }

    @Test
    public void rejectsInvalidPluginId() throws Exception {
        PluginRegistry registry = registryWith("{\"formatVersion\":1,\"plugins\":["
                + "{\"id\":\"../evil\",\"enabled\":true}]}");

        assertTrue(registry.list().isEmpty());
    }

    @Test
    public void loadsValidEntry() throws Exception {
        PluginRegistry registry = registryWith("{\"formatVersion\":1,\"plugins\":["
                + "{\"id\":\"dev.example.good\",\"name\":\"Good\",\"version\":\"1.0.0\","
                + "\"versionCode\":1,\"enabled\":true}]}");

        assertEquals(1, registry.list().size());
        assertEquals("dev.example.good", registry.get("dev.example.good").id());
    }

    private PluginRegistry registryWith(String json) throws Exception {
        File file = new File(temporaryFolder.newFolder(), "index.json");
        Files.write(file.toPath(), json.getBytes(StandardCharsets.UTF_8));
        return new PluginRegistry(file);
    }
}
