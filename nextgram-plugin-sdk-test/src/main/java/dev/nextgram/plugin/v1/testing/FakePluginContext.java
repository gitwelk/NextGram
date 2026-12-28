/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.testing;

import java.util.LinkedHashMap;
import java.util.Map;

import dev.nextgram.plugin.v1.Automation;
import dev.nextgram.plugin.v1.ChatAdmin;
import dev.nextgram.plugin.v1.Files;
import dev.nextgram.plugin.v1.HostInfo;
import dev.nextgram.plugin.v1.Http;
import dev.nextgram.plugin.v1.Integrations;
import dev.nextgram.plugin.v1.Media;
import dev.nextgram.plugin.v1.Notifications;
import dev.nextgram.plugin.v1.PlatformHost;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.PluginInfo;
import dev.nextgram.plugin.v1.PluginKind;
import dev.nextgram.plugin.v1.host.AppearanceHost;
import dev.nextgram.plugin.v1.host.DeletedMessagesHost;
import dev.nextgram.plugin.v1.host.FontHost;
import dev.nextgram.plugin.v1.host.PrivacyHost;
import dev.nextgram.plugin.v1.host.TransferSpeedHost;
import dev.nextgram.plugin.v1.host.ProtectedContentHost;
import dev.nextgram.plugin.v1.host.ResourcesHost;
import dev.nextgram.plugin.v1.host.WallpaperHost;

public final class FakePluginContext implements PluginContext {

    private final PluginInfo info;
    private final HostInfo hostInfo;
    private final FakePluginPermissions permissions;
    private final FakePluginStorage storage;
    private final FakePluginScheduler scheduler;
    private final FakePluginLogger logger;
    private final FakePluginUi ui;
    private final FakeAccounts accounts;
    private final FakeUsers users;
    private final FakeChats chats;
    private final FakeMessages messages;
    private final FakeContributions contributions;
    private final FakeEvents events;
    private final FakeInterceptors interceptors;
    private final FakeServices services;
    private final Map<Class<? extends PlatformHost>, PlatformHost> hosts = new LinkedHashMap<>();

    private FakePluginContext(Builder builder) {
        this.info = builder.info != null
                ? builder.info
                : PluginInfo.builder("com.example.test", "Test Plugin", "1.0.0", 1, PluginKind.CODE).build();
        this.hostInfo = builder.hostInfo != null
                ? builder.hostInfo
                : new HostInfo("13.4.6", 13460, 1, 36);
        this.permissions = new FakePluginPermissions(builder.permissions);
        this.storage = new FakePluginStorage();
        this.scheduler = new FakePluginScheduler();
        this.logger = new FakePluginLogger();
        this.ui = new FakePluginUi();
        this.accounts = new FakeAccounts(permissions);
        this.users = new FakeUsers(permissions);
        this.chats = new FakeChats(permissions);
        this.messages = new FakeMessages(permissions);
        this.contributions = new FakeContributions(permissions);
        this.events = new FakeEvents();
        this.interceptors = new FakeInterceptors(permissions);
        this.services = new FakeServices();
        hosts.put(AppearanceHost.class, new FakeAppearanceHost(permissions));
        hosts.put(PrivacyHost.class, new FakePrivacyHost(permissions));
        hosts.put(TransferSpeedHost.class, new FakeTransferSpeedHost(permissions));
        hosts.put(DeletedMessagesHost.class, new FakeDeletedMessagesHost(permissions));
        hosts.put(ProtectedContentHost.class, new FakeProtectedContentHost(permissions));
        hosts.put(FontHost.class, new FakeFontHost(permissions));
        hosts.put(WallpaperHost.class, new FakeWallpaperHost(permissions));
        hosts.put(ResourcesHost.class, new FakeResourcesHost(permissions, info.id()));
    }

    public static Builder builder() {
        return new Builder();
    }

    public <T extends PlatformHost> FakePluginContext registerHost(Class<T> type, T instance) {
        hosts.put(type, instance);
        return this;
    }

    @Override
    public PluginInfo info() {
        return info;
    }

    @Override
    public HostInfo host() {
        return hostInfo;
    }

    @Override
    public FakePluginStorage storage() {
        return storage;
    }

    @Override
    public FakePluginScheduler scheduler() {
        return scheduler;
    }

    @Override
    public FakePluginLogger logger() {
        return logger;
    }

    @Override
    public FakePluginUi ui() {
        return ui;
    }

    @Override
    public FakePluginPermissions permissions() {
        return permissions;
    }

    @Override
    public FakeAccounts accounts() {
        return accounts;
    }

    @Override
    public FakeUsers users() {
        return users;
    }

    @Override
    public FakeChats chats() {
        return chats;
    }

    @Override
    public FakeMessages messages() {
        return messages;
    }

    @Override
    public ChatAdmin chatAdmin() {
        throw new UnsupportedOperationException("ChatAdmin fake is not configured");
    }

    @Override
    public Automation automation() {
        throw new UnsupportedOperationException("Automation fake is not configured");
    }

    @Override
    public Http http() {
        throw new UnsupportedOperationException("Http fake is not configured");
    }

    @Override
    public Media media() {
        throw new UnsupportedOperationException("Media fake is not configured");
    }

    @Override
    public Notifications notifications() {
        throw new UnsupportedOperationException("Notifications fake is not configured");
    }

    @Override
    public Files files() {
        throw new UnsupportedOperationException("Files fake is not configured");
    }

    @Override
    public Integrations integrations() {
        throw new UnsupportedOperationException("Integrations fake is not configured");
    }

    @Override
    public FakeContributions contributions() {
        return contributions;
    }

    @Override
    public FakeEvents events() {
        return events;
    }

    @Override
    public FakeInterceptors interceptors() {
        return interceptors;
    }

    @Override
    public FakeServices services() {
        return services;
    }

    @Override
    public <T extends PlatformHost> T require(Class<T> type) {
        PlatformHost host = hosts.get(type);
        if (host == null) {
            throw new UnsupportedOperationException("Platform host is not available in fake context: " + type.getName());
        }
        return type.cast(host);
    }

    public static final class Builder {
        private PluginInfo info;
        private HostInfo hostInfo;
        private String[] permissions = new String[0];

        private Builder() {
        }

        public Builder info(PluginInfo info) {
            this.info = info;
            return this;
        }

        public Builder hostInfo(HostInfo hostInfo) {
            this.hostInfo = hostInfo;
            return this;
        }

        public Builder permissions(String... permissions) {
            this.permissions = permissions != null ? permissions.clone() : new String[0];
            return this;
        }

        public FakePluginContext build() {
            return new FakePluginContext(this);
        }
    }
}
