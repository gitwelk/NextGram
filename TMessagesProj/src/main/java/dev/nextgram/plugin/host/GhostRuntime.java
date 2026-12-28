package dev.nextgram.plugin.host;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.tgnet.SerializedData;
import org.telegram.tgnet.TLRPC;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import dev.nextgram.plugin.ui.PluginMessageSnapshots;
import dev.nextgram.plugin.v1.host.GhostConfig;
import dev.nextgram.plugin.v1.host.GhostMessage;
import dev.nextgram.plugin.v1.snapshots.MessageSnapshot;

public final class GhostRuntime {

    public interface Listener {
        void onGhostCaptured(int account, long dialogId, int messageId);
    }

    private static final Map<String, GhostStore> STORES = new LinkedHashMap<>();
    private static final CopyOnWriteArrayList<Listener> LISTENERS = new CopyOnWriteArrayList<>();

    private GhostRuntime() {
    }

    public static void addListener(Listener listener) {
        if (listener != null) {
            LISTENERS.addIfAbsent(listener);
        }
    }

    public static void removeListener(Listener listener) {
        if (listener != null) {
            LISTENERS.remove(listener);
        }
    }

    static void notifyCaptured(int account, long dialogId, int messageId) {
        if (LISTENERS.isEmpty()) {
            return;
        }
        AndroidUtilities.runOnUIThread(() -> {
            for (Listener listener : LISTENERS) {
                listener.onGhostCaptured(account, dialogId, messageId);
            }
        });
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

    public static byte[] rawMessage(int account, long dialogId, int messageId) {
        GhostStore store = active();
        return store != null ? store.rawMessage(account, dialogId, messageId) : null;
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
            MessageObject message = resolveMessage(controller, dialogId, messageId);
            captureMessage(store, account, dialogId, message);
        }
    }

    public static void captureMessage(int account, long dialogId, MessageObject message) {
        GhostStore store = active();
        if (store == null || message == null) {
            return;
        }
        captureMessage(store, account, dialogId, message);
    }

    public static MessageObject resolveMessage(MessagesController controller, long dialogId, int messageId) {
        if (controller == null) {
            return null;
        }
        MessageObject message = controller.dialogMessagesByIds.get(messageId);
        if (message != null && message.messageOwner != null) {
            if (dialogId == 0 || message.getDialogId() == dialogId) {
                return message;
            }
        }
        if (dialogId != 0) {
            ArrayList<MessageObject> list = controller.dialogMessage.get(dialogId);
            if (list != null) {
                for (int i = 0; i < list.size(); i++) {
                    MessageObject candidate = list.get(i);
                    if (candidate != null && candidate.messageOwner != null && candidate.getId() == messageId) {
                        return candidate;
                    }
                }
            }
        }
        return null;
    }

    private static void captureMessage(GhostStore store, int account, long dialogId, MessageObject message) {
        if (message == null || message.messageOwner == null || !PluginMessageSnapshots.readable(message)) {
            return;
        }
        // exclusion of unsent local drafts and failed messages
        if (message.messageOwner.id <= 0 || message.isSending() || message.isSendError()) {
            return;
        }
        long messageDialogId = message.getDialogId();
        if (messageDialogId != dialogId && dialogId != 0) {
            return;
        }
        MessageSnapshot snapshot = PluginMessageSnapshots.snapshot(account, message);
        if (snapshot == null || snapshot.messageId() <= 0) {
            return;
        }
        Source source = GhostMedia.source(account, message);
        byte[] raw = serialize(message.messageOwner);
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
                source.size,
                raw);
    }

    private static byte[] serialize(TLRPC.Message owner) {
        if (owner == null) {
            return null;
        }
        SerializedData data = null;
        try {
            data = new SerializedData();
            owner.serializeToStream(data);
            return data.toByteArray();
        } catch (RuntimeException ignored) {
            return null;
        } finally {
            if (data != null) {
                data.cleanup();
            }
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
            TLRPC.Document document = message.getDocument();
            if (document != null) {
                if (document.file_name != null && !document.file_name.isEmpty()) {
                    name = document.file_name;
                }
                if (document.mime_type != null && !document.mime_type.isEmpty()) {
                    mime = document.mime_type;
                }
                if (message.isRoundVideo()) {
                    if ("document".equals(name)) {
                        name = "round_video.mp4";
                    }
                    if ("application/octet-stream".equals(mime)) {
                        mime = "video/mp4";
                    }
                } else if (message.isVoice()) {
                    if ("document".equals(name)) {
                        name = "voice.ogg";
                    }
                    if ("application/octet-stream".equals(mime)) {
                        mime = "audio/ogg";
                    }
                } else if (message.isSticker()) {
                    if ("document".equals(name)) {
                        if ("application/x-tgsticker".equals(mime)) {
                            name = "sticker.tgs";
                        } else if ("video/webm".equals(mime)) {
                            name = "sticker.webm";
                        } else {
                            name = "sticker.webp";
                        }
                    }
                } else if (message.isGif()) {
                    if ("document".equals(name)) {
                        name = "animation.mp4";
                    }
                    if ("application/octet-stream".equals(mime)) {
                        mime = "video/mp4";
                    }
                } else if (message.isVideo()) {
                    if ("document".equals(name)) {
                        name = "video.mp4";
                    }
                    if ("application/octet-stream".equals(mime)) {
                        mime = "video/mp4";
                    }
                }
            } else if (message.isPhoto()) {
                name = "photo.jpg";
                mime = "image/jpeg";
            } else if (message.isRoundVideo()) {
                name = "round_video.mp4";
                mime = "video/mp4";
            } else if (message.isVoice()) {
                name = "voice.ogg";
                mime = "audio/ogg";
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
            TLRPC.Message owner = message.messageOwner;
            if (owner == null) {
                return null;
            }
            if (owner.attachPath != null && !owner.attachPath.isEmpty()) {
                File attach = new File(owner.attachPath);
                if (attach.isFile() && attach.length() > 0) {
                    return attach;
                }
            }
            TLRPC.Document document = message.getDocument();
            if (document != null && document.localPath != null && !document.localPath.isEmpty()) {
                File local = new File(document.localPath);
                if (local.isFile() && local.length() > 0) {
                    return local;
                }
            }
            FileLoader loader = FileLoader.getInstance(account);
            File file = pathToMessage(loader, owner, false);
            if (file != null) {
                return file;
            }
            file = pathToMessage(loader, owner, true);
            if (file != null) {
                return file;
            }
            if (document != null) {
                file = pathToAttach(loader, document, true);
                if (file != null) {
                    return file;
                }
                file = pathToAttach(loader, document, false);
                if (file != null) {
                    return file;
                }
            }
            return thumbnail(loader, message);
        }

        private static File pathToMessage(FileLoader loader, TLRPC.Message owner, boolean forceCache) {
            try {
                File file = loader.getPathToMessage(owner, forceCache);
                return file != null && file.isFile() && file.length() > 0 ? file : null;
            } catch (RuntimeException ignored) {
                return null;
            }
        }

        private static File pathToAttach(FileLoader loader, org.telegram.tgnet.TLObject attach, boolean forceCache) {
            try {
                File file = loader.getPathToAttach(attach, forceCache);
                return file != null && file.isFile() && file.length() > 0 ? file : null;
            } catch (RuntimeException ignored) {
                return null;
            }
        }

        private static File thumbnail(FileLoader loader, MessageObject message) {
            if (message.photoThumbs == null || message.photoThumbs.isEmpty()) {
                return null;
            }
            try {
                TLRPC.PhotoSize size = FileLoader.getClosestPhotoSizeWithSize(
                        message.photoThumbs, AndroidUtilities.getPhotoSize());
                if (size != null) {
                    File file = pathToAttach(loader, size, true);
                    if (file != null) {
                        return file;
                    }
                    file = pathToAttach(loader, size, false);
                    if (file != null) {
                        return file;
                    }
                }
                File best = null;
                for (int i = message.photoThumbs.size() - 1; i >= 0; i--) {
                    TLRPC.PhotoSize candidate = message.photoThumbs.get(i);
                    File file = pathToAttach(loader, candidate, true);
                    if (file != null && (best == null || file.length() > best.length())) {
                        best = file;
                    }
                }
                return best;
            } catch (RuntimeException ignored) {
                return null;
            }
        }
    }
}
