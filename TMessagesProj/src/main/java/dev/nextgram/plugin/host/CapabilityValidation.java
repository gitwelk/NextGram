package dev.nextgram.plugin.host;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.v1.capabilities.ActionType;
import dev.nextgram.plugin.v1.capabilities.DeleteMode;
import dev.nextgram.plugin.v1.capabilities.MediaSource;
import dev.nextgram.plugin.v1.capabilities.Origin;
import dev.nextgram.plugin.v1.snapshots.MessageEntity;

public final class CapabilityValidation {

    public static final String E_INVALID_ARGUMENT = "E_INVALID_ARGUMENT";
    public static final String E_TELEGRAM = "E_TELEGRAM";
    public static final String E_PERMISSION = "E_PERMISSION";
    public static final String E_RATE_LIMITED = "E_RATE_LIMITED";
    public static final String E_CONFIRMATION_REQUIRED = "E_CONFIRMATION_REQUIRED";

    public static final int TEXT_MAX = 4096;
    public static final int CAPTION_MAX = 1024;
    public static final int TITLE_MAX = 128;
    public static final int ABOUT_MAX = 255;
    public static final int MESSAGE_IDS_MAX = 100;
    public static final int USER_IDS_MAX = 200;
    public static final int MEMBERS_MAX = 200;
    public static final int ENTITIES_MAX = 100;

    private static final long SECRET_DIALOG_MASK = 0x4000000000000000L;
    private static final long FOLDER_DIALOG_MASK = 0x2000000000000000L;
    private static final long SIGN_MASK = 0x8000000000000000L;

    private static final Set<String> DESTRUCTIVE_ADMIN_ACTIONS = Set.of(
            "delete_for_all",
            "ban_member",
            "kick_member",
            "restrict_member",
            "promote_member",
            "demote_member",
            "set_title",
            "set_description",
            "set_photo",
            "set_slow_mode",
            "revoke_invite_link",
            "clear_history",
            "delete_chat"
    );

    private CapabilityValidation() {
    }

    public static <T> CompletableFuture<T> failed(String code, String detail) {
        return CompletableFuture.failedFuture(error(code, detail));
    }

    public static <T> CompletableFuture<T> rejected(String fullError) {
        return CompletableFuture.failedFuture(new IllegalStateException(fullError));
    }

    public static String resultCode(String fullError) {
        if (fullError == null) {
            return "ok";
        }
        int separator = fullError.indexOf(':');
        return separator > 0 ? fullError.substring(0, separator) : fullError;
    }

    public static RuntimeException error(String code, String detail) {
        return new IllegalStateException(code + ": " + detail);
    }

    public static boolean validText(String text) {
        return textError(text) == null;
    }

    public static String textError(String text) {
        int length = text != null ? text.length() : 0;
        if (length < 1 || length > TEXT_MAX) {
            return E_INVALID_ARGUMENT + ": text length must be 1.." + TEXT_MAX;
        }
        return null;
    }

    public static String editTextError(String text) {
        int length = text != null ? text.length() : 0;
        if (length > TEXT_MAX) {
            return E_INVALID_ARGUMENT + ": text length must be 0.." + TEXT_MAX;
        }
        return null;
    }

    public static boolean validCaption(String caption) {
        return captionError(caption) == null;
    }

    public static String captionError(String caption) {
        int length = caption != null ? caption.length() : 0;
        if (length > CAPTION_MAX) {
            return E_INVALID_ARGUMENT + ": caption length must be 0.." + CAPTION_MAX;
        }
        return null;
    }

    public static String entitiesError(String text, List<MessageEntity> entities) {
        if (entities == null || entities.isEmpty()) {
            return null;
        }
        if (entities.size() > ENTITIES_MAX) {
            return E_INVALID_ARGUMENT + ": no more than " + ENTITIES_MAX + " entities are allowed";
        }
        int textLength = text != null ? text.length() : 0;
        MessageEntity[] sorted = entities.toArray(new MessageEntity[0]);
        for (MessageEntity entity : sorted) {
            if (entity == null) {
                return E_INVALID_ARGUMENT + ": entity must not be null";
            }
            if (entity.offset() < 0 || entity.length() <= 0) {
                return E_INVALID_ARGUMENT + ": entity range is invalid";
            }
            if (entity.offset() + entity.length() > textLength) {
                return E_INVALID_ARGUMENT + ": entity exceeds text length";
            }
        }
        Arrays.sort(sorted, Comparator.comparingInt(MessageEntity::offset));
        int previousEnd = 0;
        for (MessageEntity entity : sorted) {
            if (entity.offset() < previousEnd) {
                return E_INVALID_ARGUMENT + ": entity ranges overlap";
            }
            previousEnd = entity.offset() + entity.length();
        }
        return null;
    }

    public static String dialogIdError(long dialogId) {
        if (dialogId == 0) {
            return E_INVALID_ARGUMENT + ": dialog id must not be zero";
        }
        boolean secret = (dialogId & SECRET_DIALOG_MASK) != 0 && (dialogId & SIGN_MASK) == 0;
        boolean folder = (dialogId & FOLDER_DIALOG_MASK) != 0 && (dialogId & SIGN_MASK) == 0;
        if (secret || folder) {
            return E_INVALID_ARGUMENT + ": secret and folder dialogs are not supported";
        }
        return null;
    }

    public static String chatDialogIdError(long dialogId) {
        String dialogError = dialogIdError(dialogId);
        if (dialogError != null) {
            return dialogError;
        }
        if (dialogId > 0) {
            return E_INVALID_ARGUMENT + ": chat admin actions require a group or channel";
        }
        return null;
    }

    public static String accountError(int account) {
        if (account < 0) {
            return E_INVALID_ARGUMENT + ": account must not be negative";
        }
        return null;
    }

    public static String messageIdsError(int[] messageIds) {
        if (messageIds == null || messageIds.length == 0) {
            return E_INVALID_ARGUMENT + ": at least one message id is required";
        }
        if (messageIds.length > MESSAGE_IDS_MAX) {
            return E_INVALID_ARGUMENT + ": no more than " + MESSAGE_IDS_MAX + " message ids are allowed";
        }
        int[] sorted = messageIds.clone();
        Arrays.sort(sorted);
        for (int index = 0; index < sorted.length; index++) {
            if (sorted[index] <= 0) {
                return E_INVALID_ARGUMENT + ": message id must be positive";
            }
            if (index > 0 && sorted[index] == sorted[index - 1]) {
                return E_INVALID_ARGUMENT + ": message ids must be unique";
            }
        }
        return null;
    }

    public static String userIdsError(long[] userIds) {
        if (userIds == null) {
            return null;
        }
        if (userIds.length > USER_IDS_MAX) {
            return E_INVALID_ARGUMENT + ": no more than " + USER_IDS_MAX + " user ids are allowed";
        }
        for (long userId : userIds) {
            if (userId <= 0) {
                return E_INVALID_ARGUMENT + ": user id must be positive";
            }
        }
        return null;
    }

    public static String titleError(String title) {
        int length = title != null ? title.length() : 0;
        if (length < 1 || length > TITLE_MAX) {
            return E_INVALID_ARGUMENT + ": title length must be 1.." + TITLE_MAX;
        }
        return null;
    }

    public static String aboutError(String about) {
        int length = about != null ? about.length() : 0;
        if (length > ABOUT_MAX) {
            return E_INVALID_ARGUMENT + ": about length must be 0.." + ABOUT_MAX;
        }
        return null;
    }

    public static int memberLimit(int limit) {
        if (limit <= 0) {
            return 0;
        }
        return Math.min(limit, MEMBERS_MAX);
    }

    public static int scheduleDate(long scheduleDate) {
        if (scheduleDate <= 0) {
            return 0;
        }
        return (int) Math.min(Integer.MAX_VALUE, scheduleDate);
    }

    public static String topicIdError(int topicId) {
        if (topicId < 0) {
            return E_INVALID_ARGUMENT + ": topic id must not be negative";
        }
        return null;
    }

    public static boolean requiresAutomation(Origin origin) {
        return origin == Origin.EVENT || origin == Origin.SCHEDULE;
    }

    public static String deleteModeError(DeleteMode mode, boolean canDeleteForAll) {
        if (mode == null) {
            return E_INVALID_ARGUMENT + ": delete mode is required";
        }
        if (mode == DeleteMode.FOR_ALL && !canDeleteForAll) {
            return E_PERMISSION + ": deleting messages for all requires chat admin rights";
        }
        return null;
    }

    public static boolean isDestructive(ActionType type) {
        return type == ActionType.DELETE || type == ActionType.DELETE_FOR_ALL;
    }

    public static boolean isDestructiveAdmin(String action) {
        return action != null && DESTRUCTIVE_ADMIN_ACTIONS.contains(action);
    }

    public static String mediaSourceError(MediaSource source) {
        if (source == null) {
            return E_INVALID_ARGUMENT + ": media source is required";
        }
        switch (source.kind()) {
            case ASSET:
                return source.assetPath() == null || source.assetPath().isEmpty()
                        ? E_INVALID_ARGUMENT + ": asset path is required"
                        : null;
            case FILE:
                return source.contentUri() == null || source.contentUri().isEmpty()
                        ? E_INVALID_ARGUMENT + ": content uri is required"
                        : null;
            case BYTES:
                return source.bytes().length == 0
                        ? E_INVALID_ARGUMENT + ": media bytes are empty"
                        : null;
            default:
                return E_INVALID_ARGUMENT + ": unsupported media source";
        }
    }

    public static String mediaFileName(MediaSource source) {
        String fileName = source.fileName();
        if (fileName != null && !fileName.isEmpty()) {
            String sanitized = fileName.replaceAll("[^A-Za-z0-9._-]", "_");
            if (!sanitized.isEmpty()) {
                return sanitized;
            }
        }
        String mimeType = source.mimeType();
        if (mimeType != null) {
            switch (mimeType) {
                case "image/jpeg":
                    return "upload.jpg";
                case "image/png":
                    return "upload.png";
                case "image/webp":
                    return "upload.webp";
                case "video/mp4":
                    return "upload.mp4";
                case "audio/ogg":
                    return "upload.ogg";
                case "audio/mpeg":
                    return "upload.mp3";
                default:
                    break;
            }
        }
        return "upload.bin";
    }
}
