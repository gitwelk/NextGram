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

final class JsonStrict {

    private static final int MAX_DEPTH = 32;

    private JsonStrict() {
    }

    static JsonElement parse(String json) throws PluginFormatException {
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
                    object.add(name, read(reader, depth + 1));
                }
                reader.endObject();
                return object;
            }
            case BEGIN_ARRAY: {
                reader.beginArray();
                JsonArray array = new JsonArray();
                while (reader.hasNext()) {
                    array.add(read(reader, depth + 1));
                }
                reader.endArray();
                return array;
            }
            case STRING:
                return new JsonPrimitive(reader.nextString());
            case NUMBER:
                return new JsonPrimitive(new java.math.BigDecimal(reader.nextString()));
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
