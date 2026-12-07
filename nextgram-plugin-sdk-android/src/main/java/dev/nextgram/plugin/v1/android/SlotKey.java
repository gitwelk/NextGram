/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.android;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Identifies a host insertion point for a slot contribution.
 */
public final class SlotKey {

    public static final SlotKey CHAT_LIST_HEADER = new SlotKey("chat_list_header");
    public static final SlotKey CHAT_LIST_FOOTER = new SlotKey("chat_list_footer");
    public static final SlotKey SETTINGS_HEADER = new SlotKey("settings_header");
    public static final SlotKey SETTINGS_FOOTER = new SlotKey("settings_footer");
    public static final SlotKey CHAT_HEADER = new SlotKey("chat_header");
    public static final SlotKey CHAT_COMPOSER = new SlotKey("chat_composer");
    public static final SlotKey PROFILE_HEADER = new SlotKey("profile_header");
    public static final SlotKey MAIN_NAVIGATION_START = new SlotKey("main_navigation_start");
    public static final SlotKey MAIN_NAVIGATION_END = new SlotKey("main_navigation_end");
    public static final SlotKey MESSAGE_BUBBLE_FOOTER = new SlotKey("message_bubble_footer");
    public static final SlotKey MESSAGE_BUBBLE_HEADER = new SlotKey("message_bubble_header");
    public static final SlotKey CHAT_LIST_ITEM_BADGE = new SlotKey("chat_list_item_badge");
    public static final SlotKey NOTIFICATION_FOOTER = new SlotKey("notification_footer");

    private static final Map<String, SlotKey> CATALOGUE;

    static {
        Map<String, SlotKey> catalogue = new LinkedHashMap<>();
        catalogue.put(CHAT_LIST_HEADER.id, CHAT_LIST_HEADER);
        catalogue.put(CHAT_LIST_FOOTER.id, CHAT_LIST_FOOTER);
        catalogue.put(SETTINGS_HEADER.id, SETTINGS_HEADER);
        catalogue.put(SETTINGS_FOOTER.id, SETTINGS_FOOTER);
        catalogue.put(CHAT_HEADER.id, CHAT_HEADER);
        catalogue.put(CHAT_COMPOSER.id, CHAT_COMPOSER);
        catalogue.put(PROFILE_HEADER.id, PROFILE_HEADER);
        catalogue.put(MAIN_NAVIGATION_START.id, MAIN_NAVIGATION_START);
        catalogue.put(MAIN_NAVIGATION_END.id, MAIN_NAVIGATION_END);
        catalogue.put(MESSAGE_BUBBLE_FOOTER.id, MESSAGE_BUBBLE_FOOTER);
        catalogue.put(MESSAGE_BUBBLE_HEADER.id, MESSAGE_BUBBLE_HEADER);
        catalogue.put(CHAT_LIST_ITEM_BADGE.id, CHAT_LIST_ITEM_BADGE);
        catalogue.put(NOTIFICATION_FOOTER.id, NOTIFICATION_FOOTER);
        CATALOGUE = Collections.unmodifiableMap(catalogue);
    }

    private final String id;

    private SlotKey(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static SlotKey of(String id) {
        SlotKey key = id != null ? CATALOGUE.get(id) : null;
        if (key == null) {
            throw new IllegalArgumentException("Unknown slot key: " + id);
        }
        return key;
    }

    public static Set<String> catalogue() {
        return CATALOGUE.keySet();
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof SlotKey)) {
            return false;
        }
        return id.equals(((SlotKey) other).id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return id;
    }
}
