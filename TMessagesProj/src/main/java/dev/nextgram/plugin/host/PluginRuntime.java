package dev.nextgram.plugin.host;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;

import org.telegram.messenger.BuildVars;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import dev.nextgram.plugin.v1.AppEvent;
import dev.nextgram.plugin.v1.Event;
import dev.nextgram.plugin.v1.NextGramPlugin;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.PluginKind;
import dev.nextgram.plugin.v1.events.AccountEvent;
import dev.nextgram.plugin.v1.events.AppLifecycleEvent;
import dev.nextgram.plugin.v1.events.PluginStateEvent;

public final class PluginRuntime {

    private static final String PREFS = "nextgram_plugin_runtime";
    private static final String KEY_SAFE_MODE = "safe_mode";
    private static final String KEY_DEVELOPER = "developer_mode";
    private static final String KEY_EXTERNAL_CODE = "external_code_enabled";
    private static final String KEY_BOOT_IN_PROGRESS = "boot_in_progress";
    private static final String KEY_BOOT_FAILURES = "boot_failures";
    private static final long TOTAL_LOAD_BUDGET_MS = 1500;

    private static volatile PluginRuntime instance;

    private final Context appContext;
    private final SharedPreferences prefs;
    private final File pluginsRoot;
    private final PluginRegistry registry;
    private final PluginInstaller installer;
    private final ContributionRegistry contributionRegistry = new ContributionRegistry();
    private final EventBus eventBus = new EventBus();
    private final ServiceRegistry serviceRegistry = new ServiceRegistry();
    private final PluginInterceptorChain interceptors = new PluginInterceptorChain();
    private final Map<String, LoadedPlugin> loaded = new LinkedHashMap<>();
    private final Map<String, List<String>> permissionDenials = new LinkedHashMap<>();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private volatile boolean safeMode;
    private volatile boolean bootFinished;

    private PluginRuntime(Context context) {
        this.appContext = context.getApplicationContext();
        this.prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        this.pluginsRoot = new File(appContext.getNoBackupFilesDir(), "plugins");
        File dataRoot = new File(pluginsRoot, "data");
        if (!pluginsRoot.exists()) {
            pluginsRoot.mkdirs();
        }
        if (!dataRoot.exists()) {
            dataRoot.mkdirs();
        }
        this.registry = new PluginRegistry(new File(pluginsRoot, "index.json"));
        this.installer = new PluginInstaller(pluginsRoot, dataRoot, registry);
        this.safeMode = prefs.getBoolean(KEY_SAFE_MODE, false);
        ensureBuiltInManager();
    }

    public static void install(Context context) {
        if (instance == null) {
            synchronized (PluginRuntime.class) {
                if (instance == null) {
                    instance = new PluginRuntime(context);
                    instance.boot();
                }
            }
        }
    }

    public static PluginRuntime peek() {
        return instance;
    }

    public static PluginRuntime get() {
        PluginRuntime runtime = instance;
        if (runtime == null) {
            throw new IllegalStateException("PluginRuntime is not installed");
        }
        return runtime;
    }

    private void ensureBuiltInManager() {
        if (registry.contains("app.nextgram.builtin.pluginmanager")) {
            return;
        }
        InstalledPlugin plugin = new InstalledPlugin();
        plugin.id = "app.nextgram.builtin.pluginmanager";
        plugin.name = "Plugin Manager";
        plugin.version = "1.0.0";
        plugin.versionCode = 1;
        plugin.kind = "code";
        plugin.api = 1;
        plugin.author = "NextGram";
        plugin.description = "Core plugin manager and installer UI.";
        plugin.license = "GPL-3.0";
        plugin.enabled = true;
        plugin.builtIn = true;
        plugin.core = true;
        plugin.installedAt = System.currentTimeMillis();
        plugin.permissions = new LinkedHashSet<>();
        plugin.granted = new LinkedHashSet<>();
        registry.put(plugin);
        try {
            registry.save();
        } catch (IOException ignored) {
        }
    }

    private void boot() {
        boolean interrupted = prefs.getBoolean(KEY_BOOT_IN_PROGRESS, false);
        int failures = interrupted ? prefs.getInt(KEY_BOOT_FAILURES, 0) + 1 : 0;
        if (failures >= 2) {
            safeMode = true;
            prefs.edit().putBoolean(KEY_SAFE_MODE, true).apply();
        }
        prefs.edit()
                .putInt(KEY_BOOT_FAILURES, failures)
                .putBoolean(KEY_BOOT_IN_PROGRESS, false)
                .apply();
        mainHandler.post(this::loadAndStart);
    }

    private void loadAndStart() {
        if (!safeMode && isExternalCodeEnabled()) {
            prefs.edit().putBoolean(KEY_BOOT_IN_PROGRESS, true).apply();
            try {
                loadAll();
            } finally {
                prefs.edit()
                        .putBoolean(KEY_BOOT_IN_PROGRESS, false)
                        .putInt(KEY_BOOT_FAILURES, 0)
                        .apply();
            }
        }
        bootFinished = true;
        dispatchAppEvent(AppEvent.Type.START);
    }

    private void loadAll() {
        List<InstalledPlugin> plugins = new ArrayList<>(registry.list());
        plugins.sort((left, right) -> {
            if (left.builtIn() != right.builtIn()) {
                return left.builtIn() ? -1 : 1;
            }
            return left.id().compareTo(right.id());
        });
        long start = SystemClock.elapsedRealtime();
        for (InstalledPlugin plugin : plugins) {
            if (SystemClock.elapsedRealtime() - start > TOTAL_LOAD_BUDGET_MS) {
                Log.w("ngp", "Startup plugin budget exceeded; remaining plugins are deferred");
                break;
            }
            if (!plugin.enabled() || plugin.builtIn() || plugin.kind() != PluginKind.CODE) {
                continue;
            }
            try {
                loadPlugin(plugin);
            } catch (Throwable error) {
                if (error instanceof OutOfMemoryError) {
                    throw (OutOfMemoryError) error;
                }
                reportLoadFailure(plugin, error);
            }
        }
    }

    private void loadPlugin(InstalledPlugin descriptor) throws Exception {
        if (descriptor.payloadPath() == null || descriptor.entryPoint() == null) {
            throw new PluginFormatException("E_PAYLOAD", "Plugin payload is missing");
        }
        File payload = new File(descriptor.payloadPath());
        File dex = new File(payload, "android/dex/classes.dex");
        if (!dex.isFile()) {
            throw new PluginFormatException("E_DEX", "classes.dex is missing");
        }
        dex.setReadable(true, true);
        dex.setWritable(false, false);
        File optimized = new File(appContext.getCodeCacheDir(),
                "nextgram_plugins/" + descriptor.id() + "/" + descriptor.versionCode());
        if (!optimized.exists() && !optimized.mkdirs()) {
            throw new IOException("Cannot create optimized directory");
        }
        PluginClassLoader loader = new PluginClassLoader(
                dex.getAbsolutePath(), optimized.getAbsolutePath(), PluginRuntime.class.getClassLoader());
        Class<?> entryClass = loader.loadClass(descriptor.entryPoint());
        if (!NextGramPlugin.class.isAssignableFrom(entryClass)) {
            throw new PluginFormatException("E_PAYLOAD", "Entry class does not implement NextGramPlugin");
        }
        java.lang.reflect.Constructor<?> constructor = entryClass.getConstructor();
        constructor.setAccessible(true);
        Object instance = constructor.newInstance();
        NextGramPlugin plugin = (NextGramPlugin) instance;

        PluginSchedulerImpl scheduler = new PluginSchedulerImpl(descriptor.id());
        PluginLoggerImpl logger = new PluginLoggerImpl(descriptor.id());
        PluginContextImpl context = new PluginContextImpl(
                this, appContext, descriptor, plugin, scheduler, logger);

        long start = SystemClock.elapsedRealtime();
        plugin.onLoad(context);
        descriptor.loadTimeMs = (int) (SystemClock.elapsedRealtime() - start);
        descriptor.crashCount = 0;
        descriptor.lastError = null;
        registry.put(descriptor);
        try {
            registry.save();
        } catch (IOException ignored) {
        }
        loaded.put(descriptor.id(), new LoadedPlugin(
                descriptor, plugin, loader, context, scheduler, logger));
        logger.info("Plugin %s v%s loaded in %d ms", descriptor.name(), descriptor.version(), descriptor.loadTimeMs);
    }

    private void reportLoadFailure(InstalledPlugin descriptor, Throwable error) {
        String message = error.getClass().getSimpleName() + ": " + error.getMessage();
        Log.e("ngp/" + descriptor.id(), "Cannot load plugin", error);
        try {
            installer.recordCrash(descriptor.id(), message);
        } catch (IOException ignored) {
        }
        InstalledPlugin updated = registry.get(descriptor.id());
        if (updated != null && updated.crashCount() >= 3) {
            try {
                installer.setEnabled(descriptor.id(), false);
                Log.w("ngp/" + descriptor.id(), "Plugin disabled after repeated load failures");
            } catch (Exception ignored) {
            }
        }
    }

    private void unload(String pluginId) {
        LoadedPlugin loadedPlugin = loaded.remove(pluginId);
        if (loadedPlugin == null) {
            contributionRegistry.removeAll(pluginId);
            eventBus.removeAll(pluginId);
            interceptors.removeAll(pluginId);
            serviceRegistry.removeAll(pluginId);
            return;
        }
        PluginGuard.call(pluginId, "onUnload", () -> loadedPlugin.plugin.onUnload());
        loadedPlugin.scheduler.cancelAll();
        contributionRegistry.removeAll(pluginId);
        eventBus.removeAll(pluginId);
        interceptors.removeAll(pluginId);
        serviceRegistry.removeAll(pluginId);
    }

    public void shutdown() {
        for (String id : new ArrayList<>(loaded.keySet())) {
            unload(id);
        }
        mainHandler.removeCallbacksAndMessages(null);
    }

    public void onAppEvent(AppEvent.Type type) {
        dispatchAppEvent(type);
    }

    private void dispatchAppEvent(AppEvent.Type type) {
        long now = System.currentTimeMillis();
        publish(new AppLifecycleEvent(type, now));
        AppEvent event = new AppEvent(type, now);
        for (LoadedPlugin plugin : new ArrayList<>(loaded.values())) {
            plugin.context.onAppEvent(event);
            if (type == AppEvent.Type.START) {
                PluginGuard.call(plugin.descriptor.id(), "onStart", () -> plugin.plugin.onStart());
            } else if (type == AppEvent.Type.STOP) {
                PluginGuard.call(plugin.descriptor.id(), "onStop", () -> plugin.plugin.onStop());
            }
        }
    }

    public void onAccountEvent(int account, boolean started) {
        publish(new AccountEvent(account, started ? AccountEvent.Type.STARTED : AccountEvent.Type.STOPPED,
                System.currentTimeMillis()));
        for (LoadedPlugin plugin : new ArrayList<>(loaded.values())) {
            if (started) {
                PluginGuard.call(plugin.descriptor.id(), "onAccountStart",
                        () -> plugin.plugin.onAccountStart(account));
            } else {
                PluginGuard.call(plugin.descriptor.id(), "onAccountStop",
                        () -> plugin.plugin.onAccountStop(account));
            }
        }
    }

    public void publish(Event event) {
        eventBus.publish(event);
    }

    public void onPermissionRevoked(String pluginId, String permission) {
        LoadedPlugin loadedPlugin = loaded.get(pluginId);
        if (loadedPlugin != null) {
            loadedPlugin.context.onPermissionRevoked(permission);
        }
        InstalledPlugin descriptor = registry.get(pluginId);
        if (descriptor != null) {
            Set<String> grants = new LinkedHashSet<>(descriptor.granted());
            grants.remove(permission);
            try {
                installer.updateGrants(pluginId, grants);
            } catch (Exception ignored) {
            }
        }
    }

    public void onPluginFailure(String pluginId, String operation, Throwable error) {
        Log.e("ngp/" + pluginId, "Failure in " + operation, error);
        try {
            installer.recordCrash(pluginId, operation + ": " + error.getMessage());
        } catch (IOException ignored) {
        }
        InstalledPlugin updated = registry.get(pluginId);
        if (updated != null && updated.crashCount() >= 3) {
            try {
                installer.setEnabled(pluginId, false);
                unload(pluginId);
            } catch (Exception ignored) {
            }
        }
    }

    public void recordPermissionDenial(String pluginId, String permission) {
        synchronized (permissionDenials) {
            permissionDenials.computeIfAbsent(pluginId, ignored -> new ArrayList<>()).add(permission);
        }
    }

    public List<String> permissionDenials(String pluginId) {
        synchronized (permissionDenials) {
            List<String> denials = permissionDenials.get(pluginId);
            return denials != null ? Collections.unmodifiableList(new ArrayList<>(denials)) : Collections.emptyList();
        }
    }

    public VerifiedPackage preview(File file) throws PluginFormatException, IOException {
        return installer.preview(file, new NgpVerifier.VerifyOptions(isDeveloperMode(), hostVersion()));
    }

    public InstalledPlugin install(VerifiedPackage verified, Set<String> grants, String source)
            throws PluginFormatException, IOException {
        String pluginId = verified.manifest().id();
        if (loaded.containsKey(pluginId)) {
            unload(pluginId);
        }
        return installer.install(verified, new InstallRequest(grants, source, isDeveloperMode()));
    }

    public void setEnabled(String pluginId, boolean enabled) throws PluginFormatException, IOException {
        unloadIfDisabling(pluginId, enabled);
        installer.setEnabled(pluginId, enabled);
        publish(new PluginStateEvent(pluginId, enabled, System.currentTimeMillis()));
    }

    private void unloadIfDisabling(String pluginId, boolean enabled) {
        if (!enabled) {
            unload(pluginId);
        }
    }

    public void uninstall(String pluginId, boolean keepData) throws PluginFormatException, IOException {
        unload(pluginId);
        installer.uninstall(pluginId, keepData);
        publish(new PluginStateEvent(pluginId, false, System.currentTimeMillis()));
    }

    public void updateGrants(String pluginId, Set<String> granted) throws PluginFormatException, IOException {
        Set<String> previous = registry.get(pluginId) != null ? registry.get(pluginId).granted() : Collections.emptySet();
        installer.updateGrants(pluginId, granted);
        for (String permission : previous) {
            if (!granted.contains(permission)) {
                onPermissionRevoked(pluginId, permission);
            }
        }
    }

    public List<InstalledPlugin> installedPlugins() {
        List<InstalledPlugin> result = new ArrayList<>(registry.list());
        result.sort((left, right) -> {
            if (left.core() != right.core()) {
                return left.core() ? -1 : 1;
            }
            if (left.enabled() != right.enabled()) {
                return left.enabled() ? -1 : 1;
            }
            return left.name().compareToIgnoreCase(right.name());
        });
        return result;
    }

    public List<ContributionRegistry.SettingsContribution> settingsContributions() {
        return contributionRegistry.settings();
    }

    public List<ContributionRegistry.MessageActionContribution> messageActions() {
        return contributionRegistry.messageActions();
    }

    public List<ContributionRegistry.ChatToolbarContribution> chatToolbarActions() {
        return contributionRegistry.chatToolbarActions();
    }

    public PluginContext pluginContext(String pluginId) {
        LoadedPlugin plugin = loaded.get(pluginId);
        return plugin != null ? plugin.context : null;
    }

    public List<String> logs(String pluginId) {
        LoadedPlugin plugin = loaded.get(pluginId);
        return plugin != null ? plugin.logger.lines() : Collections.emptyList();
    }

    public boolean isSafeMode() {
        return safeMode;
    }

    public void setSafeMode(boolean enabled) {
        safeMode = enabled;
        prefs.edit().putBoolean(KEY_SAFE_MODE, enabled).apply();
        if (enabled) {
            for (String id : new ArrayList<>(loaded.keySet())) {
                unload(id);
            }
        }
    }

    public boolean isDeveloperMode() {
        return prefs.getBoolean(KEY_DEVELOPER, false);
    }

    public void setDeveloperMode(boolean enabled) {
        prefs.edit().putBoolean(KEY_DEVELOPER, enabled).apply();
    }

    public boolean isExternalCodeEnabled() {
        return prefs.getBoolean(KEY_EXTERNAL_CODE, true);
    }

    public void setExternalCodeEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_EXTERNAL_CODE, enabled).apply();
        if (!enabled) {
            for (String id : new ArrayList<>(loaded.keySet())) {
                unload(id);
            }
        }
    }

    public boolean isBootFinished() {
        return bootFinished;
    }

    public Context appContext() {
        return appContext;
    }

    public PluginInstaller installer() {
        return installer;
    }

    public PluginRegistry registry() {
        return registry;
    }

    public ContributionRegistry contributionRegistry() {
        return contributionRegistry;
    }

    public EventBus eventBus() {
        return eventBus;
    }

    public PluginInterceptorChain interceptors() {
        return interceptors;
    }

    public ServiceRegistry services() {
        return serviceRegistry;
    }

    public String hostVersion() {
        if (BuildVars.BUILD_VERSION_STRING != null && !BuildVars.BUILD_VERSION_STRING.isEmpty()) {
            return BuildVars.BUILD_VERSION_STRING;
        }
        try {
            PackageInfo info = appContext.getPackageManager()
                    .getPackageInfo(appContext.getPackageName(), 0);
            return info.versionName;
        } catch (Exception ignored) {
            return "13.4.0";
        }
    }
}
