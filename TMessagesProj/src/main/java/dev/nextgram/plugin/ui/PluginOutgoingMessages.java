package dev.nextgram.plugin.ui;

import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;
import java.util.List;

import dev.nextgram.plugin.host.OutgoingMessageSeam;

public final class PluginOutgoingMessages {

    private PluginOutgoingMessages() {
    }

    public static Result apply(int account, long dialogId, String text, List<TLRPC.MessageEntity> entities) {
        if (OutgoingMessageSeam.isEmpty()) {
            return null;
        }
        OutgoingMessageSeam.Result result = OutgoingMessageSeam.apply(
                account, dialogId, text, PluginEntities.toSdk(entities));
        if (result == null) {
            return null;
        }
        if (result.cancelled()) {
            return Result.cancelledResult();
        }
        return Result.modified(result.text(), PluginEntities.toTelegram(result.entities()));
    }

    public static final class Result {

        private final boolean cancelled;
        private final String text;
        private final ArrayList<TLRPC.MessageEntity> entities;

        private Result(boolean cancelled, String text, ArrayList<TLRPC.MessageEntity> entities) {
            this.cancelled = cancelled;
            this.text = text;
            this.entities = entities;
        }

        static Result cancelledResult() {
            return new Result(true, null, null);
        }

        static Result modified(String text, ArrayList<TLRPC.MessageEntity> entities) {
            return new Result(false, text, entities);
        }

        public boolean cancelled() {
            return cancelled;
        }

        public String text() {
            return text;
        }

        public ArrayList<TLRPC.MessageEntity> entities() {
            return entities;
        }
    }
}
