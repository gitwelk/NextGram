/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.android;

/**
 * Floating overlay registration for a plugin. Overlays are attached to the host activity
 * content and never use {@code SYSTEM_ALERT_WINDOW}.
 */
public interface OverlayHost {

    int MAX_OVERLAYS_PER_PLUGIN = 3;

    /**
     * Shows a declarative floating overlay.
     *
     * @throws dev.nextgram.plugin.v1.PermissionDeniedException when {@code ui.overlay}
     *         is not granted
     * @throws IllegalArgumentException when the spec is invalid or the plugin already
     *         shows {@link #MAX_OVERLAYS_PER_PLUGIN} overlays
     */
    OverlayHandle show(OverlaySpec spec, DeclarativeOverlay overlay);

    int count();
}
