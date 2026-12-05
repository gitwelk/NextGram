package dev.nextgram.plugin.v1.ui;

import java.util.Collections;
import java.util.List;

public final class SettingsRow {

    public enum Type {
        SECTION,
        SWITCH,
        TEXT,
        NUMBER,
        SELECTOR,
        SLIDER,
        BUTTON,
        INFO,
        DIVIDER,
        SCREEN
    }

    private final Type type;
    private final String key;
    private final CharSequence title;
    private final CharSequence subtitle;
    private final boolean defaultValue;
    private final String defaultText;
    private final int defaultNumber;
    private final int minNumber;
    private final int maxNumber;
    private final List<String> options;
    private final SettingsAction action;
    private final boolean multiline;
    private final IconRef icon;
    private final SettingsScreenFactory screenFactory;

    SettingsRow(
            Type type,
            String key,
            CharSequence title,
            CharSequence subtitle,
            boolean defaultValue,
            String defaultText,
            int defaultNumber,
            int minNumber,
            int maxNumber,
            List<String> options,
            SettingsAction action,
            boolean multiline,
            IconRef icon,
            SettingsScreenFactory screenFactory
    ) {
        this.type = type;
        this.key = key;
        this.title = title;
        this.subtitle = subtitle;
        this.defaultValue = defaultValue;
        this.defaultText = defaultText;
        this.defaultNumber = defaultNumber;
        this.minNumber = minNumber;
        this.maxNumber = maxNumber;
        this.options = options != null ? Collections.unmodifiableList(options) : Collections.emptyList();
        this.action = action;
        this.multiline = multiline;
        this.icon = icon;
        this.screenFactory = screenFactory;
    }

    public Type type() {
        return type;
    }

    public String key() {
        return key;
    }

    public CharSequence title() {
        return title;
    }

    public CharSequence subtitle() {
        return subtitle;
    }

    public boolean defaultValue() {
        return defaultValue;
    }

    public String defaultText() {
        return defaultText;
    }

    public int defaultNumber() {
        return defaultNumber;
    }

    public int minNumber() {
        return minNumber;
    }

    public int maxNumber() {
        return maxNumber;
    }

    public List<String> options() {
        return options;
    }

    public SettingsAction action() {
        return action;
    }

    public boolean multiline() {
        return multiline;
    }

    public IconRef icon() {
        return icon;
    }

    public SettingsScreenFactory screenFactory() {
        return screenFactory;
    }
}
