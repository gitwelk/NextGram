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
 * Identifies a host screen that can be replaced by a plugin. The catalogue is
 * host-owned; {@link #of(String)} accepts only catalogued, non-protected ids.
 */
public final class ScreenKey {

    public static final ScreenKey CHAT_LIST = new ScreenKey("chat_list");
    public static final ScreenKey CHAT = new ScreenKey("chat");
    public static final ScreenKey SETTINGS = new ScreenKey("settings");
    public static final ScreenKey PROFILE = new ScreenKey("profile");
    public static final ScreenKey MAIN_NAVIGATION = new ScreenKey("main_navigation");
    public static final ScreenKey CONTACTS = new ScreenKey("contacts");
    public static final ScreenKey CHAT_TOPICS = new ScreenKey("chat_topics");
    public static final ScreenKey CHAT_EDIT = new ScreenKey("chat_edit");
    public static final ScreenKey CHAT_MEMBERS = new ScreenKey("chat_members");
    public static final ScreenKey INVITE_LINKS = new ScreenKey("invite_links");
    public static final ScreenKey GROUP_CREATE = new ScreenKey("group_create");
    public static final ScreenKey CHANNEL_CREATE = new ScreenKey("channel_create");
    public static final ScreenKey THEME = new ScreenKey("theme");
    public static final ScreenKey DATA = new ScreenKey("data");

    private static final Map<String, ScreenKey> CATALOGUE;

    static {
        Map<String, ScreenKey> catalogue = new LinkedHashMap<>();
        catalogue.put(CHAT_LIST.id, CHAT_LIST);
        catalogue.put(CHAT.id, CHAT);
        catalogue.put(SETTINGS.id, SETTINGS);
        catalogue.put(PROFILE.id, PROFILE);
        catalogue.put(MAIN_NAVIGATION.id, MAIN_NAVIGATION);
        catalogue.put(CONTACTS.id, CONTACTS);
        catalogue.put(CHAT_TOPICS.id, CHAT_TOPICS);
        catalogue.put(CHAT_EDIT.id, CHAT_EDIT);
        catalogue.put(CHAT_MEMBERS.id, CHAT_MEMBERS);
        catalogue.put(INVITE_LINKS.id, INVITE_LINKS);
        catalogue.put(GROUP_CREATE.id, GROUP_CREATE);
        catalogue.put(CHANNEL_CREATE.id, CHANNEL_CREATE);
        catalogue.put(THEME.id, THEME);
        catalogue.put(DATA.id, DATA);
        CATALOGUE = Collections.unmodifiableMap(catalogue);
    }

    private final String id;

    private ScreenKey(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static ScreenKey of(String id) {
        ScreenKey key = id != null ? CATALOGUE.get(id) : null;
        if (key == null) {
            throw new IllegalArgumentException("Unknown or protected screen key: " + id);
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
        if (!(other instanceof ScreenKey)) {
            return false;
        }
        return id.equals(((ScreenKey) other).id);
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
