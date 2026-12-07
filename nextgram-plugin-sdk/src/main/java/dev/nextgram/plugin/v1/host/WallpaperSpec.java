/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.host;

import java.util.Objects;

public final class WallpaperSpec {

    public enum Kind {
        ASSET,
        GRADIENT,
        SOLID
    }

    private final Kind kind;
    private final String assetPath;
    private final int[] colors;
    private final int rotation;
    private final int color;
    private final float blur;
    private final float dim;

    private WallpaperSpec(Kind kind, String assetPath, int[] colors, int rotation, int color, float blur, float dim) {
        this.kind = kind;
        this.assetPath = assetPath != null ? assetPath : "";
        this.colors = colors != null ? colors.clone() : new int[0];
        this.rotation = rotation;
        this.color = color;
        this.blur = blur;
        this.dim = dim;
    }

    public static WallpaperSpec asset(String path) {
        return new WallpaperSpec(Kind.ASSET, Objects.requireNonNull(path, "path"), null, 0, 0, 0f, 0f);
    }

    public static WallpaperSpec gradient(int[] colors, int rotation) {
        Objects.requireNonNull(colors, "colors");
        return new WallpaperSpec(Kind.GRADIENT, null, colors, rotation, 0, 0f, 0f);
    }

    public static WallpaperSpec solid(int color) {
        return new WallpaperSpec(Kind.SOLID, null, null, 0, color, 0f, 0f);
    }

    public static Builder builder() {
        return new Builder();
    }

    public Kind kind() {
        return kind;
    }

    public String assetPath() {
        return assetPath;
    }

    public int[] colors() {
        return colors.clone();
    }

    public int rotation() {
        return rotation;
    }

    public int color() {
        return color;
    }

    public float blur() {
        return blur;
    }

    public float dim() {
        return dim;
    }

    public WallpaperSpec withBlur(float blur) {
        return new WallpaperSpec(kind, assetPath, colors, rotation, color, blur, dim);
    }

    public WallpaperSpec withDim(float dim) {
        return new WallpaperSpec(kind, assetPath, colors, rotation, color, blur, dim);
    }

    public static final class Builder {

        private Kind kind;
        private String assetPath;
        private int[] colors;
        private int rotation;
        private int color;
        private float blur;
        private float dim;

        private Builder() {
        }

        public Builder asset(String path) {
            this.kind = Kind.ASSET;
            this.assetPath = path;
            return this;
        }

        public Builder gradient(int[] colors, int rotation) {
            this.kind = Kind.GRADIENT;
            this.colors = colors;
            this.rotation = rotation;
            return this;
        }

        public Builder solid(int color) {
            this.kind = Kind.SOLID;
            this.color = color;
            return this;
        }

        public Builder blur(float blur) {
            this.blur = blur;
            return this;
        }

        public Builder dim(float dim) {
            this.dim = dim;
            return this;
        }

        public WallpaperSpec build() {
            if (kind == null) {
                throw new IllegalArgumentException("Wallpaper source is required");
            }
            return new WallpaperSpec(kind, assetPath, colors, rotation, color, blur, dim);
        }
    }
}
