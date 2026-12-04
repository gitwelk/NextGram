package dev.nextgram.plugin.host;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.ChatObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.ProfileActivity;
import org.telegram.ui.SettingsActivity;

import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;

import dev.nextgram.plugin.internal.ChatRightsFacade;
import dev.nextgram.plugin.internal.InternalHost;
import dev.nextgram.plugin.internal.InternalMessages;
import dev.nextgram.plugin.internal.InternalSendHelper;
import dev.nextgram.plugin.internal.NavigationFacade;
import dev.nextgram.plugin.internal.ThemeFacade;
import dev.nextgram.plugin.internal.ViewFactoryFacade;

final class InternalHostImpl implements InternalHost {

    private final Context context;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService background = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "ngp-internal");
        thread.setDaemon(true);
        return thread;
    });
    private final AtomicBoolean closed = new AtomicBoolean();

    InternalHostImpl(Context context) {
        this.context = Objects.requireNonNull(context, "context").getApplicationContext();
    }

    void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        main.removeCallbacksAndMessages(null);
        background.shutdownNow();
    }

    @Override
    public Context applicationContext() {
        return context;
    }

    @Override
    public Activity currentActivity() {
        return LaunchActivity.instance;
    }

    @Override
    public void runOnUiThread(Runnable task) {
        if (task == null || closed.get()) {
            return;
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            task.run();
        } else {
            main.post(task);
        }
    }

    @Override
    public void runOnBackground(Runnable task) {
        if (task == null || closed.get()) {
            return;
        }
        try {
            background.execute(task);
        } catch (RejectedExecutionException ignored) {
        }
    }

    @Override
    public InternalMessages messages(int account) {
        return new MessagesFacade(account);
    }

    @Override
    public InternalSendHelper sendHelper(int account) {
        return new SendFacade(account);
    }

    @Override
    public ThemeFacade theme() {
        return new ThemeFacade() {
            @Override
            public int color(String key, int fallback) {
                if (key == null) {
                    return fallback;
                }
                switch (key) {
                    case "windowBackgroundWhite":
                        return Theme.getColor(Theme.key_windowBackgroundWhite);
                    case "windowBackgroundGray":
                        return Theme.getColor(Theme.key_windowBackgroundGray);
                    case "divider":
                        return Theme.getColor(Theme.key_divider);
                    case "textPrimary":
                        return Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
                    case "textSecondary":
                        return Theme.getColor(Theme.key_windowBackgroundWhiteGrayText);
                    case "accent":
                        return Theme.getColor(Theme.key_chats_archiveBackground);
                    default:
                        return fallback;
                }
            }

            @Override
            public boolean isDark() {
                return Theme.getActiveTheme() != null && Theme.getActiveTheme().isDark();
            }

            @Override
            public void onThemeChanged() {
                runOnUiThread(() -> {
                    Activity activity = LaunchActivity.instance;
                    if (activity != null) {
                        activity.recreate();
                    }
                });
            }
        };
    }

    @Override
    public ChatRightsFacade chatRights(long dialogId) {
        return new RightsFacade(dialogId);
    }

    @Override
    public NavigationFacade navigation() {
        return new Navigation();
    }

    @Override
    public ViewFactoryFacade viewFactory() {
        return new Views();
    }

    private final class MessagesFacade implements InternalMessages {
        private final int account;

        private MessagesFacade(int account) {
            this.account = account;
        }

        @Override
        public String dialogTitle(long dialogId) {
            TLRPC.Chat chat = MessagesController.getInstance(account).getChat(-dialogId);
            return chat != null && chat.title != null ? chat.title : "";
        }

        @Override
        public int lastMessageId(long dialogId) {
            TLRPC.Dialog dialog = MessagesController.getInstance(account).getDialog(dialogId);
            return dialog != null ? dialog.top_message : 0;
        }

        @Override
        public boolean isMuted(long dialogId) {
            TLRPC.Dialog dialog = MessagesController.getInstance(account).getDialog(dialogId);
            return dialog != null && dialog.notify_settings != null && dialog.notify_settings.mute_until > 0;
        }

    }

    private final class SendFacade implements InternalSendHelper {
        private final int account;

        private SendFacade(int account) {
            this.account = account;
        }

        @Override
        public boolean hasPendingSends(long dialogId) {
            return !pending(dialogId).isEmpty();
        }

        @Override
        public void cancelPendingSends(long dialogId) {
            java.util.ArrayList<org.telegram.messenger.MessageObject> messages = pending(dialogId);
            if (!messages.isEmpty()) {
                SendMessagesHelper.getInstance(account).cancelSendingMessage(messages);
            }
        }

        private java.util.ArrayList<org.telegram.messenger.MessageObject> pending(long dialogId) {
            java.util.ArrayList<org.telegram.messenger.MessageObject> result = new java.util.ArrayList<>();
            java.util.List<org.telegram.messenger.MessageObject> source =
                    MessagesController.getInstance(account).dialogMessage.get(dialogId);
            if (source == null) {
                return result;
            }
            for (org.telegram.messenger.MessageObject message : source) {
                if (message != null && message.isSending()) {
                    result.add(message);
                }
            }
            return result;
        }
    }

    private final class RightsFacade implements ChatRightsFacade {
        private final long dialogId;

        private RightsFacade(long dialogId) {
            this.dialogId = dialogId;
        }

        @Override
        public long dialogId() {
            return dialogId;
        }

        @Override
        public boolean isAdmin() {
            TLRPC.Chat chat = chat();
            return chat != null && ChatObject.isChannel(chat) && chat.admin_rights != null;
        }

        @Override
        public boolean isCreator() {
            TLRPC.Chat chat = chat();
            return chat != null && chat.creator;
        }

        @Override
        public boolean canPin() {
            TLRPC.Chat chat = chat();
            return chat != null && ChatObject.canPinMessages(chat);
        }

        @Override
        public boolean canDelete() {
            TLRPC.Chat chat = chat();
            return chat != null && ChatObject.canBlockUsers(chat);
        }

        @Override
        public boolean canBan() {
            return canDelete();
        }

        @Override
        public boolean canInvite() {
            TLRPC.Chat chat = chat();
            return chat != null && ChatObject.canAddUsers(chat);
        }

        @Override
        public boolean canPromote() {
            TLRPC.Chat chat = chat();
            return chat != null && ChatObject.canAddAdmins(chat);
        }

        @Override
        public boolean canManageTopics() {
            TLRPC.Chat chat = chat();
            return chat != null && ChatObject.canManageTopics(chat);
        }

        private TLRPC.Chat chat() {
            return dialogId < 0
                    ? MessagesController.getInstance(0).getChat(-dialogId)
                    : null;
        }
    }

    private final class Navigation implements NavigationFacade {
        @Override
        public void openChat(long dialogId) {
            runOnUiThread(() -> {
                Bundle arguments = new Bundle();
                arguments.putLong("dialog_id", dialogId);
                present(new ChatActivity(arguments));
            });
        }

        @Override
        public void openProfile(long userId) {
            runOnUiThread(() -> {
                Bundle arguments = new Bundle();
                arguments.putLong("user_id", userId);
                present(new ProfileActivity(arguments));
            });
        }

        @Override
        public void openSettings() {
            runOnUiThread(() -> present(new SettingsActivity()));
        }

        @Override
        public void openChatEdit(long dialogId) {
            openChat(dialogId);
        }

        @Override
        public void openMembers(long dialogId) {
            openChat(dialogId);
        }

        @Override
        public void openInviteLinks(long dialogId) {
            openChat(dialogId);
        }

        private void present(org.telegram.ui.ActionBar.BaseFragment fragment) {
            LaunchActivity activity = LaunchActivity.instance;
            if (activity != null) {
                activity.presentFragment(fragment);
            }
        }
    }

    private final class Views implements ViewFactoryFacade {
        @Override
        public TextView textView(String text) {
            TextView view = new TextView(context);
            view.setText(text);
            return view;
        }

        @Override
        public ImageView imageView() {
            return new ImageView(context);
        }

        @Override
        public LinearLayout linearLayout(boolean vertical) {
            LinearLayout layout = new LinearLayout(context);
            layout.setOrientation(vertical ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
            return layout;
        }

        @Override
        public View spacer(int heightDp) {
            View view = new View(context);
            view.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    (int) (heightDp * context.getResources().getDisplayMetrics().density)));
            return view;
        }
    }
}
