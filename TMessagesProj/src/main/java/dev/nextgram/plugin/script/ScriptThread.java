package dev.nextgram.plugin.script;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import dev.nextgram.plugin.host.PluginGuard;

final class ScriptThread {

    static final long STACK_SIZE = 8L * 1024 * 1024;
    static final long DEFAULT_TIMEOUT_MS = 10_000L;
    static final int MAX_PENDING_TASKS = 1_000;

    private final CountDownLatch ready = new CountDownLatch(1);
    private final Thread thread;
    private final String pluginId;
    private final AtomicInteger pending = new AtomicInteger();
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
        if (stopped || current == null) {
            return;
        }
        if (pending.incrementAndGet() > MAX_PENDING_TASKS) {
            pending.decrementAndGet();
            Log.w("ngp/" + pluginId, "Script callback queue is full; dropping a task");
            return;
        }
        boolean posted = current.post(() -> {
            try {
                PluginGuard.call(pluginId, "script callback", task);
            } finally {
                pending.decrementAndGet();
            }
        });
        if (!posted) {
            pending.decrementAndGet();
            Log.w("ngp/" + pluginId, "Script thread rejected a callback");
        }
    }

    <T> T sync(ScriptTask<T> task) {
        return sync(task, DEFAULT_TIMEOUT_MS);
    }

    <T> T sync(ScriptTask<T> task, long timeoutMs) {
        if (isCurrent()) {
            try {
                return task.run();
            } catch (Exception error) {
                throw new IllegalStateException(error.getMessage(), error);
            }
        }
        if (timeoutMs <= 0) {
            throw new IllegalArgumentException("Script call timeout must be positive");
        }
        Handler current = handler;
        if (stopped || current == null) {
            throw new IllegalStateException("Script thread is stopped");
        }
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        boolean posted = current.post(() -> {
            try {
                result.set(task.run());
            } catch (Throwable error) {
                failure.set(error);
            } finally {
                done.countDown();
            }
        });
        if (!posted) {
            throw new IllegalStateException("Script thread rejected the call");
        }
        awaitDone(done, timeoutMs);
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

    static void awaitDone(CountDownLatch done, long timeoutMs) {
        try {
            if (!done.await(timeoutMs, TimeUnit.MILLISECONDS)) {
                throw new IllegalStateException("Script call timed out after " + timeoutMs + " ms");
            }
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Script call was interrupted", error);
        }
    }

    void stop() {
        if (stopped) {
            return;
        }
        stopped = true;
        Handler current = handler;
        if (current != null) {
            boolean posted = current.post(() -> {
                Looper looper = Looper.myLooper();
                if (looper != null) {
                    looper.quit();
                }
            });
            if (!posted) {
                Log.w("ngp/" + pluginId, "Script thread rejected the quit message");
            }
        }
    }

    interface ScriptTask<T> {
        T run() throws Exception;
    }
}
