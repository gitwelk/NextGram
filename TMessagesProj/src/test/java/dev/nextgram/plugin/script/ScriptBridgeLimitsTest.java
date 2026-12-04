package dev.nextgram.plugin.script;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ScriptBridgeLimitsTest {

    @Test
    public void requestLimitIsInclusive() {
        assertFalse(ScriptBridgeLimits.requestTooLarge(repeat('a', ScriptBridgeLimits.MAX_REQUEST_BYTES)));
        assertTrue(ScriptBridgeLimits.requestTooLarge(
                repeat('a', ScriptBridgeLimits.MAX_REQUEST_BYTES + 1)));
    }

    @Test
    public void responseLimitIsInclusive() {
        assertFalse(ScriptBridgeLimits.responseTooLarge(repeat('a', ScriptBridgeLimits.MAX_RESPONSE_BYTES)));
        assertTrue(ScriptBridgeLimits.responseTooLarge(
                repeat('a', ScriptBridgeLimits.MAX_RESPONSE_BYTES + 1)));
    }

    @Test
    public void limitsCountUtf8Bytes() {
        assertEquals(2, ScriptBridgeLimits.utf8Length("ä"));
        assertEquals(4, ScriptBridgeLimits.utf8Length("😀"));
        assertFalse(ScriptBridgeLimits.requestTooLarge(
                repeat('ä', ScriptBridgeLimits.MAX_REQUEST_BYTES / 2)));
        assertTrue(ScriptBridgeLimits.requestTooLarge(
                repeat('ä', ScriptBridgeLimits.MAX_REQUEST_BYTES / 2 + 1)));
    }

    @Test
    public void nullPayloadsAreEmpty() {
        assertEquals(0, ScriptBridgeLimits.utf8Length(null));
        assertFalse(ScriptBridgeLimits.requestTooLarge(null));
        assertFalse(ScriptBridgeLimits.responseTooLarge(null));
    }

    private static String repeat(char character, int count) {
        StringBuilder builder = new StringBuilder(count);
        for (int index = 0; index < count; index++) {
            builder.append(character);
        }
        return builder.toString();
    }
}
