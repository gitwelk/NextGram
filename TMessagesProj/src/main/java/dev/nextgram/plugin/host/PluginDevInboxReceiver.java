package dev.nextgram.plugin.host;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

import org.telegram.messenger.BuildVars;

import java.io.File;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import dev.nextgram.plugin.v1.Permissions;

public final class PluginDevInboxReceiver extends BroadcastReceiver {

    public static final String ACTION_INSTALL = "dev.nextgram.plugin.action.DEV_INBOX_INSTALL";
    public static final String EXTRA_PLUGIN_ID = "plugin_id";
    private static final String TAG = "ngp-dev-inbox";
    private static final AtomicBoolean IN_PROGRESS = new AtomicBoolean();

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!isAllowedSender()) {
            reject("sender is not adb/root");
            return;
        }
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null
                || !PluginDevInbox.isEnabled(BuildVars.DEBUG_VERSION, runtime.isDeveloperMode())) {
            reject("developer mode is disabled");
            return;
        }
        if (intent == null || !ACTION_INSTALL.equals(intent.getAction())) {
            reject("unsupported action");
            return;
        }
        String pluginId = intent.getStringExtra(EXTRA_PLUGIN_ID);
        File directory = PluginDevInbox.directory(context);
        File file = PluginDevInbox.resolve(directory, pluginId);
        if (!PluginDevInbox.isValidInboxFile(directory, file)) {
            reject("package is outside the developer inbox");
            return;
        }
        if (!IN_PROGRESS.compareAndSet(false, true)) {
            reject("install already in progress");
            return;
        }
        PendingResult pending;
        try {
            pending = goAsync();
        } catch (Throwable error) {
            IN_PROGRESS.set(false);
            Log.e(TAG, "Cannot create the install result", error);
            reject("install failed");
            return;
        }
        Thread worker = new Thread(() -> {
            String failure;
            try {
                failure = install(runtime, pluginId, file);
            } catch (Throwable error) {
                Log.e(TAG, "Install of " + pluginId + " failed", error);
                failure = "install failed";
            }
            try {
                if (failure == null) {
                    Log.i(TAG, "Reloaded " + pluginId);
                    pending.setResultCode(1);
                    pending.setResultData("reloaded");
                } else {
                    Log.w(TAG, "Install of " + pluginId + " rejected: " + failure);
                    pending.setResultCode(0);
                    pending.setResultData(failure);
                }
            } finally {
                IN_PROGRESS.set(false);
                pending.finish();
            }
        }, "ngp-dev-inbox");
        try {
            worker.start();
        } catch (Throwable error) {
            IN_PROGRESS.set(false);
            Log.e(TAG, "Cannot start the install thread", error);
            pending.setResultCode(0);
            pending.setResultData("install failed");
            pending.finish();
        }
    }

    private boolean isAllowedSender() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            return false;
        }
        return PluginDevInbox.isAllowedSender(getSentFromUid(), getSentFromPackage());
    }

    private static String install(PluginRuntime runtime, String pluginId, File file) {
        VerifiedPackage verified;
        try {
            verified = runtime.preview(file);
        } catch (Exception error) {
            Log.w(TAG, "Preview of " + pluginId + " failed", error);
            return "install failed";
        }
        if (!pluginId.equals(verified.manifest().id())) {
            Log.w(TAG, "Package id " + verified.manifest().id() + " does not match " + pluginId);
            return "package id mismatch";
        }
        Set<String> grants = new LinkedHashSet<>();
        InstalledPlugin existing = runtime.installedPlugin(pluginId);
        if (existing != null) {
            grants.addAll(existing.granted());
        } else {
            for (String permission : verified.manifest().permissions()) {
                if (Permissions.isDefaultGranted(permission)) {
                    grants.add(permission);
                }
            }
        }
        try {
            runtime.install(verified, grants, "dev-inbox");
        } catch (Exception error) {
            Log.w(TAG, "Install of " + pluginId + " failed", error);
            return "install failed";
        }
        PluginReloadResult result;
        try {
            result = runtime.reload(pluginId);
        } catch (Exception error) {
            Log.w(TAG, "Reload of " + pluginId + " failed", error);
            return "reload failed";
        }
        if (!result.isReloaded()) {
            Log.w(TAG, "Reload of " + pluginId + " returned " + result.status()
                    + (result.detail() != null ? ": " + result.detail() : ""));
            return "reload failed";
        }
        return null;
    }

    private void reject(String reason) {
        setResultCode(0);
        setResultData(reason);
    }
}
