package dev.nextgram.builtin.messageinfo;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;

import java.text.DateFormat;
import java.util.Date;

import dev.nextgram.plugin.v1.AbstractNextGramPlugin;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.snapshots.DialogSnapshot;
import dev.nextgram.plugin.v1.snapshots.MessageKind;
import dev.nextgram.plugin.v1.snapshots.MessageSnapshot;
import dev.nextgram.plugin.v1.ui.DialogSpec;
import dev.nextgram.plugin.v1.ui.IconRef;
import dev.nextgram.plugin.v1.ui.LocalizedText;
import dev.nextgram.plugin.v1.ui.MessageAction;
import dev.nextgram.plugin.v1.ui.MessageActionContext;

public final class MessageInfoPlugin extends AbstractNextGramPlugin {

    @Override
    public void onLoad(PluginContext context) {
        context.contributions().addMessageAction(
                MessageAction.builder("message-info")
                        .title(LocalizedText.of(LocaleController.getString(R.string.NextGramMessageInfoAction)))
                        .icon(IconRef.host("msg_help"))
                        .permission(Permissions.MESSAGES_READ)
                        .handler(MessageInfoPlugin::show)
                        .build()
        );
    }

    private static void show(MessageActionContext action, MessageSnapshot message) {
        String info = describe(action, message);
        action.ui().showDialog(
                DialogSpec.builder()
                        .title(LocaleController.getString(R.string.NextGramMessageInfoTitle))
                        .message(info)
                        .positive(
                                LocaleController.getString(R.string.NextGramMessageInfoCopy),
                                () -> action.ui().copyToClipboard(info))
                        .negative(LocaleController.getString(R.string.NextGramMessageInfoClose), null)
                        .build()
        );
    }

    private static String describe(MessageActionContext action, MessageSnapshot message) {
        StringBuilder text = new StringBuilder();
        append(text, R.string.NextGramMessageInfoChat, chat(action, message));
        append(text, R.string.NextGramMessageInfoMessageId, String.valueOf(message.messageId()));
        append(text, R.string.NextGramMessageInfoSender, sender(message));
        append(text, R.string.NextGramMessageInfoDate, date(message.date()));
        append(text, R.string.NextGramMessageInfoType, type(message.kind()));
        append(text, R.string.NextGramMessageInfoOutgoing, LocaleController.getString(
                message.outgoing() ? R.string.NextGramMessageInfoYes : R.string.NextGramMessageInfoNo));
        return text.toString().trim();
    }

    private static void append(StringBuilder text, int label, String value) {
        text.append(LocaleController.getString(label)).append(": ").append(value).append('\n');
    }

    private static String chat(MessageActionContext action, MessageSnapshot message) {
        DialogSnapshot dialog = action.plugin().chats().getDialog(message.account(), message.dialogId());
        if (dialog == null) {
            return String.valueOf(message.dialogId());
        }
        return dialog.title() + " · " + chatType(dialog) + " · " + dialog.dialogId();
    }

    private static String chatType(DialogSnapshot dialog) {
        if (dialog.secret()) {
            return LocaleController.getString(R.string.NextGramMessageInfoChatSecret);
        }
        if (dialog.channel()) {
            return LocaleController.getString(R.string.NextGramMessageInfoChatChannel);
        }
        if (dialog.group()) {
            return LocaleController.getString(R.string.NextGramMessageInfoChatGroup);
        }
        return LocaleController.getString(R.string.NextGramMessageInfoChatPrivate);
    }

    private static String sender(MessageSnapshot message) {
        String name = message.senderName();
        if (name != null && !name.isEmpty()) {
            return name + " · " + message.senderId();
        }
        if (message.senderId() != 0) {
            return String.valueOf(message.senderId());
        }
        return LocaleController.getString(R.string.NextGramMessageInfoUnknown);
    }

    private static String date(long seconds) {
        DateFormat format = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.MEDIUM);
        return format.format(new Date(seconds * 1000L));
    }

    private static String type(MessageKind kind) {
        switch (kind) {
            case TEXT: return LocaleController.getString(R.string.NextGramMessageInfoTypeText);
            case PHOTO: return LocaleController.getString(R.string.NextGramMessageInfoTypePhoto);
            case VIDEO: return LocaleController.getString(R.string.NextGramMessageInfoTypeVideo);
            case FILE: return LocaleController.getString(R.string.NextGramMessageInfoTypeFile);
            case VOICE: return LocaleController.getString(R.string.NextGramMessageInfoTypeVoice);
            case STICKER: return LocaleController.getString(R.string.NextGramMessageInfoTypeSticker);
            case GIF: return LocaleController.getString(R.string.NextGramMessageInfoTypeGif);
            case LOCATION: return LocaleController.getString(R.string.NextGramMessageInfoTypeLocation);
            case CONTACT: return LocaleController.getString(R.string.NextGramMessageInfoTypeContact);
            case POLL: return LocaleController.getString(R.string.NextGramMessageInfoTypePoll);
            case SERVICE: return LocaleController.getString(R.string.NextGramMessageInfoTypeService);
            default: return LocaleController.getString(R.string.NextGramMessageInfoTypeOther);
        }
    }
}
