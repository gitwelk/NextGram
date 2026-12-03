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
     * Registers a contribution for a host insertion point.
     *
     * @return a registration that removes the contribution
     */
    Registration addSlot(SlotKey key, SlotContribution contribution);

    boolean isReplaced(ScreenKey key);
}
