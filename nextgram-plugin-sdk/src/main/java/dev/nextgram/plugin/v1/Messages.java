package dev.nextgram.plugin.v1;

import java.util.List;

import dev.nextgram.plugin.v1.snapshots.MessageSnapshot;

public interface Messages {

    MessageSnapshot getMessage(int account, long dialogId, int messageId);

    List<MessageSnapshot> getMessages(int account, long dialogId, int limit, int offset);

    List<MessageSnapshot> searchMessages(int account, long dialogId, String query, int limit);
}
