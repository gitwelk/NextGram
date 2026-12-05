package dev.nextgram.plugin.script;

import java.lang.reflect.Array;
import java.util.Map;
import java.util.Set;

final class ScriptBridgeJson {

    private static final char[] HEX = "0123456789abcdef".toCharArray();
    private static final Set<String> FORBIDDEN_KEYS = Set.of("__proto__", "prototype", "constructor");
    private static final int MAX_VALUE_DEPTH = 64;
    private static final String JSON_OBJECT = "org.json.JSONObject";
    private static final String JSON_ARRAY = "org.json.JSONArray";

    private ScriptBridgeJson() {
    }

    static String quote(String value) {
        if (value == null) {
            return "null";
        }
        StringBuilder builder = new StringBuilder(value.length() + 2);
        builder.append('"');
        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            switch (character) {
                case '"':
                    builder.append("\\\"");
                    break;
                case '\\':
                    builder.append("\\\\");
                    break;
                case '\b':
                    builder.append("\\b");
                    break;
                case '\f':
                    builder.append("\\f");
                    break;
                case '\n':
                    builder.append("\\n");
                    break;
                case '\r':
                    builder.append("\\r");
                    break;
                case '\t':
                    builder.append("\\t");
                    break;
                default:
                    if (character < 0x20) {
                        builder.append("\\u")
                                .append(HEX[(character >> 12) & 0xF])
                                .append(HEX[(character >> 8) & 0xF])
                                .append(HEX[(character >> 4) & 0xF])
                                .append(HEX[character & 0xF]);
                    } else {
                        builder.append(character);
                    }
                    break;
            }
        }
        builder.append('"');
        return builder.toString();
    }

    static String error(String code, String message) {
        return "{\"__error\":{\"code\":" + quote(code)
                + ",\"message\":" + quote(message != null ? message : code) + "}}";
    }

    static boolean hasNullByte(String value) {
        return value != null && value.indexOf('\0') >= 0;
    }

    static boolean isObjectRoot(String payload) {
        String trimmed = payload != null ? payload.trim() : "";
        return trimmed.startsWith("{") && trimmed.endsWith("}");
    }

    static int nestingDepth(String json) {
        int depth = 0;
        int maximum = 0;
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
                maximum = Math.max(maximum, depth);
            } else if (character == '}' || character == ']') {
                depth--;
            }
        }
        return maximum;
    }

    static String forbiddenKey(String json) {
        boolean inString = false;
        boolean escaped = false;
        StringBuilder token = null;
        for (int index = 0; index < json.length(); index++) {
            char character = json.charAt(index);
            if (inString) {
                if (escaped) {
                    escaped = false;
                    if (token != null) {
                        if (character == 'u' && index + 4 < json.length()) {
                            int code = 0;
                            boolean valid = true;
                            for (int offset = 1; offset <= 4; offset++) {
                                int digit = Character.digit(json.charAt(index + offset), 16);
                                if (digit < 0) {
                                    valid = false;
                                    break;
                                }
                                code = (code << 4) | digit;
                            }
                            if (valid) {
                                token.append((char) code);
                                index += 4;
                            }
                        } else if (character == 'n') {
                            token.append('\n');
                        } else if (character == 't') {
                            token.append('\t');
                        } else if (character == 'r') {
                            token.append('\r');
                        } else if (character == 'b') {
                            token.append('\b');
                        } else if (character == 'f') {
                            token.append('\f');
                        } else {
                            token.append(character);
                        }
                    }
                } else if (character == '\\') {
                    escaped = true;
                } else if (character == '"') {
                    inString = false;
                    if (token != null) {
                        String key = token.toString();
                        int next = index + 1;
                        while (next < json.length() && Character.isWhitespace(json.charAt(next))) {
                            next++;
                        }
                        if (next < json.length() && json.charAt(next) == ':'
                                && FORBIDDEN_KEYS.contains(key)) {
                            return key;
                        }
                        token = null;
                    }
                } else if (token != null) {
                    token.append(character);
                }
            } else if (character == '"') {
                inString = true;
                token = new StringBuilder();
            }
        }
        return null;
    }

    static boolean isJsonValue(Object value) {
        return isJsonValue(value, 0);
    }

    private static boolean isJsonValue(Object value, int depth) {
        if (value == null) {
            return true;
        }
        if (depth > MAX_VALUE_DEPTH) {
            return false;
        }
        String type = value.getClass().getName();
        if (JSON_OBJECT.equals(type) || JSON_ARRAY.equals(type)) {
            return true;
        }
        if (value instanceof String || value instanceof Boolean) {
            return true;
        }
        if (value instanceof Number) {
            if (value instanceof Double || value instanceof Float) {
                double number = ((Number) value).doubleValue();
                return !Double.isNaN(number) && !Double.isInfinite(number);
            }
            return true;
        }
        if (value instanceof Map) {
            for (Map.Entry<?, ?> entry : ((Map<?, ?>) value).entrySet()) {
                if (!(entry.getKey() instanceof String) || !isJsonValue(entry.getValue(), depth + 1)) {
                    return false;
                }
            }
            return true;
        }
        if (value instanceof Iterable) {
            for (Object item : (Iterable<?>) value) {
                if (!isJsonValue(item, depth + 1)) {
                    return false;
                }
            }
            return true;
        }
        if (value.getClass().isArray()) {
            int length = Array.getLength(value);
            for (int index = 0; index < length; index++) {
                if (!isJsonValue(Array.get(value, index), depth + 1)) {
                    return false;
                }
            }
            return true;
        }
        return false;
    }
}
