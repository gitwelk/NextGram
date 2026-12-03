package dev.nextgram.plugin.theme;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ThemeMapper {

    private static final String K_WINDOW = "windowBackgroundWhite";
    private static final String K_WINDOW_GRAY = "windowBackgroundGray";
    private static final String K_ACTION_BAR = "actionBarDefault";
    private static final String K_ACTION_BAR_ICON = "actionBarDefaultIcon";
    private static final String K_ACTION_BAR_TITLE = "actionBarDefaultTitle";
    private static final String K_TEXT_PRIMARY = "windowBackgroundWhiteBlackText";
    private static final String K_TEXT_SECONDARY = "windowBackgroundWhiteGrayText2";
    private static final String K_TEXT_DISABLED = "windowBackgroundWhiteGrayText4";
    private static final String K_LINK = "windowBackgroundWhiteLinkText";
    private static final String K_DIALOG = "dialogBackground";
    private static final String K_DIALOG_TEXT = "dialogTextBlack";
    private static final String K_DIVIDER = "divider";
    private static final String K_BUBBLE_IN = "chat_inBubble";
    private static final String K_BUBBLE_OUT = "chat_outBubble";
    private static final String K_BUBBLE_TEXT_IN = "chat_messageTextIn";
    private static final String K_BUBBLE_TEXT_OUT = "chat_messageTextOut";
    private static final String K_ACCENT = "featuredStickers_addButton";
    private static final String K_BUTTON_TEXT = "featuredStickers_buttonText";
    private static final String K_BADGE = "chats_unreadCounter";
    private static final String K_BADGE_MUTED = "chats_unreadCounterMuted";
    private static final String K_BADGE_TEXT = "chats_unreadCounterText";

    private ThemeMapper() {
    }

    public static MappedTheme map(PluginTheme theme) {
        Map<String, Integer> colors = basePalette(theme.base());
        Integer window = applyWindow(theme, colors);
        Integer actionBar = applyActionBar(theme, colors);
        applyText(theme, colors);
        Integer accent = applyAccent(theme, colors);
        Integer chatBackground = applyChat(theme, colors, accent);
        applyDialog(theme, colors);
        applyDivider(theme, colors);
        applyLink(theme, colors, accent);
        applyButtons(theme, colors, accent);
        applyBadge(theme, colors, accent, window);
        applySelection(theme, colors, accent);
        deriveActionBar(theme, colors, actionBar);
        deriveChat(theme, colors, accent, chatBackground);
        deriveDialog(theme, colors);

        Map<String, String> result = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> entry : colors.entrySet()) {
            result.put(entry.getKey(), ThemeColorUtil.toHex(entry.getValue()));
        }
        List<String> warnings = new ArrayList<>(theme.warnings());
        addContrastWarnings(warnings, colors);
        return new MappedTheme(result, warnings);
    }

    private static Integer applyWindow(PluginTheme theme, Map<String, Integer> colors) {
        Integer window = token(theme, ThemeTokens.WINDOW_BACKGROUND);
        if (window != null) {
            colors.put(K_WINDOW, window);
            colors.put("chat_messagePanelBackground", window);
            Integer gray = token(theme, ThemeTokens.WINDOW_BACKGROUND_GRAY);
            if (gray == null) {
                gray = isDark(theme.base()) ? ThemeColorUtil.darken(window, 0.25) : ThemeColorUtil.darken(window, 0.04);
            }
            colors.put(K_WINDOW_GRAY, gray);
        } else {
            Integer gray = token(theme, ThemeTokens.WINDOW_BACKGROUND_GRAY);
            if (gray != null) {
                colors.put(K_WINDOW_GRAY, gray);
            }
        }
        return window;
    }

    private static Integer applyActionBar(PluginTheme theme, Map<String, Integer> colors) {
        Integer actionBar = token(theme, ThemeTokens.ACTION_BAR_BACKGROUND);
        if (actionBar != null) {
            colors.put(K_ACTION_BAR, actionBar);
        }
        Integer text = token(theme, ThemeTokens.ACTION_BAR_TEXT);
        if (text != null) {
            colors.put(K_ACTION_BAR_ICON, text);
            colors.put(K_ACTION_BAR_TITLE, text);
        }
        return actionBar;
    }

    private static void deriveActionBar(PluginTheme theme, Map<String, Integer> colors, Integer actionBar) {
        int background = colors.get(K_ACTION_BAR);
        Integer explicitText = token(theme, ThemeTokens.ACTION_BAR_TEXT);
        int text = explicitText != null ? explicitText : colors.get(K_ACTION_BAR_ICON);
        if (actionBar != null && explicitText == null) {
            text = ThemeColorUtil.textColorFor(background);
        }
        colors.put(K_ACTION_BAR_ICON, text);
        colors.put(K_ACTION_BAR_TITLE, text);
        colors.put("actionBarDefaultSubtitle", ThemeColorUtil.blend(background, text, 0.6));
        colors.put("actionBarDefaultSelector", ThemeColorUtil.withAlpha(ThemeColorUtil.blend(background, text, 0.5), 0x33));
        colors.put("actionBarDefaultSubmenuBackground", background);
        colors.put("actionBarDefaultSubmenuItem", text);
    }

    private static void applyText(PluginTheme theme, Map<String, Integer> colors) {
        Integer primary = token(theme, ThemeTokens.TEXT_PRIMARY);
        if (primary != null) {
            colors.put(K_TEXT_PRIMARY, primary);
            colors.put("dialogTextBlack", primary);
            colors.put("chat_messagePanelText", primary);
        }
        Integer secondary = token(theme, ThemeTokens.TEXT_SECONDARY);
        if (secondary != null) {
            colors.put("windowBackgroundWhiteGrayText", secondary);
            colors.put(K_TEXT_SECONDARY, secondary);
            colors.put("windowBackgroundWhiteGrayText3", secondary);
            colors.put("dialogTextGray2", secondary);
            colors.put("chat_messagePanelHint", secondary);
            colors.put("chat_messagePanelIcons", secondary);
        }
        Integer disabled = token(theme, ThemeTokens.TEXT_DISABLED);
        if (disabled != null) {
            colors.put(K_TEXT_DISABLED, disabled);
            colors.put("windowBackgroundWhiteHintText", disabled);
            colors.put("dialogTextGray4", disabled);
        }
    }

    private static Integer applyAccent(PluginTheme theme, Map<String, Integer> colors) {
        Integer accent = token(theme, ThemeTokens.ACCENT);
        if (accent == null) {
            return null;
        }
        colors.put("switchTrackChecked", accent);
        colors.put("dialogInputFieldActivated", accent);
        colors.put("windowBackgroundWhiteInputFieldActivated", accent);
        colors.put("windowBackgroundWhiteBlueText", accent);
        colors.put("windowBackgroundWhiteBlueText4", accent);
        colors.put("dialogTextBlue2", accent);
        colors.put("chat_messagePanelSend", accent);
        colors.put("chats_actionBackground", accent);
        colors.put("chats_actionPressedBackground", ThemeColorUtil.darken(accent, 0.12));
        colors.put(K_ACCENT, accent);
        colors.put("featuredStickers_addButton2", accent);
        colors.put("featuredStickers_addButtonPressed", ThemeColorUtil.darken(accent, 0.12));
        colors.put(K_BADGE, accent);
        return accent;
    }

    private static Integer applyChat(PluginTheme theme, Map<String, Integer> colors, Integer accent) {
        Integer background = token(theme, ThemeTokens.CHAT_BACKGROUND);
        if (background != null) {
            colors.put("chat_wallpaper", background);
        }
        Integer bubbleIn = token(theme, ThemeTokens.CHAT_BUBBLE_IN);
        if (bubbleIn != null) {
            colors.put(K_BUBBLE_IN, bubbleIn);
        }
        Integer bubbleOut = token(theme, ThemeTokens.CHAT_BUBBLE_OUT);
        if (bubbleOut != null) {
            colors.put(K_BUBBLE_OUT, bubbleOut);
        }
        Integer textIn = token(theme, ThemeTokens.CHAT_BUBBLE_TEXT_IN);
        if (textIn != null) {
            colors.put(K_BUBBLE_TEXT_IN, textIn);
        }
        Integer textOut = token(theme, ThemeTokens.CHAT_BUBBLE_TEXT_OUT);
        if (textOut != null) {
            colors.put(K_BUBBLE_TEXT_OUT, textOut);
        }
        return background;
    }

    private static void deriveChat(PluginTheme theme, Map<String, Integer> colors, Integer accent, Integer chatBackground) {
        int bubbleIn = colors.get(K_BUBBLE_IN);
        int bubbleOut = colors.get(K_BUBBLE_OUT);
        if (token(theme, ThemeTokens.CHAT_BUBBLE_TEXT_IN) == null) {
            colors.put(K_BUBBLE_TEXT_IN, ThemeColorUtil.textColorFor(bubbleIn));
        }
        if (token(theme, ThemeTokens.CHAT_BUBBLE_TEXT_OUT) == null) {
            colors.put(K_BUBBLE_TEXT_OUT, ThemeColorUtil.textColorFor(bubbleOut));
        }
        int selectionTint = accent != null ? accent : colors.get("windowBackgroundWhiteLinkSelection");
        colors.put("chat_inBubbleSelected", ThemeColorUtil.blend(bubbleIn, selectionTint, 0.18));
        colors.put("chat_outBubbleSelected", ThemeColorUtil.blend(bubbleOut, selectionTint, 0.18));
        colors.put("chat_inBubbleShadow", ThemeColorUtil.darken(bubbleIn, 0.45));
        colors.put("chat_outBubbleShadow", ThemeColorUtil.darken(bubbleOut, 0.45));
        if (chatBackground != null) {
            colors.put("chat_inDivider", ThemeColorUtil.blend(chatBackground, colors.get(K_DIVIDER), 0.8));
            colors.put("chat_outDivider", ThemeColorUtil.blend(chatBackground, colors.get(K_DIVIDER), 0.8));
        }
        colors.put("chat_messagePanelBackground", colors.get(K_WINDOW));
        colors.put("chat_messagePanelText", colors.get(K_TEXT_PRIMARY));
        colors.put("chat_messagePanelHint", colors.get(K_TEXT_SECONDARY));
        colors.put("chat_messagePanelIcons", colors.get(K_TEXT_SECONDARY));
    }

    private static void applyDialog(PluginTheme theme, Map<String, Integer> colors) {
        Integer background = token(theme, ThemeTokens.DIALOG_BACKGROUND);
        if (background != null) {
            colors.put(K_DIALOG, background);
            colors.put("dialogBackgroundGray", isDark(theme.base())
                    ? ThemeColorUtil.lighten(background, 0.06)
                    : ThemeColorUtil.darken(background, 0.04));
        }
        int glassTarget = colors.get(K_DIALOG);
        colors.put("glass_targetMainTabs", glassTarget);
        colors.put("glass_targetMainTopPanel", glassTarget);
        Integer text = token(theme, ThemeTokens.DIALOG_TEXT);
        if (text != null) {
            colors.put(K_DIALOG_TEXT, text);
            colors.put("dialogTextGray2", ThemeColorUtil.blend(colors.get(K_DIALOG), text, 0.65));
            colors.put("dialogTextGray4", ThemeColorUtil.blend(colors.get(K_DIALOG), text, 0.45));
            colors.put("dialogButton", text);
        }
    }

    private static void deriveDialog(PluginTheme theme, Map<String, Integer> colors) {
        int background = colors.get(K_DIALOG);
        Integer text = token(theme, ThemeTokens.DIALOG_TEXT);
        if (token(theme, ThemeTokens.DIALOG_BACKGROUND) != null && text == null) {
            int contrast = ThemeColorUtil.textColorFor(background);
            colors.put(K_DIALOG_TEXT, contrast);
            colors.put("dialogTextGray2", ThemeColorUtil.blend(background, contrast, 0.65));
            colors.put("dialogTextGray4", ThemeColorUtil.blend(background, contrast, 0.45));
            colors.put("dialogButton", colors.get("windowBackgroundWhiteBlueText"));
        }
    }

    private static void applyDivider(PluginTheme theme, Map<String, Integer> colors) {
        Integer divider = token(theme, ThemeTokens.DIVIDER);
        if (divider == null) {
            return;
        }
        colors.put(K_DIVIDER, divider);
        colors.put("dialogGrayLine", divider);
        colors.put("chat_inDivider", divider);
        colors.put("chat_outDivider", divider);
    }

    private static void applyLink(PluginTheme theme, Map<String, Integer> colors, Integer accent) {
        Integer link = token(theme, ThemeTokens.LINK);
        if (link == null) {
            link = accent;
        }
        if (link == null) {
            return;
        }
        colors.put(K_LINK, link);
        colors.put("dialogTextLink", link);
        colors.put("chat_messageLinkIn", link);
        colors.put("chat_messageLinkOut", link);
    }

    private static void applyButtons(PluginTheme theme, Map<String, Integer> colors, Integer accent) {
        Integer background = token(theme, ThemeTokens.BUTTON_BACKGROUND);
        Integer text = token(theme, ThemeTokens.BUTTON_TEXT);
        if (background != null) {
            colors.put(K_ACCENT, background);
            colors.put("featuredStickers_addButton2", background);
            colors.put("featuredStickers_addButtonPressed", ThemeColorUtil.darken(background, 0.12));
            colors.put("chats_actionBackground", background);
            colors.put("chats_actionPressedBackground", ThemeColorUtil.darken(background, 0.12));
            colors.put("dialogInputFieldActivated", background);
            colors.put("chat_messagePanelSend", background);
            if (text == null) {
                text = ThemeColorUtil.textColorFor(background);
            }
        }
        if (text == null && accent != null && background == null) {
            text = ThemeColorUtil.textColorFor(accent);
        }
        if (text != null) {
            colors.put(K_BUTTON_TEXT, text);
            colors.put("dialogButton", text);
        }
    }

    private static void applyBadge(PluginTheme theme, Map<String, Integer> colors, Integer accent, Integer window) {
        Integer badge = token(theme, ThemeTokens.BADGE);
        if (badge != null) {
            colors.put(K_BADGE, badge);
        }
        if (badge == null && accent == null) {
            return;
        }
        int color = colors.get(K_BADGE);
        int background = window != null ? window : colors.get(K_WINDOW);
        int muted = ThemeColorUtil.blend(background, color, 0.55);
        colors.put(K_BADGE_MUTED, muted);
        colors.put(K_BADGE_TEXT, ThemeColorUtil.textColorFor(color));
        colors.put("chats_mentionIcon", ThemeColorUtil.textColorFor(muted));
    }

    private static void applySelection(PluginTheme theme, Map<String, Integer> colors, Integer accent) {
        Integer selection = token(theme, ThemeTokens.SELECTION_BACKGROUND);
        if (selection == null) {
            selection = accent;
        }
        if (selection == null) {
            return;
        }
        int alpha = ThemeColorUtil.alpha(selection);
        if (alpha == 0xFF) {
            alpha = 0x40;
        }
        int tint = ThemeColorUtil.withAlpha(selection, alpha);
        colors.put("listSelectorSDK21", ThemeColorUtil.withAlpha(selection, Math.min(alpha, 0x26)));
        colors.put("windowBackgroundWhiteLinkSelection", tint);
        colors.put("dialogLinkSelection", tint);
        colors.put("dialogButtonSelector", ThemeColorUtil.withAlpha(selection, Math.min(alpha, 0x1A)));
        colors.put("chat_inTextSelectionHighlight", ThemeColorUtil.withAlpha(selection, 0x50));
        colors.put("chat_outTextSelectionHighlight", ThemeColorUtil.withAlpha(selection, 0x50));
        colors.put("chats_tabletSelectedOverlay", ThemeColorUtil.withAlpha(selection, Math.min(alpha, 0x20)));
    }

    private static void addContrastWarnings(List<String> warnings, Map<String, Integer> colors) {
        addContrast(warnings, "text.primary", "window.background",
                colors.get(K_TEXT_PRIMARY), colors.get(K_WINDOW), 4.5);
        addContrast(warnings, "text.secondary", "window.background",
                colors.get(K_TEXT_SECONDARY), colors.get(K_WINDOW), 3.0);
        addContrast(warnings, "chat.bubbleTextIn", "chat.bubbleIn",
                colors.get(K_BUBBLE_TEXT_IN), colors.get(K_BUBBLE_IN), 3.0);
        addContrast(warnings, "chat.bubbleTextOut", "chat.bubbleOut",
                colors.get(K_BUBBLE_TEXT_OUT), colors.get(K_BUBBLE_OUT), 3.0);
        addContrast(warnings, "dialog.text", "dialog.background",
                colors.get(K_DIALOG_TEXT), colors.get(K_DIALOG), 4.5);
        addContrast(warnings, "button.text", "button.background",
                colors.get(K_BUTTON_TEXT), colors.get(K_ACCENT), 3.0);
    }

    private static void addContrast(List<String> warnings, String foregroundName, String backgroundName,
                                    int foreground, int background, double minimum) {
        if (foreground == 0 || background == 0) {
            return;
        }
        double ratio = ThemeColorUtil.contrast(foreground, background);
        if (ratio < minimum) {
            warnings.add(String.format(Locale.US, "Low contrast: %s on %s (%.2f:1)",
                    foregroundName, backgroundName, ratio));
        }
    }

    private static Integer token(PluginTheme theme, String token) {
        String value = theme.color(token);
        if (value == null) {
            return null;
        }
        try {
            return ThemeColorUtil.parse(value);
        } catch (Exception ignored) {
            return null;
        }
    }

    private static boolean isDark(ThemeBase base) {
        return base == ThemeBase.DARK || base == ThemeBase.AMOLED;
    }

    private static Map<String, Integer> basePalette(ThemeBase base) {
        switch (base) {
            case LIGHT:
                return lightPalette();
            case DARK:
                return darkPalette();
            case AMOLED:
                return amoledPalette();
            default:
                throw new IllegalArgumentException("Unknown theme base");
        }
    }

    private static Map<String, Integer> lightPalette() {
        Map<String, Integer> c = new LinkedHashMap<>();
        c.put(K_WINDOW, 0xFFFFFFFF);
        c.put(K_WINDOW_GRAY, 0xFFF0F0F0);
        c.put(K_ACTION_BAR, 0xFF527DA3);
        c.put(K_ACTION_BAR_ICON, 0xFFFFFFFF);
        c.put(K_ACTION_BAR_TITLE, 0xFFFFFFFF);
        c.put("actionBarDefaultSubtitle", 0xFFD7E2EC);
        c.put("actionBarDefaultSelector", 0x33FFFFFF);
        c.put("actionBarDefaultSubmenuBackground", 0xFFFFFFFF);
        c.put("actionBarDefaultSubmenuItem", 0xFF1A1D21);
        c.put(K_TEXT_PRIMARY, 0xFF1A1D21);
        c.put("windowBackgroundWhiteGrayText", 0xFF808384);
        c.put(K_TEXT_SECONDARY, 0xFF82868A);
        c.put("windowBackgroundWhiteGrayText3", 0xFF999999);
        c.put(K_TEXT_DISABLED, 0xFFA8A8A8);
        c.put("windowBackgroundWhiteHintText", 0xFFA8A8A8);
        c.put(K_LINK, 0xFF298ACF);
        c.put("windowBackgroundWhiteLinkSelection", 0x3362A9E3);
        c.put("windowBackgroundWhiteInputFieldActivated", 0xFF229AF0);
        c.put("windowBackgroundWhiteBlueText", 0xFF4092CD);
        c.put("windowBackgroundWhiteBlueText4", 0xFF1C93E3);
        c.put(K_DIALOG, 0xFFFFFFFF);
        c.put("dialogBackgroundGray", 0xFFF0F0F0);
        c.put(K_DIALOG_TEXT, 0xFF1A1D21);
        c.put("dialogTextGray2", 0xFF757575);
        c.put("dialogTextGray4", 0xFFB3B3B3);
        c.put("dialogTextLink", 0xFF2678B6);
        c.put("dialogLinkSelection", 0x3362A9E3);
        c.put("dialogTextBlue2", 0xFF3A95D5);
        c.put("dialogButton", 0xFF298ACF);
        c.put("dialogButtonSelector", 0x0F000000);
        c.put("dialogInputFieldActivated", 0xFF229AF0);
        c.put("dialogGrayLine", 0xFFD2D2D2);
        c.put(K_DIVIDER, 0xFFD9D9D9);
        c.put("chat_wallpaper", 0xFFD8E2E8);
        c.put(K_BUBBLE_IN, 0xFFFFFFFF);
        c.put(K_BUBBLE_OUT, 0xFFEFFFDE);
        c.put("chat_inBubbleSelected", 0xFFECF7FD);
        c.put("chat_outBubbleSelected", 0xFFD9F7C5);
        c.put("chat_inBubbleShadow", 0xFF1D3753);
        c.put("chat_outBubbleShadow", 0xFF1E750C);
        c.put(K_BUBBLE_TEXT_IN, 0xFF000000);
        c.put(K_BUBBLE_TEXT_OUT, 0xFF000000);
        c.put("chat_messageLinkIn", 0xFF2678B6);
        c.put("chat_messageLinkOut", 0xFF2678B6);
        c.put("chat_messagePanelBackground", 0xFFFFFFFF);
        c.put("chat_messagePanelText", 0xFF000000);
        c.put("chat_messagePanelHint", 0xFFA8A8A8);
        c.put("chat_messagePanelIcons", 0xFF808384);
        c.put("chat_messagePanelSend", 0xFF229AF0);
        c.put("chat_inTextSelectionHighlight", 0x5062A9E3);
        c.put("chat_outTextSelectionHighlight", 0x2E3F9923);
        c.put("chat_inDivider", 0xFFD9D9D9);
        c.put("chat_outDivider", 0xFFD9D9D9);
        c.put(K_BADGE, 0xFF229AF0);
        c.put(K_BADGE_MUTED, 0xFFC6C6C6);
        c.put(K_BADGE_TEXT, 0xFFFFFFFF);
        c.put("chats_mentionIcon", 0xFFFFFFFF);
        c.put("chats_actionBackground", 0xFF229AF0);
        c.put("chats_actionPressedBackground", 0xFF1C93E3);
        c.put("chats_tabletSelectedOverlay", 0x14000000);
        c.put(K_ACCENT, 0xFF229AF0);
        c.put("featuredStickers_addButton2", 0xFF229AF0);
        c.put("featuredStickers_addButtonPressed", 0xFF1C93E3);
        c.put(K_BUTTON_TEXT, 0xFFFFFFFF);
        c.put("switchTrackChecked", 0xFF229AF0);
        c.put("listSelectorSDK21", 0x0F000000);
        return c;
    }

    private static Map<String, Integer> darkPalette() {
        Map<String, Integer> c = new LinkedHashMap<>();
        c.put(K_WINDOW, 0xFF17212B);
        c.put(K_WINDOW_GRAY, 0xFF0E1621);
        c.put(K_ACTION_BAR, 0xFF17212B);
        c.put(K_ACTION_BAR_ICON, 0xFFFFFFFF);
        c.put(K_ACTION_BAR_TITLE, 0xFFFFFFFF);
        c.put("actionBarDefaultSubtitle", 0xFF7D8B99);
        c.put("actionBarDefaultSelector", 0x33FFFFFF);
        c.put("actionBarDefaultSubmenuBackground", 0xFF1E2C3A);
        c.put("actionBarDefaultSubmenuItem", 0xFFF5F5F5);
        c.put(K_TEXT_PRIMARY, 0xFFF5F5F5);
        c.put("windowBackgroundWhiteGrayText", 0xFF7D8B99);
        c.put(K_TEXT_SECONDARY, 0xFF9AA6B2);
        c.put("windowBackgroundWhiteGrayText3", 0xFF7D8B99);
        c.put(K_TEXT_DISABLED, 0xFF5E6A75);
        c.put("windowBackgroundWhiteHintText", 0xFF6D7A86);
        c.put(K_LINK, 0xFF62A9E3);
        c.put("windowBackgroundWhiteLinkSelection", 0x4D62A9E3);
        c.put("windowBackgroundWhiteInputFieldActivated", 0xFF3E88C8);
        c.put("windowBackgroundWhiteBlueText", 0xFF62A9E3);
        c.put("windowBackgroundWhiteBlueText4", 0xFF62A9E3);
        c.put(K_DIALOG, 0xFF1E2C3A);
        c.put("dialogBackgroundGray", 0xFF232E3C);
        c.put(K_DIALOG_TEXT, 0xFFF5F5F5);
        c.put("dialogTextGray2", 0xFFA0A9B2);
        c.put("dialogTextGray4", 0xFF6D7A86);
        c.put("dialogTextLink", 0xFF62A9E3);
        c.put("dialogLinkSelection", 0x4D62A9E3);
        c.put("dialogTextBlue2", 0xFF62A9E3);
        c.put("dialogButton", 0xFF62A9E3);
        c.put("dialogButtonSelector", 0x1FFFFFFF);
        c.put("dialogInputFieldActivated", 0xFF3E88C8);
        c.put("dialogGrayLine", 0xFF24313F);
        c.put(K_DIVIDER, 0xFF1F2A36);
        c.put("chat_wallpaper", 0xFF0E1621);
        c.put(K_BUBBLE_IN, 0xFF182533);
        c.put(K_BUBBLE_OUT, 0xFF2B5278);
        c.put("chat_inBubbleSelected", 0xFF1E3A52);
        c.put("chat_outBubbleSelected", 0xFF2E5D88);
        c.put("chat_inBubbleShadow", 0xFF0B131B);
        c.put("chat_outBubbleShadow", 0xFF1B3A55);
        c.put(K_BUBBLE_TEXT_IN, 0xFFFFFFFF);
        c.put(K_BUBBLE_TEXT_OUT, 0xFFFFFFFF);
        c.put("chat_messageLinkIn", 0xFF62A9E3);
        c.put("chat_messageLinkOut", 0xFF62A9E3);
        c.put("chat_messagePanelBackground", 0xFF17212B);
        c.put("chat_messagePanelText", 0xFFFFFFFF);
        c.put("chat_messagePanelHint", 0xFF6D7A86);
        c.put("chat_messagePanelIcons", 0xFF7D8B99);
        c.put("chat_messagePanelSend", 0xFF62A9E3);
        c.put("chat_inTextSelectionHighlight", 0x5062A9E3);
        c.put("chat_outTextSelectionHighlight", 0x5062A9E3);
        c.put("chat_inDivider", 0xFF1F2A36);
        c.put("chat_outDivider", 0xFF1F2A36);
        c.put(K_BADGE, 0xFF3E88C8);
        c.put(K_BADGE_MUTED, 0xFF3E546A);
        c.put(K_BADGE_TEXT, 0xFFFFFFFF);
        c.put("chats_mentionIcon", 0xFFFFFFFF);
        c.put("chats_actionBackground", 0xFF3E88C8);
        c.put("chats_actionPressedBackground", 0xFF3679B3);
        c.put("chats_tabletSelectedOverlay", 0x1AFFFFFF);
        c.put(K_ACCENT, 0xFF3E88C8);
        c.put("featuredStickers_addButton2", 0xFF3E88C8);
        c.put("featuredStickers_addButtonPressed", 0xFF3679B3);
        c.put(K_BUTTON_TEXT, 0xFFFFFFFF);
        c.put("switchTrackChecked", 0xFF3E88C8);
        c.put("listSelectorSDK21", 0x1AFFFFFF);
        return c;
    }

    private static Map<String, Integer> amoledPalette() {
        Map<String, Integer> c = new LinkedHashMap<>();
        c.put(K_WINDOW, 0xFF000000);
        c.put(K_WINDOW_GRAY, 0xFF0A0A0A);
        c.put(K_ACTION_BAR, 0xFF000000);
        c.put(K_ACTION_BAR_ICON, 0xFFFFFFFF);
        c.put(K_ACTION_BAR_TITLE, 0xFFFFFFFF);
        c.put("actionBarDefaultSubtitle", 0xFF8A8A8A);
        c.put("actionBarDefaultSelector", 0x33FFFFFF);
        c.put("actionBarDefaultSubmenuBackground", 0xFF0A0A0A);
        c.put("actionBarDefaultSubmenuItem", 0xFFFFFFFF);
        c.put(K_TEXT_PRIMARY, 0xFFFFFFFF);
        c.put("windowBackgroundWhiteGrayText", 0xFF8A8A8A);
        c.put(K_TEXT_SECONDARY, 0xFF9AA0A6);
        c.put("windowBackgroundWhiteGrayText3", 0xFF8A8A8A);
        c.put(K_TEXT_DISABLED, 0xFF5E5E5E);
        c.put("windowBackgroundWhiteHintText", 0xFF6D6D6D);
        c.put(K_LINK, 0xFF62A9E3);
        c.put("windowBackgroundWhiteLinkSelection", 0x4D62A9E3);
        c.put("windowBackgroundWhiteInputFieldActivated", 0xFF3E88C8);
        c.put("windowBackgroundWhiteBlueText", 0xFF62A9E3);
        c.put("windowBackgroundWhiteBlueText4", 0xFF62A9E3);
        c.put(K_DIALOG, 0xFF0A0A0A);
        c.put("dialogBackgroundGray", 0xFF121212);
        c.put(K_DIALOG_TEXT, 0xFFFFFFFF);
        c.put("dialogTextGray2", 0xFFA0A0A0);
        c.put("dialogTextGray4", 0xFF6D6D6D);
        c.put("dialogTextLink", 0xFF62A9E3);
        c.put("dialogLinkSelection", 0x4D62A9E3);
        c.put("dialogTextBlue2", 0xFF62A9E3);
        c.put("dialogButton", 0xFF62A9E3);
        c.put("dialogButtonSelector", 0x1FFFFFFF);
        c.put("dialogInputFieldActivated", 0xFF3E88C8);
        c.put("dialogGrayLine", 0xFF202020);
        c.put(K_DIVIDER, 0xFF1A1A1A);
        c.put("chat_wallpaper", 0xFF000000);
        c.put(K_BUBBLE_IN, 0xFF141414);
        c.put(K_BUBBLE_OUT, 0xFF1F3B57);
        c.put("chat_inBubbleSelected", 0xFF1A2D40);
        c.put("chat_outBubbleSelected", 0xFF254A6B);
        c.put("chat_inBubbleShadow", 0xFF000000);
        c.put("chat_outBubbleShadow", 0xFF000000);
        c.put(K_BUBBLE_TEXT_IN, 0xFFFFFFFF);
        c.put(K_BUBBLE_TEXT_OUT, 0xFFFFFFFF);
        c.put("chat_messageLinkIn", 0xFF62A9E3);
        c.put("chat_messageLinkOut", 0xFF62A9E3);
        c.put("chat_messagePanelBackground", 0xFF000000);
        c.put("chat_messagePanelText", 0xFFFFFFFF);
        c.put("chat_messagePanelHint", 0xFF6D6D6D);
        c.put("chat_messagePanelIcons", 0xFF8A8A8A);
        c.put("chat_messagePanelSend", 0xFF62A9E3);
        c.put("chat_inTextSelectionHighlight", 0x5062A9E3);
        c.put("chat_outTextSelectionHighlight", 0x5062A9E3);
        c.put("chat_inDivider", 0xFF1A1A1A);
        c.put("chat_outDivider", 0xFF1A1A1A);
        c.put(K_BADGE, 0xFF3E88C8);
        c.put(K_BADGE_MUTED, 0xFF2A3440);
        c.put(K_BADGE_TEXT, 0xFFFFFFFF);
        c.put("chats_mentionIcon", 0xFFFFFFFF);
        c.put("chats_actionBackground", 0xFF3E88C8);
        c.put("chats_actionPressedBackground", 0xFF3679B3);
        c.put("chats_tabletSelectedOverlay", 0x1AFFFFFF);
        c.put(K_ACCENT, 0xFF3E88C8);
        c.put("featuredStickers_addButton2", 0xFF3E88C8);
        c.put("featuredStickers_addButtonPressed", 0xFF3679B3);
        c.put(K_BUTTON_TEXT, 0xFFFFFFFF);
        c.put("switchTrackChecked", 0xFF3E88C8);
        c.put("listSelectorSDK21", 0x1AFFFFFF);
        return c;
    }
}
