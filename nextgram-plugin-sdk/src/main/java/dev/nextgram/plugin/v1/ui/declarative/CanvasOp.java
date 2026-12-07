/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.ui.declarative;

public final class CanvasOp {

    public enum Op {
        SAVE,
        RESTORE,
        TRANSLATE,
        ROTATE,
        SCALE,
        ALPHA,
        RECT,
        CIRCLE,
        LINE,
        PATH,
        TEXT,
        IMAGE,
        CLIP
    }

    private final Op op;
    private final double x;
    private final double y;
    private final double w;
    private final double h;
    private final double r;
    private final double degrees;
    private final double value;
    private final String color;
    private final double radius;
    private final double width;
    private final String d;
    private final String text;
    private final double size;
    private final TextAlign align;
    private final double x1;
    private final double y1;
    private final double x2;
    private final double y2;
    private final String src;
    private final boolean fill;

    private CanvasOp(Builder builder) {
        this.op = builder.op;
        this.x = builder.x;
        this.y = builder.y;
        this.w = builder.w;
        this.h = builder.h;
        this.r = builder.r;
        this.degrees = builder.degrees;
        this.value = builder.value;
        this.color = builder.color != null ? builder.color : "";
        this.radius = builder.radius;
        this.width = builder.width;
        this.d = builder.d != null ? builder.d : "";
        this.text = builder.text != null ? builder.text : "";
        this.size = builder.size;
        this.align = builder.align;
        this.x1 = builder.x1;
        this.y1 = builder.y1;
        this.x2 = builder.x2;
        this.y2 = builder.y2;
        this.src = builder.src != null ? builder.src : "";
        this.fill = builder.fill;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static CanvasOp save() {
        return builder().op(Op.SAVE).build();
    }

    public static CanvasOp restore() {
        return builder().op(Op.RESTORE).build();
    }

    public static CanvasOp translate(double x, double y) {
        return builder().op(Op.TRANSLATE).x(x).y(y).build();
    }

    public static CanvasOp rotate(double degrees) {
        return builder().op(Op.ROTATE).degrees(degrees).build();
    }

    public static CanvasOp scale(double x, double y) {
        return builder().op(Op.SCALE).x(x).y(y).build();
    }

    public static CanvasOp alpha(double value) {
        return builder().op(Op.ALPHA).value(value).build();
    }

    public static CanvasOp rect(double x, double y, double w, double h, String color, double radius) {
        return builder().op(Op.RECT).x(x).y(y).w(w).h(h).color(color).radius(radius).build();
    }

    public static CanvasOp rect(double x, double y, double w, double h, String color) {
        return rect(x, y, w, h, color, 0d);
    }

    public static CanvasOp circle(double x, double y, double r, String color) {
        return builder().op(Op.CIRCLE).x(x).y(y).r(r).color(color).build();
    }

    public static CanvasOp line(double x1, double y1, double x2, double y2, String color, double width) {
        return builder().op(Op.LINE).x1(x1).y1(y1).x2(x2).y2(y2).color(color).width(width).build();
    }

    public static CanvasOp path(String d, String color, double width, boolean fill) {
        return builder().op(Op.PATH).d(d).color(color).width(width).fill(fill).build();
    }

    public static CanvasOp text(String text, double x, double y, double size, String color, TextAlign align) {
        return builder().op(Op.TEXT).text(text).x(x).y(y).size(size).color(color).align(align).build();
    }

    public static CanvasOp image(String src, double x, double y, double w, double h) {
        return builder().op(Op.IMAGE).src(src).x(x).y(y).w(w).h(h).build();
    }

    public static CanvasOp clip(double x, double y, double w, double h, double radius) {
        return builder().op(Op.CLIP).x(x).y(y).w(w).h(h).radius(radius).build();
    }

    public static CanvasOp clip(double x, double y, double w, double h) {
        return clip(x, y, w, h, 0d);
    }

    public Op op() {
        return op;
    }

    public double x() {
        return x;
    }

    public double y() {
        return y;
    }

    public double w() {
        return w;
    }

    public double h() {
        return h;
    }

    public double r() {
        return r;
    }

    public double degrees() {
        return degrees;
    }

    public double value() {
        return value;
    }

    public String color() {
        return color;
    }

    public double radius() {
        return radius;
    }

    public double width() {
        return width;
    }

    public String d() {
        return d;
    }

    public String text() {
        return text;
    }

    public double size() {
        return size;
    }

    public TextAlign align() {
        return align;
    }

    public double x1() {
        return x1;
    }

    public double y1() {
        return y1;
    }

    public double x2() {
        return x2;
    }

    public double y2() {
        return y2;
    }

    public String src() {
        return src;
    }

    public boolean fill() {
        return fill;
    }

    public static final class Builder {

        private Op op;
        private double x;
        private double y;
        private double w;
        private double h;
        private double r;
        private double degrees;
        private double value;
        private String color;
        private double radius;
        private double width;
        private String d;
        private String text;
        private double size;
        private TextAlign align;
        private double x1;
        private double y1;
        private double x2;
        private double y2;
        private String src;
        private boolean fill;

        private Builder() {
        }

        public Builder op(Op op) {
            this.op = op;
            return this;
        }

        public Builder x(double x) {
            this.x = x;
            return this;
        }

        public Builder y(double y) {
            this.y = y;
            return this;
        }

        public Builder w(double w) {
            this.w = w;
            return this;
        }

        public Builder h(double h) {
            this.h = h;
            return this;
        }

        public Builder r(double r) {
            this.r = r;
            return this;
        }

        public Builder degrees(double degrees) {
            this.degrees = degrees;
            return this;
        }

        public Builder value(double value) {
            this.value = value;
            return this;
        }

        public Builder color(String color) {
            this.color = color;
            return this;
        }

        public Builder radius(double radius) {
            this.radius = radius;
            return this;
        }

        public Builder width(double width) {
            this.width = width;
            return this;
        }

        public Builder d(String d) {
            this.d = d;
            return this;
        }

        public Builder text(String text) {
            this.text = text;
            return this;
        }

        public Builder size(double size) {
            this.size = size;
            return this;
        }

        public Builder align(TextAlign align) {
            this.align = align;
            return this;
        }

        public Builder x1(double x1) {
            this.x1 = x1;
            return this;
        }

        public Builder y1(double y1) {
            this.y1 = y1;
            return this;
        }

        public Builder x2(double x2) {
            this.x2 = x2;
            return this;
        }

        public Builder y2(double y2) {
            this.y2 = y2;
            return this;
        }

        public Builder src(String src) {
            this.src = src;
            return this;
        }

        public Builder fill(boolean fill) {
            this.fill = fill;
            return this;
        }

        public CanvasOp build() {
            if (op == null) {
                throw new UiNodeException("Canvas op type is required");
            }
            return new CanvasOp(this);
        }
    }
}
