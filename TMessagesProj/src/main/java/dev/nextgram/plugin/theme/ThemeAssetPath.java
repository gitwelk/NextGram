package dev.nextgram.plugin.theme;

import java.io.File;
import java.io.IOException;
import java.text.Normalizer;
import java.util.Locale;

import dev.nextgram.plugin.host.PluginFormatException;

public final class ThemeAssetPath {

    private static final String ROOT = "assets/";
    private static final int MAX_LENGTH = 256;

    private ThemeAssetPath() {
    }

    public static String validate(String path) throws PluginFormatException {
        if (path == null || path.isEmpty() || path.length() > MAX_LENGTH) {
            throw new PluginFormatException("E_THEME", "Invalid asset path");
        }
        if (!path.startsWith(ROOT) || path.startsWith("/") || path.contains("\\")
                || path.contains("//") || path.contains("%") || path.contains(":")) {
            throw new PluginFormatException("E_THEME", "Asset path must stay under assets/: " + path);
        }
        String normalized = Normalizer.normalize(path, Normalizer.Form.NFC);
        if (!normalized.equals(path)) {
            throw new PluginFormatException("E_THEME", "Asset path is not NFC-normalized: " + path);
        }
        for (String segment : path.split("/")) {
            if (segment.isEmpty() || segment.equals(".") || segment.equals("..")) {
                throw new PluginFormatException("E_THEME", "Unsafe asset path: " + path);
            }
            for (int i = 0; i < segment.length(); i++) {
                char character = segment.charAt(i);
                if (character < 0x20 || character == 0x7F) {
                    throw new PluginFormatException("E_THEME", "Unsafe asset path: " + path);
                }
            }
        }
        return path;
    }

    public static String extension(String path) {
        int slash = path.lastIndexOf('/');
        int dot = path.lastIndexOf('.');
        if (dot <= slash || dot == path.length() - 1) {
            return "";
        }
        return path.substring(dot + 1).toLowerCase(Locale.US);
    }

    public static File resolve(File packageRoot, String path) throws PluginFormatException {
        validate(path);
        try {
            File root = packageRoot.getCanonicalFile();
            File target = new File(packageRoot, path).getCanonicalFile();
            String rootPath = root.getPath() + File.separator;
            if (!target.getPath().startsWith(rootPath)) {
                throw new PluginFormatException("E_THEME", "Asset path escapes the package: " + path);
            }
            return target;
        } catch (IOException error) {
            throw new PluginFormatException("E_THEME", "Cannot resolve asset path: " + path, error);
        }
    }
}
