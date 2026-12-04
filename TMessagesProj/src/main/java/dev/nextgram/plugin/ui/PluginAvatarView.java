package dev.nextgram.plugin.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.PorterDuff;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.BackupImageView;
import org.telegram.ui.Components.LayoutHelper;

public class PluginAvatarView extends FrameLayout {

    private static final int[] COLORS = {
            0xFF6C63FF, 0xFF2AABEE, 0xFF34C759, 0xFFFF8A3D, 0xFFE0529C, 0xFFB36BFF
    };

    private final BackupImageView imageView;
    private final ImageView staticView;
    private final TextView letterView;
    private final int sizeDp;
    private String currentKey;

    public PluginAvatarView(Context context, int sizeDp) {
        super(context);
        this.sizeDp = sizeDp;
        setWillNotDraw(false);

        imageView = new BackupImageView(context);
        imageView.setRoundRadius(AndroidUtilities.dp(Math.max(10, sizeDp / 3.2f)));
        imageView.setAspectFit(false);
        imageView.setVisibility(INVISIBLE);
        addView(imageView, LayoutHelper.createFrame(sizeDp, sizeDp));

        staticView = new ImageView(context);
        staticView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        staticView.setVisibility(GONE);
        addView(staticView, LayoutHelper.createFrame(sizeDp, sizeDp));

        letterView = new TextView(context);
        letterView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, sizeDp / 2.5f);
        letterView.setTypeface(AndroidUtilities.bold());
        letterView.setTextColor(0xFFFFFFFF);
        letterView.setGravity(Gravity.CENTER);
        addView(letterView, LayoutHelper.createFrame(sizeDp, sizeDp));
    }

    public void setPlugin(String pluginId, String name, String iconPath) {
        String key = pluginId + "|" + iconPath;
        if (TextUtils.equals(currentKey, key)) {
            return;
        }
        currentKey = key;
        Bitmap bitmap = decode(iconPath);
        apply(pluginId, name, bitmap);
    }

    public void setStaticIcon(int resId) {
        setStaticIcon(resId, Theme.key_windowBackgroundWhiteGrayIcon);
    }

    public void setStaticIcon(int resId, int colorKey) {
        currentKey = "res:" + resId + ":" + colorKey;
        staticView.setImageResource(resId);
        ThemeBind.colorFilter(staticView, colorKey, PorterDuff.Mode.SRC_IN);
        staticView.setVisibility(VISIBLE);
        imageView.setVisibility(INVISIBLE);
        letterView.setVisibility(GONE);
        setBackground(null);
    }

    public void setIconBytes(String pluginId, String name, byte[] bytes) {
        Bitmap bitmap = null;
        if (bytes != null && bytes.length > 0) {
            try {
                bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
            } catch (Throwable ignored) {
            }
        }
        currentKey = pluginId + "|bytes";
        apply(pluginId, name, bitmap);
    }

    public void setInitial(String identity, String name, Integer accentColor) {
        int color = accentColor != null ? accentColor : colorFor(identity);
        String key = identity + "|" + color;
        if (TextUtils.equals(currentKey, key)) {
            return;
        }
        currentKey = key;
        applyInitial(name, color);
    }

    private void apply(String pluginId, String name, Bitmap bitmap) {
        if (bitmap != null) {
            staticView.setVisibility(GONE);
            imageView.setImageBitmap(bitmap);
            imageView.setVisibility(VISIBLE);
            letterView.setVisibility(GONE);
            return;
        }
        applyInitial(name, colorFor(pluginId));
    }

    private void applyInitial(String name, int accentColor) {
        staticView.setVisibility(GONE);
        imageView.clearImage();
        imageView.setVisibility(INVISIBLE);
        letterView.setVisibility(VISIBLE);
        String letter = !TextUtils.isEmpty(name) ? name.substring(0, 1).toUpperCase() : "?";
        letterView.setText(letter);
        GradientDrawable background = new GradientDrawable();
        background.setShape(GradientDrawable.RECTANGLE);
        background.setCornerRadius(AndroidUtilities.dp(Math.max(10, sizeDp / 3.2f)));
        background.setColor(accentColor);
        setBackground(background);
    }

    private static Bitmap decode(String path) {
        if (TextUtils.isEmpty(path)) {
            return null;
        }
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return null;
            }
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = 1;
            while (bounds.outWidth / options.inSampleSize > 256 || bounds.outHeight / options.inSampleSize > 256) {
                options.inSampleSize *= 2;
            }
            return BitmapFactory.decodeFile(path, options);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static int colorFor(String pluginId) {
        int hash = pluginId != null ? pluginId.hashCode() : 0;
        return COLORS[Math.abs(hash) % COLORS.length];
    }
}
