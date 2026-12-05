package dev.nextgram.plugin.host;

import java.io.File;

import dev.nextgram.plugin.v1.Files;

final class PluginSandboxPaths {

    private static final int MAX_SEGMENT_LENGTH = 128;

    private PluginSandboxPaths() {
    }

    static File resolve(File root, String path) throws PluginFormatException {
        if (path == null) {
            throw invalid("Sandbox path is required");
        }
        if (path.length() > Files.MAX_PATH_LENGTH) {
            throw invalid("Sandbox path is too long");
        }
        if (path.indexOf('\0') >= 0) {
            throw invalid("Sandbox path contains a null byte");
        }
        String normalized = path;
        while (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        if (normalized.isEmpty()) {
            return canonicalRoot(root);
        }
        if (normalized.startsWith("/") || normalized.startsWith("\\")
                || normalized.indexOf('\\') >= 0
                || isWindowsAbsolute(normalized)) {
            throw invalid("Sandbox path must be relative");
        }
        String[] segments = normalized.split("/", -1);
        if (segments.length > Files.MAX_DEPTH) {
            throw invalid("Sandbox path is too deep");
        }
        for (String segment : segments) {
            validateSegment(segment);
        }
        File canonicalRoot = canonicalRoot(root);
        File lexical = new File(canonicalRoot, normalized);
        File canonical;
        try {
            canonical = lexical.getCanonicalFile();
        } catch (Exception error) {
            throw invalid("Sandbox path cannot be resolved");
        }
        if (!canonical.getPath().equals(lexical.getPath())) {
            throw invalid("Sandbox symlinks are not allowed");
        }
        String rootPath = canonicalRoot.getPath();
        if (!canonical.getPath().equals(rootPath)
                && !canonical.getPath().startsWith(rootPath + File.separator)) {
            throw invalid("Sandbox path escapes the plugin directory");
        }
        return canonical;
    }

    static String relative(File root, File file) throws PluginFormatException {
        File canonicalRoot = canonicalRoot(root);
        String rootPath = canonicalRoot.getPath();
        String filePath = file.getPath();
        if (filePath.equals(rootPath)) {
            return "";
        }
        if (!filePath.startsWith(rootPath + File.separator)) {
            throw invalid("Sandbox entry escapes the plugin directory");
        }
        return filePath.substring(rootPath.length() + 1).replace(File.separatorChar, '/');
    }

    static boolean isSymlink(File file) {
        try {
            return !file.getCanonicalFile().getPath().equals(file.getAbsolutePath());
        } catch (Exception error) {
            return true;
        }
    }

    private static void validateSegment(String segment) throws PluginFormatException {
        if (segment.isEmpty()) {
            throw invalid("Sandbox path contains an empty segment");
        }
        if (".".equals(segment) || "..".equals(segment)) {
            throw invalid("Sandbox path traversal is not allowed");
        }
        if (segment.length() > MAX_SEGMENT_LENGTH) {
            throw invalid("Sandbox path segment is too long");
        }
        for (int index = 0; index < segment.length(); index++) {
            char symbol = segment.charAt(index);
            if (symbol < 0x20 || symbol == 0x7f) {
                throw invalid("Sandbox path contains a control character");
            }
        }
    }

    private static boolean isWindowsAbsolute(String path) {
        return path.length() >= 2
                && Character.isLetter(path.charAt(0))
                && path.charAt(1) == ':';
    }

    private static File canonicalRoot(File root) throws PluginFormatException {
        try {
            return root.getCanonicalFile();
        } catch (Exception error) {
            throw invalid("Sandbox directory is unavailable");
        }
    }

    private static PluginFormatException invalid(String message) {
        return new PluginFormatException("E_INVALID_ARGUMENT", message);
    }
}
