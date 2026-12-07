/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.android;

/**
 * Immutable host insets in pixels.
 *
 * <p>{@code statusBar}, {@code navigationBar} and {@code ime} report system bar and keyboard
 * sizes. {@code left}, {@code right}, {@code top} and {@code bottom} report the remaining safe
 * content edges.
 */
public final class ScreenInsets {

    private final int statusBar;
    private final int navigationBar;
    private final int ime;
    private final int left;
    private final int right;
    private final int top;
    private final int bottom;

    private ScreenInsets(int statusBar, int navigationBar, int ime, int left, int right, int top,
                         int bottom) {
        this.statusBar = statusBar;
        this.navigationBar = navigationBar;
        this.ime = ime;
        this.left = left;
        this.right = right;
        this.top = top;
        this.bottom = bottom;
    }

    /**
     * Creates an insets snapshot from non-negative pixel values.
     *
     * @throws IllegalArgumentException if any value is negative
     */
    public static ScreenInsets of(int statusBar, int navigationBar, int ime, int left, int right,
                                  int top, int bottom) {
        if (statusBar < 0 || navigationBar < 0 || ime < 0 || left < 0 || right < 0 || top < 0
                || bottom < 0) {
            throw new IllegalArgumentException("Screen insets must be non-negative");
        }
        return new ScreenInsets(statusBar, navigationBar, ime, left, right, top, bottom);
    }

    public int statusBar() {
        return statusBar;
    }

    public int navigationBar() {
        return navigationBar;
    }

    public int ime() {
        return ime;
    }

    public int left() {
        return left;
    }

    public int right() {
        return right;
    }

    public int top() {
        return top;
    }

    public int bottom() {
        return bottom;
    }
}
