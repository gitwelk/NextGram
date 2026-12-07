/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.android;

import dev.nextgram.plugin.v1.Registration;

/**
 * Screen and slot registration for a plugin.
 */
public interface Screens {

    /**
     * Registers a factory that replaces a host screen.
     *
     * @return a registration that removes the factory
     */
    Registration replace(ScreenKey key, PluginScreenFactory factory);

    /**
     * Registers a host-rendered declarative screen.
     *
     * @return a registration that removes the screen
     */
    Registration replace(ScreenKey key, DeclarativeScreen screen);

    /**
     * Registers a contribution for a host insertion point.
     *
     * @return a registration that removes the contribution
     */
    Registration addSlot(SlotKey key, SlotContribution contribution);

    /**
     * Registers a host-rendered declarative slot.
     *
     * @return a registration that removes the contribution
     */
    Registration addSlot(SlotKey key, DeclarativeSlot slot);

    boolean isReplaced(ScreenKey key);
}
