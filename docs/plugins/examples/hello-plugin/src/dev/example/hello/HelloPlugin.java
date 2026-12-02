package dev.example.hello;

import dev.nextgram.plugin.v1.AbstractNextGramPlugin;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.ui.IconRef;
import dev.nextgram.plugin.v1.ui.LocalizedText;
import dev.nextgram.plugin.v1.ui.MessageAction;
import dev.nextgram.plugin.v1.ui.SettingsEntry;

public final class HelloPlugin extends AbstractNextGramPlugin {

    @Override
    public void onLoad(PluginContext context) {
        context.contributions().addSettingsEntry(
                SettingsEntry.builder("hello")
                        .title(LocalizedText.of("Hello NextGram"))
                        .subtitle(LocalizedText.of("A minimal plugin"))
                        .icon(IconRef.host("settings"))
                        .screen(HelloSettings::new)
                        .build()
        );

        context.contributions().addMessageAction(
                MessageAction.builder("hello-message")
                        .title(LocalizedText.of("Say hello"))
                        .icon(IconRef.host("msg_info"))
                        .permission(Permissions.MESSAGES_READ)
                        .handler((action, message) ->
                                action.ui().showToast("Hello, " + message.senderName()))
                        .build()
        );
    }
}
