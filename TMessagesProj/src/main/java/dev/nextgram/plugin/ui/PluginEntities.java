package dev.nextgram.plugin.ui;

import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import dev.nextgram.plugin.v1.snapshots.MessageEntity;

public final class PluginEntities {

    private PluginEntities() {
    }

    public static List<MessageEntity> toSdk(List<TLRPC.MessageEntity> entities) {
        if (entities == null || entities.isEmpty()) {
            return Collections.emptyList();
        }
        List<MessageEntity> result = new ArrayList<>(entities.size());
        for (TLRPC.MessageEntity entity : entities) {
            result.add(new MessageEntity(typeOf(entity), entity.offset, entity.length, entity.url));
        }
        return result;
    }

    public static ArrayList<TLRPC.MessageEntity> toTelegram(List<MessageEntity> entities) {
        ArrayList<TLRPC.MessageEntity> result = new ArrayList<>();
        if (entities == null) {
            return result;
        }
        for (MessageEntity entity : entities) {
            TLRPC.MessageEntity converted = fromSdk(entity);
            if (converted != null) {
                converted.offset = entity.offset();
                converted.length = entity.length();
                result.add(converted);
            }
        }
        return result;
    }

    private static MessageEntity.Type typeOf(TLRPC.MessageEntity entity) {
        if (entity instanceof TLRPC.TL_messageEntityBold) {
            return MessageEntity.Type.BOLD;
        }
        if (entity instanceof TLRPC.TL_messageEntityItalic) {
            return MessageEntity.Type.ITALIC;
        }
        if (entity instanceof TLRPC.TL_messageEntityUnderline) {
            return MessageEntity.Type.UNDERLINE;
        }
        if (entity instanceof TLRPC.TL_messageEntityStrike) {
            return MessageEntity.Type.STRIKETHROUGH;
        }
        if (entity instanceof TLRPC.TL_messageEntitySpoiler) {
            return MessageEntity.Type.SPOILER;
        }
        if (entity instanceof TLRPC.TL_messageEntityCode) {
            return MessageEntity.Type.CODE;
        }
        if (entity instanceof TLRPC.TL_messageEntityPre) {
            return MessageEntity.Type.PRE;
        }
        if (entity instanceof TLRPC.TL_messageEntityBlockquote) {
            return MessageEntity.Type.BLOCKQUOTE;
        }
        if (entity instanceof TLRPC.TL_messageEntityTextUrl) {
            return MessageEntity.Type.TEXT_URL;
        }
        if (entity instanceof TLRPC.TL_messageEntityMentionName) {
            return MessageEntity.Type.MENTION;
        }
        if (entity instanceof TLRPC.TL_messageEntityHashtag) {
            return MessageEntity.Type.HASHTAG;
        }
        if (entity instanceof TLRPC.TL_messageEntityCashtag) {
            return MessageEntity.Type.CASHTAG;
        }
        if (entity instanceof TLRPC.TL_messageEntityBotCommand) {
            return MessageEntity.Type.BOT_COMMAND;
        }
        if (entity instanceof TLRPC.TL_messageEntityUrl) {
            return MessageEntity.Type.URL;
        }
        if (entity instanceof TLRPC.TL_messageEntityEmail) {
            return MessageEntity.Type.EMAIL;
        }
        if (entity instanceof TLRPC.TL_messageEntityPhone) {
            return MessageEntity.Type.PHONE;
        }
        if (entity instanceof TLRPC.TL_messageEntityCustomEmoji) {
            return MessageEntity.Type.CUSTOM_EMOJI;
        }
        return MessageEntity.Type.OTHER;
    }

    private static TLRPC.MessageEntity fromSdk(MessageEntity entity) {
        switch (entity.type()) {
            case BOLD:
                return new TLRPC.TL_messageEntityBold();
            case ITALIC:
                return new TLRPC.TL_messageEntityItalic();
            case UNDERLINE:
                return new TLRPC.TL_messageEntityUnderline();
            case STRIKETHROUGH:
                return new TLRPC.TL_messageEntityStrike();
            case SPOILER:
                return new TLRPC.TL_messageEntitySpoiler();
            case CODE:
                return new TLRPC.TL_messageEntityCode();
            case PRE: {
                TLRPC.TL_messageEntityPre pre = new TLRPC.TL_messageEntityPre();
                pre.language = "";
                return pre;
            }
            case BLOCKQUOTE:
                return new TLRPC.TL_messageEntityBlockquote();
            case TEXT_URL: {
                TLRPC.TL_messageEntityTextUrl textUrl = new TLRPC.TL_messageEntityTextUrl();
                textUrl.url = entity.url();
                return textUrl;
            }
            case MENTION:
                return new TLRPC.TL_messageEntityMention();
            case HASHTAG:
                return new TLRPC.TL_messageEntityHashtag();
            case CASHTAG:
                return new TLRPC.TL_messageEntityCashtag();
            case BOT_COMMAND:
                return new TLRPC.TL_messageEntityBotCommand();
            case URL:
                return new TLRPC.TL_messageEntityUrl();
            case EMAIL:
                return new TLRPC.TL_messageEntityEmail();
            case PHONE:
                return new TLRPC.TL_messageEntityPhone();
            case CUSTOM_EMOJI:
                return null;
            default:
                return new TLRPC.TL_messageEntityUnknown();
        }
    }
}
