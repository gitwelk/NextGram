/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.ui.declarative;

public final class TextSpan {

    private final String text;
    private final boolean bold;
    private final boolean italic;
    private final boolean mono;
    private final String color;
    private final String onPress;

    public TextSpan(String text, boolean bold, boolean italic, boolean mono, String color, String onPress) {
        this.text = text != null ? text : "";
        this.bold = bold;
        this.italic = italic;
        this.mono = mono;
        this.color = color != null ? color : "";
        this.onPress = onPress != null ? onPress : "";
    }

    public String text() {
        return text;
    }

    public boolean bold() {
        return bold;
    }

    public boolean italic() {
        return italic;
    }

    public boolean mono() {
        return mono;
    }

    public String color() {
        return color;
    }

    public String onPress() {
        return onPress;
    }
}
