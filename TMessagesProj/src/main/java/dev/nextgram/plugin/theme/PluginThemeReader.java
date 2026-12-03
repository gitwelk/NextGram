package dev.nextgram.plugin.theme;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import dev.nextgram.plugin.host.PluginFormatException;

public final class PluginThemeReader {

    private static final String ENTRY = "theme/theme.json";

    private PluginThemeReader() {
    }

    public static PluginTheme fromPackage(File packageFile, String id, String name)
            throws PluginFormatException, IOException {
        try (ZipFile zip = new ZipFile(packageFile)) {
            ZipEntry entry = zip.getEntry(ENTRY);
            if (entry == null) {
                throw new PluginFormatException("E_PAYLOAD", "Theme payload is missing");
            }
            try (InputStream input = zip.getInputStream(entry)) {
                return PluginThemeParser.parse(read(input), id, name, "");
            }
        }
    }

    public static PluginTheme fromPayload(File payloadDir, String id, String name)
            throws PluginFormatException, IOException {
        File themeFile = new File(payloadDir, ENTRY);
        if (!themeFile.isFile()) {
            throw new PluginFormatException("E_PAYLOAD", "Theme payload is missing");
        }
        if (themeFile.length() > PluginThemeParser.MAX_SIZE) {
            throw new PluginFormatException("E_TOO_LARGE", "Theme JSON exceeds 256 KB");
        }
        try (InputStream input = new FileInputStream(themeFile)) {
            return PluginThemeParser.parse(read(input), id, name, payloadDir.getAbsolutePath());
        }
    }

    private static String read(InputStream input) throws IOException, PluginFormatException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int total = 0;
        int read;
        while ((read = input.read(buffer)) != -1) {
            total += read;
            if (total > PluginThemeParser.MAX_SIZE) {
                throw new PluginFormatException("E_TOO_LARGE", "Theme JSON exceeds 256 KB");
            }
            output.write(buffer, 0, read);
        }
        return new String(output.toByteArray(), StandardCharsets.UTF_8);
    }
}
