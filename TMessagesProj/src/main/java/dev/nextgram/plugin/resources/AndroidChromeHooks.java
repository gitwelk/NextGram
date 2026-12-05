package dev.nextgram.plugin.resources;

import android.app.Activity;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.ui.ActionBar.Theme;

import dev.nextgram.plugin.v1.host.WallpaperSpec;

public final class AndroidChromeHooks implements AndroidResourceApplier.ChromeHooks {

    @Override
    public void setWallpaper(WallpaperSpec spec, String assetPath) {
        Drawable drawable = spec != null ? createWallpaper(spec, assetPath) : null;
        AndroidUtilities.runOnUIThread(() -> Theme.setPluginWallpaper(drawable));
    }

    @Override
    public void setChrome(int statusBarColor, int navigationBarColor, boolean lightIcons) {
        AndroidUtilities.runOnUIThread(() -> {
            Activity activity = AndroidUtilities.getActivity();
            if (activity == null) {
                return;
            }
            AndroidUtilities.setLightStatusBar(activity, !lightIcons);
            AndroidUtilities.setLightNavigationBar(activity, !lightIcons);
            activity.getWindow().setStatusBarColor(statusBarColor);
            AndroidUtilities.setNavigationBarColor(activity, navigationBarColor, false);
        });
    }

    @Override
    public void resetChrome() {
        AndroidUtilities.runOnUIThread(() -> {
            Activity activity = AndroidUtilities.getActivity();
            if (activity == null) {
                return;
            }
            int statusBarColor = Theme.getColor(Theme.key_actionBarDefault);
            int navigationBarColor = Theme.getColor(Theme.key_windowBackgroundGray);
            AndroidUtilities.setLightStatusBar(activity,
                    AndroidUtilities.computePerceivedBrightness(statusBarColor) > 0.72f);
            AndroidUtilities.setLightNavigationBar(activity,
                    AndroidUtilities.computePerceivedBrightness(navigationBarColor) > 0.72f);
            activity.getWindow().setStatusBarColor(statusBarColor);
            AndroidUtilities.setNavigationBarColor(activity, navigationBarColor, false);
        });
    }

    @Override
    public void reset() {
        AndroidUtilities.runOnUIThread(() -> Theme.setPluginWallpaper(null));
        resetChrome();
    }

    private static Drawable createWallpaper(WallpaperSpec spec, String assetPath) {
        try {
            switch (spec.kind()) {
                case SOLID:
                    return new ColorDrawable(spec.color());
                case GRADIENT:
                    return gradientWallpaper(spec);
                case ASSET:
                    return assetWallpaper(assetPath);
                default:
                    return null;
            }
        } catch (RuntimeException error) {
            return null;
        }
    }

    private static Drawable gradientWallpaper(WallpaperSpec spec) {
        int[] colors = spec.colors();
        if (colors == null || colors.length < 2) {
            return colors != null && colors.length == 1 ? new ColorDrawable(colors[0]) : null;
        }
        return new GradientDrawable(orientation(spec.rotation()), colors);
    }

    private static Drawable assetWallpaper(String assetPath) {
        if (assetPath == null) {
            return null;
        }
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(assetPath, bounds);
        if (!WallpaperDecodePlan.isUsable(bounds.outWidth, bounds.outHeight)) {
            return null;
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = WallpaperDecodePlan.sampleSize(
                bounds.outWidth, bounds.outHeight, WallpaperDecodePlan.MAX_EDGE);
        android.graphics.Bitmap bitmap = BitmapFactory.decodeFile(assetPath, options);
        if (bitmap == null
                || !WallpaperDecodePlan.isUsable(bitmap.getWidth(), bitmap.getHeight())) {
            return null;
        }
        return new BitmapDrawable(ApplicationLoader.applicationContext.getResources(), bitmap);
    }

    private static GradientDrawable.Orientation orientation(int rotation) {
        int normalized = ((rotation % 360) + 360) % 360;
        if (normalized >= 45 && normalized < 135) {
            return GradientDrawable.Orientation.LEFT_RIGHT;
        }
        if (normalized >= 135 && normalized < 225) {
            return GradientDrawable.Orientation.BOTTOM_TOP;
        }
        if (normalized >= 225 && normalized < 315) {
            return GradientDrawable.Orientation.RIGHT_LEFT;
        }
        return GradientDrawable.Orientation.TOP_BOTTOM;
    }
}
