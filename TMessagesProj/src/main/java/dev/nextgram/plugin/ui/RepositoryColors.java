package dev.nextgram.plugin.ui;

import android.graphics.Color;

final class RepositoryColors {

    private RepositoryColors() {
    }

    static Integer accent(String value) {
        if (value == null || value.length() != 7 || value.charAt(0) != '#') {
            return null;
        }
        try {
            return Color.parseColor(value);
        } catch (IllegalArgumentException error) {
            return null;
        }
    }
}
