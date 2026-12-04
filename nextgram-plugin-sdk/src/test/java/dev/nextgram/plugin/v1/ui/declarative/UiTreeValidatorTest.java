package dev.nextgram.plugin.v1.ui.declarative;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class UiTreeValidatorTest {

    @Test
    public void acceptsCommonTree() {
        UiTreeValidator.Result result = UiTreeValidator.validate(
                UiNode.column(
                        UiNode.text("Hello"),
                        UiNode.button("Open", "open"),
                        UiNode.spacer(),
                        UiNode.divider()));
        assertTrue(result.valid());
        assertEquals(5, result.nodeCount());
    }

    @Test
    public void rejectsUnknownNodeType() {
        assertFalse(UiTreeValidator.validate(UiNode.builder().type("webview").build()).valid());
    }

    @Test
    public void rejectsTooManyNodes() {
        List<UiNode> children = new ArrayList<>();
        for (int index = 0; index < UiTreeValidator.MAX_NODES + 1; index++) {
            children.add(UiNode.text("x"));
        }
        UiTreeValidator.Result result = UiTreeValidator.validate(
                UiNode.builder().type("column").children(children).build());
        assertFalse(result.valid());
    }

    @Test
    public void rejectsTooDeepTree() {
        UiNode node = UiNode.text("leaf");
        for (int index = 0; index < UiTreeValidator.MAX_DEPTH + 1; index++) {
            node = UiNode.column(node);
        }
        assertFalse(UiTreeValidator.validate(node).valid());
    }

    @Test
    public void rejectsOversizedString() {
        StringBuilder text = new StringBuilder();
        for (int index = 0; index < UiTreeValidator.MAX_STRING_LENGTH + 1; index++) {
            text.append('a');
        }
        assertFalse(UiTreeValidator.validate(UiNode.text(text.toString())).valid());
    }

    @Test
    public void rejectsButtonWithoutAction() {
        assertFalse(UiTreeValidator.validate(UiNode.button("Open")).valid());
    }

    @Test
    public void rejectsCanvasOverOpLimit() {
        List<CanvasOp> ops = new ArrayList<>();
        for (int index = 0; index < UiTreeValidator.MAX_CANVAS_OPS + 1; index++) {
            ops.add(CanvasOp.rect(0, 0, 1, 1, "#000000"));
        }
        UiTreeValidator.Result result = UiTreeValidator.validate(
                UiNode.builder().type("canvas").ops(ops).build());
        assertFalse(result.valid());
    }
}
