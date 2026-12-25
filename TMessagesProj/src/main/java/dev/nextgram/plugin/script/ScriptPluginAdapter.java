package dev.nextgram.plugin.script;

import android.content.Context;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import dev.nextgram.plugin.host.InstalledPlugin;
import dev.nextgram.plugin.host.PluginFatalException;
import dev.nextgram.plugin.host.PluginFormatException;
import dev.nextgram.plugin.host.PluginGuard;
import dev.nextgram.plugin.v1.AppEvent;
import dev.nextgram.plugin.v1.NativeMethod;
import dev.nextgram.plugin.v1.NativeModuleContext;
import dev.nextgram.plugin.v1.NextGramNativeModule;
import dev.nextgram.plugin.v1.NextGramPlugin;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.capabilities.Origin;
import org.telegram.widgetsandbox.HostReturn;
import org.telegram.widgetsandbox.QuickJSContext;
import org.telegram.widgetsandbox.QuickJSException;

public final class ScriptPluginAdapter implements NextGramPlugin {

    private static final long SCRIPT_HEAP_BYTES = 32L * 1024 * 1024;
    private static final long SCRIPT_STACK_BYTES = 6L * 1024 * 1024;
    private static final long LOAD_BUDGET_MS = 1_000;
    private static final long CALLBACK_BUDGET_MS = 1_000;
    private static final long INTERCEPTOR_BUDGET_MS = 50;
    private static final long INTERCEPTOR_TIMEOUT_MS = 2_000;
    private static final long UNLOAD_TIMEOUT_MS = 3_000;
    private static final long NATIVE_CALL_TIMEOUT_MS = 5_000;

    private final Context appContext;
    private final InstalledPlugin descriptor;
    private final NextGramNativeModule nativeModule;
    private final Object nativeLock = new Object();
    private final ThreadLocal<Origin> callbackOrigin = new ThreadLocal<>();

    private volatile PluginContext context;
    private volatile ScriptThread thread;
    private volatile QuickJSContext engine;
    private volatile ScriptBridge bridge;
    private volatile ExecutorService nativeExecutor;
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
        lifecycleAsync("onStart");
    }

    @Override
    public void onStop() {
        lifecycleAsync("onStop");
    }

    @Override
    public void onUnload() {
        ScriptThread current = thread;
        boolean onScriptThread = current != null && current.isCurrent();
        if (!onScriptThread) {
            try {
                lifecycle(UNLOAD_TIMEOUT_MS, "onUnload");
            } catch (RuntimeException error) {
                Log.w("ngp/" + descriptor.id(), "Plugin unload callback failed", error);
            }
        }
        thread = null;
        if (current != null) {
            try {
                if (onScriptThread) {
                    current.post(this::closeEngine);
                } else {
                    current.sync(() -> {
                        closeEngine();
                        return null;
                    }, UNLOAD_TIMEOUT_MS);
                }
            } catch (RuntimeException error) {
                Log.w("ngp/" + descriptor.id(), "Plugin engine close failed", error);
            } finally {
                current.stop();
            }
        }
        shutdownNativeExecutor();
        ScriptBridge currentBridge = bridge;
        bridge = null;
        if (currentBridge != null) {
            currentBridge.close();
        }
        if (nativeModule != null) {
            nativeModule.onUnload();
        }
    }

    private void closeEngine() {
        if (engine != null) {
            engine.close();
            engine = null;
        }
    }

    public Origin currentOrigin() {
        Origin origin = callbackOrigin.get();
        return origin != null ? origin : ScriptOrigin.forUi();
    }

    private void enterOrigin(Origin origin, Runnable action) {
        Origin previous = callbackOrigin.get();
        callbackOrigin.set(origin);
        try {
            action.run();
        } finally {
            restoreOrigin(previous);
        }
    }

    private <T> T callWithOrigin(Origin origin, ScriptThread.ScriptTask<T> action) throws Exception {
        Origin previous = callbackOrigin.get();
        callbackOrigin.set(origin);
        try {
            return action.run();
        } finally {
            restoreOrigin(previous);
        }
    }

    private void restoreOrigin(Origin previous) {
        if (previous != null) {
            callbackOrigin.set(previous);
        } else {
            callbackOrigin.remove();
        }
    }

    @Override
    public void onAccountStart(int account) {
        lifecycleAsync("onAccountStart", account);
    }

    @Override
    public void onAccountStop(int account) {
        lifecycleAsync("onAccountStop", account);
    }

    @Override
    public void onAppEvent(AppEvent event) {
        JSONObject json = new JSONObject();
        try {
            json.put("type", event.type() != null ? event.type().name() : "RESUME");
            json.put("timestamp", System.currentTimeMillis());
        } catch (JSONException ignored) {
        }
        lifecycleAsync("onAppEvent", json);
    }

    @Override
    public void onPermissionRevoked(String permission) {
        JSONObject json = new JSONObject();
        try {
            json.put("permission", permission);
            json.put("critical", true);
        } catch (JSONException ignored) {
        }
        lifecycleAsync("onPermissionRevoked", json);
    }

    public String renderScreen(String key, String contextJson) {
        return render("screen", key, contextJson);
    }

    public String renderSlot(String id, String contextJson) {
        return render("slot", id, contextJson);
    }

    public String renderOverlay(String id, String contextJson) {
        return render("overlay", id, contextJson);
    }

    public String renderSettings(String id, String contextJson) {
        return render("settings", id, contextJson);
    }

    public void dispatchAction(String surface, String id, String action, String nodeKey, String valueJson) {
        ScriptThread current = thread;
        if (current == null) {
            return;
        }
        current.post(() -> enterOrigin(ScriptOrigin.forUi(), () -> PluginGuard.call(descriptor.id(), "action callback", () -> {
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
        })));
    }

    public void dispatchOverlayAction(String id, String action, String nodeKey, String valueJson) {
        ScriptThread current = thread;
        if (current == null) {
            return;
        }
        current.post(() -> enterOrigin(ScriptOrigin.forUi(), () -> PluginGuard.call(descriptor.id(), "overlay action", () -> {
            QuickJSContext running = engine;
            if (running == null) {
                return;
            }
            List<String> arguments = new ArrayList<>(4);
            arguments.add(id);
            arguments.add(action != null ? action : "");
            arguments.add(nodeKey != null ? nodeKey : "");
            arguments.add(valueJson != null ? valueJson : "");
            armDeadline(running, CALLBACK_BUDGET_MS);
            try {
                running.call("__ngp_overlay_action", arguments);
                running.executePendingJobs();
                checkDeadline(running);
            } finally {
                disarmDeadline(running);
            }
        })));
    }

    public void dispatchEvent(String type, String payloadJson) {
        ScriptThread current = thread;
        if (current == null) {
            return;
        }
        Origin origin = ScriptOrigin.forEvent(type);
        current.post(() -> enterOrigin(origin, () -> PluginGuard.call(descriptor.id(), "event callback", () -> {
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
        })));
    }

    public Object callNative(String name, String argumentsJson) throws Exception {
        if (thread == null) {
            throw new IllegalStateException("E_UNSUPPORTED_API: the script runtime is not loaded");
        }
        if (nativeModule == null) {
            throw new IllegalStateException("E_UNSUPPORTED_API: the package has no native module");
        }
        if (!allowedNativeMethods().contains(name)) {
            throw new IllegalStateException("E_INVALID_ARGUMENT: native method is not allowed: " + name);
        }
        NativeMethod method = nativeModule.methods().get(name);
        if (method == null) {
            throw new IllegalStateException("E_INVALID_ARGUMENT: native method is not available: " + name);
        }
        Object arguments = argumentsJson == null || argumentsJson.isEmpty() || "null".equals(argumentsJson)
                ? null
                : new JSONObject(argumentsJson);
        Future<Object> future;
        try {
            future = nativeExecutor().submit(() -> method.invoke(arguments));
        } catch (RejectedExecutionException error) {
            throw new PluginFormatException("E_TIMEOUT", "native.call is unavailable after unload", error);
        }
        return awaitNative(future, NATIVE_CALL_TIMEOUT_MS);
    }

    static Object awaitNative(Future<Object> future, long timeoutMs) throws Exception {
        try {
            return future.get(timeoutMs, TimeUnit.MILLISECONDS);
        } catch (TimeoutException error) {
            future.cancel(true);
            throw PluginFatalException.nativeTimeout(
                    "native.call timed out after " + timeoutMs + " ms");
        } catch (InterruptedException error) {
            future.cancel(true);
            Thread.currentThread().interrupt();
            throw new IllegalStateException("native.call was interrupted", error);
        } catch (ExecutionException error) {
            Throwable cause = error.getCause();
            if (cause instanceof Exception) {
                throw (Exception) cause;
            }
            if (cause instanceof Error) {
                throw (Error) cause;
            }
            throw new IllegalStateException("native.call failed", cause);
        }
    }

    public void rememberScreenContext(dev.nextgram.plugin.v1.android.ScreenContext context) {
        screenContext = context;
    }

    public dev.nextgram.plugin.v1.android.Navigation navigation() {
        dev.nextgram.plugin.v1.android.ScreenContext current = screenContext;
        return current != null
                ? current.navigation()
                : dev.nextgram.plugin.host.PluginScreenContextImpl.standaloneNavigation(descriptor.id());
    }

    public String buildMessageMenu(String id, String contextJson) {
        ScriptThread current = thread;
        if (current == null) {
            return null;
        }
        return PluginGuard.callValue(descriptor.id(), "message menu", () -> current.sync(() -> callWithOrigin(ScriptOrigin.forUi(), () -> {
            QuickJSContext running = engine;
            if (running == null) {
                return null;
            }
            armDeadline(running, INTERCEPTOR_BUDGET_MS);
            QuickJSContext.Result result;
            try {
                result = running.call("__ngp_message_menu", List.of(id, contextJson != null ? contextJson : "{}"));
                running.executePendingJobs();
                checkDeadline(running);
            } finally {
                disarmDeadline(running);
            }
            return result.string();
        }), INTERCEPTOR_TIMEOUT_MS), null);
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
        return PluginGuard.callValue(descriptor.id(), "outgoing interceptor", () -> current.sync(() -> callWithOrigin(ScriptOrigin.forUi(), () -> {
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
        }), INTERCEPTOR_TIMEOUT_MS), null);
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
        return PluginGuard.callValue(descriptor.id(), "notification interceptor", () -> current.sync(() -> callWithOrigin(ScriptOrigin.forUi(), () -> {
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
        }), INTERCEPTOR_TIMEOUT_MS), null);
    }

    private ExecutorService nativeExecutor() {
        synchronized (nativeLock) {
            if (thread == null) {
                throw new IllegalStateException("E_UNSUPPORTED_API: the script runtime is not loaded");
            }
            ExecutorService current = nativeExecutor;
            if (current == null || current.isShutdown()) {
                current = Executors.newSingleThreadExecutor(runnable -> {
                    Thread worker = new Thread(runnable, "nextgram-native-" + descriptor.id());
                    worker.setDaemon(true);
                    return worker;
                });
                nativeExecutor = current;
            }
            return current;
        }
    }

    private void shutdownNativeExecutor() {
        ExecutorService current;
        synchronized (nativeLock) {
            current = nativeExecutor;
            nativeExecutor = null;
        }
        if (current != null) {
            current.shutdownNow();
        }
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
        return current.sync(() -> callWithOrigin(ScriptOrigin.forUi(), () -> {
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
        }));
    }

    private void lifecycleAsync(String name, Object... arguments) {
        ScriptThread current = thread;
        if (current == null) {
            return;
        }
        ScriptThread.ScriptTask<Void> task = lifecycleTask(name, lifecycleArguments(arguments));
        current.post(() -> {
            try {
                task.run();
            } catch (RuntimeException error) {
                throw error;
            } catch (Exception error) {
                throw new IllegalStateException(error.getMessage(), error);
            }
        });
    }

    private void lifecycle(long timeoutMs, String name, Object... arguments) {
        ScriptThread current = thread;
        if (current == null) {
            return;
        }
        current.sync(lifecycleTask(name, lifecycleArguments(arguments)), timeoutMs);
    }

    private ScriptThread.ScriptTask<Void> lifecycleTask(String name, String json) {
        return () -> callWithOrigin(ScriptOrigin.forUi(), () -> {
            QuickJSContext running = engine;
            if (running != null) {
                armDeadline(running, CALLBACK_BUDGET_MS);
                try {
                    running.call("__ngp_lifecycle", List.of(name, json));
                    running.executePendingJobs();
                    checkDeadline(running);
                } finally {
                    disarmDeadline(running);
                }
            }
            return null;
        });
    }

    private static String lifecycleArguments(Object[] arguments) {
        JSONArray array = new JSONArray();
        for (Object argument : arguments) {
            array.put(argument);
        }
        return array.toString();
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
            json.put("dark", org.telegram.ui.ActionBar.Theme.isCurrentThemeDark());
            if (context != null && context.host() != null) {
                JSONObject host = new JSONObject();
                host.put("versionName", context.host().versionName());
                host.put("versionCode", context.host().versionCode());
                host.put("apiVersion", context.host().apiVersion());
                host.put("androidSdk", context.host().androidSdk());
                json.put("host", host);
            }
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
