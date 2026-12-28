/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.ui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import dev.nextgram.plugin.v1.ui.declarative.UiNode;

public final class SettingsSpec {

    private final List<SettingsRow> rows;

    private SettingsSpec(List<SettingsRow> rows) {
        this.rows = Collections.unmodifiableList(rows);
    }

    public static Builder builder() {
        return new Builder();
    }

    public List<SettingsRow> rows() {
        return rows;
    }

    public static final class Builder {
        private final List<SettingsRow> rows = new ArrayList<>();

        public Builder section(String id, CharSequence title) {
            rows.add(new SettingsRow(SettingsRow.Type.SECTION, id, title, null, false, null, 0, 0, 0, null, null, false, null, null));
            return this;
        }

        public Builder switchRow(String key, CharSequence title, boolean defaultValue) {
            return switchRow(key, title, null, defaultValue, null);
        }

        public Builder switchRow(String key, CharSequence title, CharSequence subtitle, boolean defaultValue) {
            return switchRow(key, title, subtitle, defaultValue, null);
        }

        public Builder switchRow(String key, CharSequence title, boolean defaultValue, IconRef icon) {
            return switchRow(key, title, null, defaultValue, icon);
        }

        public Builder switchRow(String key, CharSequence title, CharSequence subtitle, boolean defaultValue, IconRef icon) {
            rows.add(new SettingsRow(SettingsRow.Type.SWITCH, key, title, subtitle, defaultValue, null, 0, 0, 0, null, null, false, icon, null));
            return this;
        }

        public Builder textRow(String key, CharSequence title, String defaultValue) {
            return textRow(key, title, defaultValue, false, null);
        }

        public Builder textRow(String key, CharSequence title, String defaultValue, boolean multiline) {
            return textRow(key, title, defaultValue, multiline, null);
        }

        public Builder textRow(String key, CharSequence title, String defaultValue, IconRef icon) {
            return textRow(key, title, defaultValue, false, icon);
        }

        public Builder textRow(String key, CharSequence title, String defaultValue, boolean multiline, IconRef icon) {
            rows.add(new SettingsRow(SettingsRow.Type.TEXT, key, title, null, false, defaultValue, 0, 0, 0, null, null, multiline, icon, null));
            return this;
        }

        public Builder numberRow(String key, CharSequence title, int defaultValue) {
            return numberRow(key, title, defaultValue, null);
        }

        public Builder numberRow(String key, CharSequence title, int defaultValue, IconRef icon) {
            rows.add(new SettingsRow(SettingsRow.Type.NUMBER, key, title, null, false, null, defaultValue, 0, 0, null, null, false, icon, null));
            return this;
        }

        public Builder selectorRow(String key, CharSequence title, String defaultOption, List<String> options) {
            return selectorRow(key, title, defaultOption, options, null);
        }

        public Builder selectorRow(String key, CharSequence title, String defaultOption, List<String> options, IconRef icon) {
            rows.add(new SettingsRow(SettingsRow.Type.SELECTOR, key, title, null, false, defaultOption, 0, 0, 0, options, null, false, icon, null));
            return this;
        }

        public Builder selectorRow(String key, CharSequence title, String defaultOption, String... options) {
            return selectorRow(key, title, defaultOption, Arrays.asList(options));
        }

        public Builder sliderRow(String key, CharSequence title, int min, int defaultValue, int max) {
            return sliderRow(key, title, min, defaultValue, max, null);
        }

        public Builder sliderRow(String key, CharSequence title, int min, int defaultValue, int max, IconRef icon) {
            return sliderRow(key, title, null, min, defaultValue, max, icon);
        }

        public Builder sliderRow(String key, CharSequence title, CharSequence subtitle, int min, int defaultValue, int max, IconRef icon) {
            rows.add(new SettingsRow(SettingsRow.Type.SLIDER, key, title, subtitle, false, null, defaultValue, min, max, null, null, false, icon, null));
            return this;
        }

        public Builder buttonRow(String key, CharSequence title, SettingsAction action) {
            return buttonRow(key, title, null, action, null);
        }

        public Builder buttonRow(String key, CharSequence title, SettingsAction action, IconRef icon) {
            return buttonRow(key, title, null, action, icon);
        }

        public Builder buttonRow(String key, CharSequence title, CharSequence subtitle, SettingsAction action, IconRef icon) {
            rows.add(new SettingsRow(SettingsRow.Type.BUTTON, key, title, subtitle, false, null, 0, 0, 0, null, action, false, icon, null));
            return this;
        }

        public Builder screenRow(String key, CharSequence title, SettingsScreenFactory factory) {
            return screenRow(key, title, null, factory, null);
        }

        public Builder screenRow(String key, CharSequence title, SettingsScreenFactory factory, IconRef icon) {
            return screenRow(key, title, null, factory, icon);
        }

        public Builder screenRow(String key, CharSequence title, CharSequence subtitle, SettingsScreenFactory factory) {
            return screenRow(key, title, subtitle, factory, null);
        }

        public Builder screenRow(String key, CharSequence title, CharSequence subtitle, SettingsScreenFactory factory, IconRef icon) {
            rows.add(new SettingsRow(SettingsRow.Type.SCREEN, key, title, subtitle, false, null, 0, 0, 0, null, null, false, icon,
                    Objects.requireNonNull(factory, "factory")));
            return this;
        }

        public Builder previewRow(UiNode content) {
            return previewRow(null, content);
        }

        public Builder previewRow(String key, UiNode content) {
            rows.add(new SettingsRow(SettingsRow.Type.PREVIEW, key, null, null, false, null, 0, 0, 0, null, null, false, null, null,
                    Objects.requireNonNull(content, "content")));
            return this;
        }

        public Builder infoRow(CharSequence text) {
            rows.add(new SettingsRow(SettingsRow.Type.INFO, null, text, null, false, null, 0, 0, 0, null, null, false, null, null));
            return this;
        }

        public Builder divider() {
            rows.add(new SettingsRow(SettingsRow.Type.DIVIDER, null, null, null, false, null, 0, 0, 0, null, null, false, null, null));
            return this;
        }

        public SettingsSpec build() {
            return new SettingsSpec(new ArrayList<>(rows));
        }
    }
}
