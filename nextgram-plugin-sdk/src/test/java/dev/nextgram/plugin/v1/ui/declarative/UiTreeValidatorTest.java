/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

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

    @Test
    public void acceptsEffectProperties() {
        UiNode node = UiNode.builder()
                .type("card")
                .key("demo")
                .action("open")
                .onSwipe("dismiss")
                .onDoubleTap("like")
                .onTouch("track")
                .enter(NodeAnimation.builder()
                        .effect(NodeAnimation.Effect.SLIDE)
                        .direction(NodeAnimation.Direction.UP)
                        .durationMs(240)
                        .distanceDp(32)
                        .build())
                .animate(NodeAnimation.builder()
                        .effect(NodeAnimation.Effect.SCALE)
                        .scale(1.06)
                        .repeat(2)
                        .build())
                .press(PressFeedback.builder().scale(0.97).alpha(0.9).durationMs(90).build())
                .haptic(HapticEffect.TAP)
                .longPressHaptic(HapticEffect.SUCCESS)
                .style(Style.builder()
                        .backdropBlur(24)
                        .scrim("#33000000")
                        .dim(0.2)
                        .build())
                .build();
        UiTreeValidator.Result result = UiTreeValidator.validate(node);
        assertTrue(result.valid());
        assertEquals(1, result.nodeCount());
    }

    @Test
    public void rejectsAnimationOverLimits() {
        assertFalse(UiTreeValidator.validate(effectNode(NodeAnimation.builder()
                .durationMs(NodeAnimation.MAX_DURATION_MS + 1).build())).valid());
        assertFalse(UiTreeValidator.validate(effectNode(NodeAnimation.builder()
                .delayMs(NodeAnimation.MAX_DELAY_MS + 1).build())).valid());
        assertFalse(UiTreeValidator.validate(effectNode(NodeAnimation.builder()
                .distanceDp(NodeAnimation.MAX_DISTANCE_DP + 1).build())).valid());
        assertFalse(UiTreeValidator.validate(effectNode(NodeAnimation.builder()
                .scale(NodeAnimation.MAX_SCALE + 1).build())).valid());
        assertFalse(UiTreeValidator.validate(effectNode(NodeAnimation.builder()
                .repeat(NodeAnimation.MAX_REPEAT + 1).build())).valid());
    }

    @Test
    public void rejectsInvalidPressFeedback() {
        assertFalse(UiTreeValidator.validate(UiNode.builder()
                .type("card")
                .press(PressFeedback.builder().scale(0.4).build())
                .build()).valid());
        assertFalse(UiTreeValidator.validate(UiNode.builder()
                .type("card")
                .press(PressFeedback.builder().alpha(0.1).build())
                .build()).valid());
        assertFalse(UiTreeValidator.validate(UiNode.builder()
                .type("card")
                .press(PressFeedback.builder()
                        .durationMs(PressFeedback.MAX_DURATION_MS + 1).build())
                .build()).valid());
    }

    @Test
    public void rejectsInvalidBackdropSettings() {
        assertFalse(UiTreeValidator.validate(UiNode.builder()
                .type("card")
                .style(Style.builder()
                        .backdropBlur(UiTreeValidator.MAX_BACKDROP_BLUR_DP + 1).build())
                .build()).valid());
        assertFalse(UiTreeValidator.validate(UiNode.builder()
                .type("card")
                .style(Style.builder().backdropBlur(-1).build())
                .build()).valid());
        assertFalse(UiTreeValidator.validate(UiNode.builder()
                .type("card")
                .style(Style.builder().dim(1.5).build())
                .build()).valid());
    }

    @Test
    public void rejectsOversizedTouchAction() {
        StringBuilder action = new StringBuilder();
        for (int index = 0; index < UiTreeValidator.MAX_STRING_LENGTH + 1; index++) {
            action.append('a');
        }
        assertFalse(UiTreeValidator.validate(UiNode.builder()
                .type("card")
                .onTouch(action.toString())
                .build()).valid());
    }

    private static UiNode effectNode(NodeAnimation animation) {
        return UiNode.builder().type("card").enter(animation).build();
    }
}
