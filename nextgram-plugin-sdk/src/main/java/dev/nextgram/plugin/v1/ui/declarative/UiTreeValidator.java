/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.ui.declarative;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Host-side validation of a declarative tree before it is attached to a window.
 * Limits are part of the public contract.
 */
public final class UiTreeValidator {

    public static final int MAX_NODES = 10_000;
    public static final int MAX_DEPTH = 64;
    public static final int MAX_STRING_LENGTH = 10_000;
    public static final int MAX_CANVAS_OPS = 10_000;
    public static final long MAX_SERIALIZED_BYTES = 2L * 1024 * 1024;
    public static final double MAX_BACKDROP_BLUR_DP = 100;

    private static final Set<String> TYPES = new LinkedHashSet<>(Arrays.asList(
            "column", "row", "stack", "scroll", "list", "grid", "text", "richText",
            "image", "icon", "button", "iconButton", "settingsPage", "section",
            "textField", "numberField", "switch", "slider",
            "select", "checkbox", "spacer", "divider", "card", "avatar", "badge",
            "progress", "canvas"
    ));

    private UiTreeValidator() {
    }

    public static Result validate(UiNode root) {
        if (root == null) {
            return Result.failure("Root node is required");
        }
        Counter counter = new Counter();
        String error = visit(root, 0, counter);
        if (error != null) {
            return Result.failure(error);
        }
        if (counter.nodes > MAX_NODES) {
            return Result.failure("Tree exceeds " + MAX_NODES + " nodes");
        }
        return Result.success(counter.nodes);
    }

    private static String visit(UiNode node, int depth, Counter counter) {
        if (node == null) {
            return "Null child node";
        }
        if (depth > MAX_DEPTH) {
            return "Tree exceeds depth " + MAX_DEPTH;
        }
        if (node.type() == null || !TYPES.contains(node.type())) {
            return "Unknown node type: " + node.type();
        }
        counter.nodes++;
        if (counter.nodes > MAX_NODES) {
            return "Tree exceeds " + MAX_NODES + " nodes";
        }
        String textError = checkStrings(node);
        if (textError != null) {
            return textError;
        }
        String shapeError = checkShape(node);
        if (shapeError != null) {
            return shapeError;
        }
        String effectError = checkEffects(node);
        if (effectError != null) {
            return effectError;
        }
        for (UiNode child : node.children()) {
            String error = visit(child, depth + 1, counter);
            if (error != null) {
                return error;
            }
        }
        for (UiNode item : node.items()) {
            String error = visit(item, depth + 1, counter);
            if (error != null) {
                return error;
            }
        }
        return null;
    }

    private static String checkStrings(UiNode node) {
        if (tooLong(node.text()) || tooLong(node.subtitle()) || tooLong(node.src()) || tooLong(node.name())
                || tooLong(node.value()) || tooLong(node.placeholder())
                || tooLong(node.action()) || tooLong(node.onLongPress())
                || tooLong(node.onSwipe()) || tooLong(node.onDoubleTap())
                || tooLong(node.onTouch())) {
            return "String exceeds " + MAX_STRING_LENGTH + " characters";
        }
        if (node.icon() != null && (tooLong(node.icon().hostName()) || tooLong(node.icon().assetPath()))) {
            return "Icon reference exceeds " + MAX_STRING_LENGTH + " characters";
        }
        if (node.spans() != null) {
            if (node.spans().size() > MAX_NODES) {
                return "Too many text spans";
            }
            for (TextSpan span : node.spans()) {
                if (span != null && tooLong(span.text())) {
                    return "Text span exceeds " + MAX_STRING_LENGTH + " characters";
                }
            }
        }
        return null;
    }

    private static String checkShape(UiNode node) {
        String type = node.type();
        if ("settingsPage".equals(type) && (node.key().trim().isEmpty() || node.text().trim().isEmpty()
                || tooLong(node.key()))) {
            return "Settings page requires a key and title";
        }
        if ("button".equals(type) || "iconButton".equals(type)) {
            if (node.action() == null || node.action().isEmpty()) {
                return "Interactive " + type + " requires an action id";
            }
        }
        if ("list".equals(type) && node.items().isEmpty()) {
            return "List requires at least one item";
        }
        if ("grid".equals(type) && (node.columns() == null || node.columns() <= 0)) {
            return "Grid requires a positive column count";
        }
        if ("canvas".equals(type) && node.ops().size() > MAX_CANVAS_OPS) {
            return "Canvas exceeds " + MAX_CANVAS_OPS + " operations";
        }
        if (node.a11y() != null) {
            if (tooLong(node.a11y().label()) || tooLong(node.a11y().hint())) {
                return "Accessibility label exceeds " + MAX_STRING_LENGTH + " characters";
            }
        }
        Style style = node.style();
        if (style != null) {
            if (tooLong(style.scrim())) {
                return "Scrim color exceeds " + MAX_STRING_LENGTH + " characters";
            }
        }
        return null;
    }

    private static String checkEffects(UiNode node) {
        String enterError = checkAnimation(node.enter(), "enter");
        if (enterError != null) {
            return enterError;
        }
        String animateError = checkAnimation(node.animate(), "animate");
        if (animateError != null) {
            return animateError;
        }
        PressFeedback press = node.press();
        if (press != null) {
            if (press.scale() < PressFeedback.MIN_SCALE || press.scale() > PressFeedback.MAX_SCALE) {
                return "Press scale must be between "
                        + PressFeedback.MIN_SCALE + " and " + PressFeedback.MAX_SCALE;
            }
            if (press.alpha() < PressFeedback.MIN_ALPHA || press.alpha() > PressFeedback.MAX_ALPHA) {
                return "Press alpha must be between "
                        + PressFeedback.MIN_ALPHA + " and " + PressFeedback.MAX_ALPHA;
            }
            if (press.durationMs() < 0 || press.durationMs() > PressFeedback.MAX_DURATION_MS) {
                return "Press duration must be between 0 and "
                        + PressFeedback.MAX_DURATION_MS + " ms";
            }
        }
        Style style = node.style();
        if (style != null) {
            if (style.backdropBlur() != null
                    && (style.backdropBlur() < 0 || style.backdropBlur() > MAX_BACKDROP_BLUR_DP)) {
                return "Backdrop blur must be between 0 and " + MAX_BACKDROP_BLUR_DP + " dp";
            }
            if (style.dim() != null && (style.dim() < 0 || style.dim() > 1)) {
                return "Dim must be between 0 and 1";
            }
        }
        return null;
    }

    private static String checkAnimation(NodeAnimation animation, String property) {
        if (animation == null) {
            return null;
        }
        if (animation.effect() == null || animation.direction() == null
                || animation.easing() == null) {
            return property + " animation has an invalid effect, direction or easing";
        }
        if (animation.durationMs() < 0 || animation.durationMs() > NodeAnimation.MAX_DURATION_MS) {
            return property + " duration must be between 0 and "
                    + NodeAnimation.MAX_DURATION_MS + " ms";
        }
        if (animation.delayMs() < 0 || animation.delayMs() > NodeAnimation.MAX_DELAY_MS) {
            return property + " delay must be between 0 and "
                    + NodeAnimation.MAX_DELAY_MS + " ms";
        }
        if (animation.distanceDp() < 0 || animation.distanceDp() > NodeAnimation.MAX_DISTANCE_DP) {
            return property + " distance must be between 0 and "
                    + NodeAnimation.MAX_DISTANCE_DP + " dp";
        }
        if (animation.scale() < NodeAnimation.MIN_SCALE
                || animation.scale() > NodeAnimation.MAX_SCALE) {
            return property + " scale must be between "
                    + NodeAnimation.MIN_SCALE + " and " + NodeAnimation.MAX_SCALE;
        }
        if (animation.repeat() < 0 || animation.repeat() > NodeAnimation.MAX_REPEAT) {
            return property + " repeat must be between 0 and " + NodeAnimation.MAX_REPEAT;
        }
        return null;
    }

    private static boolean tooLong(String value) {
        return value != null && value.length() > MAX_STRING_LENGTH;
    }

    private static final class Counter {
        private int nodes;
    }

    public static final class Result {
        private final boolean valid;
        private final String error;
        private final int nodeCount;

        private Result(boolean valid, String error, int nodeCount) {
            this.valid = valid;
            this.error = error;
            this.nodeCount = nodeCount;
        }

        static Result success(int nodeCount) {
            return new Result(true, null, nodeCount);
        }

        static Result failure(String error) {
            return new Result(false, error, 0);
        }

        public boolean valid() {
            return valid;
        }

        public String error() {
            return error;
        }

        public int nodeCount() {
            return nodeCount;
        }
    }
}
