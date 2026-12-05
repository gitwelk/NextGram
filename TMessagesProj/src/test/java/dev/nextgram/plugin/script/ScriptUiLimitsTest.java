package dev.nextgram.plugin.script;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import dev.nextgram.plugin.v1.ui.declarative.UiTreeValidator;

public class ScriptUiLimitsTest {

    @Test
    public void limitsMatchTheHostValidatorAndTheCliContract() {
        assertEquals(10_000, ScriptUiLimits.MAX_NODES);
        assertEquals(64, ScriptUiLimits.MAX_DEPTH);
        assertEquals(10_000, ScriptUiLimits.MAX_CANVAS_OPS);
        assertEquals(10_000, ScriptUiLimits.MAX_STRING_LENGTH);
        assertEquals(UiTreeValidator.MAX_NODES, ScriptUiLimits.MAX_NODES);
        assertEquals(UiTreeValidator.MAX_DEPTH, ScriptUiLimits.MAX_DEPTH);
        assertEquals(UiTreeValidator.MAX_CANVAS_OPS, ScriptUiLimits.MAX_CANVAS_OPS);
        assertEquals(2L * 1024 * 1024, ScriptUiLimits.MAX_TREE_BYTES);
        assertTrue(ScriptUiLimits.MAX_JSON_NESTING > 2 * ScriptUiLimits.MAX_DEPTH);
    }

    @Test
    public void canvasOperationBoundMatchesTheCliContract() {
        assertEquals(10_000, ScriptUiLimits.MAX_CANVAS_OPS);
        assertFalse(ScriptUiLimits.canvasOpsTooLarge(10_000));
        assertTrue(ScriptUiLimits.canvasOpsTooLarge(10_001));
        assertEquals("Canvas exceeds 10000 operations", ScriptUiLimits.canvasOpsError());
    }

    @Test
    public void treeByteLimitIsInclusive() {
        String exact = repeat('a', (int) ScriptUiLimits.MAX_TREE_BYTES);
        String over = repeat('a', (int) ScriptUiLimits.MAX_TREE_BYTES + 1);

        assertFalse(ScriptUiLimits.treeTooLarge(exact));
        assertTrue(ScriptUiLimits.treeTooLarge(over));
        assertFalse(ScriptUiLimits.treeTooLarge(null));
    }

    @Test
    public void nestingAtTheLimitIsAccepted() {
        String within = nested(ScriptUiLimits.MAX_DEPTH);
        String over = nested(ScriptUiLimits.MAX_DEPTH + 1);

        assertFalse(ScriptUiLimits.nestingTooDeep(within, ScriptUiLimits.MAX_DEPTH));
        assertTrue(ScriptUiLimits.nestingTooDeep(over, ScriptUiLimits.MAX_DEPTH));
    }

    @Test
    public void bracesInsideStringsDoNotCount() {
        assertFalse(ScriptUiLimits.nestingTooDeep(
                "{\"text\":\"[[[[[[[[[[\"}", ScriptUiLimits.MAX_DEPTH));
        assertFalse(ScriptUiLimits.nestingTooDeep(
                "{\"text\":\"\\\"{{{\\\"\"}", ScriptUiLimits.MAX_DEPTH));
    }

    private static String nested(int depth) {
        StringBuilder builder = new StringBuilder(depth * 2);
        for (int index = 0; index < depth; index++) {
            builder.append('{');
        }
        for (int index = 0; index < depth; index++) {
            builder.append('}');
        }
        return builder.toString();
    }

    private static String repeat(char character, int count) {
        StringBuilder builder = new StringBuilder(count);
        for (int index = 0; index < count; index++) {
            builder.append(character);
        }
        return builder.toString();
    }
}
