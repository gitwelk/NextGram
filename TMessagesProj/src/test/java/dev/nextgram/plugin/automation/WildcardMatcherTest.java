package dev.nextgram.plugin.automation;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class WildcardMatcherTest {

    @Test
    public void literalMatch() {
        WildcardMatcher matcher = new WildcardMatcher();
        assertTrue(matcher.matches("hello", "hello"));
        assertFalse(matcher.matches("hello", "hell"));
        assertFalse(matcher.matches("hello", "helloo"));
    }

    @Test
    public void questionMarkMatchesOneCharacter() {
        WildcardMatcher matcher = new WildcardMatcher();
        assertTrue(matcher.matches("h?llo", "hello"));
        assertTrue(matcher.matches("h?llo", "hallo"));
        assertFalse(matcher.matches("h?llo", "hllo"));
    }

    @Test
    public void starMatchesAnySequence() {
        WildcardMatcher matcher = new WildcardMatcher();
        assertTrue(matcher.matches("*", ""));
        assertTrue(matcher.matches("*", "anything"));
        assertTrue(matcher.matches("a*b", "ab"));
        assertTrue(matcher.matches("a*b", "a123b"));
        assertFalse(matcher.matches("a*b", "a123c"));
        assertTrue(matcher.matches("**a**b**", "xxaxxbxx"));
    }

    @Test
    public void emptyPatternMatchesOnlyEmptyText() {
        WildcardMatcher matcher = new WildcardMatcher();
        assertTrue(matcher.matches("", ""));
        assertFalse(matcher.matches("", "text"));
    }

    @Test
    public void nullInputsAreSafe() {
        WildcardMatcher matcher = new WildcardMatcher();
        assertTrue(matcher.matches(null, null));
        assertTrue(matcher.matches(null, ""));
        assertFalse(matcher.matches(null, "text"));
        assertFalse(matcher.matches("text", null));
        assertTrue(matcher.matches("*", null));
    }

    @Test
    public void oversizedPatternIsRejected() {
        WildcardMatcher matcher = new WildcardMatcher();
        String pattern = "*" + "a".repeat(WildcardMatcher.MAX_PATTERN_LENGTH);
        assertFalse(matcher.matches(pattern, "a".repeat(WildcardMatcher.MAX_PATTERN_LENGTH)));
        assertFalse(matcher.exceededBudget());
    }

    @Test
    public void starMatchesLongTextWithinTheTextCap() {
        WildcardMatcher matcher = new WildcardMatcher();
        assertTrue(matcher.matches("*", "x".repeat(10_000)));
        assertFalse(matcher.exceededBudget());
        assertTrue(matcher.matches("*suffix", "x".repeat(9_994) + "suffix"));
        assertFalse(matcher.exceededBudget());
    }

    @Test
    public void budgetExceededOnPathologicalBacktracking() {
        WildcardMatcher matcher = new WildcardMatcher();
        String text = "b".repeat(WildcardMatcher.MAX_STEPS + 100);
        assertFalse(matcher.matches("*a*b", text));
        assertTrue(matcher.exceededBudget());
    }

    @Test
    public void normalMatchDoesNotExceedBudget() {
        WildcardMatcher matcher = new WildcardMatcher();
        String text = "b".repeat(200);
        assertTrue(matcher.matches("*b", text));
        assertFalse(matcher.exceededBudget());
    }
}
