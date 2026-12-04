package dev.nextgram.plugin.script;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;

import dev.nextgram.plugin.host.PluginGuard;

final class ScriptThread {

    static final long STACK_SIZE = 8L * 1024 * 1024;

    private final CountDownLatch ready = new CountDownLatch(1);
    private final Thread thread;
    private final String pluginId;
    private volatile Handler handler;
    private volatile boolean stopped;

    ScriptThread(String name, String pluginId) {
        this.pluginId = pluginId;
        thread = new Thread(null, () -> {
            Looper.prepare();
            handler = new Handler(Looper.myLooper());
            ready.countDown();
            Looper.loop();
        }, name, STACK_SIZE);
        thread.setDaemon(true);
        thread.start();
        try {
            ready.await();
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Script thread was interrupted", error);
        }
    }

    boolean isCurrent() {
        return Thread.currentThread() == thread;
    }

    void post(Runnable task) {
        Handler current = handler;
        if (!stopped && current != null) {
            current.post(() -> PluginGuard.call(pluginId, "script callback", task));
        }
    }

    <T> T sync(ScriptTask<T> task) {
        if (isCurrent()) {
            try {
                return task.run();
            } catch (Exception error) {
                throw new IllegalStateException(error.getMessage(), error);
            }
        }
        Handler current = handler;
        if (stopped || current == null) {
            throw new IllegalStateException("Script thread is stopped");
        }
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        current.post(() -> {
            try {
                result.set(task.run());
            } catch (Throwable error) {
                failure.set(error);
            } finally {
                done.countDown();
            }
        });
        try {
            done.await();
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Script call was interrupted", error);
        }
        Throwable error = failure.get();
        if (error instanceof OutOfMemoryError) {
            throw (OutOfMemoryError) error;
        }
        if (error instanceof RuntimeException) {
            throw (RuntimeException) error;
        }
        if (error != null) {
            throw new IllegalStateException(error.getMessage(), error);
        }
        return result.get();
    }

    void stop() {
        if (stopped) {
            return;
        }
        stopped = true;
        Handler current = handler;
        if (current != null) {
            current.post(() -> {
                Looper looper = Looper.myLooper();
                if (looper != null) {
                    looper.quit();
                }
            });
        }
    }

    interface ScriptTask<T> {
        T run() throws Exception;
    }
}
