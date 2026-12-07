/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.ui.declarative;

public final class Border {

    private final double width;
    private final String color;
    private final double radius;

    public Border(double width, String color, double radius) {
        this.width = width;
        this.color = color != null ? color : "";
        this.radius = radius;
    }

    public double width() {
        return width;
    }

    public String color() {
        return color;
    }

    public double radius() {
        return radius;
    }
}
