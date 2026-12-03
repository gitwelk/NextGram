package dev.nextgram.plugin.theme;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

public final class ThemeTokens {

    public static final String WINDOW_BACKGROUND = "window.background";
    public static final String WINDOW_BACKGROUND_GRAY = "window.backgroundGray";
    public static final String ACTION_BAR_BACKGROUND = "actionBar.background";
    public static final String ACTION_BAR_TEXT = "actionBar.text";
    public static final String CHAT_BACKGROUND = "chat.background";
    public static final String CHAT_BUBBLE_IN = "chat.bubbleIn";
    public static final String CHAT_BUBBLE_OUT = "chat.bubbleOut";
    public static final String CHAT_BUBBLE_TEXT_IN = "chat.bubbleTextIn";
    public static final String CHAT_BUBBLE_TEXT_OUT = "chat.bubbleTextOut";
    public static final String TEXT_PRIMARY = "text.primary";
    public static final String TEXT_SECONDARY = "text.secondary";
    public static final String TEXT_DISABLED = "text.disabled";
    public static final String ACCENT = "accent";
    public static final String DIVIDER = "divider";
    public static final String LINK = "link";
    public static final String BUTTON_BACKGROUND = "button.background";
    public static final String BUTTON_TEXT = "button.text";
    public static final String BADGE = "badge";
    public static final String DIALOG_BACKGROUND = "dialog.background";
    public static final String DIALOG_TEXT = "dialog.text";
    public static final String SELECTION_BACKGROUND = "selection.background";
    public static final String CHAT_SERVICE = "chat.service";
    public static final String NOTIFICATION_BACKGROUND = "notification.background";
    public static final String DANGER = "danger";
    public static final String WARNING = "warning";
    public static final String SUCCESS = "success";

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
