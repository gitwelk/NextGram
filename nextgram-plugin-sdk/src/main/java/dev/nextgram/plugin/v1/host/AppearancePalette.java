/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.host;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Semantic color palette applied by an appearance plugin.
 */
public final class AppearancePalette {

    public static final String WINDOW_BACKGROUND = "window.background";
    public static final String WINDOW_BACKGROUND_GRAY = "window.backgroundGray";
    public static final String ACTION_BAR_BACKGROUND = "actionBar.background";
    public static final String ACTION_BAR_TEXT = "actionBar.text";
    public static final String CHAT_BACKGROUND = "chat.background";
    public static final String CHAT_BUBBLE_IN = "chat.bubbleIn";
    public static final String CHAT_BUBBLE_OUT = "chat.bubbleOut";
    public static final String CHAT_BUBBLE_TEXT_IN = "chat.bubbleTextIn";
    public static final String CHAT_BUBBLE_TEXT_OUT = "chat.bubbleTextOut";
    public static final String CHAT_SERVICE = "chat.service";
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
    public static final String NOTIFICATION_BACKGROUND = "notification.background";
    public static final String SELECTION_BACKGROUND = "selection.background";
    public static final String DANGER = "danger";
    public static final String WARNING = "warning";
    public static final String SUCCESS = "success";

    private static final Set<String> TOKENS = Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList(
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

    public enum Base {
        LIGHT,
        DARK,
        AMOLED
    }

    private final Base base;
    private final Map<String, Integer> colors;

    private AppearancePalette(Base base, Map<String, Integer> colors) {
        this.base = base;
        this.colors = Collections.unmodifiableMap(new LinkedHashMap<>(colors));
    }

    public Base base() {
        return base;
    }

    public Map<String, Integer> colors() {
        return colors;
    }

    public Integer color(String token) {
        return colors.get(token);
    }

    public static boolean isKnown(String token) {
        return token != null && TOKENS.contains(token);
    }

    public static Set<String> tokens() {
        return TOKENS;
    }

    public static Builder builder(Base base) {
        return new Builder(base == null ? Base.LIGHT : base);
    }

    public static final class Builder {

        private final Base base;
        private final Map<String, Integer> colors = new LinkedHashMap<>();

        private Builder(Base base) {
            this.base = base;
        }

        public Builder color(String token, int color) {
            if (token == null || token.isEmpty()) {
                throw new IllegalArgumentException("Palette token is required");
            }
            colors.put(token, color);
            return this;
        }

        public AppearancePalette build() {
            return new AppearancePalette(base, colors);
        }
    }
}
