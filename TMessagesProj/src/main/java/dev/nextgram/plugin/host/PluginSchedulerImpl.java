package dev.nextgram.plugin.host;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import dev.nextgram.plugin.v1.Cancellable;
import dev.nextgram.plugin.v1.PluginScheduler;

public final class PluginSchedulerImpl implements PluginScheduler {

    private static final long MIN_PERIOD_MS = 15L * 60L * 1000L;

    private final String pluginId;
    private final ScheduledExecutorService executor;
    private final Handler mainHandler;
    private final AtomicBoolean shutdown = new AtomicBoolean();

    public PluginSchedulerImpl(String pluginId) {
        this.pluginId = pluginId;
        this.executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "ngp-" + pluginId);
            thread.setPriority(Thread.MIN_PRIORITY);
            return thread;
        });
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    @Override
    public void runOnMain(Runnable task) {
        if (shutdown.get()) {
            return;
        }
        mainHandler.post(() -> {
            if (!shutdown.get()) {
                PluginGuard.call(pluginId, "scheduled task", task);
            }
        });
    }

    @Override
    public void runOnBackground(Runnable task) {
        if (shutdown.get()) {
            return;
        }
        executor.execute(() -> {
            if (!shutdown.get()) {
                PluginGuard.call(pluginId, "scheduled task", task);
            }
        });
    }

    @Override
    public Cancellable schedule(Runnable task, long delayMs) {
        if (shutdown.get()) {
            return Cancelled.INSTANCE;
        }
        ScheduledFuture<?> future = executor.schedule(() -> {
            if (!shutdown.get()) {
                PluginGuard.call(pluginId, "scheduled task", task);
            }
        }, Math.max(0, delayMs), TimeUnit.MILLISECONDS);
        return new ScheduledCancellable(future);
    }

    @Override
    public Cancellable schedulePeriodic(Runnable task, long initialDelayMs, long periodMs) {
        if (shutdown.get()) {
            return Cancelled.INSTANCE;
        }
        long safePeriod = Math.max(MIN_PERIOD_MS, periodMs);
        ScheduledFuture<?> future = executor.scheduleAtFixedRate(() -> {
            if (!shutdown.get()) {
                PluginGuard.call(pluginId, "scheduled task", task);
            }
        }, Math.max(0, initialDelayMs), safePeriod, TimeUnit.MILLISECONDS);
        return new ScheduledCancellable(future);
    }

    @Override
    public void cancelAll() {
        shutdown.set(true);
        mainHandler.removeCallbacksAndMessages(null);
        executor.shutdownNow();
    }

    private static final class ScheduledCancellable implements Cancellable {
        private final ScheduledFuture<?> future;

        ScheduledCancellable(ScheduledFuture<?> future) {
            this.future = future;
        }

        @Override
        public void cancel() {
            future.cancel(false);
        }

        @Override
        public boolean isCancelled() {
            return future.isCancelled();
        }
    }

    private enum Cancelled implements Cancellable {
        INSTANCE;

        @Override
        public void cancel() {
        }

        @Override
        public boolean isCancelled() {
            return true;
        }
    }
}
