package dev.nextgram.plugin.host;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import dev.nextgram.plugin.v1.OutgoingMessageContext;
import dev.nextgram.plugin.v1.snapshots.MessageEntity;

final class OutgoingMessageContextImpl implements OutgoingMessageContext {

    private final int account;
    private final long dialogId;
    private String text;
    private List<MessageEntity> entities;
    private boolean cancelled;

    OutgoingMessageContextImpl(int account, long dialogId, String text, List<MessageEntity> entities) {
        this.account = account;
        this.dialogId = dialogId;
        this.text = text;
        this.entities = entities != null ? new ArrayList<>(entities) : new ArrayList<>();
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
        return Collections.unmodifiableList(entities);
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
