package dev.nextgram.plugin.host;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;

import java.io.StringReader;
import java.util.HashSet;
import java.util.Set;

public final class JsonStrict {

    private static final int MAX_DEPTH = 32;
    private static final int MAX_STRING_LENGTH = 64 * 1024;
    private static final int MAX_NUMBER_LENGTH = 128;
    private static final int MAX_ARRAY_SIZE = 10000;
    private static final int MAX_OBJECT_FIELDS = 10000;

    private JsonStrict() {
    }

    public static JsonElement parse(String json) throws PluginFormatException {
        try (JsonReader reader = new JsonReader(new StringReader(json))) {
            reader.setLenient(false);
            JsonElement element = read(reader, 0);
            if (reader.peek() != JsonToken.END_DOCUMENT) {
                throw new PluginFormatException("E_MANIFEST", "Trailing JSON data");
            }
            return element;
        } catch (PluginFormatException e) {
            throw e;
        } catch (Exception e) {
            throw new PluginFormatException("E_MANIFEST", "Malformed JSON", e);
        }
    }

    private static JsonElement read(JsonReader reader, int depth) throws Exception {
        if (depth > MAX_DEPTH) {
            throw new PluginFormatException("E_MANIFEST", "JSON nesting is too deep");
        }
        JsonToken token = reader.peek();
        switch (token) {
            case BEGIN_OBJECT: {
                reader.beginObject();
                JsonObject object = new JsonObject();
                Set<String> names = new HashSet<>();
                while (reader.hasNext()) {
                    String name = reader.nextName();
                    if (!names.add(name)) {
                        throw new PluginFormatException("E_MANIFEST", "Duplicate JSON key: " + name);
                    }
                    if (names.size() > MAX_OBJECT_FIELDS) {
                        throw new PluginFormatException("E_MANIFEST", "JSON object has too many fields");
                    }
                    object.add(name, read(reader, depth + 1));
                }
                reader.endObject();
                return object;
            }
            case BEGIN_ARRAY: {
                reader.beginArray();
                JsonArray array = new JsonArray();
                while (reader.hasNext()) {
                    if (array.size() >= MAX_ARRAY_SIZE) {
                        throw new PluginFormatException("E_MANIFEST", "JSON array has too many items");
                    }
                    array.add(read(reader, depth + 1));
                }
                reader.endArray();
                return array;
            }
            case STRING: {
                String value = reader.nextString();
                if (value.length() > MAX_STRING_LENGTH) {
                    throw new PluginFormatException("E_MANIFEST", "JSON string is too long");
                }
                return new JsonPrimitive(value);
            }
            case NUMBER: {
                String value = reader.nextString();
                if (value.length() > MAX_NUMBER_LENGTH) {
                    throw new PluginFormatException("E_MANIFEST", "JSON number is too long");
                }
                return new JsonPrimitive(new java.math.BigDecimal(value));
            }
            case BOOLEAN:
                return new JsonPrimitive(reader.nextBoolean());
            case NULL:
                reader.nextNull();
                return com.google.gson.JsonNull.INSTANCE;
            default:
                throw new PluginFormatException("E_MANIFEST", "Unexpected JSON token: " + token);
        }
    }
}
