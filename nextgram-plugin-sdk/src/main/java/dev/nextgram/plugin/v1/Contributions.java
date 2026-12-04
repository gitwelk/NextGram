package dev.nextgram.plugin.v1;

import dev.nextgram.plugin.v1.ui.ChatToolbarAction;
import dev.nextgram.plugin.v1.ui.MessageAction;
import dev.nextgram.plugin.v1.ui.SettingsEntry;
import dev.nextgram.plugin.v1.ui.menu.MessageMenuProvider;

public interface Contributions {

    Registration addSettingsEntry(SettingsEntry entry);

    Registration addMessageAction(MessageAction action);

    Registration addChatToolbarAction(ChatToolbarAction action);

    Registration addMessageMenuProvider(MessageMenuProvider provider);
}
