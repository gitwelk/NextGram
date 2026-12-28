package dev.nextgram.plugin.host;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import dev.nextgram.plugin.v1.Permissions;

final class BuiltInPlugins {

    static final class Definition {
        final String id;
        final String name;
        final String version;
        final int versionCode;
        final String author;
        final String description;
        final String license;
        final String entryPoint;
        final boolean core;
        final Set<String> permissions;

        Definition(
                String id,
                String name,
                String version,
                int versionCode,
                String author,
                String description,
                String license,
                String entryPoint,
                boolean core,
                String... permissions
        ) {
            this.id = id;
            this.name = name;
            this.version = version;
            this.versionCode = versionCode;
            this.author = author;
            this.description = description;
            this.license = license;
            this.entryPoint = entryPoint;
            this.core = core;
            this.permissions = Collections.unmodifiableSet(
                    new LinkedHashSet<>(Arrays.asList(permissions)));
        }
    }

    private static final List<Definition> ALL = Arrays.asList(
            new Definition(
                    "app.nextgram.builtin.pluginmanager",
                    "Plugin Manager",
                    "1.0.0",
                    1,
                    "NextGram",
                    "Core plugin manager and installer UI.",
                    "GPL-3.0",
                    "dev.nextgram.builtin.pluginmanager.PluginManagerPlugin",
                    true,
                    Permissions.UI_SETTINGS
            ),
            new Definition(
                    "app.nextgram.builtin.updates",
                    "Updates",
                    "1.0.0",
                    1,
                    "NextGram",
                    "NextGram update checker and downloader.",
                    "GPL-3.0",
                    "dev.nextgram.builtin.updates.UpdatesPlugin",
                    true,
                    Permissions.UI_SETTINGS
            ),
            new Definition(
                    "app.nextgram.builtin.community",
                    "Community",
                    "1.0.0",
                    1,
                    "NextGram",
                    "Project channel and source code links.",
                    "GPL-3.0",
                    "dev.nextgram.builtin.community.CommunityPlugin",
                    false,
                    Permissions.UI_SETTINGS
            ),
            new Definition(
                    "app.nextgram.builtin.messageinfo",
                    "Message Info",
                    "1.0.0",
                    1,
                    "NextGram",
                    "Shows message details in the message menu.",
                    "GPL-3.0",
                    "dev.nextgram.builtin.messageinfo.MessageInfoPlugin",
                    false,
                    Permissions.UI_CHAT,
                    Permissions.MESSAGES_READ,
                    Permissions.CHATS_READ,
                    Permissions.CLIPBOARD_WRITE
            ),
            new Definition(
                    "app.nextgram.builtin.nextwsproxy",
                    "Next-WS-Proxy",
                    "1.0.0",
                    1,
                    "NextGram",
                    "WebSocket transport that bypasses Telegram blocks without a VPN.",
                    "GPL-3.0",
                    "dev.nextgram.builtin.nextwsproxy.NextWsProxyPlugin",
                    false,
                    Permissions.UI_SETTINGS
            )
    );

    static List<Definition> all() {
        return ALL;
    }

    static int orderOf(String id) {
        for (int i = 0; i < ALL.size(); i++) {
            if (ALL.get(i).id.equals(id)) {
                return i;
            }
        }
        return Integer.MAX_VALUE;
    }

    private BuiltInPlugins() {
    }
}
