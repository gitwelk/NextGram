package org.telegram.ui;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

import dev.nextgram.plugin.host.PluginFormatException;

public final class PluginPermissionActivity extends Activity {

    public static final String ACTION_LOCATION = "dev.nextgram.plugin.permission.LOCATION";
    public static final String ACTION_CONTACTS = "dev.nextgram.plugin.permission.CONTACTS";

    private static final String EXTRA_REQUEST_ID = "dev.nextgram.plugin.permission.REQUEST_ID";
    private static final int REQUEST_LOCATION = 9201;
    private static final int REQUEST_CONTACTS = 9202;

    private static final ConcurrentHashMap<String, CompletableFuture<Boolean>> PENDING =
            new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, CompletableFuture<Boolean>> ACTIVE =
            new ConcurrentHashMap<>();

    private String requestId;

    public static CompletableFuture<Boolean> requestLocation(Context context, String pluginId) {
        return request(context, pluginId, ACTION_LOCATION);
    }

    public static CompletableFuture<Boolean> requestContacts(Context context, String pluginId) {
        return request(context, pluginId, ACTION_CONTACTS);
    }

    private static CompletableFuture<Boolean> request(Context context, String pluginId, String action) {
        String key = pluginId + ":" + action;
        CompletableFuture<Boolean> active = ACTIVE.get(key);
        if (active != null) {
            return active;
        }
        CompletableFuture<Boolean> future = new CompletableFuture<>();
        CompletableFuture<Boolean> raced = ACTIVE.putIfAbsent(key, future);
        if (raced != null) {
            return raced;
        }
        String id = key + ":" + System.nanoTime();
        PENDING.put(id, future);
        future.whenComplete((result, error) -> ACTIVE.remove(key, future));
        Intent intent = new Intent(context, PluginPermissionActivity.class)
                .setAction(action)
                .putExtra(EXTRA_REQUEST_ID, id)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS);
        try {
            context.startActivity(intent);
        } catch (RuntimeException error) {
            PENDING.remove(id);
            future.completeExceptionally(new PluginFormatException(
                    "E_UNSUPPORTED", "Permission request cannot be started", error));
        }
        return future;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestId = getIntent().getStringExtra(EXTRA_REQUEST_ID);
        if (requestId == null || !PENDING.containsKey(requestId)) {
            finish();
            return;
        }
        String action = getIntent().getAction();
        if (ACTION_LOCATION.equals(action)) {
            requestLocationPermission();
        } else if (ACTION_CONTACTS.equals(action)) {
            requestContactsPermission();
        } else {
            complete(false);
        }
    }

    private void requestLocationPermission() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            complete(true);
            return;
        }
        requestPermissions(new String[]{
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
        }, REQUEST_LOCATION);
    }

    private void requestContactsPermission() {
        if (checkSelfPermission(Manifest.permission.READ_CONTACTS)
                == PackageManager.PERMISSION_GRANTED) {
            complete(true);
            return;
        }
        requestPermissions(new String[]{Manifest.permission.READ_CONTACTS}, REQUEST_CONTACTS);
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQUEST_LOCATION && requestCode != REQUEST_CONTACTS) {
            return;
        }
        boolean granted = false;
        for (int result : grantResults) {
            if (result == PackageManager.PERMISSION_GRANTED) {
                granted = true;
                break;
            }
        }
        complete(granted);
    }

    @Override
    protected void onDestroy() {
        if (requestId != null) {
            CompletableFuture<Boolean> future = PENDING.remove(requestId);
            if (future != null && !future.isDone()) {
                future.completeExceptionally(new PluginFormatException(
                        "E_UNSUPPORTED", "Permission request was cancelled"));
            }
        }
        super.onDestroy();
    }

    private void complete(boolean granted) {
        if (requestId != null) {
            CompletableFuture<Boolean> future = PENDING.remove(requestId);
            if (future != null) {
                future.complete(granted);
            }
        }
        finish();
    }
}
