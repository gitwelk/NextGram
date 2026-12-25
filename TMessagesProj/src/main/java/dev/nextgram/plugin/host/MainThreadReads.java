package dev.nextgram.plugin.host;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public final class MainThreadReads {

    private static final long TIMEOUT_MS = 5000L;
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());

    private MainThreadReads() {
    }

    public static <T> T read(Callable<T> task) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            return call(task);
        }
        FutureTask<T> future = new FutureTask<>(task);
        if (!mainHandler.post(future)) {
            throw new IllegalStateException("Plugin read could not reach the main thread");
        }
        try {
            return future.get(TIMEOUT_MS, TimeUnit.MILLISECONDS);
        } catch (InterruptedException error) {
            future.cancel(true);
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Plugin read interrupted", error);
        } catch (TimeoutException error) {
            future.cancel(true);
            throw new IllegalStateException("Plugin read timed out", error);
        } catch (ExecutionException error) {
            Throwable cause = error.getCause();
            if (cause instanceof RuntimeException) {
                throw (RuntimeException) cause;
            }
            if (cause instanceof Error) {
                throw (Error) cause;
            }
            throw new IllegalStateException("Plugin read failed", cause);
        }
    }

    private static <T> T call(Callable<T> task) {
        try {
            return task.call();
        } catch (RuntimeException error) {
            throw error;
        } catch (Exception error) {
            throw new IllegalStateException("Plugin read failed", error);
        }
    }
}
