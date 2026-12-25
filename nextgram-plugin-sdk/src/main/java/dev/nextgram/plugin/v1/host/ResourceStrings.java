/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.host;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class ResourceStrings {

    public static final String APP_NAME = "app.name";
    public static final String SETTINGS_TITLE = "settings.title";
    public static final String SETTINGS_GENERAL = "settings.general";
    public static final String CHAT_LIST_TITLE = "chat_list.title";
    public static final String TAB_CHATS = "tab.chats";
    public static final String TAB_CONTACTS = "tab.contacts";
    public static final String PROFILE_TITLE = "profile.title";
    public static final String PLUGIN_UI_PREFIX = "plugin.ui.";

    private static final Set<String> ALL = Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList(
            APP_NAME,
            SETTINGS_TITLE,
            SETTINGS_GENERAL,
            CHAT_LIST_TITLE,
            TAB_CHATS,
            TAB_CONTACTS,
            PROFILE_TITLE
    )));

    private static final List<String> DENIED_PREFIXES = Collections.unmodifiableList(Arrays.asList(
            "login.",
            "passcode.",
            "payment.",
            "permission.",
            "consent.",
            "warning.",
            "secret.",
            "plugin_manager."
    ));

    private ResourceStrings() {
    }

    public static Set<String> all() {
        return ALL;
    }

    public static List<String> deniedPrefixes() {
        return DENIED_PREFIXES;
    }
}
