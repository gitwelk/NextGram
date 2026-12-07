package dev.nextgram.plugin.host;

import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;

import java.io.File;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.nextgram.plugin.ui.PluginMessageSnapshots;
import dev.nextgram.plugin.v1.host.GhostConfig;
import dev.nextgram.plugin.v1.host.GhostMessage;
import dev.nextgram.plugin.v1.snapshots.MessageSnapshot;

public final class GhostRuntime {

    private static final Map<String, GhostStore> STORES = new LinkedHashMap<>();

    private GhostRuntime() {
    }

    public static synchronized void register(GhostStore store) {
        if (store != null) {
            STORES.put(store.pluginId(), store);
        }
    }

    public static synchronized void unregister(GhostStore store) {
        if (store != null) {
            STORES.remove(store.pluginId());
        }
    }

    public static synchronized GhostStore active() {
        for (GhostStore store : STORES.values()) {
            if (store.enabled()) {
                return store;
            }
        }
        return null;
    }

    public static GhostConfig style() {
        GhostStore store = active();
        return store != null ? store.config() : null;
    }

    public static boolean enabled() {
        return active() != null;
    }

    public static List<GhostMessage> range(int account, long dialogId, long minDate, long maxDate) {
        GhostStore store = active();
        return store != null
                ? store.range(account, dialogId, minDate, maxDate)
                : Collections.emptyList();
    }

    public static GhostMessage find(int account, long dialogId, int messageId) {
        GhostStore store = active();
        return store != null ? store.find(account, dialogId, messageId) : null;
    }

    public static void capture(int account, long dialogId, List<Integer> messageIds) {
        GhostStore store = active();
        if (store == null || messageIds == null || messageIds.isEmpty()) {
            return;
        }
        MessagesController controller = MessagesController.getInstance(account);
        for (Integer messageId : messageIds) {
            if (messageId == null) {
                continue;
            }
            MessageObject message = controller.dialogMessagesByIds.get(messageId);
            if (message == null || message.messageOwner == null
                    || !PluginMessageSnapshots.readable(message)) {
                continue;
            }
            long messageDialogId = message.getDialogId();
            if (messageDialogId != dialogId && dialogId != 0) {
                continue;
            }
            MessageSnapshot snapshot = PluginMessageSnapshots.snapshot(account, message);
            if (snapshot == null || snapshot.messageId() == 0) {
                continue;
            }
            Source source = GhostMedia.source(account, message);
            store.capture(
                    account,
                    messageDialogId,
                    snapshot.messageId(),
                    snapshot.date(),
                    snapshot.senderId(),
                    snapshot.senderName(),
                    snapshot.outgoing(),
                    snapshot.kind(),
                    snapshot.text(),
                    snapshot.caption(),
                    source.file,
                    source.name,
                    source.mime,
                    source.size);
        }
    }

    static final class Source {
        final File file;
        final String name;
        final String mime;
        final long size;

        Source(File file, String name, String mime, long size) {
            this.file = file;
            this.name = name;
            this.mime = mime;
            this.size = size;
        }
    }

    private static final class GhostMedia {

        private GhostMedia() {
        }

        static Source source(int account, MessageObject message) {
            File file = localFile(account, message);
            String name = "document";
            String mime = "application/octet-stream";
            org.telegram.tgnet.TLRPC.Document document = message.getDocument();
            if (document != null) {
                if (document.file_name != null && !document.file_name.isEmpty()) {
                    name = document.file_name;
                }
                if (document.mime_type != null && !document.mime_type.isEmpty()) {
                    mime = document.mime_type;
                }
            } else if (message.isPhoto()) {
                name = "photo.jpg";
                mime = "image/jpeg";
            } else if (message.isSticker()) {
                name = "sticker.webp";
                mime = "image/webp";
            } else if (message.isGif()) {
                name = "animation.mp4";
                mime = "video/mp4";
            } else if (message.isVideo()) {
                name = "video.mp4";
                mime = "video/mp4";
            }
            long size = file != null && file.exists() ? file.length() : 0;
            return new Source(file, name, mime, size);
        }

        private static File localFile(int account, MessageObject message) {
            org.telegram.tgnet.TLRPC.Message owner = message.messageOwner;
            if (owner == null) {
                return null;
            }
            File file = null;
            if (owner.attachPath != null && !owner.attachPath.isEmpty()) {
                File attach = new File(owner.attachPath);
                if (attach.isFile() && attach.length() > 0) {
                    return attach;
                }
            }
            org.telegram.tgnet.TLRPC.Document document = message.getDocument();
            if (document != null && document.localPath != null && !document.localPath.isEmpty()) {
                File local = new File(document.localPath);
                if (local.isFile() && local.length() > 0) {
                    return local;
                }
            }
            try {
                file = org.telegram.messenger.FileLoader.getInstance(account)
                        .getPathToMessage(owner, false);
            } catch (RuntimeException ignored) {
            }
            if (file != null && file.isFile() && file.length() > 0) {
                return file;
            }
            if (document != null) {
                try {
                    file = org.telegram.messenger.FileLoader.getInstance(account)
                            .getPathToAttach(document, true);
                } catch (RuntimeException ignored) {
                }
                if (file != null && file.isFile() && file.length() > 0) {
                    return file;
                }
            }
            return thumbnail(account, message);
        }

        private static File thumbnail(int account, MessageObject message) {
            if (message.photoThumbs == null || message.photoThumbs.isEmpty()) {
                return null;
            }
            try {
                org.telegram.tgnet.TLRPC.PhotoSize size =
                        org.telegram.messenger.FileLoader.getClosestPhotoSizeWithSize(
                                message.photoThumbs,
                                org.telegram.messenger.AndroidUtilities.getPhotoSize());
                if (size == null) {
                    return null;
                }
                File file = org.telegram.messenger.FileLoader.getInstance(account)
                        .getPathToAttach(size, true);
                return file != null && file.isFile() && file.length() > 0 ? file : null;
            } catch (RuntimeException ignored) {
                return null;
            }
        }
    }
}
