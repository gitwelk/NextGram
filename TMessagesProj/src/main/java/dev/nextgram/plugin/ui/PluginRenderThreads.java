package dev.nextgram.plugin.ui;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

final class PluginRenderThreads {

    private static final int THREADS = 4;
    private static final int QUEUE_CAPACITY = 64;
    private static final long KEEP_ALIVE_SECONDS = 30L;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final AtomicInteger SEQUENCE = new AtomicInteger();

    private static final ThreadPoolExecutor EXECUTOR = createExecutor();

    private PluginRenderThreads() {
    }

    static Future<?> submit(Runnable task) throws RejectedExecutionException {
        return EXECUTOR.submit(task);
    }

    static void postMain(Runnable task) {
        if (!MAIN.post(task)) {
            Log.w("ngp/render", "Main thread rejected a plugin render callback");
        }
    }

    private static ThreadPoolExecutor createExecutor() {
        ThreadPoolExecutor executor = new ThreadPoolExecutor(
                THREADS,
                THREADS,
                KEEP_ALIVE_SECONDS,
                TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(QUEUE_CAPACITY),
                runnable -> {
                    Thread thread = new Thread(runnable,
                            "nextgram-render-" + SEQUENCE.incrementAndGet());
                    thread.setDaemon(true);
                    return thread;
                });
        executor.allowCoreThreadTimeOut(true);
        return executor;
    }
}
