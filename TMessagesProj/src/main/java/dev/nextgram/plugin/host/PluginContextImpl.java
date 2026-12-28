package dev.nextgram.plugin.host;

import android.content.Context;
import android.content.pm.PackageManager;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import dev.nextgram.plugin.v1.Accounts;
import dev.nextgram.plugin.v1.AppEvent;
import dev.nextgram.plugin.v1.Automation;
import dev.nextgram.plugin.v1.ChatAdmin;
import dev.nextgram.plugin.v1.Chats;
import dev.nextgram.plugin.v1.Contributions;
import dev.nextgram.plugin.v1.Event;
import dev.nextgram.plugin.v1.EventListener;
import dev.nextgram.plugin.v1.EventPriority;
import dev.nextgram.plugin.v1.Events;
import dev.nextgram.plugin.v1.Files;
import dev.nextgram.plugin.v1.HostInfo;
import dev.nextgram.plugin.v1.Http;
import dev.nextgram.plugin.v1.Integrations;
import dev.nextgram.plugin.v1.Interceptors;
import dev.nextgram.plugin.v1.Media;
import dev.nextgram.plugin.v1.Messages;
import dev.nextgram.plugin.v1.NextGramPlugin;
import dev.nextgram.plugin.v1.NotificationInterceptor;
import dev.nextgram.plugin.v1.Notifications;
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
import dev.nextgram.plugin.v1.Users;
import dev.nextgram.plugin.automation.AutomationAudit;
import dev.nextgram.plugin.automation.AutomationEngine;
import dev.nextgram.plugin.automation.AutomationLimits;
import dev.nextgram.plugin.automation.RuleMatcher;
import dev.nextgram.plugin.resources.ResourceValidator;
import dev.nextgram.plugin.v1.android.AndroidHost;
import dev.nextgram.plugin.v1.capabilities.DeleteRequest;
import dev.nextgram.plugin.v1.capabilities.ForwardRequest;
import dev.nextgram.plugin.v1.capabilities.ReactionRequest;
import dev.nextgram.plugin.v1.capabilities.SendTextRequest;
import dev.nextgram.plugin.v1.host.AppearanceHost;
import dev.nextgram.plugin.v1.host.DeletedMessagesHost;
import dev.nextgram.plugin.v1.host.FontHost;
import dev.nextgram.plugin.v1.host.PrivacyHost;
import dev.nextgram.plugin.v1.host.TransferSpeedHost;
import dev.nextgram.plugin.v1.host.ProtectedContentHost;
import dev.nextgram.plugin.v1.host.ResourcesHost;
import dev.nextgram.plugin.v1.host.WallpaperHost;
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
    private final Users users;
    private final Chats chats;
    private final Messages messages;
    private final PluginUi ui;
    private final PluginInfo info;
    private final HostInfo hostInfo;
    private final Services services;
    private final AppearanceHostImpl appearance;
    private final PrivacyHost privacy;
    private final TransferSpeedHostImpl transferSpeed;
    private final AndroidHost androidHost;
    private final InternalHostImpl internalHost;
    private final ChatAdmin chatAdmin;
    private final Automation automation;
    private final PluginHttpImpl http;
    private final PluginMediaImpl media;
    private final Notifications notifications;
    private final PluginResourcesImpl resources;
    private final PluginWallpaperImpl wallpaper;
    private final PluginFontImpl font;
    private final PluginFilesImpl files;
    private final PluginLocationImpl location;
    private final PluginContactsImpl contacts;
    private final PluginWebSocketImpl webSockets;
    private final Integrations integrations;
    private final DeletedMessagesHostImpl deletedMessages;
    private final ProtectedContentHostImpl protectedContent;
    private final AtomicBoolean closed = new AtomicBoolean();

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
        this.users = new PluginUsersImpl(permissions);
        this.chats = new PluginChatsImpl(permissions, runtime.auditLog(), descriptor.id());
        this.messages = new PluginMessagesImpl(permissions, runtime.auditLog(), descriptor.id());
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
        this.privacy = new PrivacyHostImpl(runtime, descriptor.id(), permissions);
        this.transferSpeed = new TransferSpeedHostImpl(runtime, descriptor.id(), permissions);
        this.androidHost = new AndroidHostImpl(runtime, this, permissions);
        this.internalHost = new InternalHostImpl(appContext);
        this.chatAdmin = new PluginChatAdminImpl(permissions, runtime.auditLog(), descriptor.id());
        this.http = new PluginHttpImpl(descriptor.id(), permissions, runtime.capabilityLimiter(), runtime.auditLog());
        this.media = new PluginMediaImpl(runtime, descriptor.id(), permissions, runtime.auditLog());
        this.media.setPicker(new PluginMediaPicker(appContext, descriptor.id()));
        this.notifications = new PluginNotificationsImpl(
                permissions, PluginNotificationsImpl.NotificationStore.empty());
        this.files = new PluginFilesImpl(
                appContext, descriptor.id(), permissions, runtime.auditLog());
        this.location = new PluginLocationImpl(
                appContext, descriptor.id(), permissions, runtime.auditLog());
        this.contacts = new PluginContactsImpl(
                appContext, descriptor.id(), permissions, runtime.auditLog());
        this.webSockets = new PluginWebSocketImpl(
                descriptor.id(), permissions, runtime.auditLog());
        this.integrations = new PluginIntegrationsImpl(
                new PluginClipboardImpl(appContext, descriptor.id(), permissions, runtime.auditLog()),
                location,
                contacts,
                webSockets);
        this.deletedMessages = new DeletedMessagesHostImpl(
                appContext, descriptor.id(), permissions, runtime.auditLog());
        this.protectedContent = new ProtectedContentHostImpl(
                appContext, descriptor.id(), permissions, runtime.auditLog());
        ResourceValidator resourceValidator = runtime.resourceValidator(descriptor.id());
        runtime.resourceStateMachine().registerValidator(descriptor.id(), resourceValidator);
        this.resources = new PluginResourcesImpl(
                descriptor.id(),
                permissions,
                runtime.resourceStateMachine(),
                resourceValidator,
                runtime.resourceApplier(),
                runtime.auditLog());
        this.wallpaper = new PluginWallpaperImpl(
                appContext, descriptor.id(), permissions, runtime.auditLog());
        this.font = new PluginFontImpl(
                appContext, descriptor.id(), permissions, runtime.auditLog());
        this.automation = new PluginAutomationImpl(
                descriptor.id(),
                permissions,
                new AutomationEngine(
                        descriptor.id(),
                        permissions,
                        new AutomationLimits(runtime.capabilityLimiter()),
                        new AutomationAudit(runtime.auditLog()),
                        new HostAutomationExecutor(),
                        pluginId -> runtime.isAutomationEnabled()
                                && runtime.isPluginAutomationEnabled(pluginId)
                                && permissions.isGranted(Permissions.MESSAGES_AUTOMATION),
                        runtime::isAutomationGroupConfirmed,
                        System::currentTimeMillis));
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
    public Users users() {
        return users;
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
    public ChatAdmin chatAdmin() {
        return chatAdmin;
    }

    @Override
    public Automation automation() {
        return automation;
    }

    @Override
    public Http http() {
        return http;
    }

    @Override
    public Media media() {
        return media;
    }

    @Override
    public Notifications notifications() {
        return notifications;
    }

    @Override
    public Files files() {
        return files;
    }

    @Override
    public Integrations integrations() {
        return integrations;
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
        if (type == PrivacyHost.class) {
            permissions.require(Permissions.PRIVACY_CONTROL);
            return type.cast(privacy);
        }
        if (type == TransferSpeedHost.class) {
            permissions.require(Permissions.TRANSFER_SPEED);
            return type.cast(transferSpeed);
        }
        if (type == AndroidHost.class) {
            return type.cast(androidHost);
        }
        if (type == ResourcesHost.class) {
            permissions.require(Permissions.UI_RESOURCES);
            return type.cast(resources);
        }
        if (type == WallpaperHost.class) {
            permissions.require(Permissions.UI_RESOURCES);
            return type.cast(wallpaper);
        }
        if (type == FontHost.class) {
            permissions.require(Permissions.UI_RESOURCES);
            return type.cast(font);
        }
        if (type == DeletedMessagesHost.class) {
            permissions.require(Permissions.MESSAGES_DELETED);
            return type.cast(deletedMessages);
        }
        if (type == ProtectedContentHost.class) {
            permissions.require(Permissions.PROTECTED_CONTENT);
            return type.cast(protectedContent);
        }
        if (type == dev.nextgram.plugin.internal.InternalHost.class) {
            if (descriptor.kind() == null || !descriptor.kind().isTrustedCode()) {
                throw new SecurityException("E_PERMISSION: internal access requires a Java or hybrid package");
            }
            permissions.require(Permissions.INTERNAL_ACCESS);
            if (!runtime.isInternalAccessEnabled()) {
                throw new SecurityException("E_PERMISSION: internal access is disabled");
            }
            return type.cast(internalHost);
        }
        throw new UnsupportedOperationException("Platform host is not available: " + type.getName());
    }

    void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        appearance.close();
        transferSpeed.close();
        protectedContent.close();
        scheduler.cancelAll();
        http.close();
        media.close();
        resources.close();
        wallpaper.close();
        font.close();
        deletedMessages.close();
        internalHost.close();
        files.close();
        location.close();
        contacts.close();
        webSockets.close();
    }

    boolean isClosed() {
        return closed.get();
    }

    void onPermissionRevoked(String permission) {
        ((PluginPermissionsImpl) permissions).revoke(permission);
        media.onPermissionRevoked(permission);
        if (Permissions.UI_APPEARANCE.equals(permission)) {
            appearance.clearMainNavigation();
        }
        if (Permissions.UI_RESOURCES.equals(permission)) {
            wallpaper.reset();
            font.reset();
        }
        deletedMessages.onPermissionRevoked(permission);
        protectedContent.onPermissionRevoked(permission);
        transferSpeed.onPermissionRevoked(permission);
        ((PluginIntegrationsImpl) integrations).onPermissionRevoked(permission);
        PluginGuard.call(descriptor.id(), "onPermissionRevoked", () -> plugin.onPermissionRevoked(permission));
    }

    void onAppEvent(AppEvent event) {
        if (event != null && event.type() == AppEvent.Type.STOP) {
            media.onAppBackgrounded();
            ((PluginIntegrationsImpl) integrations).onAppBackgrounded();
        }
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

        @Override
        public Registration addMessageMenuProvider(dev.nextgram.plugin.v1.ui.menu.MessageMenuProvider provider) {
            permissions.require(Permissions.UI_CHAT);
            return runtime.contributionRegistry().addMessageMenuProvider(descriptor.id(), provider);
        }
    }

    private final class EventsImpl implements Events {
        @Override
        public <T extends Event> Subscription subscribe(Class<T> type, EventListener<T> listener) {
            return subscribe(type, EventPriority.NORMAL, listener);
        }

        @Override
        public <T extends Event> Subscription subscribe(Class<T> type, EventPriority priority, EventListener<T> listener) {
            String permission = PluginEventPermissions.required(type);
            if (permission != null) {
                permissions.require(permission);
            }
            return runtime.eventBus().subscribe(
                    descriptor.id(),
                    type,
                    priority,
                    PluginEventPermissions.guard(permissions, permission, listener),
                    scheduler);
        }
    }

    private final class InterceptorsImpl implements Interceptors {
        @Override
        public Registration addOutgoingMessageInterceptor(OutgoingMessageInterceptor interceptor) {
            permissions.require(Permissions.MESSAGES_SEND);
            return runtime.interceptors().add(descriptor.id(), interceptor);
        }

        @Override
        public Registration addNotificationInterceptor(NotificationInterceptor interceptor) {
            permissions.require(Permissions.NOTIFICATIONS_MANAGE);
            Registration registration = runtime.notificationInterceptors().add(descriptor.id(), interceptor);
            runtime.auditLog().record(descriptor.id(), "interceptor.notification", -1, 0, 0,
                    new int[0], "registered", System.currentTimeMillis());
            return registration;
        }
    }

    private final class HostAutomationExecutor implements AutomationEngine.ActionExecutor {
        @Override
        public java.util.concurrent.CompletableFuture<?> sendText(SendTextRequest request) {
            return messages.sendText(request);
        }

        @Override
        public java.util.concurrent.CompletableFuture<?> delete(DeleteRequest request) {
            return messages.deleteMessages(request);
        }

        @Override
        public java.util.concurrent.CompletableFuture<?> forward(ForwardRequest request) {
            return messages.forwardMessages(request);
        }

        @Override
        public java.util.concurrent.CompletableFuture<?> react(ReactionRequest request) {
            return messages.sendReaction(request);
        }

        @Override
        public java.util.concurrent.CompletableFuture<?> notify(int account, long dialogId, String text) {
            try {
                android.app.NotificationManager manager = (android.app.NotificationManager)
                        appContext.getSystemService(Context.NOTIFICATION_SERVICE);
                if (manager == null) {
                    return java.util.concurrent.CompletableFuture.failedFuture(
                            new PluginFormatException("E_UNSUPPORTED", "Notifications are unavailable"));
                }
                String channelId = "nextgram_automation";
                if (android.os.Build.VERSION.SDK_INT >= 26) {
                    manager.createNotificationChannel(new android.app.NotificationChannel(
                            channelId, "NextGram automation", android.app.NotificationManager.IMPORTANCE_DEFAULT));
                }
                android.app.Notification.Builder builder = android.os.Build.VERSION.SDK_INT >= 26
                        ? new android.app.Notification.Builder(appContext, channelId)
                        : new android.app.Notification.Builder(appContext);
                builder.setSmallIcon(android.R.drawable.ic_dialog_info)
                        .setContentTitle(descriptor.name())
                        .setContentText(text != null ? text : "")
                        .setAutoCancel(true);
                manager.notify((descriptor.id() + dialogId).hashCode(), builder.build());
                return java.util.concurrent.CompletableFuture.completedFuture(null);
            } catch (RuntimeException error) {
                return java.util.concurrent.CompletableFuture.failedFuture(
                        new PluginFormatException("E_UNSUPPORTED", "Notifications are unavailable", error));
            }
        }

        @Override
        public java.util.concurrent.CompletableFuture<?> callHandler(
                String ruleId, String handlerName, RuleMatcher.MatchContext context) {
            return java.util.concurrent.CompletableFuture.failedFuture(new PluginFormatException(
                    "E_UNSUPPORTED", "Automation handlers require the script runtime"));
        }
    }
}
