/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.ui.declarative;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import dev.nextgram.plugin.v1.ui.IconRef;

public final class UiNode {

    private final String type;
    private final String key;
    private final Style style;
    private final A11y a11y;
    private final List<UiNode> children;
    private final List<UiNode> items;
    private final List<TextSpan> spans;
    private final List<SelectOption> options;
    private final List<CanvasOp> ops;
    private final String text;
    private final String subtitle;
    private final String src;
    private final String name;
    private final IconRef icon;
    private final String value;
    private final String placeholder;
    private final boolean multiline;
    private final String action;
    private final String onLongPress;
    private final String onSwipe;
    private final String onDoubleTap;
    private final String onTouch;
    private final NodeAnimation enter;
    private final NodeAnimation animate;
    private final PressFeedback press;
    private final HapticEffect haptic;
    private final HapticEffect longPressHaptic;
    private final Double numericValue;
    private final Double min;
    private final Double max;
    private final Integer columns;
    private final Integer itemHeight;
    private final Boolean booleanValue;
    private final String testId;

    private UiNode(Builder builder) {
        this.type = builder.type != null ? builder.type : "";
        this.key = builder.key != null ? builder.key : "";
        this.style = builder.style;
        this.a11y = builder.a11y;
        this.children = immutableCopy(builder.children);
        this.items = immutableCopy(builder.items);
        this.spans = immutableCopy(builder.spans);
        this.options = immutableCopy(builder.options);
        this.ops = immutableCopy(builder.ops);
        this.text = builder.text != null ? builder.text : "";
        this.subtitle = builder.subtitle != null ? builder.subtitle : "";
        this.src = builder.src != null ? builder.src : "";
        this.name = builder.name != null ? builder.name : "";
        this.icon = builder.icon;
        this.value = builder.value != null ? builder.value : "";
        this.placeholder = builder.placeholder != null ? builder.placeholder : "";
        this.multiline = builder.multiline;
        this.action = builder.action != null ? builder.action : "";
        this.onLongPress = builder.onLongPress != null ? builder.onLongPress : "";
        this.onSwipe = builder.onSwipe != null ? builder.onSwipe : "";
        this.onDoubleTap = builder.onDoubleTap != null ? builder.onDoubleTap : "";
        this.onTouch = builder.onTouch != null ? builder.onTouch : "";
        this.enter = builder.enter;
        this.animate = builder.animate;
        this.press = builder.press;
        this.haptic = builder.haptic;
        this.longPressHaptic = builder.longPressHaptic;
        this.numericValue = builder.numericValue;
        this.min = builder.min;
        this.max = builder.max;
        this.columns = builder.columns;
        this.itemHeight = builder.itemHeight;
        this.booleanValue = builder.booleanValue;
        this.testId = builder.testId != null ? builder.testId : "";
    }

    public static Builder builder() {
        return new Builder();
    }

    public static UiNode column(UiNode... children) {
        return builder().type("column").children(children).build();
    }

    public static UiNode row(UiNode... children) {
        return builder().type("row").children(children).build();
    }

    public static UiNode stack(UiNode... children) {
        return builder().type("stack").children(children).build();
    }

    public static UiNode scroll(UiNode... children) {
        return builder().type("scroll").children(children).build();
    }

    public static UiNode list(UiNode... items) {
        return builder().type("list").items(items).build();
    }

    public static UiNode grid(int columns, UiNode... items) {
        return builder().type("grid").columns(columns).items(items).build();
    }

    public static UiNode text(String text) {
        return builder().type("text").text(text).build();
    }

    public static UiNode richText(TextSpan... spans) {
        return builder().type("richText").spans(spans).build();
    }

    public static UiNode image(String src) {
        return builder().type("image").src(src).build();
    }

    public static UiNode icon(String name) {
        return builder().type("icon").name(name).build();
    }

    public static UiNode button(String text) {
        return builder().type("button").text(text).build();
    }

    public static UiNode button(String text, String action) {
        return builder().type("button").text(text).action(action).build();
    }

    public static UiNode iconButton(String icon) {
        return builder().type("iconButton").name(icon).build();
    }

    public static UiNode iconButton(String icon, String action) {
        return builder().type("iconButton").name(icon).action(action).build();
    }

    public static UiNode textField(String value, String placeholder) {
        return builder().type("textField").value(value).placeholder(placeholder).build();
    }

    public static UiNode textField(String value, String placeholder, String action) {
        return builder().type("textField").value(value).placeholder(placeholder).action(action).build();
    }

    public static UiNode toggle(boolean value) {
        return builder().type("switch").booleanValue(value).build();
    }

    public static UiNode toggle(boolean value, String action) {
        return builder().type("switch").booleanValue(value).action(action).build();
    }

    public static UiNode slider(double value, double min, double max) {
        return builder().type("slider").numericValue(value).min(min).max(max).build();
    }

    public static UiNode slider(double value, double min, double max, String action) {
        return builder().type("slider").numericValue(value).min(min).max(max).action(action).build();
    }

    public static UiNode select(String value, SelectOption... options) {
        return builder().type("select").value(value).options(options).build();
    }

    public static UiNode select(String value, String action, SelectOption... options) {
        return builder().type("select").value(value).action(action).options(options).build();
    }

    public static UiNode checkbox(boolean value, String label) {
        return builder().type("checkbox").booleanValue(value).text(label).build();
    }

    public static UiNode checkbox(boolean value, String label, String action) {
        return builder().type("checkbox").booleanValue(value).text(label).action(action).build();
    }

    public static UiNode spacer() {
        return builder().type("spacer").build();
    }

    public static UiNode divider() {
        return builder().type("divider").build();
    }

    public static UiNode card(UiNode... children) {
        return builder().type("card").children(children).build();
    }

    public static UiNode avatar(String name, String src) {
        return builder().type("avatar").name(name).src(src).build();
    }

    public static UiNode badge(String text) {
        return builder().type("badge").text(text).build();
    }

    public static UiNode progress(double value) {
        return builder().type("progress").numericValue(value).build();
    }

    public static UiNode canvas(CanvasOp... ops) {
        return builder().type("canvas").ops(ops).build();
    }

    public String type() {
        return type;
    }

    public String key() {
        return key;
    }

    public Style style() {
        return style;
    }

    public A11y a11y() {
        return a11y;
    }

    public List<UiNode> children() {
        return children;
    }

    public List<UiNode> items() {
        return items;
    }

    public List<TextSpan> spans() {
        return spans;
    }

    public List<SelectOption> options() {
        return options;
    }

    public List<CanvasOp> ops() {
        return ops;
    }

    public String text() {
        return text;
    }

    public String subtitle() {
        return subtitle;
    }

    public String src() {
        return src;
    }

    public String name() {
        return name;
    }

    public IconRef icon() {
        return icon;
    }

    public String value() {
        return value;
    }

    public String placeholder() {
        return placeholder;
    }

    public boolean multiline() {
        return multiline;
    }

    public String action() {
        return action;
    }

    public String onLongPress() {
        return onLongPress;
    }

    public String onSwipe() {
        return onSwipe;
    }

    public String onDoubleTap() {
        return onDoubleTap;
    }

    public String onTouch() {
        return onTouch;
    }

    public NodeAnimation enter() {
        return enter;
    }

    public NodeAnimation animate() {
        return animate;
    }

    public PressFeedback press() {
        return press;
    }

    public HapticEffect haptic() {
        return haptic;
    }

    public HapticEffect longPressHaptic() {
        return longPressHaptic;
    }

    public Double numericValue() {
        return numericValue;
    }

    public Double min() {
        return min;
    }

    public Double max() {
        return max;
    }

    public Integer columns() {
        return columns;
    }

    public Integer itemHeight() {
        return itemHeight;
    }

    public Boolean booleanValue() {
        return booleanValue;
    }

    public String testId() {
        return testId;
    }

    private static <T> List<T> immutableCopy(List<T> source) {
        if (source == null || source.isEmpty()) {
            return Collections.emptyList();
        }
        return Collections.unmodifiableList(new ArrayList<>(source));
    }

    public static final class Builder {

        private String type;
        private String key;
        private Style style;
        private A11y a11y;
        private List<UiNode> children;
        private List<UiNode> items;
        private List<TextSpan> spans;
        private List<SelectOption> options;
        private List<CanvasOp> ops;
        private String text;
        private String subtitle;
        private String src;
        private String name;
        private IconRef icon;
        private String value;
        private String placeholder;
        private boolean multiline;
        private String action;
        private String onLongPress;
        private String onSwipe;
        private String onDoubleTap;
        private String onTouch;
        private NodeAnimation enter;
        private NodeAnimation animate;
        private PressFeedback press;
        private HapticEffect haptic;
        private HapticEffect longPressHaptic;
        private Double numericValue;
        private Double min;
        private Double max;
        private Integer columns;
        private Integer itemHeight;
        private Boolean booleanValue;
        private String testId;

        private Builder() {
        }

        public Builder type(String type) {
            this.type = type;
            return this;
        }

        public Builder key(String key) {
            this.key = key;
            return this;
        }

        public Builder style(Style style) {
            this.style = style;
            return this;
        }

        public Builder a11y(A11y a11y) {
            this.a11y = a11y;
            return this;
        }

        public Builder children(List<UiNode> children) {
            this.children = children;
            return this;
        }

        public Builder children(UiNode... children) {
            this.children = children != null ? List.of(children) : null;
            return this;
        }

        public Builder items(List<UiNode> items) {
            this.items = items;
            return this;
        }

        public Builder items(UiNode... items) {
            this.items = items != null ? List.of(items) : null;
            return this;
        }

        public Builder spans(List<TextSpan> spans) {
            this.spans = spans;
            return this;
        }

        public Builder spans(TextSpan... spans) {
            this.spans = spans != null ? List.of(spans) : null;
            return this;
        }

        public Builder options(List<SelectOption> options) {
            this.options = options;
            return this;
        }

        public Builder options(SelectOption... options) {
            this.options = options != null ? List.of(options) : null;
            return this;
        }

        public Builder ops(List<CanvasOp> ops) {
            this.ops = ops;
            return this;
        }

        public Builder ops(CanvasOp... ops) {
            this.ops = ops != null ? List.of(ops) : null;
            return this;
        }

        public Builder text(String text) {
            this.text = text;
            return this;
        }

        public Builder subtitle(String subtitle) {
            this.subtitle = subtitle;
            return this;
        }

        public Builder src(String src) {
            this.src = src;
            return this;
        }

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder icon(IconRef icon) {
            this.icon = icon;
            return this;
        }

        public Builder value(String value) {
            this.value = value;
            return this;
        }

        public Builder placeholder(String placeholder) {
            this.placeholder = placeholder;
            return this;
        }

        public Builder multiline(boolean multiline) {
            this.multiline = multiline;
            return this;
        }

        public Builder action(String action) {
            this.action = action;
            return this;
        }

        public Builder onLongPress(String onLongPress) {
            this.onLongPress = onLongPress;
            return this;
        }

        public Builder onSwipe(String onSwipe) {
            this.onSwipe = onSwipe;
            return this;
        }

        public Builder onDoubleTap(String onDoubleTap) {
            this.onDoubleTap = onDoubleTap;
            return this;
        }

        public Builder onTouch(String onTouch) {
            this.onTouch = onTouch;
            return this;
        }

        public Builder enter(NodeAnimation enter) {
            this.enter = enter;
            return this;
        }

        public Builder animate(NodeAnimation animate) {
            this.animate = animate;
            return this;
        }

        public Builder press(PressFeedback press) {
            this.press = press;
            return this;
        }

        public Builder haptic(HapticEffect haptic) {
            this.haptic = haptic;
            return this;
        }

        public Builder longPressHaptic(HapticEffect longPressHaptic) {
            this.longPressHaptic = longPressHaptic;
            return this;
        }

        public Builder numericValue(double numericValue) {
            this.numericValue = numericValue;
            return this;
        }

        public Builder min(double min) {
            this.min = min;
            return this;
        }

        public Builder max(double max) {
            this.max = max;
            return this;
        }

        public Builder columns(int columns) {
            this.columns = columns;
            return this;
        }

        public Builder itemHeight(int itemHeight) {
            this.itemHeight = itemHeight;
            return this;
        }

        public Builder booleanValue(boolean booleanValue) {
            this.booleanValue = booleanValue;
            return this;
        }

        public Builder testId(String testId) {
            this.testId = testId;
            return this;
        }

        public UiNode build() {
            if (type == null || type.isEmpty()) {
                throw new UiNodeException("UiNode type is required", key);
            }
            return new UiNode(this);
        }
    }
}
