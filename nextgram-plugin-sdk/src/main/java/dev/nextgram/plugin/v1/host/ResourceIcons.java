/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.host;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

public final class ResourceIcons {

    public static final String CHAT_ACTION_REPLY = "chat.action.reply";
    public static final String CHAT_ACTION_FORWARD = "chat.action.forward";
    public static final String CHAT_ACTION_DELETE = "chat.action.delete";
    public static final String SETTINGS_ICON = "settings.icon";
    public static final String TAB_CHAT = "tab.chat";
    public static final String TAB_CONTACTS = "tab.contacts";
    public static final String TAB_PROFILE = "tab.profile";
    public static final String CHATLIST_BADGE = "chatlist.badge";

    private static final Set<String> ALL = Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList(
            CHAT_ACTION_REPLY,
            CHAT_ACTION_FORWARD,
            CHAT_ACTION_DELETE,
            SETTINGS_ICON,
            TAB_CHAT,
            TAB_CONTACTS,
            TAB_PROFILE,
            CHATLIST_BADGE
    )));

    private ResourceIcons() {
    }

    public static Set<String> all() {
        return ALL;
    }
}
