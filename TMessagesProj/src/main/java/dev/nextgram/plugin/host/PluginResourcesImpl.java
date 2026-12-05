package dev.nextgram.plugin.host;

import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;

import dev.nextgram.plugin.resources.ResourceApplier;
import dev.nextgram.plugin.resources.ResourceStateMachine;
import dev.nextgram.plugin.resources.ResourceValidator;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.host.AppResources;
import dev.nextgram.plugin.v1.host.ResourceState;
import dev.nextgram.plugin.v1.host.ResourcesHost;

public final class PluginResourcesImpl implements ResourcesHost {

    private static final String ACTION_APPLY = "resources_apply";
    private static final String ACTION_RESET = "resources_reset";

    private final String pluginId;
    private final PluginPermissions permissions;
    private final ResourceStateMachine stateMachine;
    private final ResourceValidator validator;
    private final ResourceApplier applier;
    private final PluginAuditLog audit;
    private final ExecutorService executor;
    private final Set<CompletableFuture<Void>> pending = ConcurrentHashMap.newKeySet();
    private final AtomicBoolean closed = new AtomicBoolean();

    public PluginResourcesImpl(
            String pluginId,
            PluginPermissions permissions,
            ResourceStateMachine stateMachine,
            ResourceValidator validator,
            ResourceApplier applier,
            PluginAuditLog audit
    ) {
        this.pluginId = pluginId;
        this.permissions = permissions;
        this.stateMachine = stateMachine;
        this.validator = validator;
        this.applier = applier;
        this.audit = audit;
        this.executor = Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "nextgram-resources-" + pluginId);
            thread.setDaemon(true);
            return thread;
        });
    }

    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        for (CompletableFuture<Void> future : pending) {
            future.completeExceptionally(shutdownFailure());
        }
        pending.clear();
        executor.shutdownNow();
    }

    @Override
    public CompletableFuture<Void> apply(AppResources resources) {
        if (closed.get()) {
            return failed(shutdownFailure());
        }
        if (!permissions.isGranted(Permissions.UI_RESOURCES)) {
            audit(ACTION_APPLY, "E_PERMISSION");
            return failed(new PluginFormatException("E_PERMISSION", "Permission is required: ui.resources"));
        }
        if (resources == null) {
            audit(ACTION_APPLY, "E_INVALID_ARGUMENT");
            return failed(new PluginFormatException("E_INVALID_ARGUMENT", "Resources are required"));
        }
        if (!resources.strings().isEmpty() && !permissions.isGranted(Permissions.UI_STRINGS)) {
            audit(ACTION_APPLY, "E_PERMISSION");
            return failed(new PluginFormatException("E_PERMISSION", "Permission is required: ui.strings"));
        }
        CompletableFuture<Void> future = new CompletableFuture<>();
        pending.add(future);
        if (closed.get()) {
            pending.remove(future);
            future.completeExceptionally(shutdownFailure());
            return future;
        }
        try {
            executor.execute(() -> runApply(resources, future));
        } catch (RejectedExecutionException error) {
            pending.remove(future);
            future.completeExceptionally(shutdownFailure());
        }
        return future;
    }

    @Override
    public void reset() {
        if (closed.get()) {
            return;
        }
        if (!permissions.isGranted(Permissions.UI_RESOURCES)) {
            audit(ACTION_RESET, "E_PERMISSION");
            return;
        }
        stateMachine.reset(pluginId);
        AppResources below = stateMachine.activeResources();
        if (below != null) {
            applier.apply(below, stateMachine.active());
        } else {
            applier.reset();
        }
        audit(ACTION_RESET, "ok");
    }

    @Override
    public boolean isActive() {
        return stateMachine.isActive(pluginId);
    }

    @Override
    public ResourceState state() {
        return stateMachine.active();
    }

    private void runApply(AppResources resources, CompletableFuture<Void> future) {
        try {
            ResourceValidator.Result validation = validator.validate(resources);
            if (!validation.ok()) {
                audit(ACTION_APPLY, validation.code());
                future.completeExceptionally(new PluginFormatException(validation.code(), validation.message()));
                return;
            }
            if (!applier.validate(resources, pluginId)) {
                audit(ACTION_APPLY, ResourceValidator.ERROR_CODE);
                future.completeExceptionally(new PluginFormatException(
                        ResourceValidator.ERROR_CODE, "Wallpaper asset is not readable"));
                return;
            }
            ResourceStateMachine.ApplyResult result = stateMachine.apply(
                    pluginId, resources, System.currentTimeMillis());
            if (!result.success()) {
                audit(ACTION_APPLY, errorCode(result));
                future.completeExceptionally(failure(result));
                return;
            }
            try {
                applier.apply(stateMachine.activeResources(), stateMachine.active());
            } catch (RuntimeException error) {
                rollback();
                throw error;
            }
            audit(ACTION_APPLY, "ok");
            future.complete(null);
        } catch (RuntimeException error) {
            audit(ACTION_APPLY, ResourceValidator.ERROR_CODE);
            future.completeExceptionally(new PluginFormatException(
                    ResourceValidator.ERROR_CODE, "Resource apply failed", error));
        } finally {
            pending.remove(future);
        }
    }

    private void rollback() {
        stateMachine.reset(pluginId);
        AppResources below = stateMachine.activeResources();
        if (below != null) {
            applier.apply(below, stateMachine.active());
        } else {
            applier.reset();
        }
    }

    private PluginFormatException failure(ResourceStateMachine.ApplyResult result) {
        String message = result.message() != null && !result.message().isEmpty()
                ? result.message()
                : "Resources are invalid";
        return new PluginFormatException(errorCode(result), message);
    }

    private static String errorCode(ResourceStateMachine.ApplyResult result) {
        String code = result.errorCode();
        if (ResourceValidator.ERROR_CODE.equals(code) || "E_INVALID_ARGUMENT".equals(code)) {
            return code;
        }
        return ResourceValidator.ERROR_CODE;
    }

    private static PluginFormatException shutdownFailure() {
        return new PluginFormatException("E_UNSUPPORTED", "Plugin is unloaded");
    }

    private static CompletableFuture<Void> failed(PluginFormatException error) {
        CompletableFuture<Void> future = new CompletableFuture<>();
        future.completeExceptionally(error);
        return future;
    }

    private void audit(String action, String result) {
        if (audit == null) {
            return;
        }
        audit.record(
                pluginId,
                action,
                -1,
                0,
                0,
                new int[0],
                result,
                System.currentTimeMillis()
        );
    }
}
