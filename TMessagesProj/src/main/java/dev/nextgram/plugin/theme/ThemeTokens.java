package dev.nextgram.plugin.theme;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

import dev.nextgram.plugin.v1.host.AppearancePalette;

public final class ThemeTokens {

    public static final String WINDOW_BACKGROUND = AppearancePalette.WINDOW_BACKGROUND;
    public static final String WINDOW_BACKGROUND_GRAY = AppearancePalette.WINDOW_BACKGROUND_GRAY;
    public static final String ACTION_BAR_BACKGROUND = AppearancePalette.ACTION_BAR_BACKGROUND;
    public static final String ACTION_BAR_TEXT = AppearancePalette.ACTION_BAR_TEXT;
    public static final String CHAT_BACKGROUND = AppearancePalette.CHAT_BACKGROUND;
    public static final String CHAT_BUBBLE_IN = AppearancePalette.CHAT_BUBBLE_IN;
    public static final String CHAT_BUBBLE_OUT = AppearancePalette.CHAT_BUBBLE_OUT;
    public static final String CHAT_BUBBLE_TEXT_IN = AppearancePalette.CHAT_BUBBLE_TEXT_IN;
    public static final String CHAT_BUBBLE_TEXT_OUT = AppearancePalette.CHAT_BUBBLE_TEXT_OUT;
    public static final String TEXT_PRIMARY = AppearancePalette.TEXT_PRIMARY;
    public static final String TEXT_SECONDARY = AppearancePalette.TEXT_SECONDARY;
    public static final String TEXT_DISABLED = AppearancePalette.TEXT_DISABLED;
    public static final String ACCENT = AppearancePalette.ACCENT;
    public static final String DIVIDER = AppearancePalette.DIVIDER;
    public static final String LINK = AppearancePalette.LINK;
    public static final String BUTTON_BACKGROUND = AppearancePalette.BUTTON_BACKGROUND;
    public static final String BUTTON_TEXT = AppearancePalette.BUTTON_TEXT;
    public static final String BADGE = AppearancePalette.BADGE;
    public static final String DIALOG_BACKGROUND = AppearancePalette.DIALOG_BACKGROUND;
    public static final String DIALOG_TEXT = AppearancePalette.DIALOG_TEXT;
    public static final String SELECTION_BACKGROUND = AppearancePalette.SELECTION_BACKGROUND;
    public static final String CHAT_SERVICE = AppearancePalette.CHAT_SERVICE;
    public static final String NOTIFICATION_BACKGROUND = AppearancePalette.NOTIFICATION_BACKGROUND;
    public static final String DANGER = AppearancePalette.DANGER;
    public static final String WARNING = AppearancePalette.WARNING;
    public static final String SUCCESS = AppearancePalette.SUCCESS;

    private static final Set<String> KNOWN = Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList(
            WINDOW_BACKGROUND,
            WINDOW_BACKGROUND_GRAY,
            ACTION_BAR_BACKGROUND,
            ACTION_BAR_TEXT,
            CHAT_BACKGROUND,
            CHAT_BUBBLE_IN,
            CHAT_BUBBLE_OUT,
            CHAT_BUBBLE_TEXT_IN,
            CHAT_BUBBLE_TEXT_OUT,
            CHAT_SERVICE,
            TEXT_PRIMARY,
            TEXT_SECONDARY,
            TEXT_DISABLED,
            ACCENT,
            DIVIDER,
            LINK,
            BUTTON_BACKGROUND,
            BUTTON_TEXT,
            BADGE,
            DIALOG_BACKGROUND,
            DIALOG_TEXT,
            NOTIFICATION_BACKGROUND,
            SELECTION_BACKGROUND,
            DANGER,
            WARNING,
            SUCCESS
    )));

    private ThemeTokens() {
    }

    public static boolean isKnown(String token) {
        return KNOWN.contains(token);
    }
}
