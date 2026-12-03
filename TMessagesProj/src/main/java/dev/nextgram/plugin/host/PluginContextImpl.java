package dev.nextgram.plugin.host;

import android.content.Context;
import android.content.pm.PackageManager;

import java.util.List;


import dev.nextgram.plugin.v1.Accounts;
import dev.nextgram.plugin.v1.AppEvent;
import dev.nextgram.plugin.v1.Chats;
import dev.nextgram.plugin.v1.Contributions;
import dev.nextgram.plugin.v1.Event;
import dev.nextgram.plugin.v1.EventListener;
import dev.nextgram.plugin.v1.EventPriority;
import dev.nextgram.plugin.v1.Events;
import dev.nextgram.plugin.v1.HostInfo;
import dev.nextgram.plugin.v1.Interceptors;
import dev.nextgram.plugin.v1.Messages;
import dev.nextgram.plugin.v1.NextGramPlugin;
import dev.nextgram.plugin.v1.OutgoingMessageInterceptor;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PlatformHost;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.PluginInfo;
import dev.nextgram.plugin.v1.PluginKind;
import dev.nextgram.plugin.v1.PluginLogger;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.PluginScheduler;
import dev.nextgram.plugin.v1.PluginStorage;
import dev.nextgram.plugin.v1.PluginUi;
import dev.nextgram.plugin.v1.Registration;
import dev.nextgram.plugin.v1.ServiceKey;
import dev.nextgram.plugin.v1.Services;
import dev.nextgram.plugin.v1.Subscription;
import dev.nextgram.plugin.v1.android.AndroidHost;
import dev.nextgram.plugin.v1.events.MessageEvent;
import dev.nextgram.plugin.v1.host.AppearanceHost;
import dev.nextgram.plugin.v1.ui.ChatToolbarAction;
import dev.nextgram.plugin.v1.ui.MessageAction;
import dev.nextgram.plugin.v1.ui.SettingsEntry;

final class PluginContextImpl implements PluginContext {

    private final PluginRuntime runtime;
    private final Context appContext;
    private final InstalledPlugin descriptor;
    private final NextGramPlugin plugin;
    private final PluginSchedulerImpl scheduler;
    private final PluginStorage storage;
    private final PluginLogger logger;
    private final PluginPermissions permissions;
    private final Accounts accounts;
    private final Chats chats;
    private final Messages messages;
    private final PluginUi ui;
    private final PluginInfo info;
    private final HostInfo hostInfo;
    private final Services services;
    private final AppearanceHost appearance;
    private final AndroidHost androidHost;

    PluginContextImpl(
            PluginRuntime runtime,
            Context appContext,
            InstalledPlugin descriptor,
            NextGramPlugin plugin,
            PluginSchedulerImpl scheduler,
            PluginLogger logger
    ) {
        this.runtime = runtime;
        this.appContext = appContext;
        this.descriptor = descriptor;
        this.plugin = plugin;
        this.scheduler = scheduler;
        this.storage = new PluginStorageImpl(appContext, descriptor.id());
        this.logger = logger;
        this.permissions = new PluginPermissionsImpl(runtime, descriptor.id(), descriptor.granted());
        this.accounts = new PluginAccountsImpl(permissions);
        this.chats = new PluginChatsImpl(permissions);
        this.messages = new PluginMessagesImpl(permissions);
        this.ui = new PluginUiImpl(appContext, permissions);
        this.info = PluginInfo.builder(
                descriptor.id(), descriptor.name(), descriptor.version(), descriptor.versionCode(),
                descriptor.kind() != null ? descriptor.kind() : PluginKind.CODE)
                .author(descriptor.author())
                .description(descriptor.description())
                .license(descriptor.license())
                .builtIn(descriptor.builtIn())
                .developer(descriptor.developer())
                .unsigned(descriptor.unsigned())
                .build();
        this.hostInfo = readHostInfo(appContext);
        this.appearance = new AppearanceHostImpl(runtime, descriptor.id(), permissions);
        this.androidHost = new AndroidHostImpl(runtime, this, permissions);
        this.services = new Services() {
            @Override
            public <T> Registration register(ServiceKey<T> key, T provider) {
                return runtime.services().register(descriptor.id(), key, provider);
            }

            @Override
            public <T> T get(ServiceKey<T> key) {
                return runtime.services().get(key);
            }

            @Override
            public <T> List<T> all(ServiceKey<T> key) {
                return runtime.services().all(key);
            }

            @Override
            public <T> void select(ServiceKey<T> key, String providerId) {
                runtime.services().select(key, providerId);
            }
        };
    }

    private static HostInfo readHostInfo(Context context) {
        int versionCode = 0;
        String versionName = "NextGram";
        try {
            android.content.pm.PackageInfo packageInfo = context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0);
            versionCode = packageInfo.versionCode;
            versionName = packageInfo.versionName;
        } catch (PackageManager.NameNotFoundException ignored) {
        }
        return new HostInfo(versionName, versionCode, 1, android.os.Build.VERSION.SDK_INT);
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
    public PluginStorage storage() {
        return storage;
    }

    @Override
    public PluginScheduler scheduler() {
        return scheduler;
    }

    @Override
    public PluginLogger logger() {
        return logger;
    }

    @Override
    public PluginUi ui() {
        return ui;
    }

    @Override
    public PluginPermissions permissions() {
        return permissions;
    }

    @Override
    public Accounts accounts() {
        return accounts;
    }

    @Override
    public Chats chats() {
        return chats;
    }

    @Override
    public Messages messages() {
        return messages;
    }

    @Override
    public Contributions contributions() {
        return new ContributionsImpl();
    }

    @Override
    public Events events() {
        return new EventsImpl();
    }

    @Override
    public Interceptors interceptors() {
        return new InterceptorsImpl();
    }

    @Override
    public Services services() {
        return services;
    }

    @Override
    public <T extends PlatformHost> T require(Class<T> type) {
        if (type == AppearanceHost.class) {
            return type.cast(appearance);
        }
        if (type == AndroidHost.class) {
            return type.cast(androidHost);
        }
        throw new UnsupportedOperationException("Platform host is not available: " + type.getName());
    }

    void onPermissionRevoked(String permission) {
        ((PluginPermissionsImpl) permissions).revoke(permission);
        PluginGuard.call(descriptor.id(), "onPermissionRevoked", () -> plugin.onPermissionRevoked(permission));
    }

    void onAppEvent(AppEvent event) {
        PluginGuard.call(descriptor.id(), "onAppEvent", () -> plugin.onAppEvent(event));
    }

    PluginPermissionsImpl permissionsImpl() {
        return (PluginPermissionsImpl) permissions;
    }

    InstalledPlugin descriptor() {
        return descriptor;
    }

    private final class ContributionsImpl implements Contributions {
        @Override
        public Registration addSettingsEntry(SettingsEntry entry) {
            permissions.require(Permissions.UI_SETTINGS);
            return runtime.contributionRegistry().addSettings(descriptor.id(), entry);
        }

        @Override
        public Registration addMessageAction(MessageAction action) {
            permissions.require(Permissions.UI_CHAT);
            if (action.permission() != null) {
                permissions.require(action.permission());
            }
            return runtime.contributionRegistry().addMessageAction(descriptor.id(), action);
        }

        @Override
        public Registration addChatToolbarAction(ChatToolbarAction action) {
            permissions.require(Permissions.UI_CHAT);
            if (action.permission() != null) {
                permissions.require(action.permission());
            }
            return runtime.contributionRegistry().addChatToolbarAction(descriptor.id(), action);
        }
    }

    private final class EventsImpl implements Events {
        @Override
        public <T extends Event> Subscription subscribe(Class<T> type, EventListener<T> listener) {
            return subscribe(type, EventPriority.NORMAL, listener);
        }

        @Override
        public <T extends Event> Subscription subscribe(Class<T> type, EventPriority priority, EventListener<T> listener) {
            if (type == MessageEvent.class) {
                permissions.require(Permissions.MESSAGES_READ);
            }
            return runtime.eventBus().subscribe(descriptor.id(), type, priority, listener, scheduler);
        }
    }

    private final class InterceptorsImpl implements Interceptors {
        @Override
        public Registration addOutgoingMessageInterceptor(OutgoingMessageInterceptor interceptor) {
            permissions.require(Permissions.MESSAGES_SEND);
            return runtime.interceptors().add(descriptor.id(), interceptor);
        }
    }
}
