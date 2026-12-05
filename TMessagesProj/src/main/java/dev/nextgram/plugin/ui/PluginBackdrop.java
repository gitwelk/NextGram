package dev.nextgram.plugin.ui;

import android.graphics.Color;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Build;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

import dev.nextgram.plugin.v1.ui.declarative.Style;
import dev.nextgram.plugin.v1.ui.declarative.UiTreeValidator;

final class PluginBackdrop {

    interface ColorResolver {
        int resolve(String value, int fallback);
    }

    private static final int FALLBACK_SCRIM_ALPHA = 90;

    private PluginBackdrop() {
    }

    static void apply(View view, Style style, float density, ColorResolver resolver) {
        if (view == null || style == null) {
            return;
        }
        Double blurValue = style.backdropBlur();
        String scrimValue = style.scrim();
        Double dimValue = style.dim();
        boolean hasScrim = scrimValue != null && !scrimValue.isEmpty();
        boolean hasDim = dimValue != null && dimValue > 0;
        boolean hasBlur = blurValue != null && blurValue > 0;
        if (!hasScrim && !hasDim && !hasBlur) {
            return;
        }
        double blurDp = hasBlur
                ? Math.min(blurValue, UiTreeValidator.MAX_BACKDROP_BLUR_DP)
                : 0;
        int cornerRadius = style.radius() != null
                ? (int) Math.round(style.radius() * density)
                : 0;
        List<Drawable> overlays = new ArrayList<>(2);
        if (hasScrim) {
            int color = resolver != null
                    ? resolver.resolve(scrimValue, Color.TRANSPARENT)
                    : Color.TRANSPARENT;
            overlays.add(layer(color, cornerRadius));
        }
        if (hasDim) {
            int alpha = (int) Math.round(Math.min(1, dimValue) * 255);
            overlays.add(layer(Color.argb(alpha, 0, 0, 0), cornerRadius));
        }
        boolean blurApplied = hasBlur
                && Build.VERSION.SDK_INT >= 31
                && BlurEffect.apply(view, (float) blurDp * density);
        if (!blurApplied && hasBlur && !hasScrim && !hasDim) {
            overlays.add(layer(Color.argb(FALLBACK_SCRIM_ALPHA, 0, 0, 0), cornerRadius));
        }
        if (!overlays.isEmpty()) {
            Drawable existing = view.getForeground();
            if (existing != null) {
                overlays.add(0, existing);
            }
            view.setForeground(overlays.size() == 1
                    ? overlays.get(0)
                    : new LayerDrawable(overlays.toArray(new Drawable[0])));
        }
        if (cornerRadius > 0) {
            if (view.getBackground() == null) {
                view.setBackground(layer(Color.TRANSPARENT, cornerRadius));
            }
            view.setClipToOutline(true);
        }
    }

    private static Drawable layer(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        if (radius > 0) {
            drawable.setCornerRadius(radius);
        }
        return drawable;
    }

    /**
     * API 31+ RenderEffect isolation so older devices never resolve the class.
     */
    private static final class BlurEffect {

        private static boolean apply(View view, float radius) {
            if (radius <= 0) {
                return false;
            }
            try {
                view.setRenderEffect(RenderEffect.createBlurEffect(
                        radius, radius, Shader.TileMode.CLAMP));
                return true;
            } catch (RuntimeException error) {
                return false;
            }
        }
    }
}
