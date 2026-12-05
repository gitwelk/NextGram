package dev.nextgram.plugin.script;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.Test;

import dev.nextgram.plugin.host.InstalledPlugin;

public class ScriptBridgeNegativeTest {

    private static final ScriptBridge BRIDGE = new ScriptBridge(null, new InstalledPlugin(), null);

    @Test
    public void unknownMethodIsRejectedBeforeAnyParsing() {
        JsonObject error = errorOf(BRIDGE.call("runtime.exec", "{}"));

        assertEquals("E_UNSUPPORTED_API", error.get("code").getAsString());
        assertTrue(error.get("message").getAsString().contains("runtime.exec"));
    }

    @Test
    public void oversizedRequestIsRejected() {
        String payload = "{\"key\":\""
                + repeat('a', ScriptBridgeLimits.MAX_REQUEST_BYTES)
                + "\"}";

        JsonObject error = errorOf(BRIDGE.call("storage.get", payload));

        assertEquals("E_INVALID_ARGUMENT", error.get("code").getAsString());
        assertTrue(error.get("message").getAsString().contains("1 MB"));
    }

    @Test
    public void arrayAndScalarPayloadsAreTypeConfusion() {
        for (String payload : new String[]{"[]", "[1,2]", "42", "true", "\"text\""}) {
            JsonObject error = errorOf(BRIDGE.call("storage.get", payload));
            assertEquals("E_INVALID_ARGUMENT", error.get("code").getAsString());
            assertTrue(error.get("message").getAsString().contains("JSON object"));
        }
    }

    @Test
    public void nullBytesAreRejected() {
        JsonObject methodError = errorOf(BRIDGE.call("log\u0000", "{}"));
        assertEquals("E_UNSUPPORTED_API", methodError.get("code").getAsString());

        JsonObject payloadError = errorOf(BRIDGE.call(
                "storage.get", "{\"key\":\"before\u0000after\"}"));
        assertEquals("E_INVALID_ARGUMENT", payloadError.get("code").getAsString());
        assertTrue(payloadError.get("message").getAsString().contains("null byte"));
    }

    @Test
    public void prototypePollutionKeysAreSandboxViolations() {
        String[] payloads = {
                "{\"__proto__\":{\"polluted\":true}}",
                "{\"value\":{\"prototype\":{\"polluted\":true}}}",
                "{\"constructor\":{\"prototype\":{\"polluted\":true}}}",
                "{\"\\u005f\\u005fproto__\":{\"polluted\":true}}"
        };
        for (String payload : payloads) {
            ScriptBridgeGuard.Problem problem = ScriptBridgeGuard.check("storage.set", payload);
            assertNotNull(problem);
            assertEquals("E_SANDBOX", problem.code());
            assertTrue(problem.fatal());
        }
    }

    @Test
    public void deeplyNestedRequestsAreRejected() {
        StringBuilder payload = new StringBuilder("{\"value\":");
        for (int index = 0; index < ScriptBridgeGuard.MAX_REQUEST_NESTING + 1; index++) {
            payload.append('[');
        }
        for (int index = 0; index < ScriptBridgeGuard.MAX_REQUEST_NESTING + 1; index++) {
            payload.append(']');
        }
        payload.append('}');

        JsonObject error = errorOf(BRIDGE.call("storage.set", payload.toString()));

        assertEquals("E_INVALID_ARGUMENT", error.get("code").getAsString());
        assertTrue(error.get("message").getAsString().contains("nesting"));
    }

    @Test
    public void validObjectPayloadsPassTheWireGuard() {
        assertNull(ScriptBridgeGuard.check("storage.get", "{\"key\":\"value\"}"));
        assertNull(ScriptBridgeGuard.check("storage.get", "{}"));
        assertNull(ScriptBridgeGuard.check("storage.get", ""));
        assertNull(ScriptBridgeGuard.check("storage.get", "null"));
        assertNull(ScriptBridgeGuard.check("storage.get", "{\"key\":{\"nested\":[1,2]}}"));
    }

    @Test
    public void responseEnvelopeIsJsonTextAndNeverAJavaObject() {
        String response = BRIDGE.call("runtime.exec", "{}");

        assertEquals(String.class, response.getClass());
        JsonObject error = errorOf(response);
        assertNotNull(error.get("message"));
        assertFalse(response.contains("java.lang"));
    }

    @Test
    public void nonJsonNativeValuesAreRejected() {
        assertFalse(ScriptBridgeJson.isJsonValue(new Object()));
        assertFalse(ScriptBridgeJson.isJsonValue(new IllegalStateException("java.lang.Runtime")));
        assertTrue(ScriptBridgeJson.isJsonValue("text"));
        assertTrue(ScriptBridgeJson.isJsonValue(42));
        assertTrue(ScriptBridgeJson.isJsonValue(java.util.List.of(1, "two")));
        assertTrue(ScriptBridgeJson.isJsonValue(java.util.Map.of("key", java.util.List.of(1))));
    }

    private static JsonObject errorOf(String response) {
        JsonObject root = JsonParser.parseString(response).getAsJsonObject();
        return root.getAsJsonObject("__error");
    }

    private static String repeat(char character, int count) {
        StringBuilder builder = new StringBuilder(count);
        for (int index = 0; index < count; index++) {
            builder.append(character);
        }
        return builder.toString();
    }
}
