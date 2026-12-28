package dev.nextgram.plugin.script;

import android.os.SystemClock;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import dev.nextgram.plugin.debug.BridgeTrace;
import dev.nextgram.plugin.host.InstalledPlugin;
import dev.nextgram.plugin.host.MainThreadReads;
import dev.nextgram.plugin.host.PluginFatalException;
import dev.nextgram.plugin.host.PluginFormatException;
import dev.nextgram.plugin.host.PluginLinkLauncher;
import dev.nextgram.plugin.host.PluginRuntime;
import dev.nextgram.plugin.v1.Accounts;
import dev.nextgram.plugin.v1.Cancellable;
import dev.nextgram.plugin.v1.ChatAdmin;
import dev.nextgram.plugin.v1.Clipboard;
import dev.nextgram.plugin.v1.Contacts;
import dev.nextgram.plugin.v1.Files;
import dev.nextgram.plugin.v1.Location;
import dev.nextgram.plugin.v1.Messages;
import dev.nextgram.plugin.v1.PermissionDeniedException;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.PluginPreferences;
import dev.nextgram.plugin.v1.PluginUi;
import dev.nextgram.plugin.v1.Registration;
import dev.nextgram.plugin.v1.Subscription;
import dev.nextgram.plugin.v1.Users;
import dev.nextgram.plugin.v1.WebSockets;
import dev.nextgram.plugin.v1.capabilities.CopyRequest;
import dev.nextgram.plugin.v1.capabilities.ChatBannedRights;
import dev.nextgram.plugin.v1.capabilities.ChatPermissionsSnapshot;
import dev.nextgram.plugin.v1.capabilities.CreateChannelRequest;
import dev.nextgram.plugin.v1.capabilities.CreateGroupRequest;
import dev.nextgram.plugin.v1.capabilities.DeleteMode;
import dev.nextgram.plugin.v1.capabilities.DeleteRequest;
import dev.nextgram.plugin.v1.capabilities.ContactSnapshot;
import dev.nextgram.plugin.v1.capabilities.ContactsPage;
import dev.nextgram.plugin.v1.capabilities.FileEntry;
import dev.nextgram.plugin.v1.capabilities.FileStat;
import dev.nextgram.plugin.v1.capabilities.FileUsage;
import dev.nextgram.plugin.v1.capabilities.LocationRequest;
import dev.nextgram.plugin.v1.capabilities.LocationSnapshot;
import dev.nextgram.plugin.v1.capabilities.WebSocketConnection;
import dev.nextgram.plugin.v1.capabilities.WebSocketListener;
import dev.nextgram.plugin.v1.capabilities.WebSocketRequest;
import dev.nextgram.plugin.v1.snapshots.DialogSnapshot;
import dev.nextgram.plugin.v1.capabilities.EditTextRequest;
import dev.nextgram.plugin.v1.capabilities.ForwardRequest;
import dev.nextgram.plugin.v1.capabilities.HttpRequest;
import dev.nextgram.plugin.v1.capabilities.HttpResponse;
import dev.nextgram.plugin.v1.capabilities.MediaKind;
import dev.nextgram.plugin.v1.capabilities.MediaSource;
import dev.nextgram.plugin.v1.capabilities.Origin;
import dev.nextgram.plugin.v1.snapshots.AccountSnapshot;
import dev.nextgram.plugin.v1.snapshots.MessageSnapshot;
import dev.nextgram.plugin.v1.snapshots.MessageEntity;
import dev.nextgram.plugin.v1.snapshots.UserSnapshot;
import dev.nextgram.plugin.v1.events.MessageActionEvent;
import dev.nextgram.plugin.v1.capabilities.PickedFile;
import dev.nextgram.plugin.v1.capabilities.ReactionRequest;
import dev.nextgram.plugin.v1.capabilities.SendMediaRequest;
import dev.nextgram.plugin.v1.capabilities.SendTextRequest;
import dev.nextgram.plugin.v1.capabilities.ChatMemberSnapshot;
import dev.nextgram.plugin.v1.host.AppearanceHost;
import dev.nextgram.plugin.v1.host.DeletedMessagesHost;
import dev.nextgram.plugin.v1.host.FontHost;
import dev.nextgram.plugin.v1.host.GhostConfig;
import dev.nextgram.plugin.v1.host.GhostIcon;
import dev.nextgram.plugin.v1.host.GhostMessage;
import dev.nextgram.plugin.v1.host.GhostStats;
import dev.nextgram.plugin.v1.host.MainNavigationStyle;
import dev.nextgram.plugin.v1.host.PrivacyHost;
import dev.nextgram.plugin.v1.host.ProtectedContentHost;
import dev.nextgram.plugin.v1.host.SavedMedia;
import dev.nextgram.plugin.v1.host.WallpaperHost;
import dev.nextgram.plugin.v1.media.CapturePhotoRequest;
import dev.nextgram.plugin.v1.media.MediaLimits;
import dev.nextgram.plugin.v1.media.MediaPlayerHandle;
import dev.nextgram.plugin.v1.media.PlayMediaRequest;
import dev.nextgram.plugin.v1.media.RecordedAudio;
import dev.nextgram.plugin.v1.media.SpeakRequest;
import dev.nextgram.plugin.v1.media.VoiceRecordRequest;
import dev.nextgram.plugin.v1.media.VoiceRecording;
import dev.nextgram.plugin.v1.android.AndroidHost;
import dev.nextgram.plugin.v1.android.OverlayAnchor;
import dev.nextgram.plugin.v1.android.OverlayHandle;
import dev.nextgram.plugin.v1.android.OverlaySpec;
import dev.nextgram.plugin.v1.ui.DialogSpec;
import dev.nextgram.plugin.v1.ui.IconRef;
import dev.nextgram.plugin.v1.ui.LocalizedText;
import dev.nextgram.plugin.v1.ui.SettingsContext;
import dev.nextgram.plugin.v1.ui.SettingsEntry;
import dev.nextgram.plugin.v1.ui.SettingsScreen;
import dev.nextgram.plugin.v1.ui.SettingsSpec;
import dev.nextgram.plugin.v1.ui.declarative.SelectOption;
import dev.nextgram.plugin.v1.ui.declarative.TextSpan;
import dev.nextgram.plugin.v1.ui.declarative.UiNode;
import dev.nextgram.plugin.v1.ui.declarative.UiTreeValidator;
import dev.nextgram.plugin.v1.ui.menu.MessageMenuAction;
import dev.nextgram.plugin.v1.ui.menu.MessageMenuSpec;

final class ScriptBridge {

    private static final long CALL_TIMEOUT_SECONDS = 60;
    private static final int MAX_TIMERS = 256;
    private static final int MAX_EVENT_SUBSCRIPTIONS = 64;
    private static final int MAX_SLOT_REGISTRATIONS = 64;
    private static final String TRACE_METHOD = "debug.trace";

    private final PluginContext context;
    private final InstalledPlugin descriptor;
    private final ScriptPluginAdapter adapter;
    private final Map<String, Subscription> eventSubscriptions = new LinkedHashMap<>();
    private final Map<String, Cancellable> timers = new LinkedHashMap<>();
    private final Set<String> oneShotTimers = new HashSet<>();
    private final Map<String, Registration> screenRegistrations = new LinkedHashMap<>();
    private final Map<String, Registration> slotRegistrations = new LinkedHashMap<>();
    private final Map<String, Registration> settingsRegistrations = new LinkedHashMap<>();
    private final Map<String, Registration> messageActionRegistrations = new LinkedHashMap<>();
    private final Map<String, Registration> chatActionRegistrations = new LinkedHashMap<>();
    private final Map<String, Registration> messageMenuRegistrations = new LinkedHashMap<>();
    private final Map<String, OverlayHandle> overlayHandles = new LinkedHashMap<>();
    private final Map<String, MediaPlayerHandle> playerHandles = new LinkedHashMap<>();
    private final Map<String, VoiceRecording> recordingHandles = new LinkedHashMap<>();
    private final Map<String, WebSocketConnection> socketHandles = new LinkedHashMap<>();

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
        closeRegistrations(settingsRegistrations);
        closeRegistrations(messageActionRegistrations);
        closeRegistrations(chatActionRegistrations);
        closeRegistrations(messageMenuRegistrations);
        List<OverlayHandle> overlays;
        synchronized (overlayHandles) {
            overlays = new ArrayList<>(overlayHandles.values());
            overlayHandles.clear();
        }
        for (OverlayHandle handle : overlays) {
            handle.dismiss();
        }
        List<MediaPlayerHandle> players;
        synchronized (playerHandles) {
            players = new ArrayList<>(playerHandles.values());
            playerHandles.clear();
        }
        for (MediaPlayerHandle player : players) {
            player.release();
        }
        List<VoiceRecording> recordings;
        synchronized (recordingHandles) {
            recordings = new ArrayList<>(recordingHandles.values());
            recordingHandles.clear();
        }
        for (VoiceRecording recording : recordings) {
            recording.cancel();
        }
        List<WebSocketConnection> sockets;
        synchronized (socketHandles) {
            sockets = new ArrayList<>(socketHandles.values());
            socketHandles.clear();
        }
        for (WebSocketConnection socket : sockets) {
            socket.close(1000, "Plugin unloaded");
        }
    }

    String call(String method, String payload) {
        boolean trace = BridgeTrace.isEnabled() && !TRACE_METHOD.equals(method);
        long traceStart = trace ? SystemClock.elapsedRealtimeNanos() : 0L;
        int requestBytes = trace ? ScriptBridgeLimits.utf8Length(payload) : 0;
        ScriptBridgeGuard.Problem rejected = ScriptBridgeGuard.check(method, payload);
        if (rejected != null) {
            if (rejected.fatal()) {
                reportFatal(method, PluginFatalException.sandboxViolation(rejected.message()));
            }
            return traceFailure(trace, method, traceStart, requestBytes,
                    rejected.code(), rejected.message());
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
                return traceFailure(trace, method, traceStart, requestBytes,
                        "E_PROTOCOL", "Bridge response exceeds 4 MB");
            }
            return traceResponse(trace, method, traceStart, requestBytes, response);
        } catch (PluginFatalException error) {
            reportFatal(method, error);
            return traceFailure(trace, method, traceStart, requestBytes, error.code(), error.getMessage());
        } catch (PermissionDeniedException error) {
            return traceFailure(trace, method, traceStart, requestBytes, "E_PERMISSION", error.getMessage());
        } catch (PluginFormatException error) {
            return traceFailure(trace, method, traceStart, requestBytes, error.code(), error.getMessage());
        } catch (JSONException error) {
            return traceFailure(trace, method, traceStart, requestBytes, "E_INVALID_ARGUMENT", error.getMessage());
        } catch (Exception error) {
            return traceFailure(trace, method, traceStart, requestBytes, "E_BRIDGE",
                    error.getMessage() != null ? error.getMessage() : error.getClass().getSimpleName());
        } catch (Throwable error) {
            if (error instanceof OutOfMemoryError) {
                throw (OutOfMemoryError) error;
            }
            PluginRuntime runtime = PluginRuntime.peek();
            if (runtime != null) {
                runtime.onPluginFailure(descriptor.id(), "bridge " + method, error);
            }
            return traceFailure(trace, method, traceStart, requestBytes, "E_BRIDGE",
                    error.getClass().getSimpleName());
        }
    }

    private void reportFatal(String method, PluginFatalException error) {
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime != null) {
            runtime.onPluginFailure(descriptor.id(), "bridge " + method, error);
        }
    }

    private String traceResponse(
            boolean trace,
            String method,
            long startedNanos,
            int requestBytes,
            String response
    ) {
        if (trace) {
            safeRecord(method, startedNanos, requestBytes, response, "ok", null);
        }
        return response;
    }

    private String traceFailure(
            boolean trace,
            String method,
            long startedNanos,
            int requestBytes,
            String code,
            String message
    ) {
        String response = failure(code, message);
        if (trace) {
            safeRecord(method, startedNanos, requestBytes, response, "error", code);
        }
        return response;
    }

    private void safeRecord(
            String method,
            long startedNanos,
            int requestBytes,
            String response,
            String outcome,
            String errorCode
    ) {
        try {
            BridgeTrace.record(descriptor.id(), method, startedNanos, SystemClock.elapsedRealtimeNanos(),
                    requestBytes, ScriptBridgeLimits.utf8Length(response), outcome, errorCode);
        } catch (RuntimeException ignored) {
            // non-fatal trace failure path
        }
    }

    private Object route(String method, JSONObject request) throws Exception {
        if (TRACE_METHOD.equals(method)) {
            return debugTrace(request);
        }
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
        if ("screens.openCustom".equals(method)) {
            return openCustomScreen(request);
        }
        if (method.startsWith("overlays.")) {
            return overlays(method, request);
        }
        if (method.startsWith("navigation.")) {
            return navigation(method, request);
        }
        if (method.startsWith("scheduler.")) {
            return scheduler(method, request);
        }
        if (method.startsWith("ui.")) {
            return ui(method, request);
        }
        if (method.startsWith("accounts.")) {
            return accounts(method);
        }
        if (method.startsWith("users.")) {
            return users(method, request);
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
        if (method.startsWith("files.")) {
            return files(method, request);
        }
        if (method.startsWith("clipboard.")) {
            return clipboard(method, request);
        }
        if (method.startsWith("location.")) {
            return location(method, request);
        }
        if (method.startsWith("contacts.")) {
            return contacts(method, request);
        }
        if (method.startsWith("webSockets.")) {
            return webSockets(method, request);
        }
        if (method.startsWith("appearance.")) {
            return appearance(method, request);
        }
        if (method.startsWith("privacy.")) {
            return privacy(method, request);
        }
        if (method.startsWith("deletedMessages.")) {
            return deletedMessages(method, request);
        }
        if (method.startsWith("protectedContent.")) {
            return protectedContent(method, request);
        }
        if (method.startsWith("fonts.")) {
            return fonts(method, request);
        }
        if (method.startsWith("wallpapers.")) {
            return wallpapers(method, request);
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
            Object result = adapter.callNative(request.optString("name"),
                    arguments == null || arguments == JSONObject.NULL ? null : arguments.toString());
            if (!ScriptBridgeJson.isJsonValue(result)) {
                throw new PluginFormatException("E_PROTOCOL",
                        "Native method returned a value that is not JSON");
            }
            return result;
        }
        throw new PluginFormatException("E_UNSUPPORTED_API", "Bridge method is not available: " + method);
    }

    private Object debugTrace(JSONObject request) throws Exception {
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null || !runtime.isDeveloperMode()) {
            throw new PluginFormatException("E_UNSUPPORTED_API", "Bridge tracing requires developer mode");
        }
        switch (request.optString("action", "read")) {
            case "enable":
                return BridgeTrace.setEnabled(true);
            case "disable":
                return BridgeTrace.setEnabled(false);
            case "clear":
                BridgeTrace.clear();
                return null;
            case "read":
                return traceSnapshot(request.optInt("limit", 50));
            default:
                throw new PluginFormatException("E_UNSUPPORTED_API",
                        "Bridge trace action is not available: " + request.optString("action"));
        }
    }

    private JSONObject traceSnapshot(int limit) throws JSONException {
        List<BridgeTrace.Entry> entries = BridgeTrace.snapshot(descriptor.id(), limit);
        JSONObject result = new JSONObject();
        result.put("enabled", BridgeTrace.isEnabled());
        JSONArray array = new JSONArray();
        for (BridgeTrace.Entry entry : entries) {
            JSONObject item = new JSONObject();
            item.put("at", entry.at());
            item.put("pluginId", entry.pluginId());
            item.put("method", entry.method());
            item.put("durationMs", entry.durationMs());
            item.put("requestBytes", entry.requestBytes());
            item.put("responseBytes", entry.responseBytes());
            item.put("outcome", entry.outcome());
            item.put("errorCode", entry.errorCode() == null ? JSONObject.NULL : entry.errorCode());
            array.put(item);
        }
        result.put("entries", array);
        return result;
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
        PluginPreferences preferences = request.has("account") && !request.isNull("account")
                ? context.storage().account(request.getInt("account"))
                : context.storage().global();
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
        String subtitle = request.optString("subtitle", "");
        SettingsEntry.Builder builder = SettingsEntry.builder(id)
                .title(LocalizedText.of(title))
                .screen(() -> settingsScreen(id, title, Collections.emptyList()));
        if (!subtitle.isEmpty()) {
            builder.subtitle(LocalizedText.of(subtitle));
        }
        IconRef icon = parseIconRef(request.opt("icon"));
        if (icon != null) {
            builder.icon(icon);
        }
        Registration registration = context.contributions().addSettingsEntry(builder.build());
        replaceRegistration(settingsRegistrations, id, registration);
        return null;
    }

    private SettingsScreen settingsScreen(String entryId, String title, List<String> path) {
        return new SettingsScreen() {
            @Override
            public CharSequence title() {
                return title;
            }

            @Override
            public SettingsSpec build(SettingsContext screenContext) {
                try {
                    UiNode root = ScriptUiTreeParser.parse(adapter.renderSettings(entryId, "{\"key\":\"settings\"}"));
                    UiTreeValidator.Result validation = UiTreeValidator.validate(root);
                    if (!validation.valid()) {
                        throw new PluginFormatException("E_INVALID_ARGUMENT", validation.error());
                    }
                    return settingsSpec(entryId, root, path);
                } catch (Throwable error) {
                    if (error instanceof OutOfMemoryError) {
                        throw (OutOfMemoryError) error;
                    }
                    android.util.Log.w("ngp/" + descriptor.id(), "Settings screen failed to render", error);
                    PluginRuntime runtime = PluginRuntime.peek();
                    if (runtime != null) {
                        runtime.onPluginFailure(descriptor.id(), "settings render", error);
                    }
                    return SettingsSpec.builder()
                            .infoRow("This screen is provided by " + descriptor.name())
                            .build();
                }
            }

            @Override
            public void onChanged(String key) {
                adapter.dispatchAction("settings", entryId, key, key, null);
            }

            @Override
            public void onAction(String action, String nodeKey, Object value) {
                String valueJson = null;
                if (value != null) {
                    valueJson = value instanceof String || value instanceof Number || value instanceof Boolean
                            ? JSONObject.wrap(value).toString()
                            : value.toString();
                }
                adapter.dispatchAction("settings", entryId, action, nodeKey, valueJson);
            }
        };
    }

    private SettingsSpec settingsSpec(String entryId, UiNode root, List<String> path) {
        List<UiNode> rows = "settingsPage".equals(root.type()) || root.children().isEmpty()
                ? Collections.singletonList(root) : root.children();
        SettingsSpec.Builder builder = SettingsSpec.builder();
        for (String key : path) {
            UiNode page = findSettingsPage(rows, key);
            if (page == null) {
                return builder.build();
            }
            rows = page.children();
        }
        for (UiNode node : rows) {
            appendSettingsRow(builder, entryId, path, node);
        }
        return builder.build();
    }

    private UiNode findSettingsPage(List<UiNode> rows, String key) {
        for (UiNode row : rows) {
            if ("settingsPage".equals(row.type())) {
                if (key.equals(row.key())) {
                    return row;
                }
            } else {
                UiNode page = findSettingsPage(row.children(), key);
                if (page != null) {
                    return page;
                }
            }
        }
        return null;
    }

    private void appendSettingsRow(SettingsSpec.Builder builder, String entryId, List<String> path, UiNode node) {
        String key = node.key().isEmpty() ? node.type() : node.key();
        String title = node.text().isEmpty() ? node.placeholder() : node.text();
        CharSequence subtitle = node.subtitle().isEmpty() ? null : node.subtitle();
        switch (node.type()) {
            case "column":
            case "scroll":
                for (UiNode child : node.children()) {
                    appendSettingsRow(builder, entryId, path, child);
                }
                return;
            case "card":
            case "row":
            case "stack":
            case "grid":
            case "list":
                if (containsSettingsControl(node)) {
                    List<UiNode> nested = node.children().isEmpty() ? node.items() : node.children();
                    for (UiNode child : nested) {
                        appendSettingsRow(builder, entryId, path, child);
                    }
                } else {
                    builder.previewRow(key, node);
                }
                return;
            case "image":
            case "icon":
            case "avatar":
            case "progress":
            case "canvas":
                builder.previewRow(key, node);
                return;
            case "richText":
                if (hasStyledSpan(node)) {
                    builder.previewRow(key, node);
                } else {
                    StringBuilder plain = new StringBuilder(title);
                    if (plain.length() == 0) {
                        for (TextSpan span : node.spans()) {
                            if (span != null && span.text() != null) {
                                plain.append(span.text());
                            }
                        }
                    }
                    builder.infoRow(plain.toString());
                }
                return;
            case "text":
            case "badge":
                builder.infoRow(title);
                return;
            case "section":
                builder.section(key, title);
                return;
            case "divider":
                builder.divider();
                return;
            case "switch":
            case "checkbox":
                builder.switchRow(key, title, subtitle, Boolean.TRUE.equals(node.booleanValue()), node.icon());
                return;
            case "textField":
                builder.textRow(key, title, node.value(), node.multiline(), node.icon());
                return;
            case "numberField":
                builder.numberRow(key, title, node.numericValue() != null ? node.numericValue().intValue() : 0, node.icon());
                return;
            case "slider":
                int min = node.min() != null ? node.min().intValue() : 0;
                int max = node.max() != null ? node.max().intValue() : 100;
                int value = node.numericValue() != null ? node.numericValue().intValue() : min;
                builder.sliderRow(key, title, subtitle, min, Math.max(min, Math.min(max, value)), max, node.icon());
                return;
            case "select": {
                List<String> options = new ArrayList<>();
                for (SelectOption option : node.options()) {
                    options.add(option.label().isEmpty() ? option.value() : option.label());
                }
                builder.selectorRow(key, title, node.value(), options, node.icon());
                return;
            }
            case "button":
            case "iconButton":
                builder.buttonRow(key, title, subtitle, context -> adapter.dispatchAction(
                        "settings", entryId, node.action().isEmpty() ? key : node.action(), key, null), node.icon());
                return;
            case "settingsPage":
                List<String> childPath = new ArrayList<>(path);
                childPath.add(key);
                builder.screenRow(key, title, subtitle, () -> settingsScreen(entryId, title, childPath), node.icon());
                return;
            default:
                for (UiNode child : node.children()) {
                    appendSettingsRow(builder, entryId, path, child);
                }
        }
    }

    private static boolean containsSettingsControl(UiNode node) {
        List<UiNode> nested = node.children().isEmpty() ? node.items() : node.children();
        for (UiNode child : nested) {
            switch (child.type()) {
                case "settingsPage":
                case "section":
                case "switch":
                case "checkbox":
                case "textField":
                case "numberField":
                case "slider":
                case "select":
                case "divider":
                    return true;
                default:
                    if (containsSettingsControl(child)) {
                        return true;
                    }
            }
        }
        return false;
    }

    private static boolean hasStyledSpan(UiNode node) {
        for (TextSpan span : node.spans()) {
            if (span == null) {
                continue;
            }
            if (span.bold() || span.italic() || span.mono()
                    || (span.color() != null && !span.color().isEmpty())
                    || (span.onPress() != null && !span.onPress().isEmpty())) {
                return true;
            }
        }
        return false;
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

    private Object openCustomScreen(JSONObject request) throws Exception {
        String id = request.getString("id");
        context.require(AndroidHost.class).openScreen(
                new dev.nextgram.plugin.ui.DeclarativeScreenAdapter(new ScriptScreen(adapter, id)));
        return null;
    }

    private Object ui(String method, JSONObject request) throws Exception {
        if ("ui.invalidate".equals(method)) {
            dev.nextgram.plugin.ui.PluginUiInvalidator.invalidate(descriptor.id());
            return null;
        }
        if ("ui.page".equals(method)) {
            throw new PluginFormatException("E_UNSUPPORTED_API", "Paged lists are not available in this host");
        }
        PluginUi ui = context.ui();
        switch (method) {
            case "ui.showToast": {
                String text = request.optString("text", "");
                MainThreadReads.read(() -> {
                    ui.showToast(text);
                    return null;
                });
                return null;
            }
            case "ui.showBulletin": {
                String text = request.optString("text", "");
                MainThreadReads.read(() -> {
                    ui.showBulletin(text);
                    return null;
                });
                return null;
            }
            case "ui.showDialog": {
                DialogSpec spec = DialogSpec.builder()
                        .title(optionalString(request, "title"))
                        .message(optionalString(request, "message"))
                        .positive(request.optString("positive", "OK"), null)
                        .negative(optionalString(request, "negative"), null)
                        .destructive(request.optBoolean("destructive", false))
                        .build();
                MainThreadReads.read(() -> {
                    ui.showDialog(spec);
                    return null;
                });
                return null;
            }
            case "ui.showConfirm": {
                DialogSpec spec = DialogSpec.builder()
                        .title(optionalString(request, "title"))
                        .message(optionalString(request, "message"))
                        .positive(request.optString("positive", "OK"), null)
                        .negative(request.optString("negative", "Cancel"), null)
                        .destructive(request.optBoolean("destructive", false))
                        .build();
                CompletableFuture<Boolean> future = MainThreadReads.read(() -> ui.showConfirm(spec));
                return await(future);
            }
            case "ui.showInput": {
                String title = optionalString(request, "title");
                String message = optionalString(request, "message");
                String initialValue = optionalString(request, "initialValue");
                String hint = optionalString(request, "hint");
                String positive = request.optString("positive", "OK");
                String negative = request.optString("negative", "Cancel");
                CompletableFuture<String> future = MainThreadReads.read(() ->
                        ui.showInputDialog(title, message, initialValue, hint, positive, negative));
                String value = await(future);
                return value != null ? value : JSONObject.NULL;
            }
            case "ui.showChoice": {
                String title = optionalString(request, "title");
                JSONArray items = request.optJSONArray("options");
                List<CharSequence> options = new ArrayList<>();
                if (items != null) {
                    for (int index = 0; index < items.length(); index++) {
                        options.add(items.optString(index, ""));
                    }
                }
                int selectedIndex = request.optInt("selectedIndex", -1);
                CompletableFuture<Integer> future = MainThreadReads.read(() ->
                        ui.showSingleChoiceDialog(title, options, selectedIndex));
                return await(future);
            }
            case "ui.pickChat": {
                int account = request.optInt("account", 0);
                String title = optionalString(request, "title");
                CompletableFuture<Long> future = MainThreadReads.read(() -> ui.pickChat(account, title));
                return await(future);
            }
            case "ui.copyToClipboard": {
                String text = request.optString("text", "");
                MainThreadReads.read(() -> {
                    ui.copyToClipboard(text);
                    return null;
                });
                return null;
            }
            default:
                throw new PluginFormatException("E_UNSUPPORTED_API", "UI method is not available: " + method);
        }
    }

    private Object accounts(String method) throws Exception {
        Accounts accounts = context.accounts();
        switch (method) {
            case "accounts.list": {
                JSONArray array = new JSONArray();
                for (AccountSnapshot snapshot : accounts.list()) {
                    JSONObject item = new JSONObject();
                    item.put("id", snapshot.id());
                    item.put("displayName", snapshot.displayName());
                    item.put("active", snapshot.active());
                    array.put(item);
                }
                return array;
            }
            case "accounts.current":
                return accounts.current();
            default:
                throw new PluginFormatException("E_UNSUPPORTED_API", "Accounts method is not available: " + method);
        }
    }

    private Object users(String method, JSONObject request) throws Exception {
        Users users = context.users();
        int account = request.optInt("account", 0);
        switch (method) {
            case "users.getUser":
                return userSnapshot(users.getUser(account, request.getLong("userId")));
            case "users.getCurrentUser":
                return userSnapshot(users.getCurrentUser(account));
            case "users.getUsers": {
                JSONArray array = new JSONArray();
                for (UserSnapshot snapshot : users.getUsers(account, longs(request.optJSONArray("userIds")))) {
                    array.put(userSnapshot(snapshot));
                }
                return array;
            }
            case "users.searchUsers": {
                JSONArray array = new JSONArray();
                for (UserSnapshot snapshot : users.searchUsers(
                        account, request.optString("query", ""), request.optInt("limit", 20))) {
                    array.put(userSnapshot(snapshot));
                }
                return array;
            }
            case "users.getUserBio": {
                String bio = users.getUserBio(account, request.getLong("userId"));
                return bio != null ? bio : JSONObject.NULL;
            }
            default:
                throw new PluginFormatException("E_UNSUPPORTED_API", "Users method is not available: " + method);
        }
    }

    private Object overlays(String method, JSONObject request) throws Exception {
        String id = request.optString("id", "");
        switch (method) {
            case "overlays.show": {
                OverlaySpec spec = OverlaySpec.builder(id)
                        .sizeDp(request.optInt("width", 72), request.optInt("height", 72))
                        .marginDp(request.optInt("margin", 16))
                        .anchor(OverlayAnchor.of(request.optString("anchor", "bottom_end")))
                        .draggable(request.optBoolean("draggable", true))
                        .build();
                OverlayHandle handle = context.require(AndroidHost.class).overlay()
                        .show(spec, new ScriptOverlay(adapter, id));
                OverlayHandle previous;
                synchronized (overlayHandles) {
                    previous = overlayHandles.put(id, handle);
                }
                if (previous != null) {
                    previous.dismiss();
                }
                return null;
            }
            case "overlays.hide": {
                OverlayHandle handle;
                synchronized (overlayHandles) {
                    handle = overlayHandles.remove(id);
                }
                if (handle != null) {
                    handle.dismiss();
                }
                return null;
            }
            case "overlays.update": {
                OverlayHandle handle;
                synchronized (overlayHandles) {
                    handle = overlayHandles.get(id);
                }
                if (handle != null) {
                    handle.update();
                }
                return null;
            }
            default:
                throw new PluginFormatException("E_UNSUPPORTED_API",
                        "Overlay method is not available: " + method);
        }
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
            case "navigation.openLink": {
                String url = request.optString("url", "");
                String error = PluginLinkLauncher.validate(url);
                if (error != null) {
                    throw new PluginFormatException("E_INVALID_ARGUMENT", error);
                }
                navigation.openLink(url);
                return null;
            }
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
            case "scheduler.cancel": {
                String taskId = request.getString("taskId");
                Cancellable pending;
                synchronized (timers) {
                    oneShotTimers.remove(taskId);
                    pending = timers.remove(taskId);
                }
                if (pending != null) {
                    pending.cancel();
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
        IconRef icon = parseIconRef(request.opt("icon"));
        switch (method) {
            case "contributions.messageAction": {
                dev.nextgram.plugin.v1.ui.MessageAction.Builder builder =
                        dev.nextgram.plugin.v1.ui.MessageAction.builder(id)
                                .title(LocalizedText.of(title))
                                .permission(permission.isEmpty() ? null : permission)
                                .handler((messageContext, message) -> adapter.dispatchAction(
                                        "message_action", id, id, "", snapshot(message).toString()));
                if (icon != null) {
                    builder.icon(icon);
                }
                replaceRegistration(messageActionRegistrations, id,
                        context.contributions().addMessageAction(builder.build()));
                return null;
            }
            case "contributions.chatAction": {
                dev.nextgram.plugin.v1.ui.ChatToolbarAction.Builder builder =
                        dev.nextgram.plugin.v1.ui.ChatToolbarAction.builder(id)
                                .title(LocalizedText.of(title))
                                .permission(permission.isEmpty() ? null : permission)
                                .handler((chatContext, dialog) -> adapter.dispatchAction(
                                        "chat_action", id, id, "", dialog(dialog).toString()));
                if (icon != null) {
                    builder.icon(icon);
                }
                replaceRegistration(chatActionRegistrations, id,
                        context.contributions().addChatToolbarAction(builder.build()));
                return null;
            }
            case "contributions.messageMenu": {
                Registration registration = context.contributions().addMessageMenuProvider(menuContext -> {
                    JSONObject payload = new JSONObject();
                    try {
                        payload.put("dialogId", menuContext.dialogId());
                        payload.put("message", snapshot(menuContext.message()));
                    } catch (JSONException ignored) {
                    }
                    String raw = adapter.buildMessageMenu(id, payload.toString());
                    if (raw == null || raw.isEmpty() || "null".equals(raw)) {
                        return null;
                    }
                    try {
                        return parseMessageMenu(new JSONObject(raw));
                    } catch (JSONException error) {
                        return null;
                    }
                });
                replaceRegistration(messageMenuRegistrations, id, registration);
                return null;
            }
            case "contributions.removeSettings":
                removeRegistration(settingsRegistrations, id);
                return null;
            case "contributions.removeMessageAction":
                removeRegistration(messageActionRegistrations, id);
                return null;
            case "contributions.removeChatAction":
                removeRegistration(chatActionRegistrations, id);
                return null;
            case "contributions.removeMessageMenu":
                removeRegistration(messageMenuRegistrations, id);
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
            case "message_action":
                return dev.nextgram.plugin.v1.events.MessageActionEvent.class;
            case "message_reaction":
                return dev.nextgram.plugin.v1.events.MessageReactionEvent.class;
            case "message_pinned":
                return dev.nextgram.plugin.v1.events.MessagePinnedEvent.class;
            case "message_read":
                return dev.nextgram.plugin.v1.events.MessageReadEvent.class;
            case "chat_title_changed":
                return dev.nextgram.plugin.v1.events.ChatTitleChangedEvent.class;
            case "chat_member":
                return dev.nextgram.plugin.v1.events.ChatMemberEvent.class;
            case "chat_admin_changed":
                return dev.nextgram.plugin.v1.events.ChatAdminChangedEvent.class;
            case "resource_changed":
                return dev.nextgram.plugin.v1.events.ResourceChangedEvent.class;
            case "automation":
                return dev.nextgram.plugin.v1.events.AutomationEvent.class;
            case "notification":
                return dev.nextgram.plugin.v1.events.NotificationEvent.class;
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
                if (messageEvent.type() == dev.nextgram.plugin.v1.events.MessageEvent.Type.DELETED
                        && messageEvent.message() != null) {
                    json.put("dialogId", messageEvent.message().dialogId());
                    JSONArray ids = new JSONArray();
                    ids.put(messageEvent.message().messageId());
                    json.put("messageIds", ids);
                }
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
            } else if (event instanceof MessageActionEvent) {
                MessageActionEvent action = (MessageActionEvent) event;
                json.put("dialogId", action.dialogId());
                json.put("messageId", action.messageId());
                json.put("pluginId", action.pluginId());
                json.put("actionId", action.actionId());
                json.put("data", action.data());
            } else if (event instanceof dev.nextgram.plugin.v1.events.MessageReactionEvent) {
                dev.nextgram.plugin.v1.events.MessageReactionEvent reaction =
                        (dev.nextgram.plugin.v1.events.MessageReactionEvent) event;
                json.put("dialogId", reaction.dialogId());
                json.put("messageId", reaction.messageId());
                json.put("reaction", reaction.reaction());
                json.put("senderId", reaction.senderId());
            } else if (event instanceof dev.nextgram.plugin.v1.events.MessagePinnedEvent) {
                dev.nextgram.plugin.v1.events.MessagePinnedEvent pinned =
                        (dev.nextgram.plugin.v1.events.MessagePinnedEvent) event;
                json.put("dialogId", pinned.dialogId());
                json.put("messageId", pinned.messageId());
                json.put("pinned", pinned.pinned());
            } else if (event instanceof dev.nextgram.plugin.v1.events.MessageReadEvent) {
                dev.nextgram.plugin.v1.events.MessageReadEvent read =
                        (dev.nextgram.plugin.v1.events.MessageReadEvent) event;
                json.put("dialogId", read.dialogId());
                json.put("messageIds", new JSONArray(read.messageIds()));
            } else if (event instanceof dev.nextgram.plugin.v1.events.ChatTitleChangedEvent) {
                dev.nextgram.plugin.v1.events.ChatTitleChangedEvent title =
                        (dev.nextgram.plugin.v1.events.ChatTitleChangedEvent) event;
                json.put("dialogId", title.dialogId());
                json.put("title", title.title());
            } else if (event instanceof dev.nextgram.plugin.v1.events.ChatMemberEvent) {
                dev.nextgram.plugin.v1.events.ChatMemberEvent member =
                        (dev.nextgram.plugin.v1.events.ChatMemberEvent) event;
                json.put("dialogId", member.dialogId());
                json.put("userId", member.userId());
                json.put("change", member.change().name());
            } else if (event instanceof dev.nextgram.plugin.v1.events.ChatAdminChangedEvent) {
                dev.nextgram.plugin.v1.events.ChatAdminChangedEvent admin =
                        (dev.nextgram.plugin.v1.events.ChatAdminChangedEvent) event;
                json.put("dialogId", admin.dialogId());
                json.put("userId", admin.userId());
                json.put("rights", rights(admin.rights()));
            } else if (event instanceof dev.nextgram.plugin.v1.events.ResourceChangedEvent) {
                dev.nextgram.plugin.v1.events.ResourceChangedEvent changed =
                        (dev.nextgram.plugin.v1.events.ResourceChangedEvent) event;
                json.put("providerPluginId", changed.providerPluginId());
                JSONArray kinds = new JSONArray();
                for (dev.nextgram.plugin.v1.host.ResourceKind kind : changed.kinds()) {
                    kinds.put(kind.name());
                }
                json.put("kinds", kinds);
            } else if (event instanceof dev.nextgram.plugin.v1.events.AutomationEvent) {
                dev.nextgram.plugin.v1.events.AutomationEvent automation =
                        (dev.nextgram.plugin.v1.events.AutomationEvent) event;
                json.put("ruleId", automation.ruleId());
                json.put("status", automation.status());
                json.put("errorCode", automation.errorCode() != null
                        ? automation.errorCode()
                        : JSONObject.NULL);
            } else if (event instanceof dev.nextgram.plugin.v1.events.NotificationEvent) {
                dev.nextgram.plugin.v1.events.NotificationEvent notification =
                        (dev.nextgram.plugin.v1.events.NotificationEvent) event;
                json.put("dialogId", notification.dialogId());
                json.put("title", notification.title());
                json.put("text", notification.text());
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
            case "chats.searchDialogs":
                return dialogs(context.chats().searchDialogs(
                        request.getInt("account"),
                        request.optString("query", ""),
                        request.optInt("limit", 20)));
            case "chats.getDialogByUsername":
                return dialog(context.chats().getDialogByUsername(
                        request.getInt("account"),
                        request.optString("username", "")));
            case "chats.pinDialog":
                await(context.chats().pinDialog(
                        request.getInt("account"),
                        request.getLong("dialogId"),
                        request.optBoolean("pinned", true)));
                return null;
            case "chats.muteDialog":
                await(context.chats().muteDialog(
                        request.getInt("account"),
                        request.getLong("dialogId"),
                        request.optInt("muteUntil", 0)));
                return null;
            case "chats.archiveDialog":
                await(context.chats().archiveDialog(
                        request.getInt("account"),
                        request.getLong("dialogId"),
                        request.optBoolean("archived", true)));
                return null;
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
            case "media.openPlayer": {
                MediaPlayerHandle handle = await(context.media().openPlayer(playMedia(request)));
                synchronized (playerHandles) {
                    playerHandles.put(handle.id(), handle);
                }
                return playerJson(handle);
            }
            case "media.play": {
                player(request).play();
                return null;
            }
            case "media.pause": {
                player(request).pause();
                return null;
            }
            case "media.stop": {
                player(request).stop();
                return null;
            }
            case "media.release": {
                MediaPlayerHandle handle;
                synchronized (playerHandles) {
                    handle = playerHandles.remove(request.optString("id", ""));
                }
                if (handle != null) {
                    handle.release();
                }
                return null;
            }
            case "media.seek": {
                player(request).seekTo(request.optLong("positionMs", 0));
                return null;
            }
            case "media.position":
                return player(request).positionMs();
            case "media.duration":
                return player(request).durationMs();
            case "media.isPlaying":
                return player(request).isPlaying();
            case "media.state":
                return player(request).state().name();
            case "media.setVolume": {
                player(request).setVolume((float) request.optDouble("volume", 1));
                return null;
            }
            case "media.snapshot":
                return playerJson(player(request));
            case "media.recordStart": {
                VoiceRecording recording = await(context.media().startVoiceRecording(recordRequest(request)));
                synchronized (recordingHandles) {
                    recordingHandles.put(recording.id(), recording);
                }
                return recordingJson(recording);
            }
            case "media.recordStop": {
                VoiceRecording handle;
                synchronized (recordingHandles) {
                    handle = recordingHandles.remove(request.optString("id", ""));
                }
                if (handle == null) {
                    throw new PluginFormatException("E_INVALID_ARGUMENT", "Recording handle is missing");
                }
                return recordedJson(await(handle.stop()));
            }
            case "media.recordCancel": {
                VoiceRecording handle;
                synchronized (recordingHandles) {
                    handle = recordingHandles.remove(request.optString("id", ""));
                }
                if (handle != null) {
                    handle.cancel();
                }
                return null;
            }
            case "media.recordState":
                return recording(request).state().name();
            case "media.recordElapsed":
                return recording(request).elapsedMs();
            case "media.recordSize":
                return recording(request).sizeBytes();
            case "media.capturePhoto":
                return picked(await(context.media().capturePhoto(captureRequest(request))));
            case "media.speak":
                await(context.media().speak(speakRequest(request)));
                return null;
            case "media.stopSpeaking":
                context.media().stopSpeaking();
                return null;
            case "media.isSpeaking":
                return context.media().isSpeaking();
            default:
                throw new PluginFormatException("E_UNSUPPORTED_API", "Media method is not available: " + method);
        }
    }

    private PlayMediaRequest playMedia(JSONObject request) throws PluginFormatException {
        return PlayMediaRequest.builder()
                .source(mediaSource(request.optJSONObject("source")))
                .volume((float) request.optDouble("volume", 1))
                .loop(request.optBoolean("loop", false))
                .startPositionMs(request.optLong("startPositionMs", 0))
                .build();
    }

    private VoiceRecordRequest recordRequest(JSONObject request) {
        return VoiceRecordRequest.builder()
                .maxDurationMs(request.optLong("maxDurationMs", MediaLimits.DEFAULT_VOICE_DURATION_MS))
                .maxBytes(request.optLong("maxBytes", MediaLimits.DEFAULT_VOICE_BYTES))
                .fileName(request.optString("fileName", ""))
                .build();
    }

    private CapturePhotoRequest captureRequest(JSONObject request) {
        return CapturePhotoRequest.builder()
                .maxBytes(request.optLong("maxBytes", MediaLimits.DEFAULT_CAPTURE_BYTES))
                .fileName(request.optString("fileName", ""))
                .build();
    }

    private SpeakRequest speakRequest(JSONObject request) {
        return SpeakRequest.builder()
                .text(request.optString("text", ""))
                .locale(request.optString("locale", ""))
                .rate((float) request.optDouble("rate", 1))
                .pitch((float) request.optDouble("pitch", 1))
                .utteranceId(request.optString("utteranceId", ""))
                .flushQueue(request.optBoolean("flushQueue", false))
                .build();
    }

    private MediaPlayerHandle player(JSONObject request) throws PluginFormatException {
        synchronized (playerHandles) {
            MediaPlayerHandle handle = playerHandles.get(request.optString("id", ""));
            if (handle == null) {
                throw new PluginFormatException("E_INVALID_ARGUMENT", "Player handle is missing");
            }
            return handle;
        }
    }

    private VoiceRecording recording(JSONObject request) throws PluginFormatException {
        synchronized (recordingHandles) {
            VoiceRecording handle = recordingHandles.get(request.optString("id", ""));
            if (handle == null) {
                throw new PluginFormatException("E_INVALID_ARGUMENT", "Recording handle is missing");
            }
            return handle;
        }
    }

    private JSONObject playerJson(MediaPlayerHandle handle) throws JSONException {
        JSONObject json = new JSONObject();
        json.put("id", handle.id());
        json.put("state", handle.state().name());
        json.put("positionMs", handle.positionMs());
        json.put("durationMs", handle.durationMs());
        json.put("volume", handle.volume());
        json.put("playing", handle.isPlaying());
        return json;
    }

    private JSONObject recordingJson(VoiceRecording handle) throws JSONException {
        JSONObject json = new JSONObject();
        json.put("id", handle.id());
        json.put("state", handle.state().name());
        json.put("elapsedMs", handle.elapsedMs());
        json.put("sizeBytes", handle.sizeBytes());
        return json;
    }

    private JSONObject recordedJson(RecordedAudio audio) throws JSONException {
        JSONObject json = new JSONObject();
        json.put("contentUri", audio.contentUri());
        json.put("displayName", audio.displayName());
        json.put("mimeType", audio.mimeType());
        json.put("size", audio.size());
        json.put("durationMs", audio.durationMs());
        return json;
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

    private Object files(String method, JSONObject request) throws Exception {
        Files files = context.files();
        switch (method) {
            case "files.list": {
                List<FileEntry> entries = await(files.list(
                        request.optString("path", ""),
                        request.optInt("offset", 0),
                        request.optInt("limit", 0)));
                JSONArray array = new JSONArray();
                for (FileEntry entry : entries) {
                    array.put(fileEntry(entry));
                }
                return array;
            }
            case "files.read":
                return Base64.getEncoder().encodeToString(await(files.read(request.getString("path"))));
            case "files.write":
                return fileStat(await(files.write(
                        request.getString("path"),
                        Base64.getDecoder().decode(request.getString("dataBase64")))));
            case "files.delete":
                await(files.delete(request.getString("path")));
                return null;
            case "files.mkdir":
                await(files.mkdir(request.getString("path")));
                return null;
            case "files.stat":
                return fileStat(await(files.stat(request.getString("path"))));
            case "files.usage": {
                FileUsage usage = await(files.usage());
                JSONObject json = new JSONObject();
                json.put("usedBytes", usage.usedBytes());
                json.put("quotaBytes", usage.quotaBytes());
                json.put("fileCount", usage.fileCount());
                return json;
            }
            default:
                throw new PluginFormatException("E_UNSUPPORTED_API",
                        "Files method is not available: " + method);
        }
    }

    private Object clipboard(String method, JSONObject request) throws Exception {
        Clipboard clipboard = context.integrations().clipboard();
        if ("clipboard.read".equals(method)) {
            return await(clipboard.read());
        }
        if ("clipboard.write".equals(method)) {
            await(clipboard.write(request.optString("text", "")));
            return null;
        }
        throw new PluginFormatException("E_UNSUPPORTED_API",
                "Clipboard method is not available: " + method);
    }

    private Object location(String method, JSONObject request) throws Exception {
        Location location = context.integrations().location();
        if ("location.lastKnown".equals(method)) {
            return locationSnapshot(await(location.lastKnown()));
        }
        if ("location.requestCurrent".equals(method)) {
            JSONObject options = request.optJSONObject("request");
            LocationRequest.Builder builder = LocationRequest.builder();
            if (options != null) {
                builder.highAccuracy(options.optBoolean("highAccuracy", false))
                        .timeoutMs(options.optInt("timeoutMs", 0));
            }
            return locationSnapshot(await(location.requestCurrent(builder.build())));
        }
        throw new PluginFormatException("E_UNSUPPORTED_API",
                "Location method is not available: " + method);
    }

    private Object contacts(String method, JSONObject request) throws Exception {
        Contacts contacts = context.integrations().contacts();
        if (!"contacts.list".equals(method)) {
            throw new PluginFormatException("E_UNSUPPORTED_API",
                    "Contacts method is not available: " + method);
        }
        ContactsPage page = await(contacts.list(
                request.optInt("offset", 0),
                request.optInt("limit", 0)));
        JSONObject json = new JSONObject();
        json.put("offset", page.offset());
        json.put("hasMore", page.hasMore());
        JSONArray array = new JSONArray();
        for (ContactSnapshot contact : page.contacts()) {
            JSONObject item = new JSONObject();
            item.put("id", contact.id());
            item.put("displayName", contact.displayName());
            item.put("phoneNumbers", new JSONArray(contact.phoneNumbers()));
            array.put(item);
        }
        json.put("contacts", array);
        return json;
    }

    private Object webSockets(String method, JSONObject request) throws Exception {
        if ("webSockets.connect".equals(method)) {
            WebSocketRequest.Builder builder = WebSocketRequest.builder()
                    .url(request.getString("url"))
                    .listener(new WebSocketListener() {
                        @Override
                        public void onOpen(WebSocketConnection connection) {
                            dispatchSocket(connection, "open", null);
                        }

                        @Override
                        public void onText(WebSocketConnection connection, String text) {
                            JSONObject payload = new JSONObject();
                            try {
                                payload.put("text", text);
                            } catch (JSONException ignored) {
                            }
                            dispatchSocket(connection, "text", payload);
                        }

                        @Override
                        public void onBinary(WebSocketConnection connection, byte[] data) {
                            JSONObject payload = new JSONObject();
                            try {
                                payload.put("dataBase64", Base64.getEncoder().encodeToString(data));
                            } catch (JSONException ignored) {
                            }
                            dispatchSocket(connection, "binary", payload);
                        }

                        @Override
                        public void onClosed(WebSocketConnection connection, int code, String reason) {
                            synchronized (socketHandles) {
                                socketHandles.remove(connection.id());
                            }
                            JSONObject payload = new JSONObject();
                            try {
                                payload.put("code", code);
                                payload.put("reason", reason);
                            } catch (JSONException ignored) {
                            }
                            dispatchSocket(connection, "closed", payload);
                        }

                        @Override
                        public void onFailure(WebSocketConnection connection, String code, String message) {
                            synchronized (socketHandles) {
                                socketHandles.remove(connection.id());
                            }
                            JSONObject payload = new JSONObject();
                            try {
                                payload.put("code", code);
                                payload.put("message", message);
                            } catch (JSONException ignored) {
                            }
                            dispatchSocket(connection, "failure", payload);
                        }
                    });
            JSONObject headers = request.optJSONObject("headers");
            if (headers != null) {
                Map<String, String> values = new LinkedHashMap<>();
                java.util.Iterator<String> keys = headers.keys();
                while (keys.hasNext()) {
                    String key = keys.next();
                    values.put(key, headers.optString(key));
                }
                builder.headers(values);
            }
            JSONArray protocols = request.optJSONArray("protocols");
            if (protocols != null) {
                List<String> values = new ArrayList<>();
                for (int index = 0; index < protocols.length(); index++) {
                    values.add(protocols.optString(index));
                }
                builder.protocols(values);
            }
            WebSocketConnection connection = await(
                    context.integrations().webSockets().connect(builder.build()));
            synchronized (socketHandles) {
                socketHandles.put(connection.id(), connection);
            }
            return socket(connection);
        }
        WebSocketConnection connection = socket(request.optString("id", ""));
        switch (method) {
            case "webSockets.sendText":
                await(connection.sendText(request.optString("text", "")));
                return null;
            case "webSockets.sendBinary":
                await(connection.sendBinary(
                        Base64.getDecoder().decode(request.getString("dataBase64"))));
                return null;
            case "webSockets.close": {
                await(connection.close(
                        request.optInt("code", 1000),
                        request.optString("reason", "")));
                synchronized (socketHandles) {
                    socketHandles.remove(connection.id());
                }
                return null;
            }
            case "webSockets.state":
                return connection.state().name();
            default:
                throw new PluginFormatException("E_UNSUPPORTED_API",
                        "WebSocket method is not available: " + method);
        }
    }

    private void dispatchSocket(WebSocketConnection connection, String event, JSONObject extra) {
        JSONObject payload = new JSONObject();
        try {
            payload.put("id", connection.id());
            payload.put("event", event);
            if (extra != null) {
                java.util.Iterator<String> keys = extra.keys();
                while (keys.hasNext()) {
                    String key = keys.next();
                    payload.put(key, extra.opt(key));
                }
            }
        } catch (JSONException ignored) {
            return;
        }
        adapter.dispatchEvent("__websocket", payload.toString());
    }

    private WebSocketConnection socket(String id) throws PluginFormatException {
        WebSocketConnection connection;
        synchronized (socketHandles) {
            connection = socketHandles.get(id);
        }
        if (connection == null) {
            throw new PluginFormatException("E_INVALID_ARGUMENT",
                    "Unknown WebSocket connection: " + id);
        }
        return connection;
    }

    private static JSONObject socket(WebSocketConnection connection) throws JSONException {
        JSONObject json = new JSONObject();
        json.put("id", connection.id());
        json.put("state", connection.state().name());
        return json;
    }

    private static JSONObject fileEntry(FileEntry entry) throws JSONException {
        JSONObject json = new JSONObject();
        json.put("name", entry.name());
        json.put("path", entry.path());
        json.put("directory", entry.directory());
        json.put("size", entry.size());
        json.put("modifiedAt", entry.modifiedAt());
        return json;
    }

    private static JSONObject fileStat(FileStat stat) throws JSONException {
        JSONObject json = new JSONObject();
        json.put("name", stat.name());
        json.put("path", stat.path());
        json.put("directory", stat.directory());
        json.put("size", stat.size());
        json.put("modifiedAt", stat.modifiedAt());
        return json;
    }

    private static JSONObject locationSnapshot(LocationSnapshot snapshot) throws JSONException {
        JSONObject json = new JSONObject();
        json.put("latitude", snapshot.latitude());
        json.put("longitude", snapshot.longitude());
        json.put("accuracyMeters", snapshot.accuracyMeters());
        json.put("time", snapshot.time());
        json.put("provider", snapshot.provider());
        return json;
    }

    private Object appearance(String method, JSONObject request) throws Exception {
        AppearanceHost host = context.require(AppearanceHost.class);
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
            case "appearance.mainNavigation": {
                MainNavigationStyle style = host.mainNavigation();
                return new JSONObject()
                        .put("widthDp", style.widthDp())
                        .put("heightDp", style.heightDp())
                        .put("placement", style.placement() == MainNavigationStyle.Placement.DOCKED ? "docked" : "floating")
                        .put("dragSelectedTab", style.dragSelectedTab())
                        .put("visualStyle", style.visualStyle() == MainNavigationStyle.VisualStyle.MATERIAL_3 ? "material3" : "liquidGlass")
                        .put("floatingMarginDp", style.floatingMarginDp());
            }
            case "appearance.setMainNavigation":
                host.setMainNavigation(parseMainNavigationStyle(request));
                return null;
            case "appearance.resetMainNavigation":
                host.resetMainNavigation();
                return null;
            case "appearance.apply":
            case "appearance.applyTheme":
                await(host.applyTheme(theme(request)));
                return null;
            case "appearance.reset":
            case "appearance.resetTheme":
                host.resetTheme();
                return null;
            case "appearance.hasTheme":
                return host.hasTheme();
            case "appearance.themeColor":
                return host.themeColor(request.optString("token"), request.optInt("fallback", 0));
            case "appearance.customColor":
                return host.customColor(request.optString("key"), request.optInt("fallback", 0));
            case "appearance.phoneDisplay":
                return new JSONObject()
                        .put("mode", host.phoneDisplayMode())
                        .put("scope", host.phoneDisplayScope())
                        .put("replacement", host.phoneDisplayReplacement());
            case "appearance.setPhoneDisplay":
                host.setPhoneDisplay(
                        request.optInt("mode", AppearanceHost.PHONE_DISPLAY_DEFAULT),
                        request.optInt("scope", AppearanceHost.PHONE_SCOPE_ALL),
                        request.optString("replacement", ""));
                return null;
            case "appearance.resetPhoneDisplay":
                host.resetPhoneDisplay();
                return null;
            case "appearance.state": {
                PluginRuntime runtime = PluginRuntime.peek();
                String provider = runtime != null ? runtime.appearanceRuntime().activePluginId() : null;
                boolean active = provider != null;
                return new JSONObject()
                        .put("active", active)
                        .put("providerPluginId", active ? provider : JSONObject.NULL)
                        .put("appliedAt", 0);
            }
            default:
                throw new IllegalArgumentException("E_UNSUPPORTED_API: Appearance method is not available: " + method);
        }
    }

    private Object privacy(String method, JSONObject request) throws Exception {
        PrivacyHost host = context.require(PrivacyHost.class);
        switch (method) {
            case "privacy.presenceMode":
                return host.presenceMode();
            case "privacy.setPresenceMode":
                host.setPresenceMode(request.optInt("mode", PrivacyHost.PRESENCE_NORMAL));
                return null;
            case "privacy.hideTyping":
                return host.hideTyping();
            case "privacy.setHideTyping":
                host.setHideTyping(request.optBoolean("hide", false));
                return null;
            case "privacy.hideReadReceipts":
                return host.hideReadReceipts();
            case "privacy.setHideReadReceipts":
                host.setHideReadReceipts(request.optBoolean("hide", false));
                return null;
            case "privacy.hideStoryViews":
                return host.hideStoryViews();
            case "privacy.setHideStoryViews":
                host.setHideStoryViews(request.optBoolean("hide", false));
                return null;
            case "privacy.sendDelaySeconds":
                return host.sendDelaySeconds();
            case "privacy.setSendDelaySeconds":
                host.setSendDelaySeconds(request.optInt("seconds", 0));
                return null;
            case "privacy.goOfflineNow":
                host.goOfflineNow();
                return null;
            case "privacy.goOnlineNow":
                host.goOnlineNow();
                return null;
            default:
                throw new PluginFormatException("E_UNSUPPORTED_API", "Privacy method is not available: " + method);
        }
    }

    private Object deletedMessages(String method, JSONObject request) throws Exception {
        DeletedMessagesHost host = context.require(DeletedMessagesHost.class);
        switch (method) {
            case "deletedMessages.config": {
                GhostConfig config = host.config();
                return new JSONObject()
                        .put("enabled", config.enabled())
                        .put("opacityPercent", config.opacityPercent())
                        .put("icon", config.icon().name())
                        .put("retentionDays", config.retentionDays())
                        .put("maxBytes", config.maxBytes());
            }
            case "deletedMessages.configure": {
                GhostIcon icon = GhostIcon.CROSS;
                String rawIcon = request.optString("icon", "CROSS");
                try {
                    icon = GhostIcon.valueOf(enumName(rawIcon));
                } catch (IllegalArgumentException ignored) {
                }
                host.configure(GhostConfig.builder()
                        .enabled(request.optBoolean("enabled", false))
                        .opacityPercent(request.optInt("opacityPercent", 45))
                        .icon(icon)
                        .retentionDays(request.optInt("retentionDays", 30))
                        .maxBytes(request.optLong("maxBytes", 256L * 1024 * 1024))
                        .build());
                return null;
            }
            case "deletedMessages.stats": {
                GhostStats stats = host.stats();
                return new JSONObject()
                        .put("count", stats.count())
                        .put("bytes", stats.bytes())
                        .put("oldestDeletedAt", stats.oldestDeletedAt())
                        .put("newestDeletedAt", stats.newestDeletedAt());
            }
            case "deletedMessages.list":
                return ghostMessages(host.list(
                        request.optInt("account", 0),
                        request.optLong("dialogId", 0),
                        request.optInt("offset", 0),
                        request.optInt("limit", 50)));
            case "deletedMessages.search":
                return ghostMessages(host.search(
                        request.optInt("account", 0),
                        request.optString("query", ""),
                        request.optInt("offset", 0),
                        request.optInt("limit", 50)));
            case "deletedMessages.delete":
                await(host.delete(
                        request.optInt("account", 0),
                        request.optLong("dialogId", 0),
                        request.optInt("messageId", 0)));
                return null;
            case "deletedMessages.clear":
                await(host.clear());
                return null;
            default:
                throw new PluginFormatException("E_UNSUPPORTED_API", "Deleted messages method is not available: " + method);
        }
    }

    private Object protectedContent(String method, JSONObject request) throws Exception {
        ProtectedContentHost host = context.require(ProtectedContentHost.class);
        switch (method) {
            case "protectedContent.isProtected":
                return host.isProtected(request.optInt("account", 0), request.optLong("dialogId", 0));
            case "protectedContent.isProtectedMessage":
                return host.isProtectedMessage(
                        request.optInt("account", 0),
                        request.optLong("dialogId", 0),
                        request.optInt("messageId", 0));
            case "protectedContent.setUnlockEnabled":
                host.setUnlockEnabled(request.optBoolean("enabled", false));
                return null;
            case "protectedContent.saveMedia": {
                SavedMedia saved = await(host.saveMedia(
                        request.optInt("account", 0),
                        request.optLong("dialogId", 0),
                        request.optInt("messageId", 0)));
                return new JSONObject()
                        .put("uri", saved.uri())
                        .put("fileName", saved.fileName() != null ? saved.fileName() : JSONObject.NULL)
                        .put("mimeType", saved.mimeType() != null ? saved.mimeType() : JSONObject.NULL)
                        .put("size", saved.size())
                        .put("kind", saved.kind() != null ? saved.kind().name() : "OTHER");
            }
            case "protectedContent.copyMessages":
                return snapshots(await(host.copyMessages(CopyRequest.builder()
                        .account(request.optInt("account", 0))
                        .fromDialogId(request.optLong("fromDialogId", 0))
                        .toDialogId(request.optLong("toDialogId", 0))
                        .messageIds(ints(request.optJSONArray("messageIds")))
                        .silent(request.optBoolean("silent", false))
                        .build())));
            default:
                throw new PluginFormatException("E_UNSUPPORTED_API", "Protected content method is not available: " + method);
        }
    }

    private Object fonts(String method, JSONObject request) throws Exception {
        FontHost host = context.require(FontHost.class);
        switch (method) {
            case "fonts.applyFromUri":
                await(host.applyFromUri(request.getString("contentUri")));
                return null;
            case "fonts.restore":
                await(host.restore());
                return null;
            case "fonts.clear":
                host.clear();
                return null;
            case "fonts.hasStoredFont":
                return host.hasStoredFont();
            default:
                throw new PluginFormatException("E_UNSUPPORTED_API", "Font method is not available: " + method);
        }
    }

    private Object wallpapers(String method, JSONObject request) throws Exception {
        WallpaperHost host = context.require(WallpaperHost.class);
        switch (method) {
            case "wallpapers.applyFromUri":
                await(host.applyFromUri(
                        request.getString("contentUri"),
                        request.optInt("blur", WallpaperHost.DEFAULT_BLUR)));
                return null;
            case "wallpapers.restore":
                await(host.restore(request.optInt("blur", WallpaperHost.DEFAULT_BLUR)));
                return null;
            case "wallpapers.setBlur":
                await(host.setBlur(request.optInt("blur", WallpaperHost.DEFAULT_BLUR)));
                return null;
            case "wallpapers.clear":
                host.clear();
                return null;
            case "wallpapers.hasStoredWallpaper":
                return host.hasStoredWallpaper();
            case "wallpapers.blur":
                return host.blur();
            default:
                throw new PluginFormatException("E_UNSUPPORTED_API", "Wallpaper method is not available: " + method);
        }
    }

    private static MainNavigationStyle parseMainNavigationStyle(JSONObject request) throws JSONException {
        MainNavigationStyle.Placement placement;
        switch (request.has("placement") ? request.getString("placement") : "floating") {
            case "floating":
                placement = MainNavigationStyle.Placement.FLOATING;
                break;
            case "docked":
                placement = MainNavigationStyle.Placement.DOCKED;
                break;
            default:
                throw new IllegalArgumentException("Unknown main navigation placement");
        }
        Object drag = request.has("dragSelectedTab") ? request.get("dragSelectedTab") : false;
        if (!(drag instanceof Boolean)) {
            throw new IllegalArgumentException("dragSelectedTab must be a boolean");
        }
        MainNavigationStyle.VisualStyle visualStyle;
        switch (request.has("visualStyle") ? request.getString("visualStyle") : "liquidGlass") {
            case "liquidGlass":
                visualStyle = MainNavigationStyle.VisualStyle.LIQUID_GLASS;
                break;
            case "material3":
                visualStyle = MainNavigationStyle.VisualStyle.MATERIAL_3;
                break;
            default:
                throw new IllegalArgumentException("Unknown main navigation visual style");
        }
        return new MainNavigationStyle(
                mainNavigationDp(request, "widthDp", MainNavigationStyle.WIDTH_AUTO),
                mainNavigationDp(request, "heightDp", MainNavigationStyle.DEFAULT_HEIGHT_DP),
                placement,
                (boolean) drag,
                visualStyle,
                mainNavigationDp(request, "floatingMarginDp", MainNavigationStyle.DEFAULT_FLOATING_MARGIN_DP));
    }

    private static int mainNavigationDp(JSONObject request, String key, int fallback) throws JSONException {
        if (!request.has(key)) {
            return fallback;
        }
        Object value = request.get(key);
        if (value instanceof Number) {
            double dp = ((Number) value).doubleValue();
            if (dp == (int) dp) {
                return (int) dp;
            }
        }
        throw new IllegalArgumentException(key + " must be an integer");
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

    private Origin origin(JSONObject request) {
        Origin active = adapter != null ? adapter.currentOrigin() : Origin.PLUGIN_UI;
        return ScriptOrigin.resolve(request.optString("origin", null), active);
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

    private SendTextRequest sendText(JSONObject request) {
        return SendTextRequest.builder()
                .account(request.optInt("account", 0))
                .dialogId(request.optLong("dialogId", 0))
                .text(request.optString("text", ""))
                .entities(messageEntities(request.optJSONArray("entities")))
                .replyToMessageId(request.optInt("replyToMessageId", 0))
                .topicId(request.optInt("topicId", 0))
                .silent(request.optBoolean("silent", false))
                .scheduleDate(request.optLong("scheduleDate", 0))
                .origin(origin(request))
                .build();
    }

    private static List<MessageEntity> messageEntities(JSONArray array) {
        if (array == null || array.length() == 0) {
            return java.util.Collections.emptyList();
        }
        List<MessageEntity> result = new ArrayList<>(array.length());
        for (int index = 0; index < array.length(); index++) {
            JSONObject item = array.optJSONObject(index);
            if (item == null) {
                continue;
            }
            MessageEntity.Type type;
            try {
                type = MessageEntity.Type.valueOf(enumName(item.optString("type", "OTHER")));
            } catch (IllegalArgumentException error) {
                type = MessageEntity.Type.OTHER;
            }
            result.add(new MessageEntity(
                    type,
                    item.optInt("offset", 0),
                    item.optInt("length", 0),
                    item.has("url") && !item.isNull("url") ? item.optString("url", null) : null));
        }
        return result;
    }

    private static EditTextRequest editText(JSONObject request) {
        return EditTextRequest.builder()
                .account(request.optInt("account", 0))
                .dialogId(request.optLong("dialogId", 0))
                .messageId(request.optInt("messageId", 0))
                .text(request.optString("text", ""))
                .build();
    }

    private DeleteRequest deleteRequest(JSONObject request) {
        return DeleteRequest.builder()
                .account(request.optInt("account", 0))
                .dialogId(request.optLong("dialogId", 0))
                .messageIds(ints(request.optJSONArray("messageIds")))
                .mode("FOR_ALL".equals(enumName(request.optString("mode"))) ? DeleteMode.FOR_ALL : DeleteMode.FOR_ME)
                .origin(origin(request))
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

    private SendMediaRequest sendMedia(JSONObject request) throws PluginFormatException {
        return SendMediaRequest.builder()
                .account(request.optInt("account", 0))
                .dialogId(request.optLong("dialogId", 0))
                .kind(MediaKind.valueOf(enumName(request.optString("kind", "PHOTO"))))
                .source(mediaSource(request.optJSONObject("source")))
                .caption(request.optString("caption", ""))
                .replyToMessageId(request.optInt("replyToMessageId", 0))
                .topicId(request.optInt("topicId", 0))
                .silent(request.optBoolean("silent", false))
                .scheduleDate(request.optLong("scheduleDate", 0))
                .origin(origin(request))
                .build();
    }

    private static MediaSource mediaSource(JSONObject source) throws PluginFormatException {
        if (source == null) {
            return null;
        }
        String type = source.optString("type", "");
        if ("asset".equals(type) || source.has("path")) {
            return MediaSource.asset(source.optString("path", ""));
        }
        if ("bytes".equals(type) || source.has("base64")) {
            try {
                return MediaSource.bytes(
                        Base64.getDecoder().decode(source.optString("base64", "")),
                        source.optString("mimeType", ""),
                        source.optString("fileName", ""));
            } catch (IllegalArgumentException error) {
                throw new PluginFormatException("E_INVALID_ARGUMENT", "Media bytes are not valid base64");
            }
        }
        if ("file".equals(type) || source.has("contentUri") || source.has("uri")) {
            String uri = source.has("contentUri")
                    ? source.optString("contentUri", "")
                    : source.optString("uri", "");
            return MediaSource.file(
                    uri,
                    source.optString("mimeType", ""),
                    source.optString("fileName", ""));
        }
        return null;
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
            JSONArray entities = new JSONArray();
            for (MessageEntity entity : snapshot.entities()) {
                JSONObject item = new JSONObject();
                item.put("type", entity.type().name());
                item.put("offset", entity.offset());
                item.put("length", entity.length());
                if (entity.url() != null) {
                    item.put("url", entity.url());
                }
                entities.put(item);
            }
            json.put("entities", entities);
            if (snapshot.replyToMessageId() > 0) {
                json.put("replyToMessageId", snapshot.replyToMessageId());
            }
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
            json.put("unreadCount", dialog.unreadCount());
            json.put("pinned", dialog.pinned());
            json.put("muted", dialog.muted());
            json.put("archived", dialog.archived());
            json.put("username", dialog.username());
            json.put("lastMessageDate", dialog.lastMessageDate());
            json.put("participantsCount", dialog.participantsCount());
            json.put("folderId", dialog.folderId());
        } catch (JSONException ignored) {
        }
        return json;
    }

    private static JSONObject userSnapshot(UserSnapshot user) {
        if (user == null) {
            return null;
        }
        JSONObject json = new JSONObject();
        try {
            json.put("id", user.id());
            json.put("displayName", user.displayName());
            json.put("username", user.username() != null ? user.username() : "");
            json.put("bot", user.bot());
            json.put("firstName", user.firstName());
            json.put("lastName", user.lastName());
            json.put("verified", user.verified());
            json.put("premium", user.premium());
            json.put("scam", user.scam());
            json.put("fake", user.fake());
            json.put("mutualContact", user.mutualContact());
            json.put("online", user.online());
            json.put("lastSeenEpochSec", user.lastSeenEpochSec());
        } catch (JSONException ignored) {
        }
        return json;
    }

    private static JSONArray ghostMessages(List<GhostMessage> list) {
        JSONArray array = new JSONArray();
        for (GhostMessage message : list) {
            JSONObject json = new JSONObject();
            try {
                json.put("account", message.account());
                json.put("dialogId", message.dialogId());
                json.put("messageId", message.messageId());
                json.put("date", message.date());
                json.put("senderId", message.senderId());
                json.put("senderName", message.senderName());
                json.put("outgoing", message.outgoing());
                json.put("kind", message.kind() != null ? message.kind().name() : "OTHER");
                json.put("text", message.text() != null ? message.text() : JSONObject.NULL);
                json.put("caption", message.caption() != null ? message.caption() : JSONObject.NULL);
                json.put("mediaPath", message.mediaPath() != null ? message.mediaPath() : JSONObject.NULL);
                json.put("mediaName", message.mediaName() != null ? message.mediaName() : JSONObject.NULL);
                json.put("mediaMime", message.mediaMime() != null ? message.mediaMime() : JSONObject.NULL);
                json.put("mediaSize", message.mediaSize());
                json.put("deletedAt", message.deletedAt());
            } catch (JSONException ignored) {
            }
            array.put(json);
        }
        return array;
    }

    private static void replaceRegistration(Map<String, Registration> map, String id, Registration registration) {
        Registration previous;
        synchronized (map) {
            previous = map.put(id, registration);
        }
        if (previous != null) {
            previous.close();
        }
    }

    private static void removeRegistration(Map<String, Registration> map, String id) {
        Registration previous;
        synchronized (map) {
            previous = map.remove(id);
        }
        if (previous != null) {
            previous.close();
        }
    }

    private static void closeRegistrations(Map<String, Registration> map) {
        List<Registration> copy;
        synchronized (map) {
            copy = new ArrayList<>(map.values());
            map.clear();
        }
        for (Registration registration : copy) {
            registration.close();
        }
    }

    private static String optionalString(JSONObject request, String key) {
        if (!request.has(key) || request.isNull(key)) {
            return null;
        }
        String value = request.optString(key, null);
        return value != null && !value.isEmpty() ? value : null;
    }

    private static IconRef parseIconRef(Object value) {
        if (value instanceof String && !((String) value).isEmpty()) {
            return IconRef.host((String) value);
        }
        if (value instanceof JSONObject) {
            JSONObject icon = (JSONObject) value;
            String type = icon.optString("type", "");
            if ("host".equals(type) && !icon.optString("name", "").isEmpty()) {
                return IconRef.host(icon.optString("name"));
            }
            if ("asset".equals(type) && !icon.optString("path", "").isEmpty()) {
                return IconRef.asset(icon.optString("path"));
            }
        }
        return null;
    }

    private static MessageMenuSpec parseMessageMenu(JSONObject json) {
        MessageMenuSpec.Builder builder = MessageMenuSpec.builder()
                .showReactions(json.optBoolean("showReactions", true))
                .blurBackground(json.optBoolean("blurBackground", true))
                .backgroundBlurStrength(json.optInt("backgroundBlurStrength",
                        MessageMenuSpec.DEFAULT_BACKGROUND_BLUR_STRENGTH));
        JSONArray primary = json.optJSONArray("primary");
        if (primary != null) {
            for (int index = 0; index < primary.length(); index++) {
                try {
                    builder.primary(MessageMenuAction.valueOf(enumName(primary.optString(index, ""))));
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
        JSONArray secondary = json.optJSONArray("secondary");
        if (secondary != null) {
            for (int index = 0; index < secondary.length(); index++) {
                try {
                    builder.secondary(MessageMenuAction.valueOf(enumName(secondary.optString(index, ""))));
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
        return builder.build();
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

    private static JSONObject rights(dev.nextgram.plugin.v1.capabilities.ChatAdminRights rights) throws JSONException {
        JSONObject json = new JSONObject();
        json.put("changeInfo", rights.changeInfo());
        json.put("postMessages", rights.postMessages());
        json.put("editMessages", rights.editMessages());
        json.put("deleteMessages", rights.deleteMessages());
        json.put("banUsers", rights.banUsers());
        json.put("inviteUsers", rights.inviteUsers());
        json.put("pinMessages", rights.pinMessages());
        json.put("addAdmins", rights.addAdmins());
        json.put("anonymous", rights.anonymous());
        json.put("manageCall", rights.manageCall());
        json.put("manageTopics", rights.manageTopics());
        return json;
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

    private static Object jsonValue(Object value) throws PluginFormatException {
        if (value == null) {
            return JSONObject.NULL;
        }
        if (!ScriptBridgeJson.isJsonValue(value)) {
            throw new PluginFormatException("E_PROTOCOL", "Stored value is not JSON");
        }
        return JSONObject.wrap(value);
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
        return ScriptBridgeJson.error(code, message);
    }
}
