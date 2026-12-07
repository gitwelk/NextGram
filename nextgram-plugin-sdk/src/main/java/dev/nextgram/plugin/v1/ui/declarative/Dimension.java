/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.ui.declarative;

public final class Dimension {

    public enum Type {
        DP,
        MATCH,
        WRAP
    }

    private static final Dimension MATCH = new Dimension(Type.MATCH, 0d);
    private static final Dimension WRAP = new Dimension(Type.WRAP, 0d);

    private final Type type;
    private final double dp;

    private Dimension(Type type, double dp) {
        this.type = type;
        this.dp = dp;
    }

    public static Dimension ofDp(double dp) {
        return new Dimension(Type.DP, dp);
    }

    public static Dimension match() {
        return MATCH;
    }

    public static Dimension wrap() {
        return WRAP;
    }

    public Type type() {
        return type;
    }

    public double dp() {
        return dp;
    }

    public boolean isDp() {
        return type == Type.DP;
    }
}
