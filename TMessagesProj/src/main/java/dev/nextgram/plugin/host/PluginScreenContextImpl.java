package dev.nextgram.plugin.host;

import android.app.Activity;
import android.content.Context;
import android.content.res.Resources;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import org.telegram.messenger.DialogObject;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.INavigationLayout;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.MainTabsActivity;
import org.telegram.ui.ProfileActivity;
import org.telegram.ui.ProfileActivity2;
import org.telegram.ui.SettingsActivity;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.ui.NextGramPluginsActivity;
import dev.nextgram.plugin.ui.PluginScreenSeams;
import dev.nextgram.plugin.v1.Chats;
import dev.nextgram.plugin.v1.Messages;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.android.ChatListScreenContext;
import dev.nextgram.plugin.v1.android.ChatScreenContext;
import dev.nextgram.plugin.v1.android.MainNavigationScreenContext;
import dev.nextgram.plugin.v1.android.MainTab;
import dev.nextgram.plugin.v1.android.Navigation;
import dev.nextgram.plugin.v1.android.ProfileScreenContext;
import dev.nextgram.plugin.v1.android.ScreenContext;
import dev.nextgram.plugin.v1.android.ScreenInsets;
import dev.nextgram.plugin.v1.android.ScreenKey;
import dev.nextgram.plugin.v1.android.SettingsScreenContext;
import dev.nextgram.plugin.v1.android.SlotContext;
import dev.nextgram.plugin.v1.android.SlotKey;
import dev.nextgram.plugin.v1.host.AppearanceHost;
import dev.nextgram.plugin.v1.snapshots.DialogSnapshot;

public final class PluginScreenContextImpl implements ScreenContext, ChatListScreenContext,
        ChatScreenContext, SettingsScreenContext, ProfileScreenContext,
        MainNavigationScreenContext, Navigation {

    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private final BaseFragment fragment;
    private final View rootView;
    private final String pluginId;
    private final ScreenKey screenKey;

    PluginScreenContextImpl(
            BaseFragment fragment,
            View rootView,
            String pluginId,
            ScreenKey screenKey
    ) {
        this.fragment = fragment;
        this.rootView = rootView;
        this.pluginId = pluginId;
        this.screenKey = screenKey;
    }

    @Override
    public Context context() {
        return contextFor(fragment);
    }

    @Override
    public PluginContext plugin() {
        return pluginFor(pluginId);
    }

    @Override
    public AppearanceHost appearance() {
        return pluginFor(pluginId).require(AppearanceHost.class);
    }

    @Override
    public int account() {
        return accountFor(fragment);
    }

    /**
     * Returns null for a full screen opened through {@code AndroidHost.openScreen}; that surface is
     * not one of the replaceable {@link ScreenKey} values.
     */
    @Override
    public ScreenKey screenKey() {
        return screenKey;
    }

    @Override
    public ScreenInsets insets() {
        WindowInsetsCompat windowInsets = null;
        try {
            if (rootView != null) {
                windowInsets = ViewCompat.getRootWindowInsets(rootView);
            }
            Activity activity = fragment != null ? fragment.getParentActivity() : null;
            if (windowInsets == null && activity != null) {
                windowInsets = ViewCompat.getRootWindowInsets(activity.getWindow().getDecorView());
            }
        } catch (RuntimeException error) {
            windowInsets = null;
        }
        int statusTop = systemDimension("status_bar_height");
        int navigationBottom = systemDimension("navigation_bar_height");
        int imeBottom = 0;
        int left = 0;
        int right = 0;
        int top = statusTop;
        int bottom = navigationBottom;
        if (windowInsets != null) {
            Insets statusBars = windowInsets.getInsets(WindowInsetsCompat.Type.statusBars());
            Insets navigationBars = windowInsets.getInsets(WindowInsetsCompat.Type.navigationBars());
            Insets ime = windowInsets.getInsets(WindowInsetsCompat.Type.ime());
            Insets systemBars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets cutout = windowInsets.getInsets(WindowInsetsCompat.Type.displayCutout());
            if (statusBars.top > 0 || !windowInsets.isVisible(WindowInsetsCompat.Type.statusBars())) {
                statusTop = statusBars.top;
            }
            if (navigationBars.bottom > 0
                    || !windowInsets.isVisible(WindowInsetsCompat.Type.navigationBars())) {
                navigationBottom = navigationBars.bottom;
            }
            imeBottom = ime.bottom;
            left = Math.max(systemBars.left, cutout.left);
            right = Math.max(systemBars.right, cutout.right);
            top = Math.max(statusTop, Math.max(systemBars.top, cutout.top));
            bottom = Math.max(navigationBottom, Math.max(systemBars.bottom, cutout.bottom));
        }
        return ScreenInsets.of(
                statusTop,
                navigationBottom,
                imeBottom,
                left,
                right,
                top,
                bottom
        );
    }

    @Override
    public float density() {
        return resources().getDisplayMetrics().density;
    }

    @Override
    public float fontScale() {
        return resources().getConfiguration().fontScale;
    }

    private int systemDimension(String name) {
        int id = resources().getIdentifier(name, "dimen", "android");
        return id == 0 ? 0 : resources().getDimensionPixelSize(id);
    }

    @Override
    public boolean isDark() {
        return Theme.isCurrentThemeDark();
    }

    @Override
    public void requestLayout() {
        View root = rootView;
        if (root != null) {
            runOnMain(root::requestLayout);
        }
    }

    @Override
    public void requestClose() {
        close();
    }

    @Override
    public Navigation navigation() {
        return this;
    }

    @Override
    public Chats chats() {
        return pluginFor(pluginId).chats();
    }

    @Override
    public long dialogId() {
        requireScreen(ScreenKey.CHAT);
        return chatDialogId();
    }

    @Override
    public Messages messages() {
        requireScreen(ScreenKey.CHAT);
        return pluginFor(pluginId).messages();
    }

    @Override
    public CompletableFuture<Void> sendText(String text) {
        requireScreen(ScreenKey.CHAT);
        if (text == null || text.trim().isEmpty()) {
            throw new IllegalArgumentException("Text is required");
        }
        long dialogId = chatDialogId();
        if (dialogId == 0 || DialogObject.isFolderDialogId(dialogId)) {
            throw new IllegalArgumentException("The chat is not available");
        }
        if (DialogObject.isEncryptedDialog(dialogId)
                || fragment instanceof ChatActivity && ((ChatActivity) fragment).isSecretChat()) {
            throw new SecurityException("Secret chats are not available to plugins");
        }
        pluginFor(pluginId).permissions().require(Permissions.MESSAGES_SEND);
        CompletableFuture<Void> future = new CompletableFuture<>();
        int account = account();
        runOnMain(() -> {
            try {
                SendMessagesHelper.getInstance(account).sendMessage(
                        SendMessagesHelper.SendMessageParams.of(text, dialogId));
                future.complete(null);
            } catch (Throwable error) {
                if (error instanceof OutOfMemoryError) {
                    throw (OutOfMemoryError) error;
                }
                future.completeExceptionally(error);
            }
        });
        return future;
    }

    @Override
    public void openChat(long dialogId) {
        if (dialogId == 0 || DialogObject.isEncryptedDialog(dialogId)
                || DialogObject.isFolderDialogId(dialogId)) {
            return;
        }
        runOnMain(() -> presentOnTop(ChatActivity.of(dialogId)));
    }

    @Override
    public void openProfile(long userId) {
        if (userId == 0 || DialogObject.isEncryptedDialog(userId)
                || DialogObject.isFolderDialogId(userId)) {
            return;
        }
        Bundle args = new Bundle();
        if (userId >= 0) {
            args.putLong("user_id", userId);
        } else {
            args.putLong("chat_id", -userId);
        }
        runOnMain(() -> presentOnTop(new ProfileActivity(args)));
    }

    @Override
    public void openChatList() {
        runOnMain(() -> {
            if (!PluginScreenSeams.canNavigateFromScreen()) {
                return;
            }
            MainTabsActivity tabs = findMainTabs();
            if (tabs == null) {
                presentOnTop(new MainTabsActivity());
                return;
            }
            closeFragmentsAbove(tabs);
            tabs.selectMainTab(0, true);
        });
    }

    @Override
    public void openSettings() {
        runOnMain(() -> {
            if (!PluginScreenSeams.canNavigateFromScreen()) {
                return;
            }
            presentOnTop(new SettingsActivity());
        });
    }

    @Override
    public void openNextGramSettings() {
        runOnMain(() -> {
            if (!PluginScreenSeams.canNavigateFromScreen()) {
                return;
            }
            presentOnTop(new NextGramPluginsActivity());
        });
    }

    @Override
    public void openMainNavigation() {
        runOnMain(() -> {
            if (!PluginScreenSeams.canNavigateFromScreen()) {
                return;
            }
            MainTabsActivity tabs = findMainTabs();
            if (tabs == null) {
                presentOnTop(new MainTabsActivity());
            } else {
                closeFragmentsAbove(tabs);
            }
        });
    }

    @Override
    public void openLink(String url) {
        String error = PluginLinkLauncher.validate(url);
        if (error != null) {
            throw new IllegalArgumentException("E_INVALID_ARGUMENT: " + error);
        }
        Context hostContext = context();
        runOnMain(() -> PluginLinkLauncher.open(hostContext, url));
    }

    @Override
    public void openProfile() {
        if (screenKey == ScreenKey.CHAT) {
            navigation().openProfile(chatDialogId());
        } else if (screenKey == ScreenKey.MAIN_NAVIGATION) {
            selectTab(MainTab.PROFILE);
        } else {
            throw new IllegalStateException("The current host has no profile action");
        }
    }

    @Override
    public void close() {
        if (screenKey == ScreenKey.CHAT_LIST || screenKey == ScreenKey.MAIN_NAVIGATION) {
            return;
        }
        runOnMain(() -> {
            if (fragment == null) {
                return;
            }
            INavigationLayout layout = fragment.getParentLayout();
            if (layout != null && layout.getFragmentStack().contains(fragment)) {
                fragment.finishFragment();
            } else if (screenKey == ScreenKey.SETTINGS || screenKey == ScreenKey.PROFILE) {
                openChatList();
            }
        });
    }

    @Override
    public long userId() {
        requireScreen(ScreenKey.PROFILE);
        return profileDialogId();
    }

    @Override
    public String title() {
        requireScreen(ScreenKey.PROFILE);
        long dialogId = profileDialogId();
        if (dialogId == 0
                || !pluginFor(pluginId).permissions().isGranted(Permissions.CHATS_READ)) {
            return "";
        }
        DialogSnapshot snapshot = chats().getDialog(account(), dialogId);
        return snapshot != null ? snapshot.title() : "";
    }

    @Override
    public void openChat() {
        requireScreen(ScreenKey.PROFILE);
        navigation().openChat(profileDialogId());
    }

    @Override
    public MainTab currentTab() {
        return tabAt(mainTabs().getMainTabPosition());
    }

    @Override
    public void selectTab(MainTab tab) {
        if (tab == null) {
            throw new IllegalArgumentException("Tab is required");
        }
        runOnMain(() -> {
            if (!PluginScreenSeams.canNavigateFromScreen()) {
                return;
            }
            mainTabs().selectMainTab(tab.ordinal(), true);
        });
    }

    private void presentOnTop(BaseFragment target) {
        if (!PluginScreenSeams.canNavigateFromScreen()) {
            return;
        }
        if (fragment != null && fragment.presentFragment(target)) {
            return;
        }
        LaunchActivity activity = LaunchActivity.instance;
        if (activity != null && activity.actionBarLayout != null) {
            activity.actionBarLayout.presentFragment(target);
        }
    }

    private void closeFragmentsAbove(MainTabsActivity tabs) {
        if (fragment == null || fragment == tabs) {
            return;
        }
        INavigationLayout layout = fragment.getParentLayout();
        if (layout == null || layout != tabs.getParentLayout()) {
            return;
        }
        List<BaseFragment> stack = layout.getFragmentStack();
        if (stack.contains(tabs) && stack.contains(fragment)) {
            fragment.finishFragment();
        }
    }

    private MainTabsActivity findMainTabs() {
        if (fragment instanceof MainTabsActivity) {
            return (MainTabsActivity) fragment;
        }
        MainTabsActivity found = findMainTabs(fragment != null ? fragment.getParentLayout() : null);
        if (found != null) {
            return found;
        }
        LaunchActivity activity = LaunchActivity.instance;
        if (activity == null) {
            return null;
        }
        found = findMainTabs(activity.actionBarLayout);
        if (found == null) {
            found = findMainTabs(activity.rightActionBarLayout);
        }
        return found;
    }

    private static MainTabsActivity findMainTabs(INavigationLayout layout) {
        if (layout == null) {
            return null;
        }
        List<BaseFragment> stack = layout.getFragmentStack();
        for (int index = stack.size() - 1; index >= 0; index--) {
            BaseFragment item = stack.get(index);
            if (item instanceof MainTabsActivity) {
                return (MainTabsActivity) item;
            }
        }
        return null;
    }

    private static MainTab tabAt(int position) {
        switch (position) {
            case 0:
                return MainTab.CHATS;
            case 1:
                return MainTab.NEWS_OR_CONTACTS;
            case 2:
                return MainTab.CALLS_OR_SETTINGS;
            default:
                return MainTab.PROFILE;
        }
    }

    private long chatDialogId() {
        if (!(fragment instanceof ChatActivity)) {
            throw new IllegalStateException("The current host is not a chat");
        }
        return ((ChatActivity) fragment).getDialogId();
    }

    private long profileDialogId() {
        Bundle args = fragment != null ? fragment.getArguments() : null;
        if (args != null) {
            if (args.containsKey("chat_id")) {
                return -args.getLong("chat_id");
            }
            if (args.containsKey("dialog_id")) {
                return args.getLong("dialog_id");
            }
            if (args.containsKey("user_id")) {
                return args.getLong("user_id");
            }
        }
        if (fragment instanceof ProfileActivity) {
            return ((ProfileActivity) fragment).getDialogId();
        }
        if (fragment instanceof ProfileActivity2) {
            return ((ProfileActivity2) fragment).getDialogId();
        }
        return 0;
    }

    private MainTabsActivity mainTabs() {
        if (!(fragment instanceof MainTabsActivity)) {
            throw new IllegalStateException("The current host is not the main navigation");
        }
        return (MainTabsActivity) fragment;
    }

    private void requireScreen(ScreenKey expected) {
        if (screenKey != expected) {
            throw new IllegalStateException("The current host is not " + expected.id());
        }
    }

    private Resources resources() {
        return contextFor(fragment).getResources();
    }

    static Context contextFor(BaseFragment fragment) {
        if (fragment != null) {
            Context context = fragment.getContext();
            if (context != null) {
                return context;
            }
        }
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime != null) {
            return runtime.appContext();
        }
        throw new IllegalStateException("The host context is not available");
    }

    static PluginContext pluginFor(String pluginId) {
        PluginRuntime runtime = PluginRuntime.peek();
        PluginContext plugin = runtime != null ? runtime.pluginContext(pluginId) : null;
        if (plugin == null) {
            throw new IllegalStateException("Plugin is not loaded: " + pluginId);
        }
        return plugin;
    }

    static AppearanceHost appearanceFor(String pluginId) {
        return pluginFor(pluginId).require(AppearanceHost.class);
    }

    static int accountFor(BaseFragment fragment) {
        return fragment != null ? fragment.getCurrentAccount() : UserConfig.selectedAccount;
    }

    private static void runOnMain(Runnable action) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action.run();
        } else {
            MAIN.post(action);
        }
    }

    static final class SlotContextImpl implements SlotContext {
        private final BaseFragment fragment;
        private final String pluginId;
        private final SlotKey slotKey;

        SlotContextImpl(BaseFragment fragment, String pluginId, SlotKey slotKey) {
            this.fragment = fragment;
            this.pluginId = pluginId;
            this.slotKey = slotKey;
        }

        @Override
        public Context context() {
            return contextFor(fragment);
        }

        @Override
        public PluginContext plugin() {
            return pluginFor(pluginId);
        }

        @Override
        public AppearanceHost appearance() {
            return appearanceFor(pluginId);
        }

        @Override
        public int account() {
            return accountFor(fragment);
        }

        @Override
        public SlotKey slotKey() {
            return slotKey;
        }
    }
}
