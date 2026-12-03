package dev.nextgram.plugin.host;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ReadFiltersTest {

    @Test
    public void matchesTextCaseInsensitively() {
        assertTrue(ReadFilters.matches("Hello world", null, "WORLD"));
        assertTrue(ReadFilters.matches("Hello world", null, "hello"));
        assertFalse(ReadFilters.matches("Hello world", null, "absent"));
    }

    @Test
    public void matchesCaptionWhenTextDoesNotMatch() {
        assertTrue(ReadFilters.matches("text", "Photo caption", "caption"));
        assertFalse(ReadFilters.matches("text", "Photo caption", "video"));
    }

    @Test
    public void ignoresNullValues() {
        assertFalse(ReadFilters.matches(null, null, "query"));
        assertTrue(ReadFilters.matches(null, "Caption", "caption"));
    }

    @Test
    public void blankQueryNeverMatches() {
        assertFalse(ReadFilters.matches("text", "caption", null));
        assertFalse(ReadFilters.matches("text", "caption", ""));
        assertFalse(ReadFilters.matches("text", "caption", "   "));
    }

    @Test
    public void trimsQuery() {
        assertTrue(ReadFilters.matches("text", null, "  text  "));
    }
}
