package dev.nextgram.plugin.host;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Handler;
import android.os.Looper;

import org.telegram.ui.PluginPermissionActivity;

import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import dev.nextgram.plugin.v1.Location;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.capabilities.LocationRequest;
import dev.nextgram.plugin.v1.capabilities.LocationSnapshot;

public final class PluginLocationImpl implements Location {

    interface PermissionRequester {

        CompletableFuture<Boolean> request();
    }

    interface Backend {

        LocationSnapshot lastKnown() throws PluginFormatException;

        LocationSnapshot current(boolean highAccuracy, long timeoutMs) throws PluginFormatException;
    }

    private static final int DEFAULT_TIMEOUT_MS = 15_000;
    private static final int MIN_TIMEOUT_MS = 1_000;
    private static final int MAX_TIMEOUT_MS = 30_000;

    private final String pluginId;
    private final PluginPermissions permissions;
    private final PluginAuditLog audit;
    private final PermissionRequester permissionRequester;
    private final Backend backend;
    private final ExecutorService executor;
    private final Set<CompletableFuture<?>> pending = ConcurrentHashMap.newKeySet();
    private final AtomicBoolean closed = new AtomicBoolean();

    public PluginLocationImpl(
            Context context,
            String pluginId,
            PluginPermissions permissions,
            PluginAuditLog audit
    ) {
        this(pluginId, permissions, audit,
                new AndroidPermissionRequester(context.getApplicationContext(), pluginId),
                new AndroidLocationBackend(context.getApplicationContext()));
    }

    PluginLocationImpl(
            String pluginId,
            PluginPermissions permissions,
            PluginAuditLog audit,
            PermissionRequester permissionRequester,
            Backend backend
    ) {
        this.pluginId = pluginId;
        this.permissions = permissions;
        this.audit = audit;
        this.permissionRequester = permissionRequester;
        this.backend = backend;
        this.executor = Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "nextgram-location-" + pluginId);
            thread.setDaemon(true);
            return thread;
        });
    }

    @Override
    public CompletableFuture<LocationSnapshot> lastKnown() {
        return request(false, false, 0);
    }

    @Override
    public CompletableFuture<LocationSnapshot> requestCurrent(LocationRequest request) {
        if (request == null) {
            return failed("E_INVALID_ARGUMENT", "Location request is required");
        }
        int timeout = request.timeoutMs() <= 0 ? DEFAULT_TIMEOUT_MS
                : Math.max(MIN_TIMEOUT_MS, Math.min(request.timeoutMs(), MAX_TIMEOUT_MS));
        return request(true, request.highAccuracy(), timeout);
    }

    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        for (CompletableFuture<?> future : pending) {
            future.completeExceptionally(shutdownFailure());
        }
        pending.clear();
        executor.shutdownNow();
    }

    private CompletableFuture<LocationSnapshot> request(
            boolean current,
            boolean highAccuracy,
            int timeoutMs
    ) {
        if (closed.get()) {
            return failed("E_UNSUPPORTED", "Plugin is unloaded");
        }
        if (!permissions.isGranted(Permissions.LOCATION)) {
            audit("location.request", "E_PERMISSION");
            return failed("E_PERMISSION", "Permission is required: location");
        }
        CompletableFuture<Boolean> granted;
        try {
            granted = permissionRequester.request();
        } catch (RuntimeException error) {
            return failed("E_UNSUPPORTED", "Location permission cannot be requested");
        }
        if (granted == null) {
            return failed("E_UNSUPPORTED", "Location permission cannot be requested");
        }
        CompletableFuture<LocationSnapshot> result = new CompletableFuture<>();
        pending.add(result);
        result.whenComplete((value, error) -> pending.remove(result));
        granted.whenComplete((allowed, error) -> {
            if (error != null) {
                completeFailure(result, "E_UNSUPPORTED",
                        "Location permission cannot be requested");
                return;
            }
            if (allowed == null || !allowed) {
                completeFailure(result, "E_PERMISSION",
                        "Android location permission was not granted");
                return;
            }
            submit(result, () -> {
                if (closed.get()) {
                    throw new PluginFormatException("E_UNSUPPORTED", "Plugin is unloaded");
                }
                if (!permissions.isGranted(Permissions.LOCATION)) {
                    throw new PluginFormatException(
                            "E_PERMISSION", "Permission is required: location");
                }
                LocationSnapshot snapshot = current
                        ? backend.current(highAccuracy, timeoutMs)
                        : backend.lastKnown();
                audit("location.request", current ? "current" : "last_known");
                return snapshot;
            });
        });
        return result;
    }

    private void submit(
            CompletableFuture<LocationSnapshot> result,
            Operation<LocationSnapshot> operation
    ) {
        if (closed.get()) {
            completeFailure(result, "E_UNSUPPORTED", "Plugin is unloaded");
            return;
        }
        try {
            executor.execute(() -> {
                if (result.isDone()) {
                    return;
                }
                try {
                    result.complete(operation.run());
                } catch (PluginFormatException error) {
                    audit("location.request", error.code());
                    result.completeExceptionally(error);
                } catch (RuntimeException error) {
                    audit("location.request", "E_UNSUPPORTED");
                    result.completeExceptionally(new PluginFormatException(
                            "E_UNSUPPORTED", "Location is unavailable", error));
                }
            });
        } catch (RejectedExecutionException error) {
            completeFailure(result, "E_UNSUPPORTED", "Plugin is unloaded");
        }
    }

    private void completeFailure(
            CompletableFuture<LocationSnapshot> result,
            String code,
            String message
    ) {
        if ("E_PERMISSION".equals(code)) {
            audit("location.request", code);
        }
        result.completeExceptionally(new PluginFormatException(code, message));
    }

    private static PluginFormatException shutdownFailure() {
        return new PluginFormatException("E_UNSUPPORTED", "Plugin is unloaded");
    }

    private void audit(String action, String result) {
        if (audit == null) {
            return;
        }
        audit.record(pluginId, action, -1, 0, 0, new int[0], result, System.currentTimeMillis());
    }

    private static <T> CompletableFuture<T> failed(String code, String message) {
        CompletableFuture<T> future = new CompletableFuture<>();
        future.completeExceptionally(new PluginFormatException(code, message));
        return future;
    }

    private interface Operation<T> {

        T run() throws PluginFormatException;
    }

    private static final class AndroidPermissionRequester implements PermissionRequester {

        private final Context context;
        private final String pluginId;

        AndroidPermissionRequester(Context context, String pluginId) {
            this.context = context;
            this.pluginId = pluginId;
        }

        @Override
        public CompletableFuture<Boolean> request() {
            if (context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                    == PackageManager.PERMISSION_GRANTED
                    || context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
                    == PackageManager.PERMISSION_GRANTED) {
                return CompletableFuture.completedFuture(true);
            }
            return PluginPermissionActivity.requestLocation(context, pluginId);
        }
    }

    private static final class AndroidLocationBackend implements Backend {

        private final Context context;

        AndroidLocationBackend(Context context) {
            this.context = context;
        }

        @Override
        public LocationSnapshot lastKnown() throws PluginFormatException {
            LocationManager manager = manager();
            LocationSnapshot newest = null;
            for (String provider : new String[]{
                    LocationManager.GPS_PROVIDER,
                    LocationManager.NETWORK_PROVIDER,
                    LocationManager.PASSIVE_PROVIDER
            }) {
                try {
                    if (!manager.isProviderEnabled(provider)) {
                        continue;
                    }
                    android.location.Location location = manager.getLastKnownLocation(provider);
                    if (location == null) {
                        continue;
                    }
                    if (newest == null || location.getTime() > newest.time()) {
                        newest = snapshot(location, provider);
                    }
                } catch (SecurityException error) {
                    throw new PluginFormatException(
                            "E_PERMISSION", "Android location permission was revoked");
                } catch (RuntimeException ignored) {
                }
            }
            if (newest == null) {
                throw new PluginFormatException("E_UNSUPPORTED", "No last known location is available");
            }
            return newest;
        }

        @Override
        public LocationSnapshot current(boolean highAccuracy, long timeoutMs)
                throws PluginFormatException {
            LocationManager manager = manager();
            String provider;
            if (highAccuracy && enabled(manager, LocationManager.GPS_PROVIDER)) {
                provider = LocationManager.GPS_PROVIDER;
            } else if (enabled(manager, LocationManager.NETWORK_PROVIDER)) {
                provider = LocationManager.NETWORK_PROVIDER;
            } else if (enabled(manager, LocationManager.GPS_PROVIDER)) {
                provider = LocationManager.GPS_PROVIDER;
            } else {
                throw new PluginFormatException("E_UNSUPPORTED", "Location providers are disabled");
            }
            CompletableFuture<LocationSnapshot> future = new CompletableFuture<>();
            Handler handler = new Handler(Looper.getMainLooper());
            LocationListener listener = new LocationListener() {
                @Override
                public void onLocationChanged(android.location.Location location) {
                    handler.removeCallbacksAndMessages(null);
                    try {
                        manager.removeUpdates(this);
                    } catch (RuntimeException ignored) {
                    }
                    future.complete(snapshot(location, provider));
                }

                @Override
                public void onProviderDisabled(String name) {
                }

                @Override
                public void onProviderEnabled(String name) {
                }

                @Override
                public void onStatusChanged(String name, int status, android.os.Bundle extras) {
                }
            };
            handler.post(() -> {
                try {
                    manager.requestLocationUpdates(provider, 0L, 0f, listener, Looper.getMainLooper());
                } catch (SecurityException error) {
                    future.completeExceptionally(new PluginFormatException(
                            "E_PERMISSION", "Android location permission was revoked"));
                    return;
                } catch (RuntimeException error) {
                    future.completeExceptionally(new PluginFormatException(
                            "E_UNSUPPORTED", "Location updates are unavailable"));
                    return;
                }
                handler.postDelayed(() -> {
                    try {
                        manager.removeUpdates(listener);
                    } catch (RuntimeException ignored) {
                    }
                    future.completeExceptionally(new PluginFormatException(
                            "E_TIMEOUT", "Location fix timed out"));
                }, timeoutMs);
            });
            try {
                return future.get(timeoutMs + 5_000, TimeUnit.MILLISECONDS);
            } catch (java.util.concurrent.ExecutionException error) {
                Throwable cause = error.getCause();
                if (cause instanceof PluginFormatException) {
                    throw (PluginFormatException) cause;
                }
                throw new PluginFormatException("E_UNSUPPORTED", "Location is unavailable");
            } catch (java.util.concurrent.TimeoutException error) {
                throw new PluginFormatException("E_TIMEOUT", "Location fix timed out");
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
                throw new PluginFormatException("E_UNSUPPORTED", "Location request was interrupted");
            }
        }

        private LocationManager manager() throws PluginFormatException {
            LocationManager manager = (LocationManager)
                    context.getSystemService(Context.LOCATION_SERVICE);
            if (manager == null) {
                throw new PluginFormatException("E_UNSUPPORTED", "Location is unavailable");
            }
            return manager;
        }

        private static boolean enabled(LocationManager manager, String provider) {
            try {
                return manager.isProviderEnabled(provider);
            } catch (RuntimeException error) {
                return false;
            }
        }

        private static LocationSnapshot snapshot(android.location.Location location, String provider) {
            return new LocationSnapshot(
                    location.getLatitude(),
                    location.getLongitude(),
                    location.getAccuracy(),
                    location.getTime(),
                    provider);
        }
    }
}
