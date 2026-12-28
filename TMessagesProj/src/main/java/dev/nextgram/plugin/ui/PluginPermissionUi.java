package dev.nextgram.plugin.ui;

import org.telegram.messenger.R;

import dev.nextgram.plugin.v1.Permissions;

public final class PluginPermissionUi {

    private PluginPermissionUi() {
    }

    public static int titleRes(String permission) {
        switch (permission) {
            case Permissions.UI_SETTINGS: return R.string.NextGramPluginPermissionUiSettings;
            case Permissions.UI_APPEARANCE: return R.string.NextGramPluginPermissionUiAppearance;
            case Permissions.UI_CHAT: return R.string.NextGramPluginPermissionUiChat;
            case Permissions.UI_CHATLIST: return R.string.NextGramPluginPermissionUiChatlist;
            case Permissions.UI_PROFILE: return R.string.NextGramPluginPermissionUiProfile;
            case Permissions.UI_DRAWER: return R.string.NextGramPluginPermissionUiDrawer;
            case Permissions.UI_COMPOSER: return R.string.NextGramPluginPermissionUiComposer;
            case Permissions.UI_SCREENS: return R.string.NextGramPluginPermissionUiScreens;
            case Permissions.UI_OVERLAY: return R.string.NextGramPluginPermissionUiOverlay;
            case Permissions.UI_CUSTOM_SCREENS: return R.string.NextGramPluginPermissionUiCustomScreens;
            case Permissions.UI_RESOURCES: return R.string.NextGramPluginPermissionUiResources;
            case Permissions.UI_STRINGS: return R.string.NextGramPluginPermissionUiStrings;
            case Permissions.MESSAGES_REACT: return R.string.NextGramPluginPermissionMessagesReact;
            case Permissions.MESSAGES_AUTOMATION: return R.string.NextGramPluginPermissionMessagesAutomation;
            case Permissions.MESSAGES_DELETED: return R.string.NextGramPluginPermissionMessagesDeleted;
            case Permissions.PROTECTED_CONTENT: return R.string.NextGramPluginPermissionProtectedContent;
            case Permissions.CHATS_MEMBERS_READ: return R.string.NextGramPluginPermissionChatsMembersRead;
            case Permissions.CHATS_CREATE: return R.string.NextGramPluginPermissionChatsCreate;
            case Permissions.CHATS_JOIN: return R.string.NextGramPluginPermissionChatsJoin;
            case Permissions.CHATS_ADMIN: return R.string.NextGramPluginPermissionChatsAdmin;
            case Permissions.INTERNAL_ACCESS: return R.string.NextGramPluginPermissionInternalAccess;
            case Permissions.MESSAGES_READ: return R.string.NextGramPluginPermissionMessagesRead;
            case Permissions.MESSAGES_SEND: return R.string.NextGramPluginPermissionMessagesSend;
            case Permissions.MESSAGES_MODIFY: return R.string.NextGramPluginPermissionMessagesModify;
            case Permissions.MESSAGES_BACKGROUND: return R.string.NextGramPluginPermissionMessagesBackground;
            case Permissions.CHATS_READ: return R.string.NextGramPluginPermissionChatsRead;
            case Permissions.USERS_READ: return R.string.NextGramPluginPermissionUsersRead;
            case Permissions.CONTACTS_READ: return R.string.NextGramPluginPermissionContactsRead;
            case Permissions.MEDIA_READ: return R.string.NextGramPluginPermissionMediaRead;
            case Permissions.MEDIA_WRITE: return R.string.NextGramPluginPermissionMediaWrite;
            case Permissions.MEDIA_PLAYBACK: return R.string.NextGramPluginPermissionMediaPlayback;
            case Permissions.MEDIA_RECORD: return R.string.NextGramPluginPermissionMediaRecord;
            case Permissions.MEDIA_CAMERA: return R.string.NextGramPluginPermissionMediaCamera;
            case Permissions.MEDIA_TTS: return R.string.NextGramPluginPermissionMediaTts;
            case Permissions.NOTIFICATIONS_READ: return R.string.NextGramPluginPermissionNotificationsRead;
            case Permissions.NOTIFICATIONS_MANAGE: return R.string.NextGramPluginPermissionNotificationsManage;
            case Permissions.ACCOUNTS_LIST: return R.string.NextGramPluginPermissionAccountsList;
            case Permissions.ACCOUNTS_SWITCH: return R.string.NextGramPluginPermissionAccountsSwitch;
            case Permissions.TELEGRAM_ACTIONS: return R.string.NextGramPluginPermissionTelegramActions;
            case Permissions.PRIVACY_CONTROL: return R.string.NextGramPluginPermissionPrivacyControl;
            case Permissions.TRANSFER_SPEED: return R.string.NextGramPluginPermissionTransferSpeed;
            case Permissions.NETWORK: return R.string.NextGramPluginPermissionNetwork;
            case Permissions.CLIPBOARD_READ: return R.string.NextGramPluginPermissionClipboardRead;
            case Permissions.CLIPBOARD_WRITE: return R.string.NextGramPluginPermissionClipboardWrite;
            case Permissions.LOCATION: return R.string.NextGramPluginPermissionLocation;
            case Permissions.FILES_READ: return R.string.NextGramPluginPermissionFilesRead;
            case Permissions.FILES_WRITE: return R.string.NextGramPluginPermissionFilesWrite;
            case Permissions.BACKGROUND: return R.string.NextGramPluginPermissionBackground;
            default: return R.string.NextGramPluginsPermissions;
        }
    }

    public static int descriptionRes(String permission) {
        switch (permission) {
            case Permissions.UI_SETTINGS: return R.string.NextGramPluginPermissionUiSettingsDesc;
            case Permissions.UI_APPEARANCE: return R.string.NextGramPluginPermissionUiAppearanceDesc;
            case Permissions.UI_CHAT: return R.string.NextGramPluginPermissionUiChatDesc;
            case Permissions.UI_CHATLIST: return R.string.NextGramPluginPermissionUiChatlistDesc;
            case Permissions.UI_PROFILE: return R.string.NextGramPluginPermissionUiProfileDesc;
            case Permissions.UI_DRAWER: return R.string.NextGramPluginPermissionUiDrawerDesc;
            case Permissions.UI_COMPOSER: return R.string.NextGramPluginPermissionUiComposerDesc;
            case Permissions.UI_SCREENS: return R.string.NextGramPluginPermissionUiScreensDesc;
            case Permissions.UI_OVERLAY: return R.string.NextGramPluginPermissionUiOverlayDesc;
            case Permissions.UI_CUSTOM_SCREENS: return R.string.NextGramPluginPermissionUiCustomScreensDesc;
            case Permissions.UI_RESOURCES: return R.string.NextGramPluginPermissionUiResourcesDesc;
            case Permissions.UI_STRINGS: return R.string.NextGramPluginPermissionUiStringsDesc;
            case Permissions.MESSAGES_REACT: return R.string.NextGramPluginPermissionMessagesReactDesc;
            case Permissions.MESSAGES_AUTOMATION: return R.string.NextGramPluginPermissionMessagesAutomationDesc;
            case Permissions.MESSAGES_DELETED: return R.string.NextGramPluginPermissionMessagesDeletedDesc;
            case Permissions.PROTECTED_CONTENT: return R.string.NextGramPluginPermissionProtectedContentDesc;
            case Permissions.CHATS_MEMBERS_READ: return R.string.NextGramPluginPermissionChatsMembersReadDesc;
            case Permissions.CHATS_CREATE: return R.string.NextGramPluginPermissionChatsCreateDesc;
            case Permissions.CHATS_JOIN: return R.string.NextGramPluginPermissionChatsJoinDesc;
            case Permissions.CHATS_ADMIN: return R.string.NextGramPluginPermissionChatsAdminDesc;
            case Permissions.INTERNAL_ACCESS: return R.string.NextGramPluginPermissionInternalAccessDesc;
            case Permissions.MESSAGES_READ: return R.string.NextGramPluginPermissionMessagesReadDesc;
            case Permissions.MESSAGES_SEND: return R.string.NextGramPluginPermissionMessagesSendDesc;
            case Permissions.MESSAGES_MODIFY: return R.string.NextGramPluginPermissionMessagesModifyDesc;
            case Permissions.MESSAGES_BACKGROUND: return R.string.NextGramPluginPermissionMessagesBackgroundDesc;
            case Permissions.CHATS_READ: return R.string.NextGramPluginPermissionChatsReadDesc;
            case Permissions.USERS_READ: return R.string.NextGramPluginPermissionUsersReadDesc;
            case Permissions.CONTACTS_READ: return R.string.NextGramPluginPermissionContactsReadDesc;
            case Permissions.MEDIA_READ: return R.string.NextGramPluginPermissionMediaReadDesc;
            case Permissions.MEDIA_WRITE: return R.string.NextGramPluginPermissionMediaWriteDesc;
            case Permissions.MEDIA_PLAYBACK: return R.string.NextGramPluginPermissionMediaPlaybackDesc;
            case Permissions.MEDIA_RECORD: return R.string.NextGramPluginPermissionMediaRecordDesc;
            case Permissions.MEDIA_CAMERA: return R.string.NextGramPluginPermissionMediaCameraDesc;
            case Permissions.MEDIA_TTS: return R.string.NextGramPluginPermissionMediaTtsDesc;
            case Permissions.NOTIFICATIONS_READ: return R.string.NextGramPluginPermissionNotificationsReadDesc;
            case Permissions.NOTIFICATIONS_MANAGE: return R.string.NextGramPluginPermissionNotificationsManageDesc;
            case Permissions.ACCOUNTS_LIST: return R.string.NextGramPluginPermissionAccountsListDesc;
            case Permissions.ACCOUNTS_SWITCH: return R.string.NextGramPluginPermissionAccountsSwitchDesc;
            case Permissions.TELEGRAM_ACTIONS: return R.string.NextGramPluginPermissionTelegramActionsDesc;
            case Permissions.PRIVACY_CONTROL: return R.string.NextGramPluginPermissionPrivacyControlDesc;
            case Permissions.TRANSFER_SPEED: return R.string.NextGramPluginPermissionTransferSpeedDesc;
            case Permissions.NETWORK: return R.string.NextGramPluginPermissionNetworkDesc;
            case Permissions.CLIPBOARD_READ: return R.string.NextGramPluginPermissionClipboardReadDesc;
            case Permissions.CLIPBOARD_WRITE: return R.string.NextGramPluginPermissionClipboardWriteDesc;
            case Permissions.LOCATION: return R.string.NextGramPluginPermissionLocationDesc;
            case Permissions.FILES_READ: return R.string.NextGramPluginPermissionFilesReadDesc;
            case Permissions.FILES_WRITE: return R.string.NextGramPluginPermissionFilesWriteDesc;
            case Permissions.BACKGROUND: return R.string.NextGramPluginPermissionBackgroundDesc;
            default: return 0;
        }
    }

    public static int riskRes(String permission) {
        Permissions.Risk risk = Permissions.risk(permission);
        if (risk == null) {
            return R.string.NextGramPluginPermissionLow;
        }
        switch (risk) {
            case MEDIUM: return R.string.NextGramPluginPermissionMedium;
            case HIGH: return R.string.NextGramPluginPermissionHigh;
            case CRITICAL: return R.string.NextGramPluginPermissionCritical;
            default: return R.string.NextGramPluginPermissionLow;
        }
    }
}
