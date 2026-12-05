package dev.nextgram.plugin.host;

import java.util.ArrayList;
import java.util.List;

import dev.nextgram.plugin.v1.OutgoingMessageContext;
import dev.nextgram.plugin.v1.OutgoingMessageInterceptor;
import dev.nextgram.plugin.v1.Registration;
import dev.nextgram.plugin.v1.snapshots.MessageEntity;

public final class PluginInterceptorChain {

    private static final long PER_INTERCEPTOR_BUDGET_NS = 50_000_000L;
    private static final long TOTAL_BUDGET_NS = 150_000_000L;

    private final List<Entry> interceptors = new ArrayList<>();
    private final FailureSink failures;

    public PluginInterceptorChain() {
        this(PluginGuard::report);
    }

    PluginInterceptorChain(FailureSink failures) {
        this.failures = failures;
    }

    public synchronized Registration add(String pluginId, OutgoingMessageInterceptor interceptor) {
        Entry entry = new Entry(pluginId, interceptor);
        interceptors.add(entry);
        return new Registration() {
            private volatile boolean open = true;

            @Override
            public void close() {
                synchronized (PluginInterceptorChain.this) {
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

    public void run(OutgoingMessageContext context) {
        List<Entry> copy;
        synchronized (this) {
            copy = new ArrayList<>(interceptors);
        }
        if (copy.isEmpty()) {
            return;
        }
        long start = System.nanoTime();
        for (Entry entry : copy) {
            Buffered buffered = new Buffered(context);
            long entryStart = System.nanoTime();
            try {
                entry.interceptor.intercept(buffered);
            } catch (Throwable error) {
                if (error instanceof OutOfMemoryError) {
                    throw (OutOfMemoryError) error;
                }
                failures.report(entry.pluginId, "outgoing interceptor", error);
                continue;
            }
            long elapsed = System.nanoTime() - entryStart;
            if (elapsed > PER_INTERCEPTOR_BUDGET_NS || System.nanoTime() - start > TOTAL_BUDGET_NS) {
                failures.report(entry.pluginId, "outgoing interceptor",
                        new IllegalStateException("E_TIMEOUT: outgoing interceptor exceeded 50 ms"));
                return;
            }
            buffered.applyTo(context);
            if (context.isCancelled()) {
                return;
            }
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

    private static final class Entry {
        final String pluginId;
        final OutgoingMessageInterceptor interceptor;

        Entry(String pluginId, OutgoingMessageInterceptor interceptor) {
            this.pluginId = pluginId;
            this.interceptor = interceptor;
        }
    }

    private static final class Buffered implements OutgoingMessageContext {
        private final int account;
        private final long dialogId;
        private String text;
        private List<MessageEntity> entities;
        private boolean cancelled;

        Buffered(OutgoingMessageContext source) {
            this.account = source.account();
            this.dialogId = source.dialogId();
            this.text = source.text();
            this.entities = new ArrayList<>(source.entities());
        }

        void applyTo(OutgoingMessageContext target) {
            target.setText(text);
            target.setEntities(entities);
            if (cancelled) {
                target.cancel();
            }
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
        public String text() {
            return text;
        }

        @Override
        public List<MessageEntity> entities() {
            return entities;
        }

        @Override
        public void setText(String text) {
            this.text = text;
        }

        @Override
        public void setEntities(List<MessageEntity> entities) {
            this.entities = entities != null ? new ArrayList<>(entities) : new ArrayList<>();
        }

        @Override
        public void cancel() {
            cancelled = true;
        }

        @Override
        public boolean isCancelled() {
            return cancelled;
        }
    }
}
