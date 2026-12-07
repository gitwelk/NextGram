/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.android;

/**
 * A live floating overlay. Closing the handle removes the view immediately.
 */
public interface OverlayHandle {

    String id();

    /**
     * Requests a fresh declarative tree from the plugin.
     */
    void update();

    /**
     * Removes the overlay and releases its view.
     */
    void dismiss();

    boolean isVisible();
}
