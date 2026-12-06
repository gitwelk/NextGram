package dev.nextgram.plugin.ui;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.FrameLayout;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.DialogsActivity;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.MainTabsActivity;
import org.telegram.ui.ProfileActivity;
import org.telegram.ui.ProfileActivity2;
import org.telegram.ui.SettingsActivity;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import dev.nextgram.plugin.host.PluginOverlayRuntime;
import dev.nextgram.plugin.host.PluginScreenHostFragment;
import dev.nextgram.plugin.host.PluginScreenOverlay;
import dev.nextgram.plugin.host.PluginScreenPolicy;
import dev.nextgram.plugin.host.PluginScreenRegistry;
import dev.nextgram.plugin.host.PluginOverlayRuntime;
import dev.nextgram.plugin.host.PluginScreenRuntime;
import dev.nextgram.plugin.host.PluginRuntime;
import dev.nextgram.plugin.host.PluginSlotHost;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.android.ScreenKey;
import dev.nextgram.plugin.v1.android.SlotKey;

public final class PluginScreenSeams {

    private static volatile boolean attachedAny;
    private static volatile boolean trackedHostScreens;

    private PluginScreenSeams() {
    }

    private static State state() {
        return State.INSTANCE;
    }

    private static final class State {
        private static final State INSTANCE = new State();
        private final Handler main = new Handler(Looper.getMainLooper());
        private final Map<BaseFragment, Attachment> attachments = new WeakHashMap<>();
        private final Map<BaseFragment, ViewGroup> pending = new WeakHashMap<>();
        private final Map<ChatActivity, ChatMount> chatMounts = new WeakHashMap<>();
        private final Set<PluginScreenHostFragment> hostScreens =
                Collections.newSetFromMap(new WeakHashMap<>());
        private final PluginLocaleChange localeChange = new PluginLocaleChange();
        private boolean syncingProviders;
        private boolean providersDirty;
    }

    public static void attach(BaseFragment fragment, View root) {
        if (fragment == null || !(root instanceof FrameLayout)) {
            return;
        }
        ScreenKey key = keyFor(fragment);
        if (key == null || !isAllowed(fragment)) {
            return;
        }
        PluginScreenRuntime runtime = PluginScreenRuntime.peek();
        if (runtime == null || !PluginScreenRuntime.hasAnyProvider()) {
            state().pending.put(fragment, (ViewGroup) root);
            return;
        }
        Attachment previous = state().attachments.remove(fragment);
        if (previous != null) {
            destroyAttachment(previous);
        }
        Attachment attachment = new Attachment(fragment, key, (ViewGroup) root);
        syncOverlay(attachment, runtime, false);
        if (attachment.overlay == null) {
            attachSlots(attachment, runtime);
        }
        if (attachment.overlay != null || attachment.hasSlots()) {
            state().attachments.put(fragment, attachment);
            attachedAny = true;
        } else {
            attachedAny = !state().attachments.isEmpty();
        }
    }

    public static void bindChatSlots(ChatActivity activity, ViewGroup composerParent) {
        if (activity == null || composerParent == null || !isAllowed(activity)) {
            return;
        }
        PluginScreenRuntime runtime = PluginScreenRuntime.peek();
        if (runtime == null || !runtime.overridesEnabled()
                || runtime.slots().contributions(SlotKey.CHAT_COMPOSER).isEmpty()) {
            return;
        }
        state().chatMounts.put(activity, new ChatMount(composerParent));
        Attachment attachment = state().attachments.get(activity);
        if (attachment != null) {
            attachSlots(attachment, runtime);
        }
    }

    public static void attachMainNavigation(
            MainTabsActivity activity,
            View tabBarContainer,
            int heightPx
    ) {
        if (!PluginScreenRuntime.hasAnyProvider()) {
            return;
        }
        if (activity == null || !(tabBarContainer instanceof FrameLayout) || !isAllowed(activity)) {
            return;
        }
        PluginScreenRuntime runtime = PluginScreenRuntime.peek();
        if (runtime == null) {
            return;
        }
        Attachment previous = state().attachments.remove(activity);
        if (previous != null) {
            destroyAttachment(previous);
        }
        Attachment attachment = new Attachment(activity, ScreenKey.MAIN_NAVIGATION,
                (ViewGroup) tabBarContainer);
        attachment.mainNavigation = true;
        attachment.heightPx = heightPx;
        syncOverlay(attachment, runtime, false);
        if (attachment.overlay == null) {
            attachSlots(attachment, runtime);
        }
        if (attachment.overlay == null && !attachment.hasSlots()) {
            attachedAny = !state().attachments.isEmpty();
            return;
        }
        state().attachments.put(activity, attachment);
        attachedAny = true;
    }

    public static void updateMainNavigationHeight(MainTabsActivity activity, int heightPx) {
        if (!attachedAny) {
            return;
        }
        Attachment attachment = state().attachments.get(activity);
        if (attachment == null || !attachment.mainNavigation || attachment.heightPx == heightPx) {
            return;
        }
        attachment.heightPx = heightPx;
        if (attachment.overlay != null) {
            ViewGroup.LayoutParams params = attachment.overlay.getLayoutParams();
            params.height = heightPx;
            attachment.overlay.setLayoutParams(params);
        }
        if (attachment.slots != null) {
            for (PluginSlotHost slot : attachment.slots.values()) {
                ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) slot.getLayoutParams();
                params.bottomMargin = heightPx + AndroidUtilities.dp(8);
                slot.setLayoutParams(params);
            }
        }
    }

    public static void onResume(BaseFragment fragment) {
        PluginOverlayRuntime.onFragmentResumed(fragment);
        if (!attachedAny) {
            return;
        }
        Attachment attachment = state().attachments.get(fragment);
        if (attachment == null) {
            return;
        }
        PluginScreenRuntime runtime = PluginScreenRuntime.peek();
        if (runtime == null) {
            destroyAttachment(attachment);
            removeAttachment(fragment);
            return;
        }
        if (!isAllowed(fragment)) {
            destroyAttachment(attachment);
            removeAttachment(fragment);
            return;
        }
        syncOverlay(attachment, runtime, true);
        if (attachment.overlay != null) {
            detachSlots(attachment);
        } else {
            refreshSlots(attachment);
            attachSlots(attachment, runtime);
        }
        if (attachment.overlay == null && !attachment.hasSlots()) {
            removeAttachment(fragment);
        }
    }

    public static void onPause(BaseFragment fragment) {
        if (!attachedAny) {
            return;
        }
        Attachment attachment = state().attachments.get(fragment);
        if (attachment != null && attachment.overlay != null) {
            attachment.overlay.pause();
        }
    }

    public static void destroy(BaseFragment fragment) {
        state().pending.remove(fragment);
        state().chatMounts.remove(fragment);
        if (!attachedAny) {
            return;
        }
        Attachment attachment = removeAttachment(fragment);
        if (attachment != null) {
            destroyAttachment(attachment);
        }
    }

    public static boolean onBackPressed(BaseFragment fragment) {
        if (!attachedAny) {
            return false;
        }
        Attachment attachment = state().attachments.get(fragment);
        return attachment != null
                && attachment.overlay != null
                && attachment.overlay.onBackPressed();
    }

    public static boolean canPresentCustomScreen() {
        BaseFragment fragment = LaunchActivity.getLastFragmentIncludeMainTabs();
        return fragment == null || isAllowed(fragment);
    }

    public static boolean canNavigateFromScreen() {
        BaseFragment fragment = LaunchActivity.getLastFragmentIncludeMainTabs();
        return fragment == null || isAllowed(fragment, true);
    }

    public static void onThemeChanged() {
        if (!PluginScreenRuntime.hasAnyProvider() && !trackedHostScreens) {
            return;
        }
        postToMain(() -> {
            for (Attachment attachment : new ArrayList<>(state().attachments.values())) {
                if (attachment.overlay != null) {
                    attachment.overlay.onThemeChanged();
                } else {
                    refreshSlots(attachment);
                }
            }
            for (PluginScreenHostFragment fragment : hostScreenSnapshot()) {
                fragment.onThemeChanged();
            }
        });
    }

    public static void onLocaleChanged() {
        Context context = ApplicationLoader.applicationContext;
        if (context == null) {
            return;
        }
        String tag = PluginI18n.localeTag(context);
        int direction = context.getResources().getConfiguration().getLayoutDirection();
        if (!state().localeChange.changed(tag, direction)) {
            return;
        }
        postToMain(PluginScreenSeams::rerenderForLocale);
    }

    private static void rerenderForLocale() {
        PluginScreenRuntime runtime = PluginScreenRuntime.peek();
        PluginOverlayRuntime.onThemeChanged();
        for (Attachment attachment : new ArrayList<>(state().attachments.values())) {
            if (attachment.overlay != null) {
                attachment.overlay.destroy();
                attachment.overlay = null;
                if (runtime != null) {
                    syncOverlay(attachment, runtime, true);
                }
            } else {
                refreshSlots(attachment);
            }
        }
        for (PluginScreenHostFragment fragment : hostScreenSnapshot()) {
            fragment.onLocaleChanged();
        }
    }

    public static void onProvidersChanged() {
        if (!attachedAny && !trackedHostScreens && !PluginScreenRuntime.hasAnyProvider()) {
            return;
        }
        postToMain(() -> {
            if (state().syncingProviders) {
                state().providersDirty = true;
                return;
            }
            state().syncingProviders = true;
            try {
                do {
                    state().providersDirty = false;
                    syncProviders();
                } while (state().providersDirty);
            } finally {
                state().syncingProviders = false;
            }
        });
    }

    private static void drainPending() {
        if (state().pending.isEmpty()) {
            return;
        }
        List<Map.Entry<BaseFragment, ViewGroup>> entries =
                new ArrayList<>(state().pending.entrySet());
        state().pending.clear();
        for (Map.Entry<BaseFragment, ViewGroup> entry : entries) {
            attach(entry.getKey(), entry.getValue());
        }
    }

    private static void syncProviders() {
        PluginScreenRuntime runtime = PluginScreenRuntime.peek();
        if (runtime == null) {
            for (Attachment attachment : new ArrayList<>(state().attachments.values())) {
                destroyAttachment(attachment);
            }
            state().attachments.clear();
            state().chatMounts.clear();
            attachedAny = false;
            return;
        }
        drainPending();
        Iterator<Map.Entry<BaseFragment, Attachment>> iterator =
                state().attachments.entrySet().iterator();
        while (iterator.hasNext()) {
            Attachment attachment = iterator.next().getValue();
            if (!isAllowed(attachment.fragment)) {
                destroyAttachment(attachment);
                iterator.remove();
                continue;
            }
            syncOverlay(attachment, runtime, false);
            if (attachment.overlay != null) {
                detachSlots(attachment);
            } else {
                refreshSlots(attachment);
                attachSlots(attachment, runtime);
            }
            if (attachment.overlay == null && !attachment.hasSlots()) {
                iterator.remove();
            }
        }
        attachedAny = !state().attachments.isEmpty();
    }

    public static void onPluginUnloaded(String pluginId) {
        if (pluginId == null
                || !attachedAny && !trackedHostScreens
                && !PluginScreenRuntime.hasAnyProvider()) {
            return;
        }
        postToMain(() -> {
            for (PluginScreenHostFragment fragment : hostScreenSnapshot()) {
                if (pluginId.equals(fragment.pluginId())) {
                    fragment.finishFragment();
                }
            }
            onProvidersChanged();
        });
    }

    public static void trackHostScreen(PluginScreenHostFragment fragment) {
        synchronized (state().hostScreens) {
            state().hostScreens.add(fragment);
            trackedHostScreens = true;
        }
    }

    public static void untrackHostScreen(PluginScreenHostFragment fragment) {
        synchronized (state().hostScreens) {
            state().hostScreens.remove(fragment);
            trackedHostScreens = !state().hostScreens.isEmpty();
        }
    }

    private static void attachSlots(Attachment attachment, PluginScreenRuntime runtime) {
        if (runtime == null || attachment.overlay != null || !isAllowed(attachment.fragment)) {
            return;
        }
        if (ScreenKey.CHAT_LIST.equals(attachment.key)) {
            attachSlot(attachment, SlotKey.CHAT_LIST_HEADER, attachment.root,
                    PluginSlotHost.Placement.top(headerOffset(attachment.fragment)));
            attachSlot(attachment, SlotKey.CHAT_LIST_FOOTER, attachment.root,
                    PluginSlotHost.Placement.bottom(
                            footerOffset(attachment.fragment, attachment.root)));
        } else if (ScreenKey.SETTINGS.equals(attachment.key)) {
            attachSlot(attachment, SlotKey.SETTINGS_HEADER, attachment.root,
                    PluginSlotHost.Placement.top(headerOffset(attachment.fragment)));
            attachSlot(attachment, SlotKey.SETTINGS_FOOTER, attachment.root,
                    PluginSlotHost.Placement.bottom(
                            footerOffset(attachment.fragment, attachment.root)));
        } else if (ScreenKey.PROFILE.equals(attachment.key)) {
            attachSlot(attachment, SlotKey.PROFILE_HEADER, attachment.root,
                    PluginSlotHost.Placement.top(headerOffset(attachment.fragment)));
        } else if (ScreenKey.CHAT.equals(attachment.key)) {
            attachSlot(attachment, SlotKey.CHAT_HEADER, attachment.root,
                    PluginSlotHost.Placement.top(headerOffset(attachment.fragment)));
            ChatMount mount = state().chatMounts.get(attachment.fragment);
            if (mount != null) {
                attachSlot(attachment, SlotKey.CHAT_COMPOSER, mount.composerParent,
                        PluginSlotHost.Placement.top(0));
            }
        } else if (ScreenKey.MAIN_NAVIGATION.equals(attachment.key)) {
            int margin = attachment.heightPx + AndroidUtilities.dp(8);
            attachSlot(attachment, SlotKey.MAIN_NAVIGATION_START, attachment.root,
                    PluginSlotHost.Placement.navigationStart(margin));
            attachSlot(attachment, SlotKey.MAIN_NAVIGATION_END, attachment.root,
                    PluginSlotHost.Placement.navigationEnd(margin));
        }
    }

    private static void attachSlot(
            Attachment attachment,
            SlotKey key,
            ViewGroup parent,
            PluginSlotHost.Placement placement
    ) {
        if (parent == null) {
            return;
        }
        PluginSlotHost existing = attachment.slots != null
                ? attachment.slots.get(key)
                : null;
        if (existing != null && existing.isAttached()) {
            return;
        }
        if (existing != null) {
            attachment.slots.remove(key);
        }
        PluginSlotHost host = PluginSlotHost.attach(attachment.fragment, parent, key, placement);
        if (host == null) {
            return;
        }
        if (attachment.slots == null) {
            attachment.slots = new LinkedHashMap<>();
        }
        attachment.slots.put(key, host);
    }

    private static void refreshSlots(Attachment attachment) {
        if (attachment.slots == null) {
            return;
        }
        Iterator<Map.Entry<SlotKey, PluginSlotHost>> iterator =
                attachment.slots.entrySet().iterator();
        while (iterator.hasNext()) {
            PluginSlotHost host = iterator.next().getValue();
            host.refresh();
            if (!host.isAttached()) {
                iterator.remove();
            }
        }
    }

    private static void detachSlots(Attachment attachment) {
        if (attachment.slots != null) {
            for (PluginSlotHost host : attachment.slots.values()) {
                host.detach();
            }
            attachment.slots.clear();
        }
    }

    private static void syncOverlay(
            Attachment attachment,
            PluginScreenRuntime runtime,
            boolean resume
    ) {
        PluginScreenRegistry.Provider provider = runtime.screens().provider(attachment.key);
        boolean active = provider != null
                && isAllowed(attachment.fragment)
                && isCurrent(runtime, attachment.key, provider, Permissions.UI_SCREENS);
        if (attachment.overlay != null) {
            if (active && attachment.overlay.provider() == provider) {
                if (resume) {
                    attachment.overlay.resume();
                }
                return;
            }
            attachment.overlay.destroy();
            attachment.overlay = null;
        }
        if (!active) {
            return;
        }
        PluginScreenOverlay overlay = attachment.mainNavigation
                ? PluginScreenOverlay.createMainNavigation(
                        attachment.fragment,
                        provider,
                        attachment.root,
                        attachment.heightPx)
                : PluginScreenOverlay.create(
                        attachment.fragment,
                        attachment.key,
                        provider,
                        attachment.root);
        if (overlay == null) {
            return;
        }
        if (!isCurrent(runtime, attachment.key, provider, Permissions.UI_SCREENS)) {
            overlay.destroy();
            return;
        }
        overlay.attachTo(attachment.root);
        attachment.overlay = overlay;
    }

    private static void destroyAttachment(Attachment attachment) {
        if (attachment.overlay != null) {
            attachment.overlay.destroy();
            attachment.overlay = null;
        }
        detachSlots(attachment);
        attachment.slots = null;
    }

    private static Attachment removeAttachment(BaseFragment fragment) {
        Attachment attachment = state().attachments.remove(fragment);
        attachedAny = !state().attachments.isEmpty();
        return attachment;
    }

    private static boolean isCurrent(
            PluginScreenRuntime runtime,
            ScreenKey key,
            PluginScreenRegistry.Provider provider,
            String permission
    ) {
        if (!runtime.overridesEnabled() || runtime.screens().provider(key) != provider) {
            return false;
        }
        PluginRuntime pluginRuntime = PluginRuntime.peek();
        PluginContext plugin = pluginRuntime != null
                ? pluginRuntime.pluginContext(provider.pluginId())
                : null;
        return plugin != null && plugin.permissions().isGranted(permission);
    }

    private static boolean isAllowed(BaseFragment fragment) {
        return isAllowed(fragment, false);
    }

    private static boolean isAllowed(BaseFragment fragment, boolean navigation) {
        if (fragment == null) {
            return false;
        }
        boolean secretChat = fragment instanceof ChatActivity
                && (((ChatActivity) fragment).isSecretChat()
                || DialogObject.isEncryptedDialog(((ChatActivity) fragment).getDialogId()));
        boolean preview = fragment.isInPreviewMode() || fragment.getInPassivePreviewMode();
        int account = fragment.getCurrentAccount();
        boolean accountActivated = UserConfig.isValidAccount(account)
                && UserConfig.getInstance(account).isClientActivated();
        String className = fragment.getClass().getName();
        boolean appLocked = SharedConfig.appLocked;
        int activatedAccounts = UserConfig.getActivatedAccountsCount();
        return navigation
                ? PluginScreenPolicy.allowsNavigation(
                        className,
                        appLocked,
                        activatedAccounts,
                        accountActivated,
                        secretChat,
                        preview)
                : PluginScreenPolicy.allows(
                        className,
                        appLocked,
                        activatedAccounts,
                        accountActivated,
                        secretChat,
                        preview);
    }

    private static int footerOffset(BaseFragment fragment, View root) {
        boolean mainTabs = (fragment instanceof DialogsActivity
                && ((DialogsActivity) fragment).hasMainTabs)
                || (fragment instanceof SettingsActivity
                && ((SettingsActivity) fragment).hasMainTabs);
        return mainTabs
                ? MainTabsActivity.mainNavigationHeightPx()
                        + navigationBarInset(root)
                : 0;
    }

    private static int headerOffset(BaseFragment fragment) {
        View header = fragment.getSimpleActionBar() != null
                ? fragment.getSimpleActionBar()
                : fragment.getActionBar();
        if (header == null || header.getVisibility() != View.VISIBLE) {
            return 0;
        }
        int height = header.getMeasuredHeight();
        if (height <= 0) {
            height = ActionBar.getCurrentActionBarHeight();
        }
        int statusBar = statusBarInset(header);
        int statusBarThreshold = ActionBar.getCurrentActionBarHeight() + statusBar / 2;
        return height >= statusBarThreshold ? height : height + statusBar;
    }

    private static int statusBarInset(View view) {
        WindowInsets insets = view.getRootWindowInsets();
        int inset = insets != null ? insets.getSystemWindowInsetTop() : 0;
        if (inset > 0) {
            return inset;
        }
        int resourceId = view.getResources().getIdentifier(
                "status_bar_height", "dimen", "android");
        if (resourceId > 0) {
            return view.getResources().getDimensionPixelSize(resourceId);
        }
        return AndroidUtilities.statusBarHeight;
    }

    private static int navigationBarInset(View view) {
        WindowInsets insets = view.getRootWindowInsets();
        int inset = insets != null ? insets.getSystemWindowInsetBottom() : 0;
        if (inset > 0) {
            return inset;
        }
        int resourceId = view.getResources().getIdentifier(
                "navigation_bar_height", "dimen", "android");
        if (resourceId > 0) {
            return view.getResources().getDimensionPixelSize(resourceId);
        }
        return AndroidUtilities.navigationBarHeight;
    }

    private static ScreenKey keyFor(BaseFragment fragment) {
        if (fragment instanceof DialogsActivity) {
            return ScreenKey.CHAT_LIST;
        }
        if (fragment instanceof ChatActivity) {
            return ScreenKey.CHAT;
        }
        if (fragment instanceof SettingsActivity) {
            return ScreenKey.SETTINGS;
        }
        if (fragment instanceof ProfileActivity || fragment instanceof ProfileActivity2) {
            return ScreenKey.PROFILE;
        }
        return null;
    }

    private static List<PluginScreenHostFragment> hostScreenSnapshot() {
        synchronized (state().hostScreens) {
            return new ArrayList<>(state().hostScreens);
        }
    }

    private static void postToMain(Runnable action) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action.run();
        } else {
            state().main.post(action);
        }
    }

    private static final class ChatMount {
        private final ViewGroup composerParent;

        private ChatMount(ViewGroup composerParent) {
            this.composerParent = composerParent;
        }
    }

    private static final class Attachment {
        private final BaseFragment fragment;
        private final ScreenKey key;
        private final ViewGroup root;
        private boolean mainNavigation;
        private int heightPx;
        private PluginScreenOverlay overlay;
        private Map<SlotKey, PluginSlotHost> slots;

        private Attachment(BaseFragment fragment, ScreenKey key, ViewGroup root) {
            this.fragment = fragment;
            this.key = key;
            this.root = root;
        }

        private boolean hasSlots() {
            return slots != null && !slots.isEmpty();
        }
    }
}
