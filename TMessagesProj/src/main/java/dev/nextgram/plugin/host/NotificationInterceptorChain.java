package dev.nextgram.plugin.host;

import java.util.ArrayList;
import java.util.List;

import dev.nextgram.plugin.v1.NotificationContext;
import dev.nextgram.plugin.v1.NotificationInterceptor;
import dev.nextgram.plugin.v1.Registration;

public final class NotificationInterceptorChain {

    private static final long PER_INTERCEPTOR_BUDGET_NS = 50_000_000L;
    private static final long TOTAL_BUDGET_NS = 150_000_000L;

    private final List<Entry> interceptors = new ArrayList<>();
    private final FailureSink failures;

    public NotificationInterceptorChain() {
        this(PluginGuard::report);
    }

    NotificationInterceptorChain(FailureSink failures) {
        this.failures = failures;
    }

    public synchronized Registration add(String pluginId, NotificationInterceptor interceptor) {
        Entry entry = new Entry(pluginId, interceptor);
        interceptors.add(entry);
        return new Registration() {
            private volatile boolean open = true;

            @Override
            public void close() {
                synchronized (NotificationInterceptorChain.this) {
                    if (open) {
                        open = false;
                        interceptors.remove(entry);
                    }
                }
            }

            @Override
            public boolean isActive() {
                return open;
            }

            @Override
            public String contributionId() {
                return pluginId;
            }
        };
    }

    public Result run(int account, long dialogId, String title, String text, String channelId) {
        List<Entry> copy;
        synchronized (this) {
            copy = new ArrayList<>(interceptors);
        }
        if (copy.isEmpty()) {
            return new Result(title, text, channelId, false);
        }
        Mutable state = new Mutable(title, text, channelId);
        long start = System.nanoTime();
        for (Entry entry : copy) {
            long entryStart = System.nanoTime();
            try {
                entry.interceptor.intercept(new Context(account, dialogId, state));
            } catch (Throwable error) {
                if (error instanceof OutOfMemoryError) {
                    throw (OutOfMemoryError) error;
                }
                failures.report(entry.pluginId, "notification interceptor", error);
                return new Result(title, text, channelId, false);
            }
            long elapsed = System.nanoTime() - entryStart;
            if (elapsed > PER_INTERCEPTOR_BUDGET_NS || System.nanoTime() - start > TOTAL_BUDGET_NS) {
                audit(entry.pluginId, account, dialogId, "timeout");
                failures.report(entry.pluginId, "notification interceptor",
                        new IllegalStateException("E_TIMEOUT: notification interceptor exceeded 50 ms"));
                return new Result(title, text, channelId, false);
            }
            audit(entry.pluginId, account, dialogId, state.cancelled ? "cancelled" : "accepted");
            if (state.cancelled) {
                return new Result(state.title, state.text, state.channelId, true);
            }
        }
        return new Result(state.title, state.text, state.channelId, false);
    }

    private static void audit(String pluginId, int account, long dialogId, String result) {
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime != null) {
            runtime.auditLog().record(pluginId, "interceptor.notification", account, dialogId,
                    0, new int[0], result, System.currentTimeMillis());
        }
    }

    public synchronized void removeAll(String pluginId) {
        interceptors.removeIf(entry -> entry.pluginId.equals(pluginId));
    }

    public synchronized boolean isEmpty() {
        return interceptors.isEmpty();
    }

    interface FailureSink {
        void report(String pluginId, String operation, Throwable error);
    }

    public static final class Result {
        private final String title;
        private final String text;
        private final String channelId;
        private final boolean cancelled;

        Result(String title, String text, String channelId, boolean cancelled) {
            this.title = title;
            this.text = text;
            this.channelId = channelId;
            this.cancelled = cancelled;
        }

        public String title() {
            return title;
        }

        public String text() {
            return text;
        }

        public String channelId() {
            return channelId;
        }

        public boolean cancelled() {
            return cancelled;
        }
    }

    private static final class Mutable {
        String title;
        String text;
        String channelId;
        boolean cancelled;

        Mutable(String title, String text, String channelId) {
            this.title = title;
            this.text = text;
            this.channelId = channelId;
        }
    }

    private static final class Context implements NotificationContext {
        private final int account;
        private final long dialogId;
        private final Mutable state;

        Context(int account, long dialogId, Mutable state) {
            this.account = account;
            this.dialogId = dialogId;
            this.state = state;
        }

        @Override
        public int account() {
            return account;
        }

        @Override
        public long dialogId() {
            return dialogId;
        }

        @Override
        public String title() {
            return state.title;
        }

        @Override
        public String text() {
            return state.text;
        }

        @Override
        public String channelId() {
            return state.channelId;
        }

        @Override
        public void setTitle(String title) {
            state.title = title != null ? title : "";
        }

        @Override
        public void setText(String text) {
            state.text = text != null ? text : "";
        }

        @Override
        public void setChannelId(String channelId) {
            state.channelId = channelId;
        }

        @Override
        public void cancel() {
            state.cancelled = true;
        }

        @Override
        public boolean isCancelled() {
            return state.cancelled;
        }
    }

    private static final class Entry {
        final String pluginId;
        final NotificationInterceptor interceptor;

        Entry(String pluginId, NotificationInterceptor interceptor) {
            this.pluginId = pluginId;
            this.interceptor = interceptor;
        }
    }
}
