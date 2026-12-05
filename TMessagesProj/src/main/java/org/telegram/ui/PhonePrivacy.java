package org.telegram.ui;

import android.graphics.BlurMaskFilter;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.MaskFilterSpan;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.Components.TextStyleSpan;

public final class PhonePrivacy {

    public static final int MODE_DEFAULT = 0;
    public static final int MODE_REPLACE = 1;
    public static final int MODE_BLUR = 2;
    public static final int MODE_HIDE = 3;
    public static final int MODE_SPOILER = 4;

    public static final int SCOPE_OWN = 1;
    public static final int SCOPE_OTHERS = 2;
    public static final int SCOPE_ALL = SCOPE_OWN | SCOPE_OTHERS;

    public static final int MAX_REPLACEMENT_LENGTH = 32;
    public static final String DEFAULT_REPLACEMENT = "••• ••• •• ••";

    private static final float BLUR_RADIUS_DP = 6f;

    private static volatile String owner;
    private static volatile int mode = MODE_DEFAULT;
    private static volatile int scope = SCOPE_OWN;
    private static volatile String replacement = DEFAULT_REPLACEMENT;

    public static boolean isActive(boolean own) {
        return owner != null
                && mode != MODE_DEFAULT
                && (scope & (own ? SCOPE_OWN : SCOPE_OTHERS)) != 0;
    }

    public static boolean isHidden(boolean own) {
        return isActive(own) && mode == MODE_HIDE;
    }

    public static boolean hasBlur(CharSequence value) {
        return value instanceof Spanned
                && ((Spanned) value).getSpans(0, value.length(), MaskFilterSpan.class).length > 0;
    }

    public static CharSequence display(CharSequence original, boolean own) {
        if (!isActive(own)) {
            return original;
        }
        if (mode == MODE_REPLACE) {
            return replacementText();
        }
        if (mode == MODE_BLUR) {
            if (TextUtils.isEmpty(original)) {
                return original;
            }
            SpannableString value = new SpannableString(original);
            int end = value.length();
            value.setSpan(
                    new MaskFilterSpan(new BlurMaskFilter(AndroidUtilities.dp(BLUR_RADIUS_DP), BlurMaskFilter.Blur.NORMAL)),
                    0,
                    end,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            return value;
        }
        if (mode == MODE_SPOILER) {
            if (TextUtils.isEmpty(original)) {
                return original;
            }
            SpannableString value = new SpannableString(original);
            int end = value.length();
            TextStyleSpan.TextStyleRun run = new TextStyleSpan.TextStyleRun();
            run.start = 0;
            run.end = end;
            run.flags = TextStyleSpan.FLAG_STYLE_SPOILER;
            value.setSpan(
                    new TextStyleSpan(run),
                    0,
                    end,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            return value;
        }
        return "";
    }

    public static int mode() {
        return mode;
    }

    public static int scope() {
        return scope;
    }

    public static String replacement() {
        return replacementText();
    }

    public static void set(String pluginId, int newMode, int newScope, String newReplacement) {
        owner = pluginId;
        mode = clampMode(newMode);
        scope = clampScope(newScope);
        replacement = sanitize(newReplacement);
        notifyChanged();
    }

    public static void reset(String pluginId) {
        if (pluginId != null && pluginId.equals(owner)) {
            owner = null;
            mode = MODE_DEFAULT;
            scope = SCOPE_OWN;
            replacement = DEFAULT_REPLACEMENT;
            notifyChanged();
        }
    }

    public static void resetAll() {
        owner = null;
        mode = MODE_DEFAULT;
        scope = SCOPE_OWN;
        replacement = DEFAULT_REPLACEMENT;
        notifyChanged();
    }

    private static void notifyChanged() {
        AndroidUtilities.runOnUIThread(() -> {
            for (int account = 0; account < UserConfig.MAX_ACCOUNT_COUNT; account++) {
                if (UserConfig.getInstance(account).isClientActivated()) {
                    NotificationCenter.getInstance(account).postNotificationName(
                            NotificationCenter.updateInterfaces,
                            MessagesController.UPDATE_MASK_PHONE);
                }
            }
        });
    }

    private static String replacementText() {
        return TextUtils.isEmpty(replacement) ? DEFAULT_REPLACEMENT : replacement;
    }

    private static String sanitize(String value) {
        if (value == null) {
            return DEFAULT_REPLACEMENT;
        }
        String trimmed = value.trim();
        if (trimmed.length() > MAX_REPLACEMENT_LENGTH) {
            trimmed = trimmed.substring(0, MAX_REPLACEMENT_LENGTH);
        }
        return trimmed;
    }

    private static int clampMode(int value) {
        if (value <= MODE_DEFAULT) {
            return MODE_DEFAULT;
        }
        if (value >= MODE_SPOILER) {
            return MODE_SPOILER;
        }
        return value;
    }

    private static int clampScope(int value) {
        int clamped = value & SCOPE_ALL;
        return clamped == 0 ? SCOPE_OWN : clamped;
    }

    private PhonePrivacy() {
    }
}
