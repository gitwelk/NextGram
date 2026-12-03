package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PluginLoggerImplTest {

    @Test
    public void truncatesOversizedMessages() {
        String message = repeat('a', PluginLoggerImpl.MAX_MESSAGE_LENGTH + 100);

        String truncated = PluginLoggerImpl.truncate(message);

        assertEquals(PluginLoggerImpl.MAX_MESSAGE_LENGTH + 3, truncated.length());
        assertTrue(truncated.startsWith(repeat('a', 32)));
        assertTrue(truncated.endsWith("..."));
    }

    @Test
    public void keepsShortMessagesAndNull() {
        assertEquals("hello", PluginLoggerImpl.truncate("hello"));
        assertEquals("", PluginLoggerImpl.truncate(null));
    }

    private static String repeat(char value, int count) {
        StringBuilder builder = new StringBuilder(count);
        for (int index = 0; index < count; index++) {
            builder.append(value);
        }
        return builder.toString();
    }
}
