/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.ui.declarative;

public final class Style {

    private final Dimension width;
    private final Dimension height;
    private final Double minWidth;
    private final Double minHeight;
    private final Double maxWidth;
    private final Double maxHeight;
    private final Insets padding;
    private final Insets margin;
    private final Double gap;
    private final Double flex;
    private final Align align;
    private final Justify justify;
    private final String background;
    private final String color;
    private final Border border;
    private final Double radius;
    private final Double fontSize;
    private final FontWeight fontWeight;
    private final String fontFamily;
    private final TextAlign textAlign;
    private final Double opacity;
    private final Double elevation;
    private final Visibility visibility;
    private final Double backdropBlur;
    private final String scrim;
    private final Double dim;

    private Style(Builder builder) {
        this.width = builder.width;
        this.height = builder.height;
        this.minWidth = builder.minWidth;
        this.minHeight = builder.minHeight;
        this.maxWidth = builder.maxWidth;
        this.maxHeight = builder.maxHeight;
        this.padding = builder.padding;
        this.margin = builder.margin;
        this.gap = builder.gap;
        this.flex = builder.flex;
        this.align = builder.align;
        this.justify = builder.justify;
        this.background = builder.background != null ? builder.background : "";
        this.color = builder.color != null ? builder.color : "";
        this.border = builder.border;
        this.radius = builder.radius;
        this.fontSize = builder.fontSize;
        this.fontWeight = builder.fontWeight;
        this.fontFamily = builder.fontFamily != null ? builder.fontFamily : "";
        this.textAlign = builder.textAlign;
        this.opacity = builder.opacity;
        this.elevation = builder.elevation;
        this.visibility = builder.visibility;
        this.backdropBlur = builder.backdropBlur;
        this.scrim = builder.scrim != null ? builder.scrim : "";
        this.dim = builder.dim;
    }

    public static Builder builder() {
        return new Builder();
    }

    public Dimension width() {
        return width;
    }

    public Dimension height() {
        return height;
    }

    public Double minWidth() {
        return minWidth;
    }

    public Double minHeight() {
        return minHeight;
    }

    public Double maxWidth() {
        return maxWidth;
    }

    public Double maxHeight() {
        return maxHeight;
    }

    public Insets padding() {
        return padding;
    }

    public Insets margin() {
        return margin;
    }

    public Double gap() {
        return gap;
    }

    public Double flex() {
        return flex;
    }

    public Align align() {
        return align;
    }

    public Justify justify() {
        return justify;
    }

    public String background() {
        return background;
    }

    public String color() {
        return color;
    }

    public Border border() {
        return border;
    }

    public Double radius() {
        return radius;
    }

    public Double fontSize() {
        return fontSize;
    }

    public FontWeight fontWeight() {
        return fontWeight;
    }

    public String fontFamily() {
        return fontFamily;
    }

    public TextAlign textAlign() {
        return textAlign;
    }

    public Double opacity() {
        return opacity;
    }

    public Double elevation() {
        return elevation;
    }

    public Visibility visibility() {
        return visibility;
    }

    public Double backdropBlur() {
        return backdropBlur;
    }

    public String scrim() {
        return scrim;
    }

    public Double dim() {
        return dim;
    }

    public static final class Builder {

        private Dimension width;
        private Dimension height;
        private Double minWidth;
        private Double minHeight;
        private Double maxWidth;
        private Double maxHeight;
        private Insets padding;
        private Insets margin;
        private Double gap;
        private Double flex;
        private Align align;
        private Justify justify;
        private String background;
        private String color;
        private Border border;
        private Double radius;
        private Double fontSize;
        private FontWeight fontWeight;
        private String fontFamily;
        private TextAlign textAlign;
        private Double opacity;
        private Double elevation;
        private Visibility visibility;
        private Double backdropBlur;
        private String scrim;
        private Double dim;

        private Builder() {
        }

        public Builder width(Dimension width) {
            this.width = width;
            return this;
        }

        public Builder width(double dp) {
            this.width = Dimension.ofDp(dp);
            return this;
        }

        public Builder height(Dimension height) {
            this.height = height;
            return this;
        }

        public Builder height(double dp) {
            this.height = Dimension.ofDp(dp);
            return this;
        }

        public Builder minWidth(double minWidth) {
            this.minWidth = minWidth;
            return this;
        }

        public Builder minHeight(double minHeight) {
            this.minHeight = minHeight;
            return this;
        }

        public Builder maxWidth(double maxWidth) {
            this.maxWidth = maxWidth;
            return this;
        }

        public Builder maxHeight(double maxHeight) {
            this.maxHeight = maxHeight;
            return this;
        }

        public Builder padding(Insets padding) {
            this.padding = padding;
            return this;
        }

        public Builder padding(double padding) {
            this.padding = Insets.all(padding);
            return this;
        }

        public Builder margin(Insets margin) {
            this.margin = margin;
            return this;
        }

        public Builder margin(double margin) {
            this.margin = Insets.all(margin);
            return this;
        }

        public Builder gap(double gap) {
            this.gap = gap;
            return this;
        }

        public Builder flex(double flex) {
            this.flex = flex;
            return this;
        }

        public Builder align(Align align) {
            this.align = align;
            return this;
        }

        public Builder justify(Justify justify) {
            this.justify = justify;
            return this;
        }

        public Builder background(String background) {
            this.background = background;
            return this;
        }

        public Builder color(String color) {
            this.color = color;
            return this;
        }

        public Builder border(Border border) {
            this.border = border;
            return this;
        }

        public Builder radius(double radius) {
            this.radius = radius;
            return this;
        }

        public Builder fontSize(double fontSize) {
            this.fontSize = fontSize;
            return this;
        }

        public Builder fontWeight(FontWeight fontWeight) {
            this.fontWeight = fontWeight;
            return this;
        }

        public Builder fontFamily(String fontFamily) {
            this.fontFamily = fontFamily;
            return this;
        }

        public Builder textAlign(TextAlign textAlign) {
            this.textAlign = textAlign;
            return this;
        }

        public Builder opacity(double opacity) {
            this.opacity = opacity;
            return this;
        }

        public Builder elevation(double elevation) {
            this.elevation = elevation;
            return this;
        }

        public Builder visibility(Visibility visibility) {
            this.visibility = visibility;
            return this;
        }

        public Builder backdropBlur(double backdropBlur) {
            this.backdropBlur = backdropBlur;
            return this;
        }

        public Builder scrim(String scrim) {
            this.scrim = scrim;
            return this;
        }

        public Builder dim(double dim) {
            this.dim = dim;
            return this;
        }

        public Style build() {
            return new Style(this);
        }
    }
}
