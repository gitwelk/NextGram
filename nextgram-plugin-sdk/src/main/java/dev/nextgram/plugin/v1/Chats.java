package dev.nextgram.plugin.v1;

import java.util.List;

import dev.nextgram.plugin.v1.snapshots.DialogSnapshot;

public interface Chats {

    DialogSnapshot getDialog(int account, long dialogId);

    List<DialogSnapshot> getDialogs(int account, int limit);
}
