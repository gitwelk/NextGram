package dev.nextgram.plugin.script;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import dev.nextgram.plugin.v1.ui.IconRef;
import dev.nextgram.plugin.v1.ui.declarative.A11y;
import dev.nextgram.plugin.v1.ui.declarative.Align;
import dev.nextgram.plugin.v1.ui.declarative.Border;
import dev.nextgram.plugin.v1.ui.declarative.CanvasOp;
import dev.nextgram.plugin.v1.ui.declarative.Dimension;
import dev.nextgram.plugin.v1.ui.declarative.FontWeight;
import dev.nextgram.plugin.v1.ui.declarative.HapticEffect;
import dev.nextgram.plugin.v1.ui.declarative.Insets;
import dev.nextgram.plugin.v1.ui.declarative.Justify;
import dev.nextgram.plugin.v1.ui.declarative.NodeAnimation;
import dev.nextgram.plugin.v1.ui.declarative.PressFeedback;
import dev.nextgram.plugin.v1.ui.declarative.Role;
import dev.nextgram.plugin.v1.ui.declarative.SelectOption;
import dev.nextgram.plugin.v1.ui.declarative.Style;
import dev.nextgram.plugin.v1.ui.declarative.TextAlign;
import dev.nextgram.plugin.v1.ui.declarative.TextSpan;
import dev.nextgram.plugin.v1.ui.declarative.UiNode;
import dev.nextgram.plugin.v1.ui.declarative.Visibility;

final class ScriptUiTreeParser {

    private ScriptUiTreeParser() {
    }

    static UiNode parse(String json) throws JSONException {
        if (ScriptUiLimits.treeTooLarge(json)) {
            throw new JSONException("UI tree exceeds " + ScriptUiLimits.MAX_TREE_BYTES + " bytes");
        }
        if (ScriptUiLimits.nestingTooDeep(json, ScriptUiLimits.MAX_JSON_NESTING)) {
            throw new JSONException("UI tree exceeds depth " + ScriptUiLimits.MAX_DEPTH);
        }
        return node(new JSONObject(json), 0, new Counter());
    }

    private static UiNode node(JSONObject object, int depth, Counter counter) throws JSONException {
        if (depth > ScriptUiLimits.MAX_DEPTH) {
            throw new JSONException("UI tree exceeds depth " + ScriptUiLimits.MAX_DEPTH);
        }
        if (++counter.nodes > ScriptUiLimits.MAX_NODES) {
            throw new JSONException("UI tree exceeds " + ScriptUiLimits.MAX_NODES + " nodes");
        }
        UiNode.Builder builder = UiNode.builder()
                .type(object.getString("type"))
                .key(optional(object, "key"))
                .text(object.optString("text", object.optString("label", "")))
                .subtitle(optional(object, "subtitle"))
                .src(optional(object, "src"))
                .name(optional(object, "name"))
                .icon(icon(object.opt("icon")))
                .value(optional(object, "value"))
                .placeholder(optional(object, "placeholder"))
                .multiline(object.optBoolean("multiline", false))
                .action(action(object))
                .onLongPress(optional(object, "onLongPress"))
                .onSwipe(optional(object, "onSwipe"))
                .onDoubleTap(optional(object, "onDoubleTap"))
                .onTouch(optional(object, "onTouch"))
                .testId(optional(object, "testId"));
        if (object.has("style")) {
            builder.style(style(object.getJSONObject("style")));
        }
        if (object.has("a11y")) {
            builder.a11y(a11y(object.getJSONObject("a11y")));
        }
        if (object.has("children")) {
            builder.children(nodes(object.getJSONArray("children"), depth + 1, counter));
        }
        if (object.has("items")) {
            builder.items(nodes(object.getJSONArray("items"), depth + 1, counter));
        }
        if (object.has("spans")) {
            builder.spans(spans(object.getJSONArray("spans")));
        }
        if (object.has("options")) {
            builder.options(options(object.getJSONArray("options")));
        }
        if (object.has("ops")) {
            builder.ops(canvasOps(object.getJSONArray("ops")));
        }
        if (object.has("value") && object.get("value") instanceof Boolean) {
            builder.booleanValue(object.getBoolean("value"));
        }
        if (object.has("booleanValue")) {
            builder.booleanValue(object.getBoolean("booleanValue"));
        }
        if (object.has("numericValue")) {
            builder.numericValue(object.getDouble("numericValue"));
        } else if (object.opt("value") instanceof Number) {
            builder.numericValue(object.getDouble("value"));
        }
        if (object.has("min")) {
            builder.min(object.getDouble("min"));
        }
        if (object.has("max")) {
            builder.max(object.getDouble("max"));
        }
        if (object.has("columns")) {
            builder.columns(object.getInt("columns"));
        }
        if (object.has("itemHeight")) {
            builder.itemHeight(object.getInt("itemHeight"));
        }
        if (object.has("enter")) {
            builder.enter(animation(object.getJSONObject("enter")));
        }
        if (object.has("animate")) {
            builder.animate(animation(object.getJSONObject("animate")));
        }
        if (object.has("press")) {
            builder.press(press(object.getJSONObject("press")));
        }
        if (object.has("haptic")) {
            builder.haptic(HapticEffect.valueOf(enumName(object.optString("haptic"))));
        }
        if (object.has("longPressHaptic")) {
            builder.longPressHaptic(
                    HapticEffect.valueOf(enumName(object.optString("longPressHaptic"))));
        }
        return builder.build();
    }

    private static IconRef icon(Object value) throws JSONException {
        if (value instanceof String) {
            return IconRef.host((String) value);
        }
        if (value instanceof JSONObject) {
            JSONObject icon = (JSONObject) value;
            switch (icon.getString("type")) {
                case "host":
                    return IconRef.host(icon.getString("name"));
                case "asset":
                    return IconRef.asset(icon.getString("path"));
                default:
                    throw new JSONException("Unknown icon type");
            }
        }
        return null;
    }

    private static NodeAnimation animation(JSONObject object) {
        NodeAnimation.Builder builder = NodeAnimation.builder();
        if (object.has("effect")) {
            builder.effect(NodeAnimation.Effect.valueOf(enumName(object.optString("effect"))));
        }
        if (object.has("duration")) {
            builder.durationMs(object.optInt("duration"));
        }
        if (object.has("delay")) {
            builder.delayMs(object.optInt("delay"));
        }
        if (object.has("distance")) {
            builder.distanceDp(object.optDouble("distance"));
        }
        if (object.has("scale")) {
            builder.scale(object.optDouble("scale"));
        }
        if (object.has("direction")) {
            builder.direction(NodeAnimation.Direction.valueOf(
                    enumName(object.optString("direction"))));
        }
        if (object.has("repeat")) {
            builder.repeat(object.optInt("repeat"));
        }
        if (object.has("easing")) {
            builder.easing(NodeAnimation.Easing.valueOf(enumName(object.optString("easing"))));
        }
        return builder.build();
    }

    private static PressFeedback press(JSONObject object) {
        PressFeedback.Builder builder = PressFeedback.builder();
        if (object.has("scale")) {
            builder.scale(object.optDouble("scale"));
        }
        if (object.has("alpha")) {
            builder.alpha(object.optDouble("alpha"));
        }
        if (object.has("duration")) {
            builder.durationMs(object.optInt("duration"));
        }
        return builder.build();
    }

    private static List<UiNode> nodes(JSONArray array, int depth, Counter counter) throws JSONException {
        List<UiNode> nodes = new ArrayList<>(array.length());
        for (int index = 0; index < array.length(); index++) {
            nodes.add(node(array.getJSONObject(index), depth, counter));
        }
        return nodes;
    }

    private static List<TextSpan> spans(JSONArray array) throws JSONException {
        List<TextSpan> spans = new ArrayList<>(array.length());
        for (int index = 0; index < array.length(); index++) {
            JSONObject object = array.getJSONObject(index);
            spans.add(new TextSpan(
                    optional(object, "text"),
                    object.optBoolean("bold", false),
                    object.optBoolean("italic", false),
                    object.optBoolean("mono", false),
                    optional(object, "color"),
                    optional(object, "onPress")));
        }
        return spans;
    }

    private static List<SelectOption> options(JSONArray array) throws JSONException {
        List<SelectOption> options = new ArrayList<>(array.length());
        for (int index = 0; index < array.length(); index++) {
            JSONObject object = array.getJSONObject(index);
            options.add(new SelectOption(optional(object, "value"), optional(object, "label")));
        }
        return options;
    }

    private static Style style(JSONObject object) {
        Style.Builder builder = Style.builder();
        if (object.has("width")) {
            builder.width(dimension(object.opt("width")));
        }
        if (object.has("height")) {
            builder.height(dimension(object.opt("height")));
        }
        if (object.has("minWidth")) {
            builder.minWidth(object.optDouble("minWidth"));
        }
        if (object.has("minHeight")) {
            builder.minHeight(object.optDouble("minHeight"));
        }
        if (object.has("maxWidth")) {
            builder.maxWidth(object.optDouble("maxWidth"));
        }
        if (object.has("maxHeight")) {
            builder.maxHeight(object.optDouble("maxHeight"));
        }
        if (object.has("padding")) {
            builder.padding(insets(object.opt("padding")));
        }
        if (object.has("margin")) {
            builder.margin(insets(object.opt("margin")));
        }
        if (object.has("gap")) {
            builder.gap(object.optDouble("gap"));
        }
        if (object.has("flex")) {
            builder.flex(object.optDouble("flex"));
        }
        if (object.has("align")) {
            builder.align(Align.valueOf(enumName(object.optString("align"))));
        }
        if (object.has("justify")) {
            builder.justify(Justify.valueOf(enumName(object.optString("justify"))));
        }
        if (object.has("background")) {
            builder.background(object.optString("background"));
        }
        if (object.has("color")) {
            builder.color(object.optString("color"));
        }
        if (object.has("border")) {
            JSONObject border = object.optJSONObject("border");
            if (border != null) {
                builder.border(new Border(
                        border.optDouble("width"),
                        optional(border, "color"),
                        border.optDouble("radius")));
            }
        }
        if (object.has("radius")) {
            builder.radius(object.optDouble("radius"));
        }
        if (object.has("fontSize")) {
            builder.fontSize(object.optDouble("fontSize"));
        }
        if (object.has("fontWeight")) {
            builder.fontWeight(FontWeight.valueOf(enumName(object.optString("fontWeight"))));
        }
        if (object.has("fontFamily")) {
            builder.fontFamily(object.optString("fontFamily"));
        }
        if (object.has("textAlign")) {
            builder.textAlign(TextAlign.valueOf(enumName(object.optString("textAlign"))));
        }
        if (object.has("opacity")) {
            builder.opacity(object.optDouble("opacity"));
        }
        if (object.has("elevation")) {
            builder.elevation(object.optDouble("elevation"));
        }
        if (object.has("visibility")) {
            builder.visibility(Visibility.valueOf(enumName(object.optString("visibility"))));
        }
        if (object.has("backdropBlur")) {
            builder.backdropBlur(object.optDouble("backdropBlur"));
        }
        if (object.has("scrim")) {
            builder.scrim(object.optString("scrim"));
        }
        if (object.has("dim")) {
            builder.dim(object.optDouble("dim"));
        }
        return builder.build();
    }

    private static A11y a11y(JSONObject object) {
        A11y.Builder builder = A11y.builder();
        if (object.has("role")) {
            builder.role(Role.valueOf(enumName(object.optString("role"))));
        }
        if (object.has("label")) {
            builder.label(object.optString("label"));
        }
        if (object.has("hint")) {
            builder.hint(object.optString("hint"));
        }
        if (object.has("stateDescription")) {
            builder.stateDescription(object.optString("stateDescription"));
        }
        if (object.has("focusable")) {
            builder.focusable(object.optBoolean("focusable"));
        }
        if (object.has("focusOrder")) {
            builder.focusOrder(object.optInt("focusOrder"));
        }
        return builder.build();
    }

    private static List<CanvasOp> canvasOps(JSONArray array) throws JSONException {
        if (ScriptUiLimits.canvasOpsTooLarge(array.length())) {
            throw new JSONException(ScriptUiLimits.canvasOpsError());
        }
        List<CanvasOp> ops = new ArrayList<>(array.length());
        for (int index = 0; index < array.length(); index++) {
            ops.add(canvasOp(array.getJSONObject(index)));
        }
        return ops;
    }

    private static CanvasOp canvasOp(JSONObject object) throws JSONException {
        String op = object.getString("op");
        switch (op) {
            case "save":
                return CanvasOp.save();
            case "restore":
                return CanvasOp.restore();
            case "translate":
                return CanvasOp.translate(object.getDouble("x"), object.getDouble("y"));
            case "rotate":
                return CanvasOp.rotate(object.getDouble("degrees"));
            case "scale":
                return CanvasOp.scale(object.getDouble("x"), object.getDouble("y"));
            case "alpha":
                return CanvasOp.alpha(object.getDouble("value"));
            case "rect":
                return CanvasOp.rect(
                        object.getDouble("x"), object.getDouble("y"),
                        object.getDouble("w"), object.getDouble("h"),
                        optional(object, "color"), object.optDouble("radius", 0));
            case "circle":
                return CanvasOp.circle(
                        object.getDouble("x"), object.getDouble("y"),
                        object.getDouble("r"), optional(object, "color"));
            case "line":
                return CanvasOp.line(
                        object.getDouble("x1"), object.getDouble("y1"),
                        object.getDouble("x2"), object.getDouble("y2"),
                        optional(object, "color"), object.optDouble("width", 1));
            case "path":
                return CanvasOp.path(
                        object.optString("d"), optional(object, "color"),
                        object.optDouble("width", 1), object.optBoolean("fill", false));
            case "text":
                return CanvasOp.text(
                        optional(object, "text"),
                        object.getDouble("x"), object.getDouble("y"),
                        object.getDouble("size"), optional(object, "color"),
                        object.has("align") ? TextAlign.valueOf(enumName(object.getString("align"))) : TextAlign.START);
            case "image":
                return CanvasOp.image(
                        optional(object, "src"),
                        object.getDouble("x"), object.getDouble("y"),
                        object.getDouble("w"), object.getDouble("h"));
            case "clip":
                return object.has("radius")
                        ? CanvasOp.clip(object.getDouble("x"), object.getDouble("y"),
                        object.getDouble("w"), object.getDouble("h"), object.getDouble("radius"))
                        : CanvasOp.clip(object.getDouble("x"), object.getDouble("y"),
                        object.getDouble("w"), object.getDouble("h"));
            default:
                throw new JSONException("Unknown canvas operation: " + op);
        }
    }

    private static Dimension dimension(Object value) {
        if (value instanceof String) {
            if ("match".equals(value)) {
                return Dimension.match();
            }
            if ("wrap".equals(value)) {
                return Dimension.wrap();
            }
        }
        return Dimension.ofDp(value instanceof Number ? ((Number) value).doubleValue() : 0);
    }

    private static Insets insets(Object value) {
        if (value instanceof Number) {
            return Insets.all(((Number) value).doubleValue());
        }
        if (value instanceof JSONObject) {
            JSONObject object = (JSONObject) value;
            return Insets.builder()
                    .top(object.optDouble("top"))
                    .right(object.optDouble("right"))
                    .bottom(object.optDouble("bottom"))
                    .left(object.optDouble("left"))
                    .start(object.optDouble("start"))
                    .end(object.optDouble("end"))
                    .build();
        }
        return Insets.all(0);
    }

    private static String optional(JSONObject object, String name) {
        String value = object.optString(name, null);
        return value == null || "null".equals(value) ? null : value;
    }

    private static String action(JSONObject object) {
        if ("canvas".equals(object.optString("type"))) {
            String gesture = optional(object, "onGesture");
            if (gesture != null) {
                return gesture;
            }
        }
        return optional(object, "onPress");
    }

    private static String enumName(String value) {
        StringBuilder name = new StringBuilder(value.length() + 4);
        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            if (character == '-' || character == '_') {
                name.append('_');
                continue;
            }
            if (Character.isUpperCase(character) && index > 0
                    && (Character.isLowerCase(value.charAt(index - 1))
                    || Character.isDigit(value.charAt(index - 1)))) {
                name.append('_');
            }
            name.append(Character.toUpperCase(character));
        }
        return name.toString();
    }

    private static final class Counter {
        private int nodes;
    }
}
