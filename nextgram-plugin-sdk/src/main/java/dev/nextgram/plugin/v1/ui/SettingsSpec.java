package dev.nextgram.plugin.v1.ui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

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
            rows.add(new SettingsRow(SettingsRow.Type.SECTION, id, title, null, false, null, 0, 0, 0, null, null, false));
            return this;
        }

        public Builder switchRow(String key, CharSequence title, boolean defaultValue) {
            rows.add(new SettingsRow(SettingsRow.Type.SWITCH, key, title, null, defaultValue, null, 0, 0, 0, null, null, false));
            return this;
        }

        public Builder switchRow(String key, CharSequence title, CharSequence subtitle, boolean defaultValue) {
            rows.add(new SettingsRow(SettingsRow.Type.SWITCH, key, title, subtitle, defaultValue, null, 0, 0, 0, null, null, false));
            return this;
        }

        public Builder textRow(String key, CharSequence title, String defaultValue) {
            rows.add(new SettingsRow(SettingsRow.Type.TEXT, key, title, null, false, defaultValue, 0, 0, 0, null, null, false));
            return this;
        }

        public Builder textRow(String key, CharSequence title, String defaultValue, boolean multiline) {
            rows.add(new SettingsRow(SettingsRow.Type.TEXT, key, title, null, false, defaultValue, 0, 0, 0, null, null, multiline));
            return this;
        }

        public Builder numberRow(String key, CharSequence title, int defaultValue) {
            rows.add(new SettingsRow(SettingsRow.Type.NUMBER, key, title, null, false, null, defaultValue, 0, 0, null, null, false));
            return this;
        }

        public Builder selectorRow(String key, CharSequence title, String defaultOption, List<String> options) {
            rows.add(new SettingsRow(SettingsRow.Type.SELECTOR, key, title, null, false, defaultOption, 0, 0, 0, options, null, false));
            return this;
        }

        public Builder selectorRow(String key, CharSequence title, String defaultOption, String... options) {
            return selectorRow(key, title, defaultOption, Arrays.asList(options));
        }

        public Builder sliderRow(String key, CharSequence title, int min, int defaultValue, int max) {
            rows.add(new SettingsRow(SettingsRow.Type.SLIDER, key, title, null, false, null, defaultValue, min, max, null, null, false));
            return this;
        }

        public Builder buttonRow(String key, CharSequence title, SettingsAction action) {
            rows.add(new SettingsRow(SettingsRow.Type.BUTTON, key, title, null, false, null, 0, 0, 0, null, action, false));
            return this;
        }

        public Builder infoRow(CharSequence text) {
            rows.add(new SettingsRow(SettingsRow.Type.INFO, null, text, null, false, null, 0, 0, 0, null, null, false));
            return this;
        }

        public Builder divider() {
            rows.add(new SettingsRow(SettingsRow.Type.DIVIDER, null, null, null, false, null, 0, 0, 0, null, null, false));
            return this;
        }

        public SettingsSpec build() {
            return new SettingsSpec(new ArrayList<>(rows));
        }
    }
}
