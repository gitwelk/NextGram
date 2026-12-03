package dev.nextgram.plugin.ui;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import dev.nextgram.plugin.host.InstalledPlugin;
import dev.nextgram.plugin.host.PluginRuntime;
import dev.nextgram.plugin.repository.PluginUpdateChecker;
import dev.nextgram.plugin.repository.RepositoryArtifactDownloader;
import dev.nextgram.plugin.repository.RepositoryEntry;
import dev.nextgram.plugin.repository.RepositoryException;
import dev.nextgram.plugin.repository.RepositoryIndex;
import dev.nextgram.plugin.repository.RepositoryIndexClient;
import dev.nextgram.plugin.repository.RepositoryRelease;
import dev.nextgram.plugin.repository.RepositoryRevocationClient;
import dev.nextgram.plugin.repository.RepositoryTrust;

public final class PluginUpdates {

    private static final String PREFS = "nextgram_plugin_updates";
    private static final String KEY_AUTO_CHECK = "auto_check";
    private static final String KEY_LAST_CHECK = "last_check";
    private static final long CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L;

    private static PluginUpdates instance;

    private final Context appContext;
    private final SharedPreferences prefs;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private RepositoryIndex index;
    private RepositoryException error;
    private RepositoryException revocationError;
    private boolean checking;

    private PluginUpdates(Context context) {
        appContext = context.getApplicationContext();
        prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static synchronized PluginUpdates get(Context context) {
        if (instance == null) {
            instance = new PluginUpdates(context);
        }
        return instance;
    }

    public boolean isAutoCheckEnabled() {
        return prefs.getBoolean(KEY_AUTO_CHECK, false);
    }

    public void setAutoCheckEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_AUTO_CHECK, enabled).apply();
    }

    public void maybeAutoCheck(Runnable done) {
        long last = prefs.getLong(KEY_LAST_CHECK, 0);
        boolean due = System.currentTimeMillis() - last >= CHECK_INTERVAL_MS;
        if (!isAutoCheckEnabled() || !due) {
            if (done != null) {
                done.run();
            }
            return;
        }
        check(false, done);
    }

    public void check(boolean manual, Runnable done) {
        if (checking) {
            if (done != null) {
                done.run();
            }
            return;
        }
        long last = prefs.getLong(KEY_LAST_CHECK, 0);
        boolean due = System.currentTimeMillis() - last >= CHECK_INTERVAL_MS;
        if (!manual && (!isAutoCheckEnabled() || !due)) {
            if (done != null) {
                done.run();
            }
            return;
        }
        checking = true;
        error = null;
        RepositoryTrust trust = RepositoryTrust.pinned();
        RepositoryIndexClient indexClient = new RepositoryIndexClient(
                appContext.getCacheDir(),
                trust
        );
        RepositoryRevocationClient revocationClient = new RepositoryRevocationClient(
                appContext.getCacheDir(),
                trust
        );
        PluginRuntime runtime = PluginRuntime.peek();
        boolean developerMode = runtime != null && runtime.isDeveloperMode();
        indexClient.load(developerMode, indexResult ->
                revocationClient.load(revocationResult -> mainHandler.post(() -> {
                    checking = false;
                    index = indexResult.index();
                    error = indexResult.error();
                    revocationError = revocationResult.error();
                    prefs.edit()
                            .putLong(KEY_LAST_CHECK, System.currentTimeMillis())
                            .apply();
                    if (revocationResult.feed() != null && runtime != null) {
                        runtime.applyRevocations(revocationResult.feed());
                    }
                    indexClient.shutdown();
                    revocationClient.shutdown();
                    if (done != null) {
                        done.run();
                    }
                })));
    }

    public void download(RepositoryEntry entry, DownloadCallback callback) {
        RepositoryRelease release = entry.latest();
        new Thread(() -> {
            File file = null;
            Exception failure = null;
            try {
                File directory = new File(appContext.getCacheDir(), "nextgram-repository");
                File target = new File(
                        directory,
                        "nextgram-repository-" + entry.id() + "-" + release.versionCode() + ".ngp"
                );
                file = new RepositoryArtifactDownloader().download(
                        release.downloadUrl(),
                        target,
                        release.size(),
                        release.sha256()
                );
            } catch (Exception error) {
                failure = error;
            }
            File result = file;
            Exception resultFailure = failure;
            mainHandler.post(() -> callback.onResult(result, resultFailure));
        }, "ngp-update-download").start();
    }

    public List<AvailableUpdate> updates() {
        RepositoryIndex current = index;
        PluginRuntime runtime = PluginRuntime.peek();
        if (current == null || runtime == null) {
            return Collections.emptyList();
        }
        List<AvailableUpdate> result = new ArrayList<>();
        for (RepositoryEntry entry : current.entries()) {
            InstalledPlugin installed = runtime.registry().get(entry.id());
            if (installed == null) {
                continue;
            }
            PluginUpdateChecker.Decision decision = PluginUpdateChecker.check(
                    entry,
                    installed,
                    runtime.hostVersion()
            );
            if (decision.available()) {
                result.add(new AvailableUpdate(entry, installed, decision.release()));
            }
        }
        return result;
    }

    public AvailableUpdate updateFor(String pluginId) {
        RepositoryIndex current = index;
        PluginRuntime runtime = PluginRuntime.peek();
        if (current == null || runtime == null) {
            return null;
        }
        InstalledPlugin installed = runtime.registry().get(pluginId);
        if (installed == null) {
            return null;
        }
        for (RepositoryEntry entry : current.entries()) {
            if (!entry.id().equals(pluginId)) {
                continue;
            }
            PluginUpdateChecker.Decision decision = PluginUpdateChecker.check(
                    entry,
                    installed,
                    runtime.hostVersion()
            );
            return decision.available()
                    ? new AvailableUpdate(entry, installed, decision.release())
                    : null;
        }
        return null;
    }

    public boolean isChecking() {
        return checking;
    }

    public RepositoryIndex index() {
        return index;
    }

    public RepositoryException error() {
        return error;
    }

    public RepositoryException revocationError() {
        return revocationError;
    }

    public interface DownloadCallback {
        void onResult(File file, Exception error);
    }

    public static final class AvailableUpdate {

        private final RepositoryEntry entry;
        private final InstalledPlugin installed;
        private final RepositoryRelease release;

        AvailableUpdate(RepositoryEntry entry, InstalledPlugin installed, RepositoryRelease release) {
            this.entry = entry;
            this.installed = installed;
            this.release = release;
        }

        public RepositoryEntry entry() {
            return entry;
        }

        public String name() {
            return entry.name();
        }

        public String installedVersion() {
            return installed.version();
        }

        public String availableVersion() {
            return release.version();
        }
    }
}
