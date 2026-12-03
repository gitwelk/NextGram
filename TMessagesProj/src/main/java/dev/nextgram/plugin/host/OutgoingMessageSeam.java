package dev.nextgram.plugin.host;

import java.util.ArrayList;
import java.util.List;

import dev.nextgram.plugin.v1.snapshots.MessageEntity;

public final class OutgoingMessageSeam {

    private OutgoingMessageSeam() {
    }

    public static boolean isEmpty() {
        PluginRuntime runtime = PluginRuntime.peek();
        return runtime == null || runtime.interceptors().isEmpty();
    }

    public static Result apply(int account, long dialogId, String text, List<MessageEntity> entities) {
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null || runtime.interceptors().isEmpty()) {
            return null;
        }
        OutgoingMessageContextImpl context = new OutgoingMessageContextImpl(account, dialogId, text, entities);
        runtime.interceptors().run(context);
        if (context.isCancelled()) {
            return Result.cancelledResult();
        }
        return new Result(context.text(), new ArrayList<>(context.entities()));
    }

    public static final class Result {

        private final boolean cancelled;
        private final String text;
        private final List<MessageEntity> entities;

        private Result(boolean cancelled, String text, List<MessageEntity> entities) {
            this.cancelled = cancelled;
            this.text = text;
            this.entities = entities;
        }

        private Result(String text, List<MessageEntity> entities) {
            this(false, text, entities);
        }

        static Result cancelledResult() {
            return new Result(true, null, null);
        }

        public boolean cancelled() {
            return cancelled;
        }

        public String text() {
            return text;
        }

        public List<MessageEntity> entities() {
            return entities;
        }
    }
}
