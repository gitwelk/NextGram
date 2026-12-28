/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.ui;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

import dev.nextgram.plugin.v1.ui.declarative.UiNode;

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
        SCREEN,
        PREVIEW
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
    private final UiNode preview;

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
        this(type, key, title, subtitle, defaultValue, defaultText, defaultNumber, minNumber, maxNumber,
                options, action, multiline, icon, screenFactory, null);
    }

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
            SettingsScreenFactory screenFactory,
            UiNode preview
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
        this.preview = preview;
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

    public UiNode preview() {
        return preview;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof SettingsRow)) {
            return false;
        }
        SettingsRow row = (SettingsRow) other;
        return type == row.type
                && Objects.equals(key, row.key)
                && sameText(title, row.title)
                && sameText(subtitle, row.subtitle)
                && defaultValue == row.defaultValue
                && Objects.equals(defaultText, row.defaultText)
                && defaultNumber == row.defaultNumber
                && minNumber == row.minNumber
                && maxNumber == row.maxNumber
                && options.equals(row.options)
                && multiline == row.multiline
                && sameIcon(icon, row.icon)
                && preview == row.preview;
    }

    @Override
    public int hashCode() {
        return Objects.hash(type, key, textHash(title), textHash(subtitle), defaultValue, defaultText,
                defaultNumber, minNumber, maxNumber, options, multiline,
                icon != null ? icon.hostName() : null,
                icon != null ? icon.assetPath() : null,
                System.identityHashCode(preview));
    }

    private static boolean sameIcon(IconRef first, IconRef second) {
        if (first == second) {
            return true;
        }
        if (first == null || second == null) {
            return false;
        }
        return Objects.equals(first.hostName(), second.hostName())
                && Objects.equals(first.assetPath(), second.assetPath());
    }

    private static boolean sameText(CharSequence first, CharSequence second) {
        return first == second || (first != null && second != null && first.toString().equals(second.toString()));
    }

    private static int textHash(CharSequence text) {
        return text != null ? text.toString().hashCode() : 0;
    }
}
