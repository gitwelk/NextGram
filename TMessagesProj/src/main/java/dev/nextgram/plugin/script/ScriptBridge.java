package dev.nextgram.plugin.script;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import dev.nextgram.plugin.host.InstalledPlugin;
import dev.nextgram.plugin.host.PluginFormatException;
import dev.nextgram.plugin.host.PluginRuntime;
import dev.nextgram.plugin.v1.Cancellable;
import dev.nextgram.plugin.v1.ChatAdmin;
import dev.nextgram.plugin.v1.Messages;
import dev.nextgram.plugin.v1.PermissionDeniedException;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.PluginPreferences;
import dev.nextgram.plugin.v1.Registration;
import dev.nextgram.plugin.v1.Subscription;
import dev.nextgram.plugin.v1.capabilities.ChatBannedRights;
import dev.nextgram.plugin.v1.capabilities.ChatPermissionsSnapshot;
import dev.nextgram.plugin.v1.capabilities.CreateChannelRequest;
import dev.nextgram.plugin.v1.capabilities.CreateGroupRequest;
import dev.nextgram.plugin.v1.capabilities.DeleteMode;
import dev.nextgram.plugin.v1.capabilities.DeleteRequest;
import dev.nextgram.plugin.v1.snapshots.DialogSnapshot;
import dev.nextgram.plugin.v1.capabilities.EditTextRequest;
import dev.nextgram.plugin.v1.capabilities.ForwardRequest;
import dev.nextgram.plugin.v1.capabilities.HttpRequest;
import dev.nextgram.plugin.v1.capabilities.HttpResponse;
import dev.nextgram.plugin.v1.capabilities.MediaKind;
import dev.nextgram.plugin.v1.capabilities.MediaSource;
import dev.nextgram.plugin.v1.snapshots.MessageSnapshot;
import dev.nextgram.plugin.v1.capabilities.PickedFile;
import dev.nextgram.plugin.v1.capabilities.ReactionRequest;
import dev.nextgram.plugin.v1.capabilities.SendMediaRequest;
import dev.nextgram.plugin.v1.capabilities.SendTextRequest;
import dev.nextgram.plugin.v1.capabilities.ChatMemberSnapshot;

final class ScriptBridge {

    private static final long CALL_TIMEOUT_SECONDS = 60;
    private static final int MAX_TIMERS = 256;
    private static final int MAX_EVENT_SUBSCRIPTIONS = 64;
    private static final int MAX_SLOT_REGISTRATIONS = 64;

    private final PluginContext context;
    private final InstalledPlugin descriptor;
    private final ScriptPluginAdapter adapter;
    private final Map<String, Subscription> eventSubscriptions = new LinkedHashMap<>();
    private final Map<String, Cancellable> timers = new LinkedHashMap<>();
    private final Set<String> oneShotTimers = new HashSet<>();
    private final Map<String, Registration> screenRegistrations = new LinkedHashMap<>();
    private final Map<String, Registration> slotRegistrations = new LinkedHashMap<>();

    ScriptBridge(PluginContext context, InstalledPlugin descriptor, ScriptPluginAdapter adapter) {
        this.context = context;
        this.descriptor = descriptor;
        this.adapter = adapter;
    }

    void close() {
        List<Cancellable> cancellables;
        synchronized (timers) {
            cancellables = new ArrayList<>(timers.values());
            timers.clear();
            oneShotTimers.clear();
        }
        for (Cancellable cancellable : cancellables) {
            cancellable.cancel();
        }
        List<Subscription> subscriptions;
        synchronized (eventSubscriptions) {
            subscriptions = new ArrayList<>(eventSubscriptions.values());
            eventSubscriptions.clear();
        }
        for (Subscription subscription : subscriptions) {
            subscription.close();
        }
        List<Registration> screens;
        synchronized (screenRegistrations) {
            screens = new ArrayList<>(screenRegistrations.values());
            screenRegistrations.clear();
        }
        for (Registration registration : screens) {
            registration.close();
        }
        List<Registration> slots;
        synchronized (slotRegistrations) {
            slots = new ArrayList<>(slotRegistrations.values());
            slotRegistrations.clear();
        }
        for (Registration registration : slots) {
            registration.close();
        }
    }

    String call(String method, String payload) {
        if (ScriptBridgeLimits.requestTooLarge(payload)) {
            return failure("E_INVALID_ARGUMENT", "Bridge request exceeds 1 MB");
        }
        try {
            JSONObject request = payload == null || payload.isEmpty() || "null".equals(payload)
                    ? new JSONObject()
                    : new JSONObject(payload);
            Object result = route(method, request);
            String response;
            if (result == null) {
                response = "";
            } else if (result instanceof String) {
                response = JSONObject.quote((String) result);
            } else {
                response = json(result).toString();
            }
            if (ScriptBridgeLimits.responseTooLarge(response)) {
                return failure("E_PROTOCOL", "Bridge response exceeds 4 MB");
            }
            return response;
        } catch (PermissionDeniedException error) {
            return failure("E_PERMISSION", error.getMessage());
        } catch (PluginFormatException error) {
            return failure(error.code(), error.getMessage());
        } catch (JSONException error) {
            return failure("E_INVALID_ARGUMENT", error.getMessage());
        } catch (Exception error) {
            return failure("E_BRIDGE", error.getMessage() != null ? error.getMessage() : error.getClass().getSimpleName());
        } catch (Throwable error) {
            if (error instanceof OutOfMemoryError) {
                throw (OutOfMemoryError) error;
            }
            PluginRuntime runtime = PluginRuntime.peek();
            if (runtime != null) {
                runtime.onPluginFailure(descriptor.id(), "bridge " + method, error);
            }
            return failure("E_BRIDGE", error.getClass().getSimpleName());
        }
    }

    private Object route(String method, JSONObject request) throws Exception {
        if ("log".equals(method)) {
            log(request);
            return null;
        }
        if (method.startsWith("storage.")) {
            return storage(method, request);
        }
        if ("settings.add".equals(method)) {
            return settings(request);
        }
        if ("screens.replace".equals(method)) {
            return replaceScreen(request);
        }
        if ("screens.addSlot".equals(method)) {
            return addSlot(request);
        }
        if ("screens.remove".equals(method)) {
            return removeScreen(request);
        }
        if ("screens.removeSlot".equals(method)) {
            return removeSlot(request);
        }
        if (method.startsWith("navigation.")) {
            return navigation(method, request);
        }
        if (method.startsWith("scheduler.")) {
            return scheduler(method, request);
        }
        if ("ui.invalidate".equals(method)) {
            adapter.requestLayout();
            return null;
        }
        if ("ui.page".equals(method)) {
            throw new PluginFormatException("E_UNSUPPORTED_API", "Paged lists are not available in this host");
        }
        if (method.startsWith("contributions.")) {
            return contribution(method, request);
        }
        if (method.startsWith("events.")) {
            return events(method, request);
        }
        if ("interceptors.outgoing".equals(method)) {
            return outgoingInterceptor();
        }
        if ("interceptors.notification".equals(method)) {
            return notificationInterceptor();
        }
        if (method.startsWith("automation.")) {
            return automation(method, request);
        }
        if (method.startsWith("messages.")) {
            return messages(method, request);
        }
        if (method.startsWith("chats.")) {
            return chats(method, request);
        }
        if (method.startsWith("chatAdmin.")) {
            return chatAdmin(method, request);
        }
        if ("http.request".equals(method)) {
            return http(request);
        }
        if (method.startsWith("media.")) {
            return media(method, request);
        }
        if (method.startsWith("notifications.")) {
            return notifications(method, request);
        }
        if (method.startsWith("appearance.")) {
            return appearance(method, request);
        }
        if ("resources.apply".equals(method)) {
            await(context.require(dev.nextgram.plugin.v1.host.ResourcesHost.class).apply(resources(request)));
            return null;
        }
        if ("resources.reset".equals(method)) {
            context.require(dev.nextgram.plugin.v1.host.ResourcesHost.class).reset();
            return null;
        }
        if ("resources.isActive".equals(method)) {
            return context.require(dev.nextgram.plugin.v1.host.ResourcesHost.class).isActive();
        }
        if ("resources.state".equals(method)) {
            return state(context.require(dev.nextgram.plugin.v1.host.ResourcesHost.class).state());
        }
        if ("native.call".equals(method)) {
            Object arguments = request.opt("args");
            return adapter.callNative(request.optString("name"),
                    arguments == null || arguments == JSONObject.NULL ? null : arguments.toString());
        }
        throw new PluginFormatException("E_UNSUPPORTED_API", "Bridge method is not available: " + method);
    }

    private void log(JSONObject request) {
        String level = request.optString("level", "info");
        String message = request.optString("message", "");
        switch (level) {
            case "debug":
                context.logger().debug(message);
                break;
            case "warn":
                context.logger().warn(message);
                break;
            case "error":
                context.logger().error(message, new IllegalStateException(message));
                break;
            default:
                context.logger().info(message);
                break;
        }
    }

    private Object storage(String method, JSONObject request) throws Exception {
        PluginPreferences preferences = context.storage().global();
        String key = request.optString("key", "");
        switch (method) {
            case "storage.get":
                return jsonValue(preferences.getAll().get(key));
            case "storage.set":
                preferences.put(key, request.opt("value"));
                preferences.apply();
                return null;
            case "storage.remove":
                preferences.remove(key);
                preferences.apply();
                return null;
            case "storage.has":
                return preferences.getAll().containsKey(key);
            case "storage.keys":
                return new JSONArray(new ArrayList<>(preferences.getAll().keySet()));
            case "storage.clear":
                preferences.clear();
                preferences.apply();
                return null;
            default:
                throw new PluginFormatException("E_UNSUPPORTED_API", "Storage method is not available: " + method);
        }
    }

    private Object settings(JSONObject request) {
        String id = request.optString("id", "");
        String title = request.optString("title", id);
        context.contributions().addSettingsEntry(
                dev.nextgram.plugin.v1.ui.SettingsEntry.builder(id)
                        .title(dev.nextgram.plugin.v1.ui.LocalizedText.of(title))
                        .screen(() -> new dev.nextgram.plugin.v1.ui.SettingsScreen() {
                            @Override
                            public CharSequence title() {
                                return title;
                            }

                            @Override
                            public dev.nextgram.plugin.v1.ui.SettingsSpec build(dev.nextgram.plugin.v1.ui.SettingsContext screenContext) {
                                try {
                                    return settingsSpec(id, adapter.renderSettings(id, "{\"key\":\"settings\"}"));
                                } catch (Throwable error) {
                                    if (error instanceof OutOfMemoryError) {
                                        throw (OutOfMemoryError) error;
                                    }
                                    android.util.Log.w("ngp/" + descriptor.id(),
                                            "Settings screen failed to render", error);
                                    PluginRuntime runtime = PluginRuntime.peek();
                                    if (runtime != null) {
                                        runtime.onPluginFailure(descriptor.id(), "settings render", error);
                                    }
                                    return dev.nextgram.plugin.v1.ui.SettingsSpec.builder()
                                            .infoRow("This screen is provided by " + descriptor.name())
                                            .build();
                                }
                            }

                            @Override
                            public void onChanged(String key) {
                                adapter.dispatchAction("settings", id, key, key, null);
                            }
                        })
                        .build());
        return null;
    }

    private dev.nextgram.plugin.v1.ui.SettingsSpec settingsSpec(String entryId, String treeJson) throws Exception {
        dev.nextgram.plugin.v1.ui.declarative.UiNode root =
                ScriptUiTreeParser.parse(treeJson);
        dev.nextgram.plugin.v1.ui.declarative.UiTreeValidator.Result validation =
                dev.nextgram.plugin.v1.ui.declarative.UiTreeValidator.validate(root);
        if (!validation.valid()) {
            throw new PluginFormatException("E_INVALID_ARGUMENT", validation.error());
        }
        dev.nextgram.plugin.v1.ui.SettingsSpec.Builder builder =
                dev.nextgram.plugin.v1.ui.SettingsSpec.builder();
        List<dev.nextgram.plugin.v1.ui.declarative.UiNode> rows = root.children().isEmpty()
                ? java.util.Collections.singletonList(root)
                : root.children();
        for (dev.nextgram.plugin.v1.ui.declarative.UiNode node : rows) {
            appendSettingsRow(builder, entryId, node);
        }
        return builder.build();
    }

    private void appendSettingsRow(
            dev.nextgram.plugin.v1.ui.SettingsSpec.Builder builder,
            String entryId,
            dev.nextgram.plugin.v1.ui.declarative.UiNode node
    ) {
        String key = node.key().isEmpty() ? node.type() : node.key();
        String title = node.text().isEmpty() ? node.placeholder() : node.text();
        switch (node.type()) {
            case "column":
            case "card":
            case "scroll":
                for (dev.nextgram.plugin.v1.ui.declarative.UiNode child : node.children()) {
                    appendSettingsRow(builder, entryId, child);
                }
                return;
            case "text":
            case "richText":
            case "badge":
                builder.infoRow(title);
                return;
            case "divider":
                builder.divider();
                return;
            case "switch":
            case "checkbox":
                builder.switchRow(key, title, Boolean.TRUE.equals(node.booleanValue()));
                return;
            case "textField":
                builder.textRow(key, title, node.value());
                return;
            case "slider":
                int min = node.min() != null ? node.min().intValue() : 0;
                int max = node.max() != null ? node.max().intValue() : 100;
                int value = node.numericValue() != null ? node.numericValue().intValue() : min;
                builder.sliderRow(key, title, min, Math.max(min, Math.min(max, value)), max);
                return;
            case "select": {
                List<String> options = new ArrayList<>();
                for (dev.nextgram.plugin.v1.ui.declarative.SelectOption option : node.options()) {
                    options.add(option.label().isEmpty() ? option.value() : option.label());
                }
                builder.selectorRow(key, title, node.value(), options);
                return;
            }
            case "button":
            case "iconButton":
                builder.buttonRow(key, title, context -> adapter.dispatchAction(
                        "settings", entryId, node.action().isEmpty() ? key : node.action(), key, null));
                return;
            default:
                for (dev.nextgram.plugin.v1.ui.declarative.UiNode child : node.children()) {
                    appendSettingsRow(builder, entryId, child);
                }
        }
    }

    private Object replaceScreen(JSONObject request) throws Exception {
        String key = request.getString("key");
        dev.nextgram.plugin.v1.android.Screens screens = context.require(
                dev.nextgram.plugin.v1.android.AndroidHost.class).screens();
        dev.nextgram.plugin.v1.android.ScreenKey screenKey = dev.nextgram.plugin.v1.android.ScreenKey.of(key);
        Registration previous = screenRegistrations.remove(key);
        if (previous != null) {
            previous.close();
        }
        screenRegistrations.put(key, screens.replace(screenKey, new ScriptScreen(adapter, key)));
        return null;
    }

    private Object removeScreen(JSONObject request) throws Exception {
        String key = request.getString("key");
        Registration registration = screenRegistrations.remove(key);
        if (registration != null) {
            registration.close();
        }
        return null;
    }

    private Object addSlot(JSONObject request) throws Exception {
        String key = request.getString("key");
        String id = request.optString("id", "slot");
        int order = request.optInt("order", 0);
        String height = request.optString("height", "wrap");
        dev.nextgram.plugin.v1.android.Screens screens = context.require(
                dev.nextgram.plugin.v1.android.AndroidHost.class).screens();
        dev.nextgram.plugin.v1.android.SlotKey slotKey = dev.nextgram.plugin.v1.android.SlotKey.of(key);
        String registrationKey = key + ":" + id;
        Registration previous;
        synchronized (slotRegistrations) {
            if (slotRegistrations.size() >= MAX_SLOT_REGISTRATIONS
                    && !slotRegistrations.containsKey(registrationKey)) {
                throw new PluginFormatException("E_LIMIT", "Too many slot registrations");
            }
            previous = slotRegistrations.remove(registrationKey);
        }
        if (previous != null) {
            previous.close();
        }
        Registration registration = screens.addSlot(slotKey, new ScriptSlot(adapter, key, id, order, height));
        synchronized (slotRegistrations) {
            slotRegistrations.put(registrationKey, registration);
        }
        return null;
    }

    private Object removeSlot(JSONObject request) {
        Registration registration =
                slotRegistrations.remove(request.optString("key", "") + ":" + request.optString("id", ""));
        if (registration != null) {
            registration.close();
        }
        return null;
    }

    private Object navigation(String method, JSONObject request) throws Exception {
        dev.nextgram.plugin.v1.android.Navigation navigation = adapter.navigation();
        if (navigation == null) {
            throw new PluginFormatException("E_UNSUPPORTED_API", "Navigation requires an attached plugin screen");
        }
        switch (method) {
            case "navigation.openChat":
                navigation.openChat(request.optLong("dialogId", 0));
                return null;
            case "navigation.openProfile":
                navigation.openProfile(request.optLong("userId", 0));
                return null;
            case "navigation.openChatList":
                navigation.openChatList();
                return null;
            case "navigation.openSettings":
                navigation.openSettings();
                return null;
            case "navigation.openPluginSettings":
                navigation.openNextGramSettings();
                return null;
            case "navigation.openMainNavigation":
                navigation.openMainNavigation();
                return null;
            case "navigation.back":
                navigation.close();
                return null;
            case "navigation.openScreen":
                return openCataloguedScreen(navigation, request.optString("screen", ""));
            default:
                throw new PluginFormatException("E_UNSUPPORTED_API", "Navigation method is not available: " + method);
        }
    }

    private Object openCataloguedScreen(dev.nextgram.plugin.v1.android.Navigation navigation, String screen) throws Exception {
        switch (screen) {
            case "chat_list":
                navigation.openChatList();
                return null;
            case "settings":
                navigation.openSettings();
                return null;
            case "main_navigation":
                navigation.openMainNavigation();
                return null;
            default:
                throw new PluginFormatException("E_UNSUPPORTED_API", "Screen navigation is not available: " + screen);
        }
    }

    private Object scheduler(String method, JSONObject request) throws Exception {
        switch (method) {
            case "scheduler.after": {
                String taskId = request.getString("taskId");
                synchronized (timers) {
                    if (timers.size() >= MAX_TIMERS && !timers.containsKey(taskId)) {
                        throw new PluginFormatException("E_LIMIT", "Too many scheduled timers");
                    }
                    Cancellable previous = timers.remove(taskId);
                    if (previous != null) {
                        previous.cancel();
                    }
                    oneShotTimers.add(taskId);
                    timers.put(taskId,
                            context.scheduler().schedule(() -> timer(taskId), request.optLong("delayMs", 0)));
                }
                return null;
            }
            case "scheduler.every": {
                String taskId = request.getString("taskId");
                synchronized (timers) {
                    if (timers.size() >= MAX_TIMERS && !timers.containsKey(taskId)) {
                        throw new PluginFormatException("E_LIMIT", "Too many scheduled timers");
                    }
                    Cancellable previous = timers.remove(taskId);
                    if (previous != null) {
                        previous.cancel();
                    }
                    oneShotTimers.remove(taskId);
                    timers.put(taskId,
                            context.scheduler().schedulePeriodic(() -> timer(taskId),
                                    request.optLong("delayMs", 0), request.optLong("periodMs", 1000)));
                }
                return null;
            }
            case "scheduler.cancelAll": {
                List<Cancellable> pending;
                synchronized (timers) {
                    pending = new ArrayList<>(timers.values());
                    timers.clear();
                    oneShotTimers.clear();
                }
                for (Cancellable cancellable : pending) {
                    cancellable.cancel();
                }
                context.scheduler().cancelAll();
                return null;
            }
            default:
                throw new PluginFormatException("E_UNSUPPORTED_API", "Scheduler method is not available: " + method);
        }
    }

    private void timer(String taskId) {
        synchronized (timers) {
            if (oneShotTimers.remove(taskId)) {
                timers.remove(taskId);
            }
        }
        JSONObject payload = new JSONObject();
        try {
            payload.put("taskId", taskId);
        } catch (JSONException ignored) {
        }
        adapter.dispatchEvent("__scheduler", payload.toString());
    }

    private Object contribution(String method, JSONObject request) throws Exception {
        String id = request.optString("id", "");
        String title = request.optString("title", id);
        String permission = request.optString("permission", "");
        switch (method) {
            case "contributions.messageAction":
                context.contributions().addMessageAction(dev.nextgram.plugin.v1.ui.MessageAction.builder(id)
                        .title(dev.nextgram.plugin.v1.ui.LocalizedText.of(title))
                        .permission(permission.isEmpty() ? null : permission)
                        .handler((messageContext, message) -> adapter.dispatchAction(
                                "message_action", id, id, "", snapshot(message).toString()))
                        .build());
                return null;
            case "contributions.chatAction":
                context.contributions().addChatToolbarAction(dev.nextgram.plugin.v1.ui.ChatToolbarAction.builder(id)
                        .title(dev.nextgram.plugin.v1.ui.LocalizedText.of(title))
                        .permission(permission.isEmpty() ? null : permission)
                        .handler((chatContext, dialog) -> adapter.dispatchAction(
                                "chat_action", id, id, "", dialog(dialog).toString()))
                        .build());
                return null;
            default:
                throw new PluginFormatException("E_UNSUPPORTED_API", "Contribution method is not available: " + method);
        }
    }

    private Object events(String method, JSONObject request) throws Exception {
        switch (method) {
            case "events.subscribe":
                return subscribeEvent(request);
            case "events.unsubscribe": {
                Subscription subscription;
                synchronized (eventSubscriptions) {
                    subscription = eventSubscriptions.remove(request.optString("type", ""));
                }
                if (subscription != null) {
                    subscription.close();
                }
                return null;
            }
            case "events.emit":
                adapter.dispatchEvent(request.optString("name", ""), request.optString("payload", "{}"));
                return null;
            default:
                throw new PluginFormatException("E_UNSUPPORTED_API", "Events method is not available: " + method);
        }
    }

    private Object subscribeEvent(JSONObject request) throws Exception {
        String name = request.optString("type", "");
        Class<? extends dev.nextgram.plugin.v1.Event> type = eventClass(name);
        if (type == null) {
            throw new PluginFormatException("E_UNSUPPORTED_API", "Event is not available in this host: " + name);
        }
        dev.nextgram.plugin.v1.EventPriority priority;
        try {
            priority = dev.nextgram.plugin.v1.EventPriority.valueOf(
                    request.optString("priority", "NORMAL").toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException error) {
            priority = dev.nextgram.plugin.v1.EventPriority.NORMAL;
        }
        dev.nextgram.plugin.v1.Subscription subscription = context.events().subscribe(type, priority, event -> {
            JSONObject payload = eventPayload(name, event);
            if (payload != null) {
                adapter.dispatchEvent(name, payload.toString());
            }
        });
        Subscription previous;
        synchronized (eventSubscriptions) {
            if (eventSubscriptions.size() >= MAX_EVENT_SUBSCRIPTIONS
                    && !eventSubscriptions.containsKey(name)) {
                subscription.close();
                throw new PluginFormatException("E_LIMIT", "Too many event subscriptions");
            }
            previous = eventSubscriptions.put(name, subscription);
        }
        if (previous != null) {
            previous.close();
        }
        return null;
    }

    private static Class<? extends dev.nextgram.plugin.v1.Event> eventClass(String name) {
        switch (name) {
            case "message_received":
            case "message_sent":
            case "message_edited":
            case "message_deleted":
                return dev.nextgram.plugin.v1.events.MessageEvent.class;
            case "chat_opened":
                return dev.nextgram.plugin.v1.events.ChatOpenedEvent.class;
            case "chat_closed":
                return dev.nextgram.plugin.v1.events.ChatClosedEvent.class;
            case "theme_changed":
                return dev.nextgram.plugin.v1.events.ThemeChangedEvent.class;
            case "account":
                return dev.nextgram.plugin.v1.events.AccountEvent.class;
            case "plugin_state":
                return dev.nextgram.plugin.v1.events.PluginStateEvent.class;
            case "app_lifecycle":
                return dev.nextgram.plugin.v1.events.AppLifecycleEvent.class;
            case "message_send_failed":
                return dev.nextgram.plugin.v1.events.MessageSendFailedEvent.class;
            default:
                return null;
        }
    }

    private static JSONObject eventPayload(String name, dev.nextgram.plugin.v1.Event event) {
        JSONObject json = new JSONObject();
        try {
            json.put("account", event.account());
            json.put("timestamp", event.timestamp());
            if (event instanceof dev.nextgram.plugin.v1.events.MessageEvent) {
                dev.nextgram.plugin.v1.events.MessageEvent messageEvent =
                        (dev.nextgram.plugin.v1.events.MessageEvent) event;
                String expected = messageEvent.type().name().toLowerCase(java.util.Locale.ROOT);
                if (!name.endsWith(expected)) {
                    return null;
                }
                json.put("type", messageEvent.type().name());
                json.put("message", snapshot(messageEvent.message()));
            } else if (event instanceof dev.nextgram.plugin.v1.events.ChatOpenedEvent) {
                json.put("dialog", dialog(((dev.nextgram.plugin.v1.events.ChatOpenedEvent) event).dialog()));
            } else if (event instanceof dev.nextgram.plugin.v1.events.ChatClosedEvent) {
                json.put("dialogId", ((dev.nextgram.plugin.v1.events.ChatClosedEvent) event).dialogId());
            } else if (event instanceof dev.nextgram.plugin.v1.events.ThemeChangedEvent) {
                json.put("themeId", ((dev.nextgram.plugin.v1.events.ThemeChangedEvent) event).themeId());
                json.put("dark", ((dev.nextgram.plugin.v1.events.ThemeChangedEvent) event).dark());
            } else if (event instanceof dev.nextgram.plugin.v1.events.AccountEvent) {
                json.put("type", ((dev.nextgram.plugin.v1.events.AccountEvent) event).type().name());
            } else if (event instanceof dev.nextgram.plugin.v1.events.PluginStateEvent) {
                json.put("pluginId", ((dev.nextgram.plugin.v1.events.PluginStateEvent) event).pluginId());
                json.put("enabled", ((dev.nextgram.plugin.v1.events.PluginStateEvent) event).enabled());
            } else if (event instanceof dev.nextgram.plugin.v1.events.AppLifecycleEvent) {
                json.put("type", ((dev.nextgram.plugin.v1.events.AppLifecycleEvent) event).type().name());
            } else if (event instanceof dev.nextgram.plugin.v1.events.MessageSendFailedEvent) {
                dev.nextgram.plugin.v1.events.MessageSendFailedEvent failed =
                        (dev.nextgram.plugin.v1.events.MessageSendFailedEvent) event;
                json.put("dialogId", failed.dialogId());
                json.put("errorCode", failed.errorCode());
            }
        } catch (JSONException ignored) {
        }
        return json;
    }

    private Object outgoingInterceptor() {
        context.interceptors().addOutgoingMessageInterceptor(messageContext -> {
            String response = adapter.interceptOutgoing(
                    messageContext.account(), messageContext.dialogId(), messageContext.text());
            if (response == null || response.isEmpty() || "null".equals(response)) {
                return;
            }
            try {
                JSONObject result = new JSONObject(response);
                if (result.optBoolean("cancel", false)) {
                    messageContext.cancel();
                    return;
                }
                if (result.has("text")) {
                    messageContext.setText(result.optString("text", messageContext.text()));
                }
            } catch (JSONException ignored) {
            }
        });
        return null;
    }

    private Object notificationInterceptor() {
        context.interceptors().addNotificationInterceptor(notificationContext -> {
            String response = adapter.interceptNotification(
                    notificationContext.account(),
                    notificationContext.dialogId(),
                    notificationContext.title(),
                    notificationContext.text(),
                    notificationContext.channelId());
            if (response == null || response.isEmpty() || "null".equals(response)) {
                return;
            }
            try {
                JSONObject result = new JSONObject(response);
                if (result.optBoolean("cancel", false)) {
                    notificationContext.cancel();
                    return;
                }
                if (result.has("title")) {
                    notificationContext.setTitle(result.optString("title", notificationContext.title()));
                }
                if (result.has("text")) {
                    notificationContext.setText(result.optString("text", notificationContext.text()));
                }
                if (result.has("channelId")) {
                    notificationContext.setChannelId(result.optString("channelId"));
                }
            } catch (JSONException ignored) {
            }
        });
        return null;
    }

    private Object automation(String method, JSONObject request) throws Exception {
        switch (method) {
            case "automation.addRule":
                context.automation().addRule(automationRule(request));
                return null;
            case "automation.rules":
                return automationStatuses(context.automation().rules());
            case "automation.setRuleEnabled":
                context.automation().setRuleEnabled(request.getString("ruleId"), request.optBoolean("enabled", true));
                return null;
            case "automation.removeRule":
                context.automation().removeRule(request.getString("ruleId"));
                return null;
            case "automation.runRule":
                return runResult(await(context.automation().runRule(request.getString("ruleId"))));
            default:
                throw new PluginFormatException("E_UNSUPPORTED_API", "Automation method is not available: " + method);
        }
    }

    private static dev.nextgram.plugin.v1.capabilities.AutomationRule automationRule(JSONObject json) {
        dev.nextgram.plugin.v1.capabilities.AutomationRule.Builder builder =
                dev.nextgram.plugin.v1.capabilities.AutomationRule.builder()
                        .id(json.optString("id", ""))
                        .enabled(json.optBoolean("enabled", false));
        JSONObject trigger = json.optJSONObject("trigger");
        if (trigger != null) {
            dev.nextgram.plugin.v1.capabilities.RuleTrigger.Builder triggerBuilder =
                    dev.nextgram.plugin.v1.capabilities.RuleTrigger.builder()
                            .type(dev.nextgram.plugin.v1.capabilities.TriggerType.valueOf(
                                    enumName(trigger.optString("type", "MANUAL"))))
                            .intervalMs(trigger.optLong("intervalMs", 0))
                            .atEpochMs(trigger.optLong("atEpochMs", 0));
            if (trigger.has("accountIds")) {
                triggerBuilder.accountIds(ints(trigger.optJSONArray("accountIds")));
            }
            if (trigger.has("dialogIds")) {
                triggerBuilder.dialogIds(longs(trigger.optJSONArray("dialogIds")));
            }
            builder.trigger(triggerBuilder.build());
        }
        JSONObject filter = json.optJSONObject("filter");
        if (filter != null) {
            dev.nextgram.plugin.v1.capabilities.RuleFilter.Builder filterBuilder =
                    dev.nextgram.plugin.v1.capabilities.RuleFilter.builder()
                            .outgoing(filter.optBoolean("outgoing", false));
            if (filter.has("senderIds")) {
                filterBuilder.senderIds(longs(filter.optJSONArray("senderIds")));
            }
            if (filter.has("dialogTypes")) {
                JSONArray types = filter.optJSONArray("dialogTypes");
                dev.nextgram.plugin.v1.capabilities.DialogType[] values =
                        new dev.nextgram.plugin.v1.capabilities.DialogType[types != null ? types.length() : 0];
                for (int index = 0; index < values.length; index++) {
                    values[index] = dev.nextgram.plugin.v1.capabilities.DialogType.valueOf(
                            enumName(types.optString(index)));
                }
                filterBuilder.dialogTypes(values);
            }
            if (filter.has("kinds")) {
                JSONArray kinds = filter.optJSONArray("kinds");
                dev.nextgram.plugin.v1.snapshots.MessageKind[] values =
                        new dev.nextgram.plugin.v1.snapshots.MessageKind[kinds != null ? kinds.length() : 0];
                for (int index = 0; index < values.length; index++) {
                    values[index] = dev.nextgram.plugin.v1.snapshots.MessageKind.valueOf(
                            enumName(kinds.optString(index)));
                }
                filterBuilder.kinds(values);
            }
            builder.filter(filterBuilder.build());
        }
        JSONArray actions = json.optJSONArray("actions");
        List<dev.nextgram.plugin.v1.capabilities.RuleAction> rules = new ArrayList<>();
        if (actions != null) {
            for (int index = 0; index < actions.length(); index++) {
                JSONObject action = actions.optJSONObject(index);
                if (action == null) {
                    continue;
                }
                rules.add(dev.nextgram.plugin.v1.capabilities.RuleAction.builder()
                        .type(dev.nextgram.plugin.v1.capabilities.ActionType.valueOf(
                                enumName(action.optString("type", "SEND_TEXT"))))
                        .text(action.optString("text", ""))
                        .messageId(action.optInt("messageId", 0))
                        .reaction(action.optString("reaction", ""))
                        .targetDialogId(action.optLong("targetDialogId", 0))
                        .handlerName(action.optString("handlerName", ""))
                        .build());
            }
        }
        builder.actions(rules);
        JSONObject limits = json.optJSONObject("limits");
        if (limits != null) {
            builder.limits(dev.nextgram.plugin.v1.capabilities.RuleLimits.builder()
                    .maxRunsPerMinute(limits.optInt("maxRunsPerMinute", 0))
                    .maxRunsPerDay(limits.optInt("maxRunsPerDay", 0))
                    .stopOnError(limits.optBoolean("stopOnError", false))
                    .build());
        }
        return builder.build();
    }

    private static JSONArray automationStatuses(List<dev.nextgram.plugin.v1.capabilities.RuleStatus> statuses) {
        JSONArray array = new JSONArray();
        for (dev.nextgram.plugin.v1.capabilities.RuleStatus status : statuses) {
            JSONObject json = new JSONObject();
            try {
                json.put("id", status.id());
                json.put("enabled", status.enabled());
                json.put("lastRunAt", status.lastRunAt());
                json.put("nextRunAt", status.nextRunAt());
                json.put("lastError", status.lastError());
                json.put("runsToday", status.runsToday());
            } catch (JSONException ignored) {
            }
            array.put(json);
        }
        return array;
    }

    private static JSONObject runResult(dev.nextgram.plugin.v1.capabilities.RuleRunResult result) {
        JSONObject json = new JSONObject();
        try {
            json.put("ran", result.ran());
            json.put("actionsRun", result.actionsRun());
            json.put("errorCode", result.errorCode());
            json.put("completedAt", result.completedAt());
        } catch (JSONException ignored) {
        }
        return json;
    }

    private Object messages(String method, JSONObject request) throws Exception {
        Messages messages = context.messages();
        switch (method) {
            case "messages.getMessage":
                return snapshot(messages.getMessage(
                        request.getInt("account"), request.getLong("dialogId"), request.getInt("messageId")));
            case "messages.getMessages":
                return snapshots(messages.getMessages(
                        request.getInt("account"), request.getLong("dialogId"),
                        request.getInt("limit"), request.optInt("offset", 0)));
            case "messages.searchMessages":
                return snapshots(messages.searchMessages(
                        request.getInt("account"), request.getLong("dialogId"),
                        request.optString("query", ""), request.getInt("limit")));
            case "messages.sendText":
                return snapshot(await(messages.sendText(sendText(request))));
            case "messages.editText":
                return snapshot(await(messages.editText(editText(request))));
            case "messages.deleteMessages":
                await(messages.deleteMessages(deleteRequest(request)));
                return null;
            case "messages.forwardMessages":
                return snapshots(await(messages.forwardMessages(forward(request))));
            case "messages.sendReaction":
                await(messages.sendReaction(reaction(request)));
                return null;
            case "messages.markAsRead":
                await(messages.markAsRead(request.getInt("account"), request.getLong("dialogId")));
                return null;
            case "messages.sendTyping":
                await(messages.sendTyping(request.getInt("account"), request.getLong("dialogId")));
                return null;
            case "messages.saveDraft":
                await(messages.saveDraft(request.getInt("account"), request.getLong("dialogId"), request.optString("text", "")));
                return null;
            case "messages.sendMedia":
                return snapshot(await(messages.sendMedia(sendMedia(request))));
            default:
                throw new PluginFormatException("E_UNSUPPORTED_API", "Messages method is not available: " + method);
        }
    }

    private Object chats(String method, JSONObject request) throws Exception {
        switch (method) {
            case "chats.getDialog":
                return dialog(context.chats().getDialog(request.getInt("account"), request.getLong("dialogId")));
            case "chats.getDialogs":
                return dialogs(context.chats().getDialogs(
                        request.getInt("account"), request.getInt("limit")));
            case "chats.getMembers":
                return members(context.chats().getMembers(
                        request.getInt("account"), request.getLong("dialogId"),
                        request.getInt("limit"), request.optInt("offset", 0)));
            case "chats.permissions":
                return permissions(context.chats().permissions(request.getInt("account"), request.getLong("dialogId")));
            case "chats.join":
                await(context.chats().join(request.getInt("account"), request.getLong("dialogId")));
                return null;
            case "chats.leave":
                await(context.chats().leave(request.getInt("account"), request.getLong("dialogId")));
                return null;
            case "chats.createGroup":
                return dialog(await(context.chats().createGroup(CreateGroupRequest.builder()
                        .title(request.optString("title", ""))
                        .userIds(longs(request.optJSONArray("userIds")))
                        .build())));
            case "chats.createChannel":
                return dialog(await(context.chats().createChannel(CreateChannelRequest.builder()
                        .title(request.optString("title", ""))
                        .about(request.optString("about", ""))
                        .build())));
            default:
                throw new PluginFormatException("E_UNSUPPORTED_API", "Chats method is not available: " + method);
        }
    }

    private Object chatAdmin(String method, JSONObject request) throws Exception {
        ChatAdmin admin = context.chatAdmin();
        int account = request.optInt("account", 0);
        long dialogId = request.optLong("dialogId", 0);
        long userId = request.optLong("userId", 0);
        switch (method) {
            case "chatAdmin.deleteMessagesForAll":
                await(admin.deleteMessagesForAll(account, dialogId, ints(request.optJSONArray("messageIds"))));
                return null;
            case "chatAdmin.banMember":
                await(admin.banMember(account, dialogId, userId, request.optLong("untilDate", 0)));
                return null;
            case "chatAdmin.unbanMember":
                await(admin.unbanMember(account, dialogId, userId));
                return null;
            case "chatAdmin.kickMember":
                await(admin.kickMember(account, dialogId, userId));
                return null;
            case "chatAdmin.muteMember":
                await(admin.muteMember(account, dialogId, userId, request.optLong("untilDate", 0)));
                return null;
            case "chatAdmin.unmuteMember":
                await(admin.unmuteMember(account, dialogId, userId));
                return null;
            case "chatAdmin.pinMessage":
                await(admin.pinMessage(account, dialogId, request.getInt("messageId"), request.optBoolean("pin", true)));
                return null;
            case "chatAdmin.unpinMessage":
                await(admin.pinMessage(account, dialogId, request.getInt("messageId"), false));
                return null;
            case "chatAdmin.setTitle":
                await(admin.setTitle(account, dialogId, request.optString("title", "")));
                return null;
            case "chatAdmin.setDescription":
                await(admin.setDescription(account, dialogId, request.optString("description", "")));
                return null;
            case "chatAdmin.clearHistory":
                await(admin.clearHistory(account, dialogId));
                return null;
            case "chatAdmin.deleteChat":
                await(admin.deleteChat(account, dialogId));
                return null;
            case "chatAdmin.getInviteLinks":
                return links(await(admin.getInviteLinks(account, dialogId)));
            case "chatAdmin.promoteMember":
                await(admin.promoteMember(account, dialogId, userId,
                        adminRights(request.optJSONObject("rights"))));
                return null;
            case "chatAdmin.demoteMember":
                await(admin.demoteMember(account, dialogId, userId));
                return null;
            case "chatAdmin.restrictMember":
                await(admin.restrictMember(account, dialogId, userId,
                        bannedRights(request.optJSONObject("rights"))));
                return null;
            case "chatAdmin.setPhoto":
                await(admin.setPhoto(account, dialogId, mediaSource(request.optJSONObject("photo"))));
                return null;
            case "chatAdmin.setSlowMode":
                await(admin.setSlowMode(account, dialogId, request.optInt("seconds", 0)));
                return null;
            case "chatAdmin.createInviteLink":
                return link(await(admin.createInviteLink(account, dialogId,
                        dev.nextgram.plugin.v1.capabilities.InviteLinkRequest.builder()
                                .title(request.optString("title", ""))
                                .expireDate(request.optLong("expireDate", 0))
                                .usageLimit(request.optInt("usageLimit", 0))
                                .requestNeeded(request.optBoolean("requestNeeded", false))
                                .build())));
            case "chatAdmin.revokeInviteLink":
                await(admin.revokeInviteLink(account, dialogId, request.getString("link")));
                return null;
            default:
                throw new PluginFormatException("E_UNSUPPORTED_API", "Chat admin method is not available: " + method);
        }
    }

    private Object http(JSONObject request) throws Exception {
        JSONObject headers = request.optJSONObject("headers");
        HttpRequest.Builder builder = HttpRequest.builder()
                .method(request.optString("method", "GET"))
                .url(request.getString("url"))
                .timeoutMs(request.optInt("timeoutMs", 30_000))
                .followRedirects(request.optBoolean("followRedirects", true));
        if (headers != null) {
            java.util.Iterator<String> keys = headers.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                builder.header(key, headers.optString(key));
            }
        }
        if (request.has("bodyBase64")) {
            builder.body(Base64.getDecoder().decode(request.getString("bodyBase64")));
        }
        HttpResponse response = await(context.http().request(builder.build()));
        JSONObject json = new JSONObject();
        json.put("status", response.status());
        json.put("contentType", response.contentType());
        json.put("bodyBase64", Base64.getEncoder().encodeToString(response.body()));
        JSONObject headerJson = new JSONObject();
        for (Map.Entry<String, List<String>> entry : response.headers().entrySet()) {
            headerJson.put(entry.getKey(), new JSONArray(entry.getValue()));
        }
        json.put("headers", headerJson);
        return json;
    }

    private Object media(String method, JSONObject request) throws Exception {
        switch (method) {
            case "media.readAsset": {
                byte[] bytes = await(context.media().readAsset(request.getString("path")));
                return Base64.getEncoder().encodeToString(bytes);
            }
            case "media.pickFile":
                return picked(await(context.media().pickFile(
                        dev.nextgram.plugin.v1.capabilities.PickFileRequest.builder()
                                .kind(MediaKind.valueOf(enumName(request.optString("kind", "DOCUMENT"))))
                                .maxBytes(request.optLong("maxBytes", 16L * 1024 * 1024))
                                .build())));
            case "media.sendPhoto":
                return snapshot(await(context.media().sendPhoto(sendMedia(request))));
            case "media.sendDocument":
                return snapshot(await(context.media().sendDocument(sendMedia(request))));
            case "media.sendVoice":
                return snapshot(await(context.media().sendVoice(sendMedia(request))));
            case "media.sendSticker":
                return snapshot(await(context.media().sendSticker(sendMedia(request))));
            default:
                throw new PluginFormatException("E_UNSUPPORTED_API", "Media method is not available: " + method);
        }
    }

    private Object notifications(String method, JSONObject request) throws Exception {
        switch (method) {
            case "notifications.list":
                return notificationList(await(context.notifications().list(request.getInt("account"))));
            case "notifications.cancel":
                await(context.notifications().cancel(request.getInt("account"), request.getInt("id")));
                return null;
            case "notifications.update":
                await(context.notifications().update(
                        request.getInt("account"), request.getInt("id"),
                        dev.nextgram.plugin.v1.capabilities.NotificationUpdate.builder()
                                .title(request.optJSONObject("value") != null
                                        ? request.getJSONObject("value").optString("title") : null)
                                .build()));
                return null;
            default:
                throw new PluginFormatException("E_UNSUPPORTED_API", "Notifications method is not available: " + method);
        }
    }

    private Object appearance(String method, JSONObject request) throws Exception {
        dev.nextgram.plugin.v1.host.AppearanceHost host = context.require(
                dev.nextgram.plugin.v1.host.AppearanceHost.class);
        switch (method) {
            case "appearance.blurStrength":
                return host.blurStrength();
            case "appearance.setBlurStrength":
                host.setBlurStrength(request.optInt("value"));
                return null;
            case "appearance.resetBlurStrength":
                host.resetBlurStrength();
                return null;
            case "appearance.avatarShape":
                return host.avatarShape();
            case "appearance.setAvatarShape":
                host.setAvatarShape(request.optInt("value"));
                return null;
            case "appearance.resetAvatarShape":
                host.resetAvatarShape();
                return null;
            case "appearance.applyTheme":
                await(host.applyTheme(theme(request)));
                return null;
            case "appearance.resetTheme":
                host.resetTheme();
                return null;
            case "appearance.themeColor":
                return host.themeColor(request.optString("token"), request.optInt("fallback", 0));
            default:
                throw new IllegalArgumentException("E_UNSUPPORTED_API: Appearance method is not available: " + method);
        }
    }

    private static dev.nextgram.plugin.v1.host.AppearanceTheme theme(JSONObject request) {
        dev.nextgram.plugin.v1.host.AppearanceTheme.Base base;
        try {
            base = dev.nextgram.plugin.v1.host.AppearanceTheme.Base.valueOf(
                    request.optString("base", "LIGHT").toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException error) {
            base = dev.nextgram.plugin.v1.host.AppearanceTheme.Base.LIGHT;
        }
        dev.nextgram.plugin.v1.host.AppearanceTheme.Builder builder =
                dev.nextgram.plugin.v1.host.AppearanceTheme.builder(base);
        JSONObject colors = request.optJSONObject("colors");
        if (colors != null) {
            java.util.Iterator<String> keys = colors.keys();
            while (keys.hasNext()) {
                String token = keys.next();
                builder.color(token, color(colors.opt(token)));
            }
        }
        JSONObject raw = request.optJSONObject("rawColors");
        if (raw != null) {
            java.util.Iterator<String> keys = raw.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                builder.rawColor(key, color(raw.opt(key)));
            }
        }
        JSONObject custom = request.optJSONObject("customColors");
        if (custom != null) {
            java.util.Iterator<String> keys = custom.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                builder.customColor(key, color(custom.opt(key)));
            }
        }
        return builder.build();
    }

    private static String enumName(String value) {
        StringBuilder name = new StringBuilder(value.length() + 4);
        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            if (Character.isUpperCase(character) && index > 0
                    && (Character.isLowerCase(value.charAt(index - 1))
                    || Character.isDigit(value.charAt(index - 1)))) {
                name.append('_');
            }
            name.append(Character.toUpperCase(character));
        }
        return name.toString();
    }

    private static int color(Object value) {
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        if (value instanceof String) {
            String text = (String) value;
            if (text.startsWith("#")) {
                try {
                    return android.graphics.Color.parseColor(text);
                } catch (IllegalArgumentException ignored) {
                    return 0;
                }
            }
            try {
                return (int) Long.parseLong(text.startsWith("0x") ? text.substring(2) : text, 16);
            } catch (NumberFormatException ignored) {
                return 0;
            }
        }
        return 0;
    }

    private static dev.nextgram.plugin.v1.host.AppResources resources(JSONObject request) {
        dev.nextgram.plugin.v1.host.AppResources.Builder builder =
                dev.nextgram.plugin.v1.host.AppResources.builder();
        JSONObject fonts = request.optJSONObject("fonts");
        if (fonts != null) {
            java.util.Iterator<String> keys = fonts.keys();
            while (keys.hasNext()) {
                String role = keys.next();
                builder.font(dev.nextgram.plugin.v1.host.FontRole.valueOf(enumName(role)), fonts.optString(role));
            }
        }
        JSONObject sounds = request.optJSONObject("sounds");
        if (sounds != null) {
            java.util.Iterator<String> keys = sounds.keys();
            while (keys.hasNext()) {
                String role = keys.next();
                builder.sound(dev.nextgram.plugin.v1.host.SoundRole.valueOf(enumName(role)), sounds.optString(role));
            }
        }
        JSONObject wallpaper = request.optJSONObject("wallpaper");
        if (wallpaper != null) {
            dev.nextgram.plugin.v1.host.WallpaperSpec.Builder wallpaperBuilder =
                    dev.nextgram.plugin.v1.host.WallpaperSpec.builder()
                            .blur((float) wallpaper.optDouble("blur", 0))
                            .dim((float) wallpaper.optDouble("dim", 0));
            String kind = enumName(wallpaper.optString("type", wallpaper.optString("kind", "ASSET")));
            if ("GRADIENT".equals(kind)) {
                JSONArray colors = wallpaper.optJSONArray("colors");
                int[] values = new int[colors != null ? colors.length() : 0];
                for (int index = 0; index < values.length; index++) {
                    values[index] = color(colors.opt(index));
                }
                wallpaperBuilder.gradient(values, wallpaper.optInt("rotation", 0));
            } else if ("SOLID".equals(kind)) {
                wallpaperBuilder.solid(color(wallpaper.opt("color")));
            } else {
                wallpaperBuilder.asset(wallpaper.optString("path", wallpaper.optString("asset", "")));
            }
            builder.wallpaper(wallpaperBuilder.build());
        }
        JSONObject motion = request.optJSONObject("motion");
        if (motion != null) {
            java.util.Iterator<String> keys = motion.keys();
            while (keys.hasNext()) {
                String role = keys.next();
                JSONObject value = motion.optJSONObject(role);
                if (value != null) {
                    builder.motion(dev.nextgram.plugin.v1.host.MotionRole.valueOf(enumName(role)),
                            value.optInt("durationMs", 0),
                            (float) value.optDouble("easing", 0));
                }
            }
        }
        JSONObject strings = request.optJSONObject("strings");
        if (strings != null) {
            java.util.Iterator<String> keys = strings.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                builder.string(key, strings.optString(key));
            }
        }
        JSONObject icons = request.optJSONObject("icons");
        if (icons != null) {
            java.util.Iterator<String> keys = icons.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                builder.icon(key, icons.optString(key));
            }
        }
        JSONObject haptics = request.optJSONObject("haptics");
        if (haptics != null) {
            java.util.Iterator<String> keys = haptics.keys();
            while (keys.hasNext()) {
                String role = keys.next();
                builder.haptic(
                        dev.nextgram.plugin.v1.host.HapticRole.valueOf(enumName(role)),
                        ints(haptics.optJSONArray(role)));
            }
        } else {
            JSONArray hapticList = request.optJSONArray("haptics");
            if (hapticList != null) {
                for (int index = 0; index < hapticList.length(); index++) {
                    JSONObject haptic = hapticList.optJSONObject(index);
                    if (haptic != null) {
                        builder.haptic(
                                dev.nextgram.plugin.v1.host.HapticRole.valueOf(enumName(haptic.optString("role"))),
                                ints(haptic.optJSONArray("pattern")));
                    }
                }
            }
        }
        if (request.has("fontScale")) {
            builder.fontScale((float) request.optDouble("fontScale"));
        }
        JSONObject chrome = request.optJSONObject("chrome");
        if (chrome != null) {
            builder.chrome(
                    chrome.optInt("statusBarColor", 0),
                    chrome.optInt("navigationBarColor", 0),
                    chrome.optBoolean("lightIcons", false));
        } else if (request.has("statusBarColor") || request.has("navigationBarColor")) {
            builder.chrome(
                    request.optInt("statusBarColor", 0),
                    request.optInt("navigationBarColor", 0),
                    request.optBoolean("lightIcons", false));
        }
        return builder.build();
    }

    private static SendTextRequest sendText(JSONObject request) {
        return SendTextRequest.builder()
                .account(request.optInt("account", 0))
                .dialogId(request.optLong("dialogId", 0))
                .text(request.optString("text", ""))
                .replyToMessageId(request.optInt("replyToMessageId", 0))
                .silent(request.optBoolean("silent", false))
                .scheduleDate(request.optLong("scheduleDate", 0))
                .build();
    }

    private static EditTextRequest editText(JSONObject request) {
        return EditTextRequest.builder()
                .account(request.optInt("account", 0))
                .dialogId(request.optLong("dialogId", 0))
                .messageId(request.optInt("messageId", 0))
                .text(request.optString("text", ""))
                .build();
    }

    private static DeleteRequest deleteRequest(JSONObject request) {
        return DeleteRequest.builder()
                .account(request.optInt("account", 0))
                .dialogId(request.optLong("dialogId", 0))
                .messageIds(ints(request.optJSONArray("messageIds")))
                .mode("FOR_ALL".equals(enumName(request.optString("mode"))) ? DeleteMode.FOR_ALL : DeleteMode.FOR_ME)
                .build();
    }

    private static ForwardRequest forward(JSONObject request) {
        return ForwardRequest.builder()
                .account(request.optInt("account", 0))
                .fromDialogId(request.optLong("fromDialogId", 0))
                .toDialogId(request.optLong("toDialogId", 0))
                .messageIds(ints(request.optJSONArray("messageIds")))
                .silent(request.optBoolean("silent", false))
                .build();
    }

    private static ReactionRequest reaction(JSONObject request) {
        return ReactionRequest.builder()
                .account(request.optInt("account", 0))
                .dialogId(request.optLong("dialogId", 0))
                .messageId(request.optInt("messageId", 0))
                .reaction(request.optString("reaction", ""))
                .remove(request.optBoolean("remove", false))
                .build();
    }

    private static SendMediaRequest sendMedia(JSONObject request) {
        JSONObject source = request.optJSONObject("source");
        MediaSource mediaSource = null;
        if (source != null) {
            if (source.has("path")) {
                mediaSource = MediaSource.asset(source.optString("path"));
            } else if (source.has("uri")) {
                mediaSource = MediaSource.file(source.optString("uri"));
            }
        }
        return SendMediaRequest.builder()
                .account(request.optInt("account", 0))
                .dialogId(request.optLong("dialogId", 0))
                .kind(MediaKind.valueOf(enumName(request.optString("kind", "PHOTO"))))
                .source(mediaSource)
                .caption(request.optString("caption", ""))
                .replyToMessageId(request.optInt("replyToMessageId", 0))
                .silent(request.optBoolean("silent", false))
                .scheduleDate(request.optLong("scheduleDate", 0))
                .build();
    }

    private static <T> T await(CompletableFuture<T> future) throws Exception {
        try {
            return future.get(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (ExecutionException error) {
            Throwable cause = error.getCause();
            if (cause instanceof Exception) {
                throw (Exception) cause;
            }
            throw new IllegalStateException(cause);
        } catch (TimeoutException error) {
            throw new PluginFormatException("E_TIMEOUT", "Host call timed out");
        }
    }

    private static JSONObject snapshot(MessageSnapshot snapshot) {
        if (snapshot == null) {
            return null;
        }
        JSONObject json = new JSONObject();
        try {
            json.put("account", snapshot.account());
            json.put("dialogId", snapshot.dialogId());
            json.put("messageId", snapshot.messageId());
            json.put("date", snapshot.date());
            json.put("senderId", snapshot.senderId());
            json.put("senderName", snapshot.senderName());
            json.put("outgoing", snapshot.outgoing());
            json.put("kind", snapshot.kind() != null ? snapshot.kind().name() : "TEXT");
            json.put("text", snapshot.text());
            json.put("caption", snapshot.caption());
            json.put("secret", snapshot.secret());
        } catch (JSONException ignored) {
        }
        return json;
    }

    private static JSONArray snapshots(List<MessageSnapshot> snapshots) {
        JSONArray array = new JSONArray();
        for (MessageSnapshot snapshot : snapshots) {
            array.put(snapshot(snapshot));
        }
        return array;
    }

    private static JSONObject dialog(DialogSnapshot dialog) {
        if (dialog == null) {
            return null;
        }
        JSONObject json = new JSONObject();
        try {
            json.put("account", dialog.account());
            json.put("dialogId", dialog.dialogId());
            json.put("title", dialog.title());
            json.put("group", dialog.group());
            json.put("channel", dialog.channel());
            json.put("secret", dialog.secret());
        } catch (JSONException ignored) {
        }
        return json;
    }

    private static JSONArray dialogs(List<DialogSnapshot> dialogs) {
        JSONArray array = new JSONArray();
        for (DialogSnapshot dialog : dialogs) {
            array.put(dialog(dialog));
        }
        return array;
    }

    private static JSONArray members(List<ChatMemberSnapshot> members) {
        JSONArray array = new JSONArray();
        for (ChatMemberSnapshot member : members) {
            JSONObject json = new JSONObject();
            try {
                json.put("userId", member.userId());
                json.put("displayName", member.displayName());
                json.put("username", member.username());
                json.put("bot", member.bot());
                json.put("admin", member.admin());
                json.put("creator", member.creator());
                json.put("joinedDate", member.joinedDate());
            } catch (JSONException ignored) {
            }
            array.put(json);
        }
        return array;
    }

    private static JSONObject permissions(ChatPermissionsSnapshot permissions) {
        JSONObject json = new JSONObject();
        try {
            json.put("canSend", permissions.canSend());
            json.put("canPost", permissions.canPost());
            json.put("canEdit", permissions.canEdit());
            json.put("canDelete", permissions.canDelete());
            json.put("canBan", permissions.canBan());
            json.put("canPin", permissions.canPin());
            json.put("canInvite", permissions.canInvite());
            json.put("canPromote", permissions.canPromote());
            json.put("canManageTopics", permissions.canManageTopics());
            json.put("admin", permissions.admin());
            json.put("creator", permissions.creator());
        } catch (JSONException ignored) {
        }
        return json;
    }

    private static JSONArray notificationList(List<dev.nextgram.plugin.v1.capabilities.NotificationSnapshot> snapshots) {
        JSONArray array = new JSONArray();
        for (dev.nextgram.plugin.v1.capabilities.NotificationSnapshot snapshot : snapshots) {
            JSONObject json = new JSONObject();
            try {
                json.put("account", snapshot.account());
                json.put("dialogId", snapshot.dialogId());
                json.put("title", snapshot.title());
                json.put("text", snapshot.text());
                json.put("channelId", snapshot.channelId());
                json.put("postedAt", snapshot.postedAt());
            } catch (JSONException ignored) {
            }
            array.put(json);
        }
        return array;
    }

    private static JSONObject link(dev.nextgram.plugin.v1.capabilities.InviteLink link) {
        if (link == null) {
            return null;
        }
        JSONArray array = links(java.util.Collections.singletonList(link));
        return array.optJSONObject(0);
    }

    private static dev.nextgram.plugin.v1.capabilities.ChatAdminRights adminRights(JSONObject json) {
        if (json == null) {
            return dev.nextgram.plugin.v1.capabilities.ChatAdminRights.none();
        }
        return dev.nextgram.plugin.v1.capabilities.ChatAdminRights.builder()
                .changeInfo(json.optBoolean("changeInfo", false))
                .postMessages(json.optBoolean("postMessages", false))
                .editMessages(json.optBoolean("editMessages", false))
                .deleteMessages(json.optBoolean("deleteMessages", false))
                .banUsers(json.optBoolean("banUsers", false))
                .inviteUsers(json.optBoolean("inviteUsers", false))
                .pinMessages(json.optBoolean("pinMessages", false))
                .addAdmins(json.optBoolean("addAdmins", false))
                .anonymous(json.optBoolean("anonymous", false))
                .manageCall(json.optBoolean("manageCall", false))
                .manageTopics(json.optBoolean("manageTopics", false))
                .build();
    }

    private static dev.nextgram.plugin.v1.capabilities.ChatBannedRights bannedRights(JSONObject json) {
        if (json == null) {
            return dev.nextgram.plugin.v1.capabilities.ChatBannedRights.none();
        }
        return dev.nextgram.plugin.v1.capabilities.ChatBannedRights.builder()
                .viewMessages(json.optBoolean("viewMessages", false))
                .sendMessages(json.optBoolean("sendMessages", false))
                .sendMedia(json.optBoolean("sendMedia", false))
                .sendStickers(json.optBoolean("sendStickers", false))
                .sendGifs(json.optBoolean("sendGifs", false))
                .sendGames(json.optBoolean("sendGames", false))
                .sendInline(json.optBoolean("sendInline", false))
                .embedLinks(json.optBoolean("embedLinks", false))
                .sendPolls(json.optBoolean("sendPolls", false))
                .changeInfo(json.optBoolean("changeInfo", false))
                .inviteUsers(json.optBoolean("inviteUsers", false))
                .pinMessages(json.optBoolean("pinMessages", false))
                .manageTopics(json.optBoolean("manageTopics", false))
                .untilDate(json.optLong("untilDate", 0))
                .build();
    }

    private static MediaSource mediaSource(JSONObject json) {
        if (json == null) {
            return null;
        }
        if (json.has("path")) {
            return MediaSource.asset(json.optString("path"));
        }
        if (json.has("uri")) {
            return MediaSource.file(json.optString("uri"));
        }
        return null;
    }

    private static JSONArray links(List<dev.nextgram.plugin.v1.capabilities.InviteLink> links) {
        JSONArray array = new JSONArray();
        for (dev.nextgram.plugin.v1.capabilities.InviteLink link : links) {
            JSONObject json = new JSONObject();
            try {
                json.put("link", link.link());
                json.put("title", link.title());
                json.put("creatorId", link.creatorId());
                json.put("expireDate", link.expireDate());
                json.put("usageLimit", link.usageLimit());
                json.put("usage", link.usage());
                json.put("requestNeeded", link.requestNeeded());
                json.put("revoked", link.revoked());
            } catch (JSONException ignored) {
            }
            array.put(json);
        }
        return array;
    }

    private static JSONObject picked(PickedFile file) {
        if (file == null) {
            return null;
        }
        JSONObject json = new JSONObject();
        try {
            json.put("contentUri", file.contentUri());
            json.put("displayName", file.displayName());
            json.put("mimeType", file.mimeType());
            json.put("size", file.size());
        } catch (JSONException ignored) {
        }
        return json;
    }

    private static JSONObject state(dev.nextgram.plugin.v1.host.ResourceState state) {
        JSONObject json = new JSONObject();
        try {
            json.put("active", state.active());
            json.put("providerPluginId", state.providerPluginId());
            json.put("appliedAt", state.appliedAt());
            JSONArray kinds = new JSONArray();
            for (dev.nextgram.plugin.v1.host.ResourceKind kind : state.kinds()) {
                kinds.put(kind.name());
            }
            json.put("kinds", kinds);
        } catch (JSONException ignored) {
        }
        return json;
    }

    private static Object json(Object value) {
        return JSONObject.wrap(value);
    }

    private static Object jsonValue(Object value) {
        return value == null ? JSONObject.NULL : JSONObject.wrap(value);
    }

    private static int[] ints(JSONArray array) {
        if (array == null) {
            return new int[0];
        }
        int[] values = new int[array.length()];
        for (int index = 0; index < array.length(); index++) {
            values[index] = array.optInt(index);
        }
        return values;
    }

    private static long[] longs(JSONArray array) {
        if (array == null) {
            return new long[0];
        }
        long[] values = new long[array.length()];
        for (int index = 0; index < array.length(); index++) {
            values[index] = array.optLong(index);
        }
        return values;
    }

    private static String failure(String code, String message) {
        JSONObject error = new JSONObject();
        JSONObject detail = new JSONObject();
        try {
            detail.put("code", code);
            detail.put("message", message != null ? message : code);
            error.put("__error", detail);
        } catch (JSONException ignored) {
        }
        return error.toString();
    }
}
