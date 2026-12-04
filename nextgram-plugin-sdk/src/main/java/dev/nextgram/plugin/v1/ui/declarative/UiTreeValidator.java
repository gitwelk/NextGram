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

    private static final Set<String> TYPES = new LinkedHashSet<>(Arrays.asList(
            "column", "row", "stack", "scroll", "list", "grid", "text", "richText",
            "image", "icon", "button", "iconButton", "textField", "switch", "slider",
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
        if (tooLong(node.text()) || tooLong(node.src()) || tooLong(node.name())
                || tooLong(node.value()) || tooLong(node.placeholder())) {
            return "String exceeds " + MAX_STRING_LENGTH + " characters";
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
