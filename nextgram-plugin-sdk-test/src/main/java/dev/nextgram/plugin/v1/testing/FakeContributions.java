/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.testing;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import dev.nextgram.plugin.v1.Contributions;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.Registration;
import dev.nextgram.plugin.v1.ui.ChatToolbarAction;
import dev.nextgram.plugin.v1.ui.MessageAction;
import dev.nextgram.plugin.v1.ui.SettingsEntry;
import dev.nextgram.plugin.v1.ui.menu.MessageMenuProvider;

public final class FakeContributions implements Contributions {

    private final PluginPermissions permissions;
    private final List<SettingsEntry> settings = new ArrayList<>();
    private final List<MessageAction> messageActions = new ArrayList<>();
    private final List<ChatToolbarAction> chatToolbarActions = new ArrayList<>();
    private final List<MessageMenuProvider> messageMenuProviders = new ArrayList<>();

    public FakeContributions(PluginPermissions permissions) {
        this.permissions = permissions;
    }

    public List<SettingsEntry> settings() {
        return Collections.unmodifiableList(settings);
    }

    public List<MessageAction> messageActions() {
        return Collections.unmodifiableList(messageActions);
    }

    public List<ChatToolbarAction> chatToolbarActions() {
        return Collections.unmodifiableList(chatToolbarActions);
    }

    public List<MessageMenuProvider> messageMenuProviders() {
        return Collections.unmodifiableList(messageMenuProviders);
    }

    @Override
    public Registration addSettingsEntry(SettingsEntry entry) {
        permissions.require(Permissions.UI_SETTINGS);
        return add(settings, entry, entry.id());
    }

    @Override
    public Registration addMessageAction(MessageAction action) {
        permissions.require(Permissions.UI_CHAT);
        if (action.permission() != null) {
            permissions.require(action.permission());
        }
        return add(messageActions, action, action.id());
    }

    @Override
    public Registration addChatToolbarAction(ChatToolbarAction action) {
        permissions.require(Permissions.UI_CHAT);
        if (action.permission() != null) {
            permissions.require(action.permission());
        }
        return add(chatToolbarActions, action, action.id());
    }

    @Override
    public Registration addMessageMenuProvider(MessageMenuProvider provider) {
        permissions.require(Permissions.UI_CHAT);
        return add(messageMenuProviders, provider, "menu");
    }

    private static <T> Registration add(List<T> target, T item, String id) {
        target.add(item);
        return new Registration() {
            private boolean active = true;

            @Override
            public void close() {
                active = false;
                target.remove(item);
            }

            @Override
            public boolean isActive() {
                return active;
            }

            @Override
            public String contributionId() {
                return id;
            }
        };
    }
}
