package dev.nextgram.plugin.host;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.AvatarShape;
import org.telegram.messenger.BlurIntensity;
import org.telegram.messenger.MainNavigationAppearance;
import org.telegram.messenger.BuildVars;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.PhonePrivacy;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import dev.nextgram.plugin.appearance.AppearanceRuntime;
import dev.nextgram.plugin.repository.RepositoryEndpoints;
import dev.nextgram.plugin.resources.AndroidChromeHooks;
import dev.nextgram.plugin.resources.AndroidResourceApplier;
import dev.nextgram.plugin.resources.AndroidSoundHooks;
import dev.nextgram.plugin.resources.HostResourceResolver;
import dev.nextgram.plugin.resources.ResourceStateMachine;
import dev.nextgram.plugin.resources.ResourceValidator;
import dev.nextgram.plugin.ui.PluginFailureSheet;
import dev.nextgram.plugin.v1.AppEvent;
import dev.nextgram.plugin.v1.Event;
import dev.nextgram.plugin.v1.NextGramNativeModule;
import dev.nextgram.plugin.v1.NextGramPlugin;
import dev.nextgram.plugin.v1.Permissions;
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
    private static final String KEY_RESOURCES = "resources_enabled";
    private static final String KEY_AUTOMATION = "automation_enabled";
    private static final String KEY_INTERNAL_ACCESS = "internal_access_enabled";
    private static final String KEY_PERMISSION_MODE = "permission_mode";
    private static final String KEY_AUTOMATION_PREFIX = "automation_plugin_";
    private static final String KEY_BOOT_IN_PROGRESS = "boot_in_progress";
    private static final String KEY_BOOT_FAILURES = "boot_failures";
    private static final String KEY_REPOSITORY_URL = "repository_base_url";
    private static final long DEFERRED_LOAD_DELAY_MS = 1_000L;

    private static volatile PluginRuntime instance;

    private final Context appContext;
    private final SharedPreferences prefs;
    private final File pluginsRoot;
    private final PluginRegistry registry;
    private final PluginInstaller installer;
    private final PluginRevocationStore revocationStore;
    private final AppearanceRuntime appearanceRuntime;
    private final ContributionRegistry contributionRegistry = new ContributionRegistry();
    private final EventBus eventBus = new EventBus();
    private final ServiceRegistry serviceRegistry = new ServiceRegistry();
    private final PluginInterceptorChain interceptors = new PluginInterceptorChain();
    private final NotificationInterceptorChain notificationInterceptors = new NotificationInterceptorChain();
    private final PluginAuditLog auditLog = new PluginAuditLog();
    private final PluginRateLimiter capabilityLimiter = new PluginRateLimiter();
    private final ResourceStateMachine resourceStateMachine;
    private final AndroidResourceApplier resourceApplier;
    private final Map<String, LoadedPlugin> loaded = new LinkedHashMap<>();
    private final Map<String, PluginContextImpl> loadingContexts = new LinkedHashMap<>();
    private final Object loadedLock = new Object();
    private final Object reloadLock = new Object();
    private final Map<String, List<String>> permissionDenials = new LinkedHashMap<>();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final LifecycleGate lifecycleGate = new LifecycleGate();
    private volatile boolean safeMode;
    private volatile boolean bootFinished;
    private volatile boolean firstFrameHandled;

    private PluginRuntime(Context context) {
        this.appContext = context.getApplicationContext();
        this.prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        RepositoryEndpoints.setBaseUrl(repositoryBaseUrl());
        this.pluginsRoot = new File(appContext.getNoBackupFilesDir(), "plugins");
        File dataRoot = new File(pluginsRoot, "data");
        if (!pluginsRoot.exists()) {
            pluginsRoot.mkdirs();
        }
        if (!dataRoot.exists()) {
            dataRoot.mkdirs();
        }
        this.registry = new PluginRegistry(new File(pluginsRoot, "index.json"));
        this.resourceStateMachine = new ResourceStateMachine(new ResourceValidator(new NoAssets()));
        this.resourceStateMachine.setChangeSink((providerId, kinds) ->
                publish(new dev.nextgram.plugin.v1.events.ResourceChangedEvent(
                        providerId, kinds, System.currentTimeMillis())));
        this.resourceApplier = new AndroidResourceApplier(
                new AndroidSoundHooks(), new AndroidChromeHooks(), new PluginAssetCopier());
        this.installer = new PluginInstaller(pluginsRoot, dataRoot, registry);
        this.revocationStore = new PluginRevocationStore(new File(pluginsRoot, "revocations.json"));
        this.safeMode = prefs.getBoolean(KEY_SAFE_MODE, false);
        this.appearanceRuntime = new AppearanceRuntime(this, appContext);
        ensureBuiltIns();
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

    private void ensureBuiltIns() {
        boolean changed = false;
        for (BuiltInPlugins.Definition definition : BuiltInPlugins.all()) {
            InstalledPlugin plugin = registry.get(definition.id);
            if (plugin == null) {
                plugin = new InstalledPlugin();
                plugin.id = definition.id;
                plugin.installedAt = System.currentTimeMillis();
                plugin.enabled = true;
            }
            plugin.name = definition.name;
            plugin.version = definition.version;
            plugin.versionCode = definition.versionCode;
            plugin.kind = "code";
            plugin.api = 1;
            plugin.author = definition.author;
            plugin.description = definition.description;
            plugin.license = definition.license;
            plugin.entryPoint = definition.entryPoint;
            plugin.builtIn = true;
            plugin.core = definition.core;
            plugin.developer = false;
            plugin.pendingRestart = false;
            plugin.source = "builtin";
            plugin.permissions = new LinkedHashSet<>(definition.permissions);
            plugin.granted = new LinkedHashSet<>(definition.permissions);
            if (plugin.core) {
                plugin.enabled = true;
            }
            registry.put(plugin);
            changed = true;
        }
        if (changed) {
            try {
                registry.save();
            } catch (IOException ignored) {
            }
        }
    }

    private void boot() {
        boolean interrupted = prefs.getBoolean(KEY_BOOT_IN_PROGRESS, false);
        int failures = BootAttempts.failuresAfterBoot(
                interrupted, prefs.getInt(KEY_BOOT_FAILURES, 0), isExternalCodeEnabled());
        if (BootAttempts.shouldEnterSafeMode(failures)) {
            safeMode = true;
            prefs.edit().putBoolean(KEY_SAFE_MODE, true).apply();
        }
        prefs.edit()
                .putInt(KEY_BOOT_FAILURES, failures)
                .putBoolean(KEY_BOOT_IN_PROGRESS, true)
                .apply();
        mainHandler.post(this::loadAndStart);
    }

    private void loadAndStart() {
        Thread loader = new Thread(() -> {
            try {
                loadAll();
            } catch (Throwable error) {
                Log.e("ngp", "Plugin loading failed", error);
            } finally {
                mainHandler.post(this::finishStart);
            }
        }, "nextgram-plugin-loader");
        loader.start();
    }

    private void finishStart() {
        appearanceRuntime.onBoot();
        bootFinished = true;
        dispatchAppEvent(AppEvent.Type.START);
        if (lifecycleGate.enterStarted()) {
            notifyPluginStart();
        }
        PluginAccountEvents.publishActiveAccounts(this);
    }

    public void onFirstFrame() {
        if (firstFrameHandled) {
            return;
        }
        firstFrameHandled = true;
        prefs.edit()
                .putBoolean(KEY_BOOT_IN_PROGRESS, false)
                .putInt(KEY_BOOT_FAILURES, 0)
                .apply();
    }

    private void loadAll() {
        enforceCriticalRevocations();
        List<InstalledPlugin> plugins = new ArrayList<>(registry.list());
        plugins.sort((left, right) -> {
            if (left.builtIn() != right.builtIn()) {
                return left.builtIn() ? -1 : 1;
            }
            if (left.builtIn()) {
                return Integer.compare(
                        BuiltInPlugins.orderOf(left.id()),
                        BuiltInPlugins.orderOf(right.id()));
            }
            return left.id().compareTo(right.id());
        });
        long start = SystemClock.elapsedRealtime();
        List<InstalledPlugin> deferred = new ArrayList<>();
        for (InstalledPlugin plugin : plugins) {
            synchronized (reloadLock) {
                if (!plugin.enabled() || isCriticalRevoked(plugin)) {
                    continue;
                }
                PluginKind kind = plugin.kind();
                if (!plugin.builtIn() && (safeMode || !isExternalCodeEnabled()
                        || (kind != PluginKind.CODE && kind != PluginKind.SCRIPT && kind != PluginKind.HYBRID))) {
                    continue;
                }
                if (!plugin.builtIn() && StartupBudget.isExceeded(start, SystemClock.elapsedRealtime())) {
                    deferred.add(plugin);
                    continue;
                }
                try {
                    loadPlugin(plugin);
                } catch (Throwable error) {
                    if (error instanceof OutOfMemoryError) {
                        throw (OutOfMemoryError) error;
                    }
                    reportLoadFailure(plugin, error);
                    unload(plugin.id());
                }
            }
        }
        if (!deferred.isEmpty()) {
            Log.w("ngp", deferred.size() + " plugins deferred past the startup budget");
            mainHandler.postDelayed(() -> loadDeferred(deferred), DEFERRED_LOAD_DELAY_MS);
        }
    }

    private void loadDeferred(List<InstalledPlugin> deferred) {
        Thread loader = new Thread(() -> {
            for (InstalledPlugin scheduled : deferred) {
                synchronized (reloadLock) {
                    InstalledPlugin plugin = registry.get(scheduled.id());
                    if (plugin == null || !plugin.enabled() || isCriticalRevoked(plugin)) {
                        continue;
                    }
                    PluginKind kind = plugin.kind();
                    if (safeMode || !isExternalCodeEnabled()
                            || (kind != PluginKind.CODE && kind != PluginKind.SCRIPT && kind != PluginKind.HYBRID)) {
                        continue;
                    }
                    try {
                        loadPlugin(plugin);
                    } catch (Throwable error) {
                        if (error instanceof OutOfMemoryError) {
                            throw (OutOfMemoryError) error;
                        }
                        reportLoadFailure(plugin, error);
                        unload(plugin.id());
                        continue;
                    }
                    schedulePluginStart(plugin.id());
                }
            }
        }, "nextgram-plugin-deferred");
        loader.start();
    }

    private void schedulePluginStart(String pluginId) {
        mainHandler.post(() -> notifyPluginStarted(pluginId));
    }

    private void notifyPluginStarted(String pluginId) {
        LoadedPlugin plugin;
        synchronized (loadedLock) {
            plugin = loaded.get(pluginId);
        }
        if (plugin == null || !bootFinished || !lifecycleGate.isStarted()) {
            return;
        }
        PluginGuard.call(pluginId, "onStart", () -> plugin.plugin.onStart());
        for (int account : PluginAccountEvents.activeAccounts()) {
            PluginGuard.call(pluginId, "onAccountStart", () -> plugin.plugin.onAccountStart(account));
        }
    }

    private void enforceCriticalRevocations() {
        for (InstalledPlugin plugin : registry.list()) {
            PluginRevocationStatus status = revocationStore.status(plugin);
            if (status == null || !status.critical()) {
                continue;
            }
            if (plugin.enabled()) {
                try {
                    installer.setEnabled(plugin.id(), false);
                } catch (Exception error) {
                    Log.e("ngp/" + plugin.id(), "Cannot persist the revocation state", error);
                }
            }
            appearanceRuntime.onPluginDisabled(plugin.id());
            Log.w("ngp/" + plugin.id(), "Disabled by revocation: " + status.revocation().reason());
        }
    }

    private boolean isCriticalRevoked(InstalledPlugin plugin) {
        PluginRevocationStatus status = revocationStore.status(plugin);
        return status != null && status.critical();
    }

    public PluginRevocationStatus revocationStatus(String pluginId) {
        return revocationStore.status(registry.get(pluginId));
    }

    public void applyRevocations(PluginRevocationFeed feed) {
        if (feed == null) {
            return;
        }
        if (!revocationStore.apply(feed)) {
            Log.e("ngp/revocations", "Cannot persist the revocation feed");
        }
        for (InstalledPlugin plugin : registry.list()) {
            PluginRevocationStatus status = revocationStore.status(plugin);
            if (status == null || !status.critical()) {
                continue;
            }
            if (isLoaded(plugin.id())) {
                unload(plugin.id());
            }
            if (plugin.enabled()) {
                try {
                    installer.setEnabled(plugin.id(), false);
                } catch (Exception error) {
                    Log.e("ngp/" + plugin.id(), "Cannot persist the revocation state", error);
                }
            }
            appearanceRuntime.onPluginDisabled(plugin.id());
            Log.w("ngp/" + plugin.id(), "Disabled by revocation: " + status.revocation().reason());
        }
    }

    public boolean overrideRevocation(String pluginId) {
        InstalledPlugin plugin = registry.get(pluginId);
        if (plugin == null) {
            return false;
        }
        boolean overridden = revocationStore.override(plugin);
        if (overridden) {
            Log.w("ngp/" + pluginId, "Revocation warning overridden by the user");
        }
        return overridden;
    }

    private void loadPlugin(InstalledPlugin descriptor) throws Exception {
        if (descriptor.builtIn()) {
            loadBuiltInPlugin(descriptor);
            return;
        }
        if (descriptor.payloadPath() == null) {
            throw new PluginFormatException("E_PAYLOAD", "Plugin payload is missing");
        }
        PluginKind payloadKind = descriptor.kind();
        if (payloadKind != PluginKind.SCRIPT && descriptor.entryPoint() == null) {
            throw new PluginFormatException("E_PAYLOAD", "Plugin entry class is missing");
        }
        File payload = new File(descriptor.payloadPath());
        File expectedRoot = new File(pluginsRoot, descriptor.id());
        String expectedPath = expectedRoot.getCanonicalPath();
        String payloadPath = payload.getCanonicalPath();
        if (!payloadPath.equals(expectedPath) && !payloadPath.startsWith(expectedPath + File.separator)) {
            throw new PluginFormatException("E_PAYLOAD", "Plugin payload is outside its directory");
        }
        PluginKind kind = descriptor.kind();
        if (kind == PluginKind.SCRIPT) {
            completeLoad(descriptor, new dev.nextgram.plugin.script.ScriptPluginAdapter(
                    appContext, descriptor, null), null);
            return;
        }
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
        if (kind == PluginKind.HYBRID) {
            NextGramNativeModule nativeModule = instantiateNative(loader, descriptor.entryPoint());
            completeLoad(descriptor, new dev.nextgram.plugin.script.ScriptPluginAdapter(
                    appContext, descriptor, nativeModule), loader);
            return;
        }
        NextGramPlugin plugin = instantiate(loader, descriptor.entryPoint());
        completeLoad(descriptor, plugin, loader);
    }

    private NextGramNativeModule instantiateNative(ClassLoader loader, String entryPoint) throws Exception {
        Class<?> entryClass = loader.loadClass(entryPoint);
        if (!NextGramNativeModule.class.isAssignableFrom(entryClass)) {
            throw new PluginFormatException("E_PAYLOAD", "Entry class does not implement NextGramNativeModule");
        }
        java.lang.reflect.Constructor<?> constructor = entryClass.getConstructor();
        constructor.setAccessible(true);
        return (NextGramNativeModule) constructor.newInstance();
    }

    private void loadBuiltInPlugin(InstalledPlugin descriptor) throws Exception {
        if (descriptor.entryPoint() == null) {
            throw new PluginFormatException("E_PAYLOAD", "Built-in entry point is missing");
        }
        Class<?> entryClass = Class.forName(
                descriptor.entryPoint(), true, PluginRuntime.class.getClassLoader());
        NextGramPlugin plugin = instantiate(entryClass);
        completeLoad(descriptor, plugin, null);
    }

    private NextGramPlugin instantiate(ClassLoader loader, String entryPoint) throws Exception {
        return instantiate(loader.loadClass(entryPoint));
    }

    private NextGramPlugin instantiate(Class<?> entryClass) throws Exception {
        if (!NextGramPlugin.class.isAssignableFrom(entryClass)) {
            throw new PluginFormatException("E_PAYLOAD", "Entry class does not implement NextGramPlugin");
        }
        java.lang.reflect.Constructor<?> constructor = entryClass.getConstructor();
        constructor.setAccessible(true);
        return (NextGramPlugin) constructor.newInstance();
    }

    private void completeLoad(InstalledPlugin descriptor, NextGramPlugin plugin, PluginClassLoader loader) {
        PluginSchedulerImpl scheduler = new PluginSchedulerImpl(descriptor.id());
        PluginLoggerImpl logger = new PluginLoggerImpl(descriptor.id());
        PluginContextImpl context = new PluginContextImpl(
                this, appContext, descriptor, plugin, scheduler, logger);
        boolean duplicate;
        synchronized (loadedLock) {
            duplicate = loaded.containsKey(descriptor.id())
                    || loadingContexts.containsKey(descriptor.id());
            if (!duplicate) {
                loadingContexts.put(descriptor.id(), context);
            }
        }
        if (duplicate) {
            Log.w("ngp/" + descriptor.id(), "Duplicate load refused for an already loaded plugin");
            context.close();
            return;
        }

        long start = SystemClock.elapsedRealtime();
        try {
            plugin.onLoad(context);
            if (context.isClosed()) {
                throw new IllegalStateException("Plugin was unloaded during load");
            }
            descriptor.loadTimeMs = (int) (SystemClock.elapsedRealtime() - start);
            descriptor.crashCount = 0;
            descriptor.lastError = null;
            descriptor.lastFailureKind = null;
            descriptor.pendingRestart = false;
            registry.put(descriptor);
            try {
                registry.save();
            } catch (IOException ignored) {
            }
            synchronized (loadedLock) {
                if (context.isClosed()) {
                    throw new IllegalStateException("Plugin was unloaded during load");
                }
                loadingContexts.remove(descriptor.id());
                loaded.put(descriptor.id(), new LoadedPlugin(
                        descriptor, plugin, loader, context, logger));
            }
            PluginOverlayRuntime.onPluginLoaded();
        } catch (RuntimeException | Error error) {
            try {
                plugin.onUnload();
            } catch (Throwable cleanupError) {
                Log.e("ngp/" + descriptor.id(), "Cleanup after a failed load failed", cleanupError);
            } finally {
                context.close();
            }
            unload(descriptor.id());
            if (error instanceof OutOfMemoryError) {
                throw (OutOfMemoryError) error;
            }
            throw PluginFatalException.onLoad(error);
        }
        logger.info("Plugin %s v%s loaded in %d ms", descriptor.name(), descriptor.version(), descriptor.loadTimeMs);
    }

    private void reportLoadFailure(InstalledPlugin descriptor, Throwable error) {
        Log.e("ngp/" + descriptor.id(), "Cannot load plugin", error);
        String message = error.getClass().getSimpleName() + ": " + error.getMessage();
        recordFailure(descriptor.id(), "load", error, PluginFailure.classify(error), message);
    }

    private boolean isLoaded(String pluginId) {
        synchronized (loadedLock) {
            return loaded.containsKey(pluginId);
        }
    }

    private LoadedPlugin getLoaded(String pluginId) {
        synchronized (loadedLock) {
            return loaded.get(pluginId);
        }
    }

    private List<LoadedPlugin> loadedSnapshot() {
        synchronized (loadedLock) {
            return new ArrayList<>(loaded.values());
        }
    }

    private List<String> activeIds() {
        synchronized (loadedLock) {
            List<String> ids = new ArrayList<>(loaded.keySet());
            ids.addAll(loadingContexts.keySet());
            return ids;
        }
    }

    private void unload(String pluginId) {
        LoadedPlugin loadedPlugin;
        PluginContextImpl loadingContext;
        synchronized (loadedLock) {
            loadedPlugin = loaded.remove(pluginId);
            loadingContext = loadingContexts.remove(pluginId);
        }
        if (loadedPlugin != null) {
            try {
                PluginGuard.call(pluginId, "onUnload", () -> loadedPlugin.plugin.onUnload());
            } finally {
                loadedPlugin.context.close();
            }
        }
        if (loadingContext != null) {
            loadingContext.close();
        }
        contributionRegistry.removeAll(pluginId);
        eventBus.removeAll(pluginId);
        interceptors.removeAll(pluginId);
        notificationInterceptors.removeAll(pluginId);
        serviceRegistry.removeAll(pluginId);
        resourceStateMachine.unregisterValidator(pluginId);
        if (resourceStateMachine.reset(pluginId)) {
            dev.nextgram.plugin.v1.host.AppResources below = resourceStateMachine.activeResources();
            if (below != null) {
                resourceApplier.apply(below, resourceStateMachine.active());
            } else {
                resourceApplier.reset();
            }
        }
        BlurIntensity.reset(pluginId);
        AvatarShape.reset(pluginId);
        PhonePrivacy.reset(pluginId);
        PluginPrivacyGate.remove(pluginId);
        HostResourceResolver.clearIconCache();
        refreshAvatarShape();
        PluginOverlayRuntime.onPluginUnloaded(pluginId);
        PluginScreenRuntime.onPluginUnloaded(pluginId);
    }

    private static void refreshAvatarShape() {
        AndroidUtilities.runOnUIThread(() -> ThemeBind.updateAll(true, null));
    }

    public void shutdown() {
        for (String id : activeIds()) {
            unload(id);
        }
        mainHandler.removeCallbacksAndMessages(null);
    }

    public void onAppEvent(AppEvent.Type type) {
        if (type == AppEvent.Type.STOP) {
            if (lifecycleGate.enterStopped()) {
                dispatchAppEvent(type);
                notifyPluginStop();
            }
            return;
        }
        dispatchAppEvent(type);
        if (type == AppEvent.Type.RESUME && lifecycleGate.enterStarted()) {
            notifyPluginStart();
        }
    }

    private void dispatchAppEvent(AppEvent.Type type) {
        long now = System.currentTimeMillis();
        publish(new AppLifecycleEvent(type, now));
        AppEvent event = new AppEvent(type, now);
        for (LoadedPlugin plugin : loadedSnapshot()) {
            plugin.context.onAppEvent(event);
        }
    }

    private void notifyPluginStart() {
        for (LoadedPlugin plugin : loadedSnapshot()) {
            PluginGuard.call(plugin.descriptor.id(), "onStart", () -> plugin.plugin.onStart());
        }
    }

    private void notifyPluginStop() {
        for (LoadedPlugin plugin : loadedSnapshot()) {
            PluginGuard.call(plugin.descriptor.id(), "onStop", () -> plugin.plugin.onStop());
        }
    }

    public void onAccountEvent(int account, boolean started) {
        publish(new AccountEvent(account, started ? AccountEvent.Type.STARTED : AccountEvent.Type.STOPPED,
                System.currentTimeMillis()));
        for (LoadedPlugin plugin : loadedSnapshot()) {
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
        LoadedPlugin loadedPlugin = getLoaded(pluginId);
        if (loadedPlugin != null) {
            loadedPlugin.context.onPermissionRevoked(permission);
        }
        if (Permissions.UI_APPEARANCE.equals(permission)) {
            appearanceRuntime.onPluginDisabled(pluginId);
            PhonePrivacy.reset(pluginId);
        }
        PluginOverlayRuntime.onPermissionsChanged();
        PluginScreenRuntime.onPermissionsChanged();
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
        Throwable failure = error != null ? error : new IllegalStateException("Unknown plugin failure");
        recordFailure(pluginId, operation, failure, PluginFailure.classify(failure),
                operation + ": " + failure.getMessage());
    }

    private void recordFailure(
            String pluginId,
            String operation,
            Throwable failure,
            PluginFailure.Kind kind,
            String message
    ) {
        try {
            Log.e("ngp/" + pluginId, "Failure in " + operation, failure);
            try {
                installer.recordCrash(pluginId, message, kind);
            } catch (IOException ignored) {
            }
            InstalledPlugin updated = registry.get(pluginId);
            boolean disabled = false;
            if (updated != null && PluginFailure.disables(kind, updated.crashCount())) {
                try {
                    installer.setEnabled(pluginId, false);
                    appearanceRuntime.onPluginDisabled(pluginId);
                    unload(pluginId);
                    disabled = true;
                    Log.w("ngp/" + pluginId, "Plugin disabled after a "
                            + kind.name().toLowerCase(java.util.Locale.ROOT) + " failure in " + operation);
                } catch (Exception ignored) {
                }
            }
            String kindName = kind.name().toLowerCase(java.util.Locale.ROOT);
            auditLog.record(pluginId, "failure", -1, 0, 0, new int[0],
                    kindName + ":" + operation, System.currentTimeMillis());
            String name = updated != null ? updated.name() : pluginId;
            boolean showDisabled = disabled;
            mainHandler.post(() -> {
                try {
                    PluginFailureSheet.show(pluginId, name, showDisabled);
                } catch (Throwable ignored) {
                }
            });
        } catch (Throwable ignored) {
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
        synchronized (reloadLock) {
            String pluginId = verified.manifest().id();
            InstalledPlugin existing = registry.get(pluginId);
            if (existing != null && existing.builtIn()) {
                throw new PluginFormatException("E_PERMISSION", "Built-in plugins cannot be replaced");
            }
            boolean wasCritical = existing != null && isCriticalRevoked(existing);
            boolean wasLoaded = isLoaded(pluginId);
            if (wasLoaded) {
                unload(pluginId);
            }
            InstalledPlugin installed;
            try {
                installed = installer.install(
                        verified,
                        new InstallRequest(grants, source, isDeveloperMode())
                );
            } catch (PluginFormatException | IOException | RuntimeException error) {
                reloadAfterFailedInstall(existing, wasLoaded);
                throw error;
            }
            PluginRevocationStatus status = revocationStore.status(installed);
            if (status != null && status.critical()) {
                installed = persistEnabled(installed, false);
                Log.w("ngp/" + pluginId, "Installed version is revoked: " + status.revocation().reason());
            } else if (wasCritical) {
                installed = persistEnabled(installed, true);
                Log.w("ngp/" + pluginId, "Revocation cleared by the updated version");
            }
            if (canLoadLive(installed)) {
                try {
                    loadPlugin(installed);
                    schedulePluginStart(pluginId);
                } catch (Throwable error) {
                    if (error instanceof OutOfMemoryError) {
                        throw (OutOfMemoryError) error;
                    }
                    reportLoadFailure(installed, error);
                    unload(pluginId);
                    installed = persistEnabled(installed, false);
                }
            }
            return installed;
        }
    }

    private boolean canLoadLive(InstalledPlugin plugin) {
        return plugin != null
                && plugin.enabled()
                && !plugin.builtIn()
                && !safeMode
                && isExternalCodeEnabled()
                && !isCriticalRevoked(plugin);
    }

    private void reloadAfterFailedInstall(InstalledPlugin previous, boolean wasLoaded) {
        if (!wasLoaded || previous == null || !previous.enabled() || previous.builtIn()) {
            return;
        }
        InstalledPlugin current = registry.get(previous.id());
        if (current == null || !current.enabled() || isLoaded(current.id())) {
            return;
        }
        try {
            loadPlugin(current);
        } catch (Throwable error) {
            if (error instanceof OutOfMemoryError) {
                throw (OutOfMemoryError) error;
            }
            reportLoadFailure(current, error);
            unload(current.id());
            return;
        }
        schedulePluginStart(current.id());
    }

    public PluginReloadResult reload(String pluginId) {
        synchronized (reloadLock) {
            PluginReloadResult.Status rejection = reloadRejection(registry.get(pluginId));
            if (rejection != null) {
                return PluginReloadResult.rejected(rejection);
            }
            unload(pluginId);
            InstalledPlugin current = registry.get(pluginId);
            rejection = reloadRejection(current);
            if (rejection != null) {
                return PluginReloadResult.rejected(rejection);
            }
            try {
                loadPlugin(current);
            } catch (Throwable error) {
                if (error instanceof OutOfMemoryError) {
                    throw (OutOfMemoryError) error;
                }
                reportLoadFailure(current, error);
                unload(pluginId);
                String detail = error.getMessage();
                return PluginReloadResult.failed(
                        detail != null ? detail : error.getClass().getSimpleName());
            }
            schedulePluginStart(pluginId);
            return PluginReloadResult.reloaded();
        }
    }

    private PluginReloadResult.Status reloadRejection(InstalledPlugin plugin) {
        return PluginReloadResult.rejection(
                plugin,
                safeMode,
                isExternalCodeEnabled(),
                plugin != null && isCriticalRevoked(plugin)
        );
    }

    private InstalledPlugin persistEnabled(InstalledPlugin plugin, boolean enabled) {
        try {
            return installer.setEnabled(plugin.id(), enabled);
        } catch (Exception error) {
            Log.e("ngp/" + plugin.id(), "Cannot persist the enabled state", error);
            return registry.get(plugin.id());
        }
    }

    public void setEnabled(String pluginId, boolean enabled) throws PluginFormatException, IOException {
        synchronized (reloadLock) {
            InstalledPlugin plugin = registry.get(pluginId);
            if (plugin != null && plugin.core() && !enabled) {
                throw new PluginFormatException("E_PERMISSION", "Core system plugins cannot be disabled");
            }
            if (enabled && plugin != null && isCriticalRevoked(plugin)) {
                throw new PluginFormatException("E_REVOKED", "This plugin version was revoked by the catalog");
            }
            if (!enabled) {
                appearanceRuntime.onPluginDisabled(pluginId);
            }
            unloadIfDisabling(pluginId, enabled);
            installer.setEnabled(pluginId, enabled);
            if (enabled && plugin != null && !isLoaded(pluginId) && !safeMode && isExternalCodeEnabled()) {
                InstalledPlugin current = registry.get(pluginId);
                try {
                    loadPlugin(current);
                } catch (Throwable error) {
                    if (error instanceof OutOfMemoryError) {
                        throw (OutOfMemoryError) error;
                    }
                    reportLoadFailure(current, error);
                    unload(pluginId);
                    try {
                        installer.setEnabled(pluginId, false);
                    } catch (Exception ignored) {
                    }
                    String message = error.getMessage();
                    throw new PluginFormatException("E_LOAD",
                            message != null ? message : "Plugin failed to load");
                }
                schedulePluginStart(pluginId);
            }
        }
        publish(new PluginStateEvent(pluginId, enabled, System.currentTimeMillis()));
    }

    private void unloadIfDisabling(String pluginId, boolean enabled) {
        if (!enabled) {
            unload(pluginId);
        }
    }

    public void uninstall(String pluginId, boolean keepData) throws PluginFormatException, IOException {
        synchronized (reloadLock) {
            InstalledPlugin plugin = registry.get(pluginId);
            if (plugin != null && plugin.builtIn()) {
                throw new PluginFormatException("E_PERMISSION", "Built-in plugins cannot be uninstalled");
            }
            appearanceRuntime.onPluginUninstalled(pluginId);
            unload(pluginId);
            installer.uninstall(pluginId, keepData);
        }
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
        PluginOverlayRuntime.onPermissionsChanged();
        PluginScreenRuntime.onPermissionsChanged();
    }

    public List<InstalledPlugin> installedPlugins() {
        List<InstalledPlugin> result = new ArrayList<>(registry.list());
        result.sort((left, right) -> {
            if (left.builtIn() != right.builtIn()) {
                return left.builtIn() ? -1 : 1;
            }
            if (left.core() != right.core()) {
                return left.core() ? -1 : 1;
            }
            if (left.enabled() != right.enabled()) {
                return left.enabled() ? -1 : 1;
            }
            int byName = left.name().compareToIgnoreCase(right.name());
            return byName != 0 ? byName : left.id().compareTo(right.id());
        });
        return result;
    }

    public InstalledPlugin installedPlugin(String pluginId) {
        return registry.get(pluginId);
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

    public List<ContributionRegistry.MessageMenuContribution> messageMenus() {
        return contributionRegistry.messageMenus();
    }

    public PluginContext pluginContext(String pluginId) {
        LoadedPlugin plugin = getLoaded(pluginId);
        return plugin != null ? plugin.context : null;
    }

    public List<String> logs(String pluginId) {
        LoadedPlugin plugin = getLoaded(pluginId);
        return plugin != null ? plugin.logger.lines() : Collections.emptyList();
    }

    public boolean isSafeMode() {
        return safeMode;
    }

    public void setSafeMode(boolean enabled) {
        safeMode = enabled;
        prefs.edit().putBoolean(KEY_SAFE_MODE, enabled).apply();
        if (enabled) {
            synchronized (reloadLock) {
                for (String id : activeIds()) {
                    InstalledPlugin plugin = registry.get(id);
                    if (plugin != null && !plugin.builtIn()) {
                        unload(id);
                    }
                }
            }
            BlurIntensity.resetAll();
            MainNavigationAppearance.resetAll();
            AvatarShape.resetAll();
            PhonePrivacy.resetAll();
            refreshAvatarShape();
            appearanceRuntime.onSafeModeEnabled();
        }
    }

    public boolean isDeveloperMode() {
        return BuildVars.DEBUG_VERSION && prefs.getBoolean(KEY_DEVELOPER, false);
    }

    public String repositoryBaseUrl() {
        if (!BuildVars.DEBUG_VERSION) {
            return RepositoryEndpoints.defaultBaseUrl();
        }
        String stored = prefs.getString(KEY_REPOSITORY_URL, null);
        return stored == null || stored.trim().isEmpty()
                ? RepositoryEndpoints.defaultBaseUrl()
                : RepositoryEndpoints.normalize(stored);
    }

    public void setRepositoryBaseUrl(String url) {
        if (!BuildVars.DEBUG_VERSION) {
            return;
        }
        String stored = url == null || url.trim().isEmpty() ? null : RepositoryEndpoints.normalize(url);
        prefs.edit().putString(KEY_REPOSITORY_URL, stored).apply();
        RepositoryEndpoints.setBaseUrl(stored);
        File cacheDir = new File(appContext.getCacheDir(), "nextgram-repository");
        File[] cached = cacheDir.listFiles();
        if (cached != null) {
            for (File file : cached) {
                file.delete();
            }
        }
    }

    public void setDeveloperMode(boolean enabled) {
        if (!BuildVars.DEBUG_VERSION) {
            return;
        }
        prefs.edit().putBoolean(KEY_DEVELOPER, enabled).apply();
    }

    public boolean isExternalCodeEnabled() {
        return prefs.getBoolean(KEY_EXTERNAL_CODE, true);
    }

    public void setExternalCodeEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_EXTERNAL_CODE, enabled).apply();
        if (!enabled) {
            for (String id : activeIds()) {
                InstalledPlugin plugin = registry.get(id);
                if (plugin != null && !plugin.builtIn()) {
                    appearanceRuntime.onPluginDisabled(id);
                    unload(id);
                }
            }
        }
    }

    public boolean isResourcesEnabled() {
        return prefs.getBoolean(KEY_RESOURCES, true);
    }

    public void setResourcesEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_RESOURCES, enabled).apply();
    }

    public boolean isAutomationEnabled() {
        return prefs.getBoolean(KEY_AUTOMATION, false);
    }

    public void setAutomationEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_AUTOMATION, enabled).apply();
    }

    public boolean isInternalAccessEnabled() {
        return prefs.getBoolean(KEY_INTERNAL_ACCESS, false);
    }

    public void setInternalAccessEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_INTERNAL_ACCESS, enabled).apply();
    }

    public PluginPermissionMode permissionMode() {
        return PluginPermissionMode.fromStored(prefs.getString(KEY_PERMISSION_MODE, null));
    }

    public void setPermissionMode(PluginPermissionMode mode) {
        prefs.edit()
                .putString(KEY_PERMISSION_MODE, (mode != null ? mode : PluginPermissionMode.AUTO).name())
                .apply();
    }

    public boolean isPluginAutomationEnabled(String pluginId) {
        return pluginId != null && prefs.getBoolean(KEY_AUTOMATION_PREFIX + pluginId, false);
    }

    public void setPluginAutomationEnabled(String pluginId, boolean enabled) {
        if (pluginId == null) {
            return;
        }
        prefs.edit().putBoolean(KEY_AUTOMATION_PREFIX + pluginId, enabled).apply();
    }

    public boolean isAutomationGroupConfirmed(String pluginId, String group) {
        return pluginId != null && group != null
                && prefs.getBoolean(KEY_AUTOMATION_PREFIX + pluginId + "_confirm_" + group, false);
    }

    public void setAutomationGroupConfirmed(String pluginId, String group, boolean confirmed) {
        if (pluginId == null || group == null) {
            return;
        }
        prefs.edit()
                .putBoolean(KEY_AUTOMATION_PREFIX + pluginId + "_confirm_" + group, confirmed)
                .apply();
    }

    public List<PluginAuditLog.Entry> auditEntries(String pluginId) {
        return auditLog.entries(pluginId);
    }

    PluginAuditLog auditLog() {
        return auditLog;
    }

    PluginRateLimiter capabilityLimiter() {
        return capabilityLimiter;
    }

    ResourceStateMachine resourceStateMachine() {
        return resourceStateMachine;
    }

    AndroidResourceApplier resourceApplier() {
        return resourceApplier;
    }

    public String activeResourceProvider() {
        return resourceStateMachine.active().providerPluginId();
    }

    public String activeResourceString(String key) {
        return resourceApplier.activeString(key);
    }

    public String activeResourceIcon(String key) {
        return resourceApplier.activeIcon(key);
    }

    public void resetResources(String pluginId) {
        if (resourceStateMachine.reset(pluginId)) {
            dev.nextgram.plugin.v1.host.AppResources below = resourceStateMachine.activeResources();
            if (below != null) {
                resourceApplier.apply(below, resourceStateMachine.active());
            } else {
                resourceApplier.reset();
            }
        }
    }

    public void resetAllResources() {
        resourceStateMachine.resetAll();
        resourceApplier.reset();
        PluginFontImpl.resetAll();
        HostResourceResolver.clearIconCache();
    }

    ResourceValidator resourceValidator(String pluginId) {
        InstalledPlugin plugin = registry.get(pluginId);
        File root = plugin != null && plugin.payloadPath() != null
                ? new File(plugin.payloadPath())
                : null;
        return new ResourceValidator(new PackageAssets(root));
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

    public AppearanceRuntime appearanceRuntime() {
        return appearanceRuntime;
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

    public NotificationInterceptorChain notificationInterceptors() {
        return notificationInterceptors;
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

    private static final class NoAssets implements ResourceValidator.AssetSource {

        @Override
        public long size(String path) throws IOException {
            throw new IOException("No plugin assets");
        }

        @Override
        public byte[] read(String path, int maxBytes) throws IOException {
            throw new IOException("No plugin assets");
        }
    }

    private static final class PackageAssets implements ResourceValidator.AssetSource {

        private final File root;

        private PackageAssets(File root) {
            this.root = root;
        }

        @Override
        public long size(String path) throws IOException {
            return resolve(path).length();
        }

        @Override
        public byte[] read(String path, int maxBytes) throws IOException {
            File file = resolve(path);
            int length = (int) Math.min(file.length(), Math.max(0, maxBytes));
            byte[] data = new byte[length];
            try (java.io.FileInputStream input = new java.io.FileInputStream(file)) {
                int offset = 0;
                while (offset < length) {
                    int read = input.read(data, offset, length - offset);
                    if (read <= 0) {
                        break;
                    }
                    offset += read;
                }
                if (offset < length) {
                    byte[] partial = new byte[offset];
                    System.arraycopy(data, 0, partial, 0, offset);
                    return partial;
                }
            }
            return data;
        }

        private File resolve(String path) throws IOException {
            if (root == null || path == null || path.isBlank()) {
                throw new IOException("Asset path is invalid");
            }
            File file = new File(root, path);
            String rootPath = root.getCanonicalPath();
            String filePath = file.getCanonicalPath();
            if (!filePath.startsWith(rootPath + File.separator)) {
                throw new IOException("Asset path escapes the package");
            }
            if (!file.isFile()) {
                throw new IOException("Asset is missing: " + path);
            }
            return file;
        }
    }

    private final class PluginAssetCopier implements AndroidResourceApplier.AssetCopier {

        @Override
        public String copy(String pluginId, String assetPath) throws IOException {
            InstalledPlugin plugin = registry.get(pluginId);
            if (plugin == null || plugin.payloadPath() == null) {
                throw new IOException("Plugin payload is missing");
            }
            File source = new PackageAssets(new File(plugin.payloadPath())).resolve(assetPath);
            File targetDir = new File(appContext.getCacheDir(), "nextgram-resources/" + pluginId);
            if (!targetDir.exists() && !targetDir.mkdirs()) {
                throw new IOException("Resource cache is unavailable");
            }
            File target = new File(targetDir, Integer.toHexString(assetPath.hashCode()) + "-"
                    + source.getName());
            Files.copy(source.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
            target.setReadOnly();
            return target.getAbsolutePath();
        }
    }
}
