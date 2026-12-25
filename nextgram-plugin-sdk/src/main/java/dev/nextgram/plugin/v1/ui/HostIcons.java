/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.ui;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

public final class HostIcons {

    public static final String MSG_INFO = "msg_info";
    public static final String MSG_SETTINGS = "msg_settings";
    public static final String MSG_DELETE = "msg_delete";
    public static final String MSG_ADD = "msg_add";
    public static final String MSG_STATS = "msg_stats";
    public static final String MSG_SHARE = "msg_share";
    public static final String MSG_FORWARD = "msg_forward";
    public static final String MSG_GALLERY = "msg_gallery";
    public static final String MSG_DOWNLOAD = "msg_download";
    public static final String MSG_COPY = "msg_copy";
    public static final String MSG_HELP = "msg_help";
    public static final String MSG_QUESTION = "msg_question";
    public static final String MSG_TRANSLATE = "msg_translate";
    public static final String MSG_PREMIUM_TRANSLATE = "msg_premium_translate";
    public static final String NEXT_PLUGIN_MANAGER = "next_plugin_manager";
    public static final String NEXT_WS_PROXY = "next_ws_proxy";

    private static final Set<String> ALL = Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList(
            MSG_INFO,
            MSG_SETTINGS,
            MSG_DELETE,
            MSG_ADD,
            MSG_STATS,
            MSG_SHARE,
            MSG_FORWARD,
            MSG_GALLERY,
            MSG_DOWNLOAD,
            MSG_COPY,
            MSG_HELP,
            MSG_QUESTION,
            MSG_TRANSLATE,
            MSG_PREMIUM_TRANSLATE,
            NEXT_PLUGIN_MANAGER,
            NEXT_WS_PROXY
    )));

    private HostIcons() {
    }

    public static Set<String> all() {
        return ALL;
    }
}
