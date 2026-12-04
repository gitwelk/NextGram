package dev.nextgram.plugin.script;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import dev.nextgram.plugin.host.InstalledPlugin;
import dev.nextgram.plugin.host.PluginGuard;
import dev.nextgram.plugin.v1.AppEvent;
import dev.nextgram.plugin.v1.NativeModuleContext;
import dev.nextgram.plugin.v1.NextGramNativeModule;
import dev.nextgram.plugin.v1.NextGramPlugin;
import dev.nextgram.plugin.v1.PluginContext;
import org.telegram.widgetsandbox.HostReturn;
import org.telegram.widgetsandbox.QuickJSContext;
import org.telegram.widgetsandbox.QuickJSException;

public final class ScriptPluginAdapter implements NextGramPlugin {

    private static final long SCRIPT_HEAP_BYTES = 32L * 1024 * 1024;
    private static final long SCRIPT_STACK_BYTES = 6L * 1024 * 1024;
    private static final long LOAD_BUDGET_MS = 1_000;
    private static final long CALLBACK_BUDGET_MS = 1_000;
    private static final long INTERCEPTOR_BUDGET_MS = 50;

    private final Context appContext;
    private final InstalledPlugin descriptor;
    private final NextGramNativeModule nativeModule;

    private volatile PluginContext context;
    private volatile ScriptThread thread;
    private volatile QuickJSContext engine;
    private volatile ScriptBridge bridge;
    private volatile dev.nextgram.plugin.v1.android.ScreenContext screenContext;

    public ScriptPluginAdapter(
            Context appContext,
            InstalledPlugin descriptor,
            NextGramNativeModule nativeModule
    ) {
        this.appContext = appContext;
        this.descriptor = descriptor;
        this.nativeModule = nativeModule;
    }

    @Override
    public void onLoad(PluginContext pluginContext) {
        context = pluginContext;
        thread = new ScriptThread("nextgram-script-" + descriptor.id(), descriptor.id());
        bridge = new ScriptBridge(pluginContext, descriptor, this);
        thread.sync(() -> {
            engine = new QuickJSContext(SCRIPT_HEAP_BYTES, SCRIPT_STACK_BYTES);
            engine.registerFunction("__ngp_call", arguments -> new HostReturn.Str(
                    bridge.call(argument(arguments, 0), argument(arguments, 1))));
            if (nativeModule != null) {
                nativeModule.onLoad(new ModuleContext(pluginContext,
                        allowedNativeMethods().toArray(new String[0])));
            }
            armDeadline(engine, LOAD_BUDGET_MS);
            try {
                evaluate(pluginInfo(), "plugin-info.js");
                evaluate(readAsset("nextgram/plugin_prelude.js"), "plugin-prelude.js");
                evaluate(readBundle(), "script/main.js");
                engine.call("__ngp_boot", List.of());
                engine.executePendingJobs();
                String bootError = engine.call("__ngp_boot_status", List.of()).string();
                if (bootError != null && !bootError.isEmpty()) {
                    throw new IllegalStateException("E_PAYLOAD: plugin onLoad failed: " + bootError);
                }
                checkDeadline(engine);
            } finally {
                disarmDeadline(engine);
            }
            return null;
        });
    }

    @Override
    public void onStart() {
        lifecycle("onStart");
    }

    @Override
    public void onStop() {
        lifecycle("onStop");
    }

    @Override
    public void onUnload() {
        try {
            lifecycle("onUnload");
        } finally {
            ScriptThread current = thread;
            if (current != null) {
                current.sync(() -> {
                    if (engine != null) {
                        engine.close();
                        engine = null;
                    }
                    return null;
                });
                current.stop();
                thread = null;
            }
            if (nativeModule != null) {
                nativeModule.onUnload();
            }
        }
    }

    @Override
    public void onAccountStart(int account) {
        lifecycle("onAccountStart", account);
    }

    @Override
    public void onAccountStop(int account) {
        lifecycle("onAccountStop", account);
    }

    @Override
    public void onAppEvent(AppEvent event) {
        JSONObject json = new JSONObject();
        try {
            json.put("type", event.type() != null ? event.type().name() : "RESUME");
            json.put("timestamp", System.currentTimeMillis());
        } catch (JSONException ignored) {
        }
        lifecycle("onAppEvent", json);
    }

    @Override
    public void onPermissionRevoked(String permission) {
        JSONObject json = new JSONObject();
        try {
            json.put("permission", permission);
            json.put("critical", true);
        } catch (JSONException ignored) {
        }
        lifecycle("onPermissionRevoked", json);
    }

    public String renderScreen(String key, String contextJson) {
        return render("screen", key, contextJson);
    }

    public String renderSlot(String id, String contextJson) {
        return render("slot", id, contextJson);
    }

    public String renderSettings(String id, String contextJson) {
        return render("settings", id, contextJson);
    }

    public void dispatchAction(String surface, String id, String action, String nodeKey, String valueJson) {
        ScriptThread current = thread;
        if (current == null) {
            return;
        }
        current.post(() -> PluginGuard.call(descriptor.id(), "action callback", () -> {
            QuickJSContext running = engine;
            if (running == null) {
                return;
            }
            List<String> arguments = new ArrayList<>(5);
            arguments.add(surface);
            arguments.add(id);
            arguments.add(action != null ? action : "");
            arguments.add(nodeKey != null ? nodeKey : "");
            arguments.add(valueJson != null ? valueJson : "");
            armDeadline(running, CALLBACK_BUDGET_MS);
            try {
                running.call("__ngp_action", arguments);
                running.executePendingJobs();
                checkDeadline(running);
            } finally {
                disarmDeadline(running);
            }
        }));
    }

    public void dispatchEvent(String type, String payloadJson) {
        ScriptThread current = thread;
        if (current == null) {
            return;
        }
        current.post(() -> PluginGuard.call(descriptor.id(), "event callback", () -> {
            QuickJSContext running = engine;
            if (running == null) {
                return;
            }
            try {
                JSONObject event = new JSONObject();
                event.put("type", type);
                event.put("payload", payload(payloadJson));
                armDeadline(running, CALLBACK_BUDGET_MS);
                try {
                    running.call("__ngp_event", List.of(event.toString()));
                    running.executePendingJobs();
                    checkDeadline(running);
                } finally {
                    disarmDeadline(running);
                }
            } catch (JSONException ignored) {
            }
        }));
    }

    public Object callNative(String name, String argumentsJson) throws Exception {
        if (nativeModule == null) {
            throw new IllegalStateException("E_UNSUPPORTED_API: the package has no native module");
        }
        if (!allowedNativeMethods().contains(name)) {
            throw new IllegalStateException("E_INVALID_ARGUMENT: native method is not allowed: " + name);
        }
        Object arguments = argumentsJson == null || argumentsJson.isEmpty() || "null".equals(argumentsJson)
                ? null
                : new JSONObject(argumentsJson);
        return nativeModule.methods().get(name).invoke(arguments);
    }

    public void rememberScreenContext(dev.nextgram.plugin.v1.android.ScreenContext context) {
        screenContext = context;
    }

    public dev.nextgram.plugin.v1.android.Navigation navigation() {
        dev.nextgram.plugin.v1.android.ScreenContext current = screenContext;
        return current != null ? current.navigation() : null;
    }

    public void requestLayout() {
        dev.nextgram.plugin.v1.android.ScreenContext current = screenContext;
        if (current != null) {
            current.requestLayout();
        }
    }

    public String interceptOutgoing(int account, long dialogId, String text) {
        ScriptThread current = thread;
        if (current == null) {
            return null;
        }
        JSONObject payload = new JSONObject();
        try {
            payload.put("account", account);
            payload.put("dialogId", dialogId);
            payload.put("text", text != null ? text : "");
        } catch (JSONException ignored) {
            return null;
        }
        return PluginGuard.callValue(descriptor.id(), "outgoing interceptor", () -> current.sync(() -> {
            QuickJSContext running = engine;
            if (running == null) {
                return null;
            }
            armDeadline(running, INTERCEPTOR_BUDGET_MS);
            QuickJSContext.Result result;
            try {
                result = running.call("__ngp_intercept_outgoing", List.of(payload.toString()));
                running.executePendingJobs();
                checkDeadline(running);
            } finally {
                disarmDeadline(running);
            }
            return result.string();
        }), null);
    }

    public String interceptNotification(
            int account,
            long dialogId,
            String title,
            String text,
            String channelId
    ) {
        ScriptThread current = thread;
        if (current == null) {
            return null;
        }
        JSONObject payload = new JSONObject();
        try {
            payload.put("account", account);
            payload.put("dialogId", dialogId);
            payload.put("title", title != null ? title : "");
            payload.put("text", text != null ? text : "");
            payload.put("channelId", channelId != null ? channelId : "");
        } catch (JSONException ignored) {
            return null;
        }
        return PluginGuard.callValue(descriptor.id(), "notification interceptor", () -> current.sync(() -> {
            QuickJSContext running = engine;
            if (running == null) {
                return null;
            }
            armDeadline(running, INTERCEPTOR_BUDGET_MS);
            QuickJSContext.Result result;
            try {
                result = running.call("__ngp_intercept_notification", List.of(payload.toString()));
                running.executePendingJobs();
                checkDeadline(running);
            } finally {
                disarmDeadline(running);
            }
            return result.string();
        }), null);
    }

    private List<String> allowedNativeMethods() {
        if (nativeModule == null || nativeModule.methods() == null) {
            return java.util.Collections.emptyList();
        }
        List<String> allowed = new ArrayList<>();
        for (String name : descriptor.nativeMethods()) {
            if (nativeModule.methods().containsKey(name)) {
                allowed.add(name);
            }
        }
        return allowed;
    }

    private String render(String surface, String id, String contextJson) {
        ScriptThread current = thread;
        if (current == null) {
            throw new IllegalStateException("E_UNSUPPORTED_API: the script runtime is not loaded");
        }
        return current.sync(() -> {
            QuickJSContext running = engine;
            if (running == null) {
                throw new IllegalStateException("E_UNSUPPORTED_API: the script runtime is not loaded");
            }
            String function = "settings".equals(surface) ? "__ngp_settings_render" : "__ngp_render";
            List<String> arguments = new ArrayList<>(3);
            if (!"settings".equals(surface)) {
                arguments.add(surface);
            }
            arguments.add(id);
            arguments.add(contextJson);
            armDeadline(running, CALLBACK_BUDGET_MS);
            QuickJSContext.Result result;
            try {
                result = running.call(function, arguments);
                running.executePendingJobs();
                checkDeadline(running);
            } finally {
                disarmDeadline(running);
            }
            if (result.string() == null) {
                throw new IllegalStateException("E_INVALID_ARGUMENT: the screen returned no tree");
            }
            return result.string();
        });
    }

    private void lifecycle(String name, Object... arguments) {
        ScriptThread current = thread;
        if (current == null) {
            return;
        }
        JSONArray array = new JSONArray();
        for (Object argument : arguments) {
            array.put(argument);
        }
        current.sync(() -> {
            QuickJSContext running = engine;
            if (running != null) {
                armDeadline(running, CALLBACK_BUDGET_MS);
                try {
                    running.call("__ngp_lifecycle", List.of(name, array.toString()));
                    running.executePendingJobs();
                    checkDeadline(running);
                } finally {
                    disarmDeadline(running);
                }
            }
            return null;
        });
    }

    private String pluginInfo() {
        JSONObject json = new JSONObject();
        try {
            json.put("id", descriptor.id());
            json.put("name", descriptor.name());
            json.put("version", descriptor.version());
            json.put("versionCode", descriptor.versionCode());
            json.put("kind", descriptor.kind() != null ? descriptor.kind().manifestValue() : "script");
            json.put("author", descriptor.author());
            json.put("description", descriptor.description());
            json.put("license", descriptor.license());
            json.put("builtIn", descriptor.builtIn());
            json.put("developer", descriptor.developer());
            json.put("unsigned", descriptor.unsigned());
            JSONArray granted = new JSONArray();
            for (String permission : descriptor.granted()) {
                granted.put(permission);
            }
            json.put("granted", granted);
        } catch (JSONException ignored) {
        }
        return "globalThis.__ngp_info = " + json + ";";
    }

    private void evaluate(String source, String filename) {
        try {
            engine.evaluate(source, filename);
            engine.executePendingJobs();
        } catch (QuickJSException error) {
            throw new IllegalStateException("Script evaluation failed in " + filename + ": " + error.getMessage(), error);
        }
    }

    private String readBundle() {
        java.io.File file = new java.io.File(descriptor.payloadPath(), "script/main.js");
        try {
            return new String(java.nio.file.Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
        } catch (IOException error) {
            throw new IllegalStateException("Script payload cannot be read", error);
        }
    }

    private String readAsset(String path) {
        try (InputStream input = appContext.getAssets().open(path);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
            return output.toString(StandardCharsets.UTF_8.name());
        } catch (IOException error) {
            throw new IllegalStateException("Host asset cannot be read: " + path, error);
        }
    }

    private static String argument(String[] arguments, int index) {
        return index < arguments.length && arguments[index] != null ? arguments[index] : "";
    }

    private static Object payload(String payloadJson) {
        if (payloadJson == null || payloadJson.isEmpty()) {
            return JSONObject.NULL;
        }
        try {
            return new JSONObject(payloadJson);
        } catch (JSONException error) {
            return payloadJson;
        }
    }

    private static void armDeadline(QuickJSContext context, long budgetMs) {
        context.resetInterrupted();
        context.setDeadlineNanos(android.os.SystemClock.elapsedRealtimeNanos() + budgetMs * 1_000_000L);
    }

    private static void disarmDeadline(QuickJSContext context) {
        context.setDeadlineNanos(Long.MAX_VALUE);
    }

    private static void checkDeadline(QuickJSContext context) {
        if (context.interrupted()) {
            throw new IllegalStateException("E_TIMEOUT: script callback exceeded its time budget");
        }
    }

    private static final class ModuleContext implements NativeModuleContext {

        private final PluginContext plugin;
        private final String[] declaredMethods;

        private ModuleContext(PluginContext plugin, String[] declaredMethods) {
            this.plugin = plugin;
            this.declaredMethods = declaredMethods;
        }

        @Override
        public PluginContext plugin() {
            return plugin;
        }

        @Override
        public dev.nextgram.plugin.v1.PluginLogger logger() {
            return plugin.logger();
        }

        @Override
        public dev.nextgram.plugin.v1.PluginStorage storage() {
            return plugin.storage();
        }

        @Override
        public dev.nextgram.plugin.v1.PluginPermissions permissions() {
            return plugin.permissions();
        }

        @Override
        public String[] declaredMethods() {
            return declaredMethods.clone();
        }
    }
}
