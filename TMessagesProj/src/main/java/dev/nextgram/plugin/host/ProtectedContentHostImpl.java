package dev.nextgram.plugin.host;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.ImageLocation;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.ProtectedContentBypass;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.INavigationLayout;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.LaunchActivity;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

import dev.nextgram.plugin.ui.PluginMessageSnapshots;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.capabilities.CopyRequest;
import dev.nextgram.plugin.v1.host.ProtectedContentHost;
import dev.nextgram.plugin.v1.host.SavedMedia;
import dev.nextgram.plugin.v1.snapshots.MessageKind;
import dev.nextgram.plugin.v1.snapshots.MessageSnapshot;

final class ProtectedContentHostImpl implements ProtectedContentHost {

    private static final long MEDIA_TIMEOUT_MS = 10 * 60_000L;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private final Context appContext;
    private final String pluginId;
    private final PluginPermissions permissions;
    private final PluginAuditLog audit;
    private final Object unlockOwner = new Object();

    ProtectedContentHostImpl(
            Context appContext,
            String pluginId,
            PluginPermissions permissions,
            PluginAuditLog audit
    ) {
        this.appContext = appContext.getApplicationContext();
        this.pluginId = pluginId;
        this.permissions = permissions;
        this.audit = audit;
    }

    @Override
    public boolean isProtected(int account, long dialogId) {
        permissions.require(Permissions.PROTECTED_CONTENT);
        if (!available(account, dialogId)) {
            return false;
        }
        return MessagesController.getInstance(account).isPeerNoForwardsRaw(dialogId);
    }

    @Override
    public boolean isProtectedMessage(int account, long dialogId, int messageId) {
        permissions.require(Permissions.PROTECTED_CONTENT);
        MessageObject message = message(account, dialogId, messageId);
        if (message == null || message.messageOwner == null) {
            return false;
        }
        return message.messageOwner.noforwards
                || message.hasRevealedExtendedMedia()
                || MessagesController.getInstance(account).isPeerNoForwardsRaw(dialogId);
    }

    @Override
    public void setUnlockEnabled(boolean enabled) {
        if (enabled) {
            permissions.require(Permissions.PROTECTED_CONTENT);
        }
        ProtectedContentBypass.setUnlocked(unlockOwner, enabled);
    }

    void onPermissionRevoked(String permission) {
        if (Permissions.PROTECTED_CONTENT.equals(permission)) {
            ProtectedContentBypass.clear(unlockOwner);
        }
    }

    void close() {
        ProtectedContentBypass.clear(unlockOwner);
    }

    @Override
    public CompletableFuture<SavedMedia> saveMedia(int account, long dialogId, int messageId) {
        permissions.require(Permissions.PROTECTED_CONTENT);
        permissions.require(Permissions.MESSAGES_READ);
        String error = saveError(account, dialogId, messageId);
        if (error != null) {
            record("save_protected_media", account, dialogId, messageId, CapabilityValidation.E_INVALID_ARGUMENT);
            return CapabilityValidation.failed(CapabilityValidation.E_INVALID_ARGUMENT, error);
        }
        CompletableFuture<SavedMedia> result = new CompletableFuture<>();
        AndroidUtilities.runOnUIThread(() -> downloadAndSave(account, dialogId, messageId, result));
        return result;
    }

    @Override
    public CompletableFuture<List<MessageSnapshot>> copyMessages(CopyRequest request) {
        permissions.require(Permissions.PROTECTED_CONTENT);
        permissions.require(Permissions.MESSAGES_READ);
        permissions.require(Permissions.MESSAGES_SEND);
        String error = copyError(request);
        if (error != null) {
            record("copy_protected_messages", request != null ? request.account() : -1,
                    request != null ? request.toDialogId() : 0, 0,
                    CapabilityValidation.E_INVALID_ARGUMENT);
            return CapabilityValidation.failed(CapabilityValidation.E_INVALID_ARGUMENT, error);
        }
        try {
            List<MessageSnapshot> snapshots = MainThreadReads.read(() -> copy(request));
            record("copy_protected_messages", request.account(), request.toDialogId(), 0, "ok");
            return CompletableFuture.completedFuture(snapshots);
        } catch (RuntimeException failure) {
            record("copy_protected_messages", request.account(), request.toDialogId(), 0,
                    CapabilityValidation.E_TELEGRAM);
            return failedFrom(failure);
        }
    }

    private void downloadAndSave(
            int account,
            long dialogId,
            int messageId,
            CompletableFuture<SavedMedia> result
    ) {
        MessageObject message = message(account, dialogId, messageId);
        if (message == null || !PluginMessageSnapshots.readable(message)) {
            result.completeExceptionally(CapabilityValidation.error(
                    CapabilityValidation.E_INVALID_ARGUMENT, "message was not found"));
            record("save_protected_media", account, dialogId, messageId,
                    CapabilityValidation.E_INVALID_ARGUMENT);
            return;
        }
        Download download = download(message);
        if (download == null) {
            result.completeExceptionally(CapabilityValidation.error(
                    CapabilityValidation.E_INVALID_ARGUMENT, "message has no downloadable media"));
            record("save_protected_media", account, dialogId, messageId,
                    CapabilityValidation.E_INVALID_ARGUMENT);
            return;
        }
        File existing = download.path();
        if (existing != null && existing.isFile()) {
            save(account, dialogId, messageId, download, existing, result);
            return;
        }

        NotificationCenter center = NotificationCenter.getInstance(account);
        NotificationCenter.NotificationCenterDelegate[] observer =
                new NotificationCenter.NotificationCenterDelegate[1];
        AtomicBoolean finished = new AtomicBoolean();
        Runnable timeout = () -> {
            if (!finished.compareAndSet(false, true)) {
                return;
            }
            center.removeObserver(observer[0], NotificationCenter.fileLoaded);
            center.removeObserver(observer[0], NotificationCenter.fileLoadFailed);
            result.completeExceptionally(CapabilityValidation.error(
                    CapabilityValidation.E_TELEGRAM, "media download timed out"));
            record("save_protected_media", account, dialogId, messageId,
                    CapabilityValidation.E_TELEGRAM);
        };
        observer[0] = (id, eventAccount, args) -> {
            if (args == null || args.length == 0 || !(args[0] instanceof String)) {
                return;
            }
            if (!download.fileName.equals(args[0])) {
                return;
            }
            if (!finished.compareAndSet(false, true)) {
                return;
            }
            MAIN.removeCallbacks(timeout);
            center.removeObserver(observer[0], NotificationCenter.fileLoaded);
            center.removeObserver(observer[0], NotificationCenter.fileLoadFailed);
            if (id == NotificationCenter.fileLoaded) {
                File file = download.path();
                if (file != null && file.isFile()) {
                    save(account, dialogId, messageId, download, file, result);
                } else {
                    result.completeExceptionally(CapabilityValidation.error(
                            CapabilityValidation.E_TELEGRAM, "media file is unavailable"));
                    record("save_protected_media", account, dialogId, messageId,
                            CapabilityValidation.E_TELEGRAM);
                }
            } else {
                result.completeExceptionally(CapabilityValidation.error(
                        CapabilityValidation.E_TELEGRAM, "media download failed"));
                record("save_protected_media", account, dialogId, messageId,
                        CapabilityValidation.E_TELEGRAM);
            }
        };
        center.addObserver(observer[0], NotificationCenter.fileLoaded);
        center.addObserver(observer[0], NotificationCenter.fileLoadFailed);
        MAIN.postDelayed(timeout, MEDIA_TIMEOUT_MS);
        try {
            download.start();
        } catch (RuntimeException failure) {
            finished.set(true);
            MAIN.removeCallbacks(timeout);
            center.removeObserver(observer[0], NotificationCenter.fileLoaded);
            center.removeObserver(observer[0], NotificationCenter.fileLoadFailed);
            result.completeExceptionally(CapabilityValidation.error(
                    CapabilityValidation.E_TELEGRAM, "media download could not start"));
            record("save_protected_media", account, dialogId, messageId,
                    CapabilityValidation.E_TELEGRAM);
        }
    }

    private void save(
            int account,
            long dialogId,
            int messageId,
            Download download,
            File file,
            CompletableFuture<SavedMedia> result
    ) {
        Context context = activityContext();
        int type = download.saveType;
        if (context == null) {
            type = 0;
        }
        String name = download.name != null ? download.name : file.getName();
        String mime = download.mime != null ? download.mime : "application/octet-stream";
        long size = file.length();
        Runnable timeout = () -> {
            if (result.completeExceptionally(CapabilityValidation.error(
                    CapabilityValidation.E_TELEGRAM, "media save timed out"))) {
                record("save_protected_media", account, dialogId, messageId,
                        CapabilityValidation.E_TELEGRAM);
            }
        };
        MAIN.postDelayed(timeout, MEDIA_TIMEOUT_MS);
        MediaController.saveFile(
                file.getAbsolutePath(),
                context != null ? context : appContext,
                type,
                name,
                mime,
                uri -> {
                    MAIN.removeCallbacks(timeout);
                    completeSave(dialogId, messageId, account, download, uri, name, mime, size, result);
                },
                false);
    }

    private void completeSave(
            long dialogId,
            int messageId,
            int account,
            Download download,
            Uri uri,
            String name,
            String mime,
            long size,
            CompletableFuture<SavedMedia> result
    ) {
        if (uri == null) {
            if (result.completeExceptionally(CapabilityValidation.error(
                    CapabilityValidation.E_TELEGRAM, "media could not be saved"))) {
                record("save_protected_media", account, dialogId, messageId,
                        CapabilityValidation.E_TELEGRAM);
            }
            return;
        }
        if (result.complete(new SavedMedia(uri.toString(), name, mime, size, download.kind))) {
            record("save_protected_media", account, dialogId, messageId, "ok");
        }
    }

    private List<MessageSnapshot> copy(CopyRequest request) {
        List<MessageObject> messages = new ArrayList<>(request.messageIds().length);
        for (int messageId : request.messageIds()) {
            MessageObject message = message(request.account(), request.fromDialogId(), messageId);
            if (message == null || !PluginMessageSnapshots.readable(message)) {
                throw CapabilityValidation.error(
                        CapabilityValidation.E_INVALID_ARGUMENT, "message was not found: " + messageId);
            }
            if (!copyable(message)) {
                throw CapabilityValidation.error(
                        CapabilityValidation.E_INVALID_ARGUMENT,
                        "message media cannot be copied: " + messageId);
            }
            messages.add(message);
        }
        ArrayList<MessageObject> copyBatch = new ArrayList<>(messages);
        SendMessagesHelper.getInstance(request.account())
                .copyProtectedMessages(copyBatch, request.toDialogId(), !request.silent());
        List<MessageSnapshot> result = new ArrayList<>(messages.size());
        long selfId = UserConfig.getInstance(request.account()).getClientUserId();
        String selfName = UserObject.getUserName(
                MessagesController.getInstance(request.account()).getUser(selfId));
        for (MessageObject message : messages) {
            MessageSnapshot source = PluginMessageSnapshots.snapshot(request.account(), message);
            if (source == null) {
                continue;
            }
            result.add(new MessageSnapshot(
                    request.account(),
                    request.toDialogId(),
                    0,
                    source.date(),
                    selfId,
                    selfName,
                    true,
                    source.kind(),
                    source.text(),
                    source.caption(),
                    source.entities(),
                    false,
                    0));
        }
        return result;
    }

    private static boolean copyable(MessageObject message) {
        TLRPC.MessageMedia media = MessageObject.getMedia(message.messageOwner);
        if (media instanceof TLRPC.TL_messageMediaPhoto) {
            return media.photo instanceof TLRPC.TL_photo;
        }
        if (media instanceof TLRPC.TL_messageMediaDocument) {
            return media.document instanceof TLRPC.TL_document;
        }
        if (media instanceof TLRPC.TL_messageMediaGeo
                || media instanceof TLRPC.TL_messageMediaGeoLive
                || media instanceof TLRPC.TL_messageMediaVenue) {
            return true;
        }
        if (media == null
                || media instanceof TLRPC.TL_messageMediaEmpty
                || media instanceof TLRPC.TL_messageMediaWebPage) {
            return message.messageOwner.message != null && !message.messageOwner.message.isEmpty();
        }
        return false;
    }

    private static Download download(MessageObject message) {
        TLRPC.MessageMedia media = MessageObject.getMedia(message.messageOwner);
        if (media == null) {
            return null;
        }
        FileLoader loader = FileLoader.getInstance(message.currentAccount);
        if (message.messageOwner.attachPath != null) {
            File attached = new File(message.messageOwner.attachPath);
            if (attached.isFile()) {
                return new Download(
                        attached.getName(),
                        () -> attached,
                        () -> { },
                        media.document != null ? FileLoader.getDocumentFileName(media.document) : null,
                        attachmentMime(media),
                        attachmentType(message, media),
                        attachmentKind(message, media));
            }
        }
        if (media instanceof TLRPC.TL_messageMediaPhoto && media.photo != null) {
            TLRPC.PhotoSize size = FileLoader.getClosestPhotoSizeWithSize(
                    media.photo.sizes, AndroidUtilities.getPhotoSize(true), false, null, true);
            if (size == null) {
                return null;
            }
            String fileName = FileLoader.getAttachFileName(size);
            if (fileName.isEmpty()) {
                return null;
            }
            ImageLocation location = ImageLocation.getForPhoto(size, media.photo);
            return new Download(
                    fileName,
                    () -> loader.getPathToAttach(size, null, false, true),
                    () -> loader.loadFile(location, message, "jpg", FileLoader.PRIORITY_NORMAL, 0),
                    null,
                    "image/jpeg",
                    0,
                    MessageKind.PHOTO);
        }
        if (media instanceof TLRPC.TL_messageMediaDocument && media.document != null) {
            TLRPC.Document document = media.document;
            String fileName = FileLoader.getAttachFileName(document);
            if (fileName.isEmpty()) {
                return null;
            }
            return new Download(
                    fileName,
                    () -> loader.getPathToAttach(document, null, false, true),
                    () -> loader.loadFile(document, message, FileLoader.PRIORITY_NORMAL, 0),
                    FileLoader.getDocumentFileName(document),
                    document.mime_type,
                    attachmentType(message, media),
                    attachmentKind(message, media));
        }
        return null;
    }

    private static String attachmentMime(TLRPC.MessageMedia media) {
        if (media.document != null) {
            return media.document.mime_type;
        }
        return "image/jpeg";
    }

    private static int attachmentType(MessageObject message, TLRPC.MessageMedia media) {
        if (media.photo != null && media.document == null) {
            return 0;
        }
        if (message.isVideo() || message.isGif()) {
            return 1;
        }
        return 2;
    }

    private static MessageKind attachmentKind(MessageObject message, TLRPC.MessageMedia media) {
        if (media.photo != null && media.document == null) {
            return MessageKind.PHOTO;
        }
        if (message.isVideo()) {
            return MessageKind.VIDEO;
        }
        if (message.isGif()) {
            return MessageKind.GIF;
        }
        if (message.isVoice()) {
            return MessageKind.VOICE;
        }
        if (message.isSticker()) {
            return MessageKind.STICKER;
        }
        return MessageKind.FILE;
    }

    private static String saveError(int account, long dialogId, int messageId) {
        String error = CapabilityValidation.accountError(account);
        if (error == null) {
            error = CapabilityValidation.dialogIdError(dialogId);
        }
        if (error == null && messageId <= 0) {
            error = CapabilityValidation.E_INVALID_ARGUMENT + ": message id must be positive";
        }
        return error;
    }

    private static String copyError(CopyRequest request) {
        if (request == null) {
            return "request is required";
        }
        String error = CapabilityValidation.accountError(request.account());
        if (error == null) {
            error = CapabilityValidation.dialogIdError(request.fromDialogId());
        }
        if (error == null) {
            error = CapabilityValidation.dialogIdError(request.toDialogId());
        }
        if (error == null && request.fromDialogId() == request.toDialogId()) {
            error = CapabilityValidation.E_INVALID_ARGUMENT + ": source and destination dialogs must differ";
        }
        if (error == null) {
            error = CapabilityValidation.messageIdsError(request.messageIds());
        }
        return error;
    }

    private static boolean available(int account, long dialogId) {
        return UserConfig.isValidAccount(account)
                && dialogId != 0
                && !DialogObject.isEncryptedDialog(dialogId)
                && !DialogObject.isFolderDialogId(dialogId);
    }

    private static MessageObject message(int account, long dialogId, int messageId) {
        if (!available(account, dialogId) || messageId <= 0) {
            return null;
        }
        MessageObject fromUi = Looper.myLooper() == Looper.getMainLooper()
                ? findInOpenChats(account, dialogId, messageId)
                : MainThreadReads.read(() -> findInOpenChats(account, dialogId, messageId));
        if (fromUi != null) {
            return fromUi;
        }
        List<MessageObject> source = MessagesController.getInstance(account).dialogMessage.get(dialogId);
        if (source == null) {
            return null;
        }
        for (MessageObject message : source) {
            if (message != null && message.getId() == messageId) {
                return message;
            }
        }
        return null;
    }

    private static MessageObject findInOpenChats(int account, long dialogId, int messageId) {
        LaunchActivity activity = LaunchActivity.instance;
        if (activity == null) {
            return null;
        }
        MessageObject found = findInLayout(activity.getLayersActionBarLayout(), account, dialogId, messageId);
        if (found != null) {
            return found;
        }
        found = findInLayout(activity.getRightActionBarLayout(), account, dialogId, messageId);
        if (found != null) {
            return found;
        }
        return findInLayout(activity.getActionBarLayout(), account, dialogId, messageId);
    }

    private static MessageObject findInLayout(INavigationLayout layout, int account, long dialogId, int messageId) {
        if (layout == null) {
            return null;
        }
        List<BaseFragment> stack = layout.getFragmentStack();
        if (stack == null) {
            return null;
        }
        for (int i = stack.size() - 1; i >= 0; i--) {
            BaseFragment fragment = stack.get(i);
            if (fragment instanceof ChatActivity && fragment.getCurrentAccount() == account) {
                MessageObject found = ((ChatActivity) fragment).findLoadedMessage(dialogId, messageId);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static Context activityContext() {
        try {
            if (LaunchActivity.instance != null) {
                return LaunchActivity.instance;
            }
        } catch (RuntimeException ignored) {
        }
        return null;
    }

    private static <T> CompletableFuture<T> failedFrom(RuntimeException failure) {
        String message = failure.getMessage();
        if (message != null && message.startsWith("E_")) {
            return CapabilityValidation.rejected(message);
        }
        return CapabilityValidation.failed(
                CapabilityValidation.E_TELEGRAM,
                message != null && !message.isEmpty() ? message : failure.getClass().getSimpleName());
    }

    private void record(String action, int account, long dialogId, int messageId, String result) {
        record(action, account, dialogId, messageId, new int[]{messageId}, result);
    }

    private void record(String action, int account, long dialogId, long targetId, String result) {
        record(action, account, dialogId, targetId, new int[0], result);
    }

    private void record(
            String action,
            int account,
            long dialogId,
            long targetId,
            int[] messageIds,
            String result
    ) {
        if (audit == null) {
            return;
        }
        audit.record(pluginId, action, account, dialogId, targetId, messageIds, result,
                System.currentTimeMillis());
    }

    private interface FilePath {
        File get();
    }

    private static final class Download {

        private final String fileName;
        private final FilePath pathSupplier;
        private final Runnable starter;
        private final String name;
        private final String mime;
        private final int saveType;
        private final MessageKind kind;

        private Download(
                String fileName,
                FilePath pathSupplier,
                Runnable starter,
                String name,
                String mime,
                int saveType,
                MessageKind kind
        ) {
            this.fileName = fileName;
            this.pathSupplier = pathSupplier;
            this.starter = starter;
            this.name = name;
            this.mime = mime;
            this.saveType = saveType;
            this.kind = kind;
        }

        private File path() {
            return pathSupplier.get();
        }

        private void start() {
            starter.run();
        }
    }
}
