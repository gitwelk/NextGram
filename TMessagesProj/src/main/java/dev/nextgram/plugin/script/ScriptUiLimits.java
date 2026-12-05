package dev.nextgram.plugin.script;

import dev.nextgram.plugin.v1.ui.declarative.UiTreeValidator;

final class ScriptUiLimits {

    static final int MAX_NODES = UiTreeValidator.MAX_NODES;
    static final int MAX_DEPTH = UiTreeValidator.MAX_DEPTH;
    static final int MAX_CANVAS_OPS = UiTreeValidator.MAX_CANVAS_OPS;
    static final int MAX_STRING_LENGTH = UiTreeValidator.MAX_STRING_LENGTH;
    static final long MAX_TREE_BYTES = UiTreeValidator.MAX_SERIALIZED_BYTES;
    static final int MAX_JSON_NESTING = 4 * MAX_DEPTH;

    private ScriptUiLimits() {
    }

    static boolean treeTooLarge(String json) {
        return utf8Length(json) > MAX_TREE_BYTES;
    }

    static boolean canvasOpsTooLarge(int count) {
        return count > MAX_CANVAS_OPS;
    }

    static String canvasOpsError() {
        return "Canvas exceeds " + MAX_CANVAS_OPS + " operations";
    }

    static boolean nestingTooDeep(String json, int maxDepth) {
        if (json == null) {
            return false;
        }
        int depth = 0;
        boolean inString = false;
        boolean escaped = false;
        for (int index = 0; index < json.length(); index++) {
            char character = json.charAt(index);
            if (inString) {
                if (escaped) {
                    escaped = false;
                } else if (character == '\\') {
                    escaped = true;
                } else if (character == '"') {
                    inString = false;
                }
                continue;
            }
            if (character == '"') {
                inString = true;
            } else if (character == '{' || character == '[') {
                depth++;
                if (depth > maxDepth) {
                    return true;
                }
            } else if (character == '}' || character == ']') {
                depth--;
            }
        }
        return false;
    }

    private static int utf8Length(String value) {
        return value == null ? 0 : value.getBytes(java.nio.charset.StandardCharsets.UTF_8).length;
    }
}
