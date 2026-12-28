import type { Permission, PermissionRisk } from "./permissions.js";

export const ErrorCode = {
  E_MANIFEST: "E_MANIFEST",
  E_FORMAT: "E_FORMAT",
  E_PERMISSION: "E_PERMISSION",
  E_PLATFORM: "E_PLATFORM",
  E_PAYLOAD: "E_PAYLOAD",
  E_DEX: "E_DEX",
  E_SIGNATURE: "E_SIGNATURE",
  E_UNSIGNED: "E_UNSIGNED",
  E_KEY_MISMATCH: "E_KEY_MISMATCH",
  E_DOWNGRADE: "E_DOWNGRADE",
  E_TOO_LARGE: "E_TOO_LARGE",
  E_UNSAFE_PATH: "E_UNSAFE_PATH",
  E_DUPLICATE_ENTRY: "E_DUPLICATE_ENTRY",
  E_UNSUPPORTED: "E_UNSUPPORTED",
  E_UNSUPPORTED_KIND: "E_UNSUPPORTED_KIND",
  E_UNSUPPORTED_API: "E_UNSUPPORTED_API",
  E_INVALID_ARGUMENT: "E_INVALID_ARGUMENT",
  E_TELEGRAM: "E_TELEGRAM",
  E_TIMEOUT: "E_TIMEOUT",
  E_RATE_LIMITED: "E_RATE_LIMITED",
  E_LIMIT: "E_LIMIT",
  E_BRIDGE: "E_BRIDGE",
  E_PROTOCOL: "E_PROTOCOL",
  E_SANDBOX: "E_SANDBOX",
  E_NOT_FOUND: "E_NOT_FOUND",
  E_NETWORK: "E_NETWORK",
  E_STORAGE: "E_STORAGE",
} as const;

export type ErrorCode = (typeof ErrorCode)[keyof typeof ErrorCode];

export const ERROR_DESCRIPTIONS: Readonly<Record<ErrorCode, string>> = {
  E_MANIFEST: "Missing field, wrong type, invalid ID or duplicate permission in plugin.json",
  E_FORMAT: "Package formatVersion is not 1",
  E_PERMISSION: "Unknown, blocked or missing permission grant",
  E_PLATFORM: "Code plugin does not declare android in platforms",
  E_PAYLOAD: "Missing classes.dex or script/main.js payload",
  E_DEX: "Invalid DEX magic, unsupported DEX version or multiple dex files",
  E_SIGNATURE: "Missing, invalid or cross-key package signature",
  E_UNSIGNED: "Unsigned package rejected outside developer mode",
  E_KEY_MISMATCH: "Update signed with a different key than the installed plugin",
  E_DOWNGRADE: "versionCode is not higher than the installed plugin",
  E_TOO_LARGE: "Package, entry, asset or compression ratio limit exceeded",
  E_UNSAFE_PATH: "Path traversal, absolute path, backslash, symlink or non-NFC entry",
  E_DUPLICATE_ENTRY: "Duplicate ZIP entry in package",
  E_UNSUPPORTED: "Capability is unavailable or removed in this host build",
  E_UNSUPPORTED_KIND: "Removed package kind (such as theme); use java/ts with ui.appearance",
  E_UNSUPPORTED_API: "Unsupported API version, minHost range or bridge method",
  E_INVALID_ARGUMENT: "Invalid argument or malformed JSON payload",
  E_TELEGRAM: "Telegram server rejected the action or account lacks rights",
  E_TIMEOUT: "Host call, script callback or native call exceeded its time budget",
  E_RATE_LIMITED: "Plugin hit a host rate limit",
  E_LIMIT: "Plugin exceeded timer, subscription, slot or node count limit",
  E_BRIDGE: "Unexpected host bridge error",
  E_PROTOCOL: "Bridge response exceeded limits or returned non-JSON value",
  E_SANDBOX: "Sandbox violation such as prototype pollution keys in bridge payload",
  E_NOT_FOUND: "Requested entity or file was not found",
  E_NETWORK: "Network request or WebSocket failure",
  E_STORAGE: "Plugin storage failure",
};

export const HostIcon = {
  MSG_INFO: "msg_info",
  MSG_SETTINGS: "msg_settings",
  MSG_DELETE: "msg_delete",
  MSG_ADD: "msg_add",
  MSG_STATS: "msg_stats",
  MSG_SHARE: "msg_share",
  MSG_FORWARD: "msg_forward",
  MSG_GALLERY: "msg_gallery",
  MSG_DOWNLOAD: "msg_download",
  MSG_COPY: "msg_copy",
  MSG_HELP: "msg_help",
  MSG_QUESTION: "msg_question",
  MSG_TRANSLATE: "msg_translate",
  MSG_PREMIUM_TRANSLATE: "msg_premium_translate",
  NEXT_PLUGIN_MANAGER: "next_plugin_manager",
  NEXT_WS_PROXY: "next_ws_proxy",
} as const;

export type HostIcon = (typeof HostIcon)[keyof typeof HostIcon];

export const AppearanceToken = {
  WINDOW_BACKGROUND: "window.background",
  WINDOW_BACKGROUND_GRAY: "window.backgroundGray",
  ACTION_BAR_BACKGROUND: "actionBar.background",
  ACTION_BAR_TEXT: "actionBar.text",
  CHAT_BACKGROUND: "chat.background",
  CHAT_BUBBLE_IN: "chat.bubbleIn",
  CHAT_BUBBLE_OUT: "chat.bubbleOut",
  CHAT_BUBBLE_TEXT_IN: "chat.bubbleTextIn",
  CHAT_BUBBLE_TEXT_OUT: "chat.bubbleTextOut",
  CHAT_SERVICE: "chat.service",
  TEXT_PRIMARY: "text.primary",
  TEXT_SECONDARY: "text.secondary",
  TEXT_DISABLED: "text.disabled",
  ACCENT: "accent",
  DIVIDER: "divider",
  LINK: "link",
  BUTTON_BACKGROUND: "button.background",
  BUTTON_TEXT: "button.text",
  BADGE: "badge",
  DIALOG_BACKGROUND: "dialog.background",
  DIALOG_TEXT: "dialog.text",
  NOTIFICATION_BACKGROUND: "notification.background",
  SELECTION_BACKGROUND: "selection.background",
  DANGER: "danger",
  WARNING: "warning",
  SUCCESS: "success",
} as const;

export type AppearanceToken = (typeof AppearanceToken)[keyof typeof AppearanceToken];

export const COMMON_THEME_KEYS: Readonly<Record<string, readonly string[]>> = {
  window: [
    "windowBackgroundWhite",
    "windowBackgroundGray",
    "windowBackgroundWhiteBlackText",
    "windowBackgroundWhiteGrayText",
    "windowBackgroundWhiteGrayText2",
    "windowBackgroundWhiteGrayText4",
    "windowBackgroundWhiteLinkText",
    "windowBackgroundWhiteBlueText",
    "windowBackgroundWhiteBlueHeader",
    "windowBackgroundWhiteValueText",
    "windowBackgroundWhiteGreenText",
    "windowBackgroundWhiteHintText",
    "windowBackgroundWhiteGrayIcon",
    "divider",
    "switchTrackChecked",
    "listSelectorSDK21",
    "text_RedRegular",
    "color_orange",
  ],
  actionBar: [
    "actionBarDefault",
    "actionBarDefaultIcon",
    "actionBarDefaultTitle",
    "actionBarDefaultSubtitle",
    "actionBarDefaultSelector",
    "actionBarDefaultSubmenuBackground",
    "actionBarDefaultSubmenuItem",
  ],
  chats: [
    "chats_name",
    "chats_message",
    "chats_date",
    "chats_unreadCounter",
    "chats_unreadCounterMuted",
    "chats_unreadCounterText",
    "chats_actionBackground",
    "chats_actionPressedBackground",
    "chats_actionMessage",
    "chats_draft",
  ],
  chat: [
    "chat_wallpaper",
    "chat_inBubble",
    "chat_inBubbleSelected",
    "chat_inBubbleShadow",
    "chat_outBubble",
    "chat_outBubbleSelected",
    "chat_outBubbleShadow",
    "chat_messageTextIn",
    "chat_messageTextOut",
    "chat_messageLinkIn",
    "chat_messageLinkOut",
    "chat_messagePanelBackground",
    "chat_messagePanelText",
    "chat_messagePanelHint",
    "chat_messagePanelIcons",
    "chat_messagePanelSend",
    "chat_serviceBackground",
    "chat_serviceBackgroundSelected",
    "chat_topPanelBackground",
    "chat_topPanelTitle",
    "chat_topPanelMessage",
    "chat_topPanelLine",
  ],
  dialogs: [
    "dialogBackground",
    "dialogBackgroundGray",
    "dialogTextBlack",
    "dialogTextGray2",
    "dialogTextGray4",
    "dialogTextBlue2",
    "dialogTextLink",
    "dialogButton",
    "dialogGrayLine",
    "dialogInputFieldActivated",
  ],
  glass: [
    "glass_targetMainTabs",
    "glass_targetMainTopPanel",
  ],
  buttons: [
    "featuredStickers_addButton",
    "featuredStickers_addButton2",
    "featuredStickers_addButtonPressed",
    "featuredStickers_buttonText",
  ],
};

export const ResourceIconTarget = {
  CHAT_ACTION_REPLY: "chat.action.reply",
  CHAT_ACTION_FORWARD: "chat.action.forward",
  CHAT_ACTION_DELETE: "chat.action.delete",
  SETTINGS_ICON: "settings.icon",
  TAB_CHAT: "tab.chat",
  TAB_CONTACTS: "tab.contacts",
  TAB_PROFILE: "tab.profile",
  CHATLIST_BADGE: "chatlist.badge",
} as const;

export type ResourceIconTarget = (typeof ResourceIconTarget)[keyof typeof ResourceIconTarget];

export const ResourceStringKey = {
  APP_NAME: "app.name",
  SETTINGS_TITLE: "settings.title",
  SETTINGS_GENERAL: "settings.general",
  CHAT_LIST_TITLE: "chat_list.title",
  TAB_CHATS: "tab.chats",
  TAB_CONTACTS: "tab.contacts",
  PROFILE_TITLE: "profile.title",
} as const;

export type ResourceStringKey = (typeof ResourceStringKey)[keyof typeof ResourceStringKey];

export const RESOURCE_STRING_PLUGIN_PREFIX = "plugin.ui.";

export const DENIED_STRING_PREFIXES = [
  "login.",
  "passcode.",
  "payment.",
  "permission.",
  "consent.",
  "warning.",
  "secret.",
  "plugin_manager.",
] as const;

export interface SurfaceCatalogEntry {
  readonly key: string;
  readonly wired: boolean;
  readonly requiredPermissions: readonly Permission[];
  readonly description: string;
}

export const SCREEN_CATALOG: readonly SurfaceCatalogEntry[] = [
  { key: "chat_list", wired: true, requiredPermissions: ["ui.screens", "chats.read"], description: "Main chat list screen" },
  { key: "chat", wired: true, requiredPermissions: ["ui.screens", "chats.read", "messages.read"], description: "Conversation screen" },
  { key: "settings", wired: true, requiredPermissions: ["ui.screens"], description: "Main settings screen" },
  { key: "profile", wired: true, requiredPermissions: ["ui.screens", "users.read"], description: "User or chat profile screen" },
  { key: "main_navigation", wired: true, requiredPermissions: ["ui.screens"], description: "Bottom main navigation tab bar" },
  { key: "contacts", wired: false, requiredPermissions: ["ui.screens", "users.read"], description: "Catalogued contacts screen" },
  { key: "chat_topics", wired: false, requiredPermissions: ["ui.screens", "chats.read", "messages.read"], description: "Catalogued forum topics screen" },
  { key: "chat_edit", wired: false, requiredPermissions: ["ui.screens", "chats.admin"], description: "Catalogued chat edit screen" },
  { key: "chat_members", wired: false, requiredPermissions: ["ui.screens", "chats.members.read"], description: "Catalogued chat members screen" },
  { key: "invite_links", wired: false, requiredPermissions: ["ui.screens", "chats.admin"], description: "Catalogued invite links screen" },
  { key: "group_create", wired: false, requiredPermissions: ["ui.screens", "chats.create"], description: "Catalogued group creation screen" },
  { key: "channel_create", wired: false, requiredPermissions: ["ui.screens", "chats.create"], description: "Catalogued channel creation screen" },
  { key: "theme", wired: false, requiredPermissions: ["ui.screens"], description: "Catalogued theme screen" },
  { key: "data", wired: false, requiredPermissions: ["ui.screens"], description: "Catalogued data settings screen" },
];

export const SLOT_CATALOG: readonly SurfaceCatalogEntry[] = [
  { key: "chat_list_header", wired: true, requiredPermissions: ["ui.chatlist"], description: "Header above chat list" },
  { key: "chat_list_footer", wired: true, requiredPermissions: ["ui.chatlist"], description: "Footer below chat list" },
  { key: "settings_header", wired: true, requiredPermissions: ["ui.settings"], description: "Header above settings" },
  { key: "settings_footer", wired: true, requiredPermissions: ["ui.settings"], description: "Footer below settings" },
  { key: "chat_header", wired: true, requiredPermissions: ["ui.chat"], description: "Header inside chat screen" },
  { key: "chat_composer", wired: true, requiredPermissions: ["ui.chat"], description: "Slot above/near message composer" },
  { key: "profile_header", wired: true, requiredPermissions: ["ui.profile"], description: "Header inside profile screen" },
  { key: "main_navigation_start", wired: true, requiredPermissions: ["ui.screens"], description: "Leading slot on main tab bar" },
  { key: "main_navigation_end", wired: true, requiredPermissions: ["ui.screens"], description: "Trailing slot on main tab bar" },
  { key: "chat_list_item_badge", wired: false, requiredPermissions: ["ui.chatlist"], description: "Catalogued per-cell chat badge slot" },
  { key: "message_bubble_header", wired: false, requiredPermissions: ["ui.chat"], description: "Catalogued per-bubble header slot" },
  { key: "message_bubble_footer", wired: false, requiredPermissions: ["ui.chat"], description: "Catalogued per-bubble footer slot" },
  { key: "notification_footer", wired: false, requiredPermissions: ["notifications.manage"], description: "Catalogued notification footer slot" },
];

export interface PermissionCatalogEntry {
  readonly name: Permission;
  readonly risk: PermissionRisk;
  readonly defaultGranted: boolean;
  readonly requiresMinHost: boolean;
  readonly description: string;
  readonly apis: readonly string[];
}

export const PERMISSION_CATALOG: readonly PermissionCatalogEntry[] = [
  { name: "ui.settings", risk: "low", defaultGranted: true, requiresMinHost: false, description: "Settings entry and settings slots", apis: ["ctx.contributions.addSettingsEntry", "settings_header", "settings_footer"] },
  { name: "ui.appearance", risk: "low", defaultGranted: true, requiresMinHost: false, description: "Theme colors, blur, avatar shape, main navigation style and phone masking", apis: ["ctx.appearance.*"] },
  { name: "ui.resources", risk: "high", defaultGranted: false, requiresMinHost: true, description: "Fonts, sounds, wallpapers, icons, haptics, motion and system chrome", apis: ["ctx.resources.*", "ctx.fonts.*", "ctx.wallpapers.*"] },
  { name: "ui.strings", risk: "high", defaultGranted: false, requiresMinHost: true, description: "Allowlisted UI string overrides", apis: ["ctx.resources.apply"] },
  { name: "ui.chat", risk: "medium", defaultGranted: false, requiresMinHost: false, description: "Message actions, chat toolbar actions, message menu provider and chat slots", apis: ["ctx.contributions.addMessageAction", "ctx.contributions.addChatToolbarAction", "ctx.contributions.addMessageMenuProvider"] },
  { name: "ui.chatlist", risk: "medium", defaultGranted: false, requiresMinHost: false, description: "Chat list slots", apis: ["chat_list_header", "chat_list_footer"] },
  { name: "ui.profile", risk: "medium", defaultGranted: false, requiresMinHost: false, description: "Profile header slot", apis: ["profile_header"] },
  { name: "ui.drawer", risk: "low", defaultGranted: true, requiresMinHost: false, description: "Reserved drawer contribution permission", apis: [] },
  { name: "ui.composer", risk: "medium", defaultGranted: false, requiresMinHost: false, description: "Composer UI contribution permission", apis: [] },
  { name: "ui.screens", risk: "high", defaultGranted: false, requiresMinHost: false, description: "Replace catalogue screens and main navigation slots", apis: ["ctx.screens.replace", "main_navigation_start", "main_navigation_end"] },
  { name: "ui.overlay", risk: "high", defaultGranted: false, requiresMinHost: true, description: "Floating overlay layer above app UI", apis: ["ctx.overlays.show"] },
  { name: "ui.custom_screens", risk: "low", defaultGranted: true, requiresMinHost: false, description: "Open plugin-owned full-screen views", apis: ["ctx.screens.openCustom", "AndroidHost.openScreen"] },
  { name: "messages.read", risk: "high", defaultGranted: false, requiresMinHost: false, description: "Read message text, snapshots and message events", apis: ["messages.getMessage", "messages.getMessages", "messages.searchMessages", "events:message_*"] },
  { name: "messages.send", risk: "high", defaultGranted: false, requiresMinHost: false, description: "Send text and media, outgoing interceptor, typing and drafts", apis: ["messages.sendText", "messages.sendMedia", "messages.forwardMessages", "ctx.interceptors.outgoing"] },
  { name: "messages.modify", risk: "high", defaultGranted: false, requiresMinHost: false, description: "Edit and delete messages", apis: ["messages.editText", "messages.deleteMessages"] },
  { name: "messages.react", risk: "medium", defaultGranted: false, requiresMinHost: true, description: "Add and remove message reactions", apis: ["messages.sendReaction"] },
  { name: "messages.automation", risk: "critical", defaultGranted: false, requiresMinHost: true, description: "Automation rules engine", apis: ["ctx.automation.*"] },
  { name: "messages.deleted", risk: "high", defaultGranted: false, requiresMinHost: true, description: "Retained deleted-message vault", apis: ["ctx.deletedMessages.*"] },
  { name: "protected.content", risk: "critical", defaultGranted: false, requiresMinHost: true, description: "Save protected media and copy protected messages (excludes secret chats)", apis: ["ctx.protectedContent.*"] },
  { name: "messages.background", risk: "critical", defaultGranted: false, requiresMinHost: false, description: "Legacy inert permission kept for backward compatibility", apis: [] },
  { name: "chats.read", risk: "medium", defaultGranted: false, requiresMinHost: false, description: "Dialog snapshots, search, permissions and chat open/close/title events", apis: ["chats.getDialog", "chats.getDialogs", "chats.searchDialogs", "chats.getDialogByUsername", "chats.permissions", "ui.pickChat"] },
  { name: "chats.members.read", risk: "high", defaultGranted: false, requiresMinHost: true, description: "Chat member lists and member/admin change events", apis: ["chats.getMembers", "events:chat_member", "events:chat_admin_changed"] },
  { name: "chats.join", risk: "medium", defaultGranted: false, requiresMinHost: true, description: "Join and leave public chats", apis: ["chats.join", "chats.leave"] },
  { name: "chats.create", risk: "high", defaultGranted: false, requiresMinHost: true, description: "Create groups and channels", apis: ["chats.createGroup", "chats.createChannel"] },
  { name: "chats.admin", risk: "critical", defaultGranted: false, requiresMinHost: true, description: "Ban, mute, promote, restrict, pin, edit info, invite links and delete", apis: ["ctx.chatAdmin.*"] },
  { name: "users.read", risk: "medium", defaultGranted: false, requiresMinHost: false, description: "User snapshots, search, bio and profile screen context", apis: ["ctx.users.*"] },
  { name: "contacts.read", risk: "high", defaultGranted: false, requiresMinHost: false, description: "Read-only device contacts", apis: ["ctx.contacts.list"] },
  { name: "media.read", risk: "high", defaultGranted: false, requiresMinHost: false, description: "Pick files and read packaged assets", apis: ["ctx.media.pickFile", "ctx.media.readAsset"] },
  { name: "media.write", risk: "high", defaultGranted: false, requiresMinHost: false, description: "Send photos, documents, voice and stickers", apis: ["ctx.media.sendPhoto", "ctx.media.sendDocument", "ctx.media.sendVoice", "ctx.media.sendSticker"] },
  { name: "media.playback", risk: "low", defaultGranted: true, requiresMinHost: true, description: "Audio playback", apis: ["ctx.media.openPlayer"] },
  { name: "media.record", risk: "high", defaultGranted: false, requiresMinHost: true, description: "Voice recording", apis: ["ctx.media.startVoiceRecording"] },
  { name: "media.camera", risk: "high", defaultGranted: false, requiresMinHost: true, description: "Camera photo capture", apis: ["ctx.media.capturePhoto"] },
  { name: "media.tts", risk: "low", defaultGranted: true, requiresMinHost: true, description: "Text-to-speech synthesis", apis: ["ctx.media.speak", "ctx.media.stopSpeaking", "ctx.media.isSpeaking"] },
  { name: "notifications.read", risk: "high", defaultGranted: false, requiresMinHost: false, description: "Notification snapshots and events", apis: ["ctx.notifications.list", "events:notification"] },
  { name: "notifications.manage", risk: "medium", defaultGranted: false, requiresMinHost: false, description: "Cancel, update and intercept notifications", apis: ["ctx.notifications.cancel", "ctx.notifications.update", "ctx.interceptors.notification"] },
  { name: "accounts.list", risk: "low", defaultGranted: true, requiresMinHost: false, description: "List signed-in accounts and current account index", apis: ["ctx.accounts.list", "ctx.accounts.current"] },
  { name: "accounts.switch", risk: "medium", defaultGranted: false, requiresMinHost: false, description: "Reserved account switching permission (not implemented in host)", apis: [] },
  { name: "telegram.actions", risk: "high", defaultGranted: false, requiresMinHost: false, description: "Mark read, pin, mute and archive dialogs", apis: ["messages.markAsRead", "chats.pinDialog", "chats.muteDialog", "chats.archiveDialog"] },
  { name: "privacy.control", risk: "high", defaultGranted: false, requiresMinHost: true, description: "Presence, typing, read receipts, story views and send delay", apis: ["ctx.privacy.*"] },
  { name: "transfer.speed", risk: "high", defaultGranted: false, requiresMinHost: true, description: "Download and upload speed boost controls within native connection limits", apis: ["TransferSpeedHost"] },
  { name: "network", risk: "medium", defaultGranted: false, requiresMinHost: false, description: "HTTPS HTTP requests and WSS WebSockets", apis: ["ctx.http.request", "ctx.webSockets.connect"] },
  { name: "clipboard.read", risk: "high", defaultGranted: false, requiresMinHost: true, description: "Read plain text from clipboard", apis: ["ctx.clipboard.read"] },
  { name: "clipboard.write", risk: "low", defaultGranted: true, requiresMinHost: true, description: "Copy plain text to clipboard", apis: ["ctx.clipboard.write", "ctx.ui.copyToClipboard"] },
  { name: "location", risk: "high", defaultGranted: false, requiresMinHost: true, description: "One-shot device location", apis: ["ctx.location.lastKnown", "ctx.location.requestCurrent"] },
  { name: "files.read", risk: "low", defaultGranted: true, requiresMinHost: true, description: "Read files inside plugin sandbox", apis: ["ctx.files.list", "ctx.files.read", "ctx.files.stat", "ctx.files.usage"] },
  { name: "files.write", risk: "high", defaultGranted: false, requiresMinHost: true, description: "Write and delete files inside plugin sandbox", apis: ["ctx.files.write", "ctx.files.delete", "ctx.files.mkdir"] },
  { name: "background", risk: "medium", defaultGranted: false, requiresMinHost: false, description: "Background work permission", apis: ["ctx.scheduler.*"] },
  { name: "internal.access", risk: "critical", defaultGranted: false, requiresMinHost: true, description: "Unstable InternalHost facade (java and hybrid only)", apis: ["InternalHost"] },
];

export interface EventCatalogEntry {
  readonly name: string;
  readonly requiredPermission: Permission | null;
  readonly description: string;
}

export const EVENT_CATALOG: readonly EventCatalogEntry[] = [
  { name: "message_received", requiredPermission: "messages.read", description: "Incoming message (non-secret chats)" },
  { name: "message_sent", requiredPermission: "messages.read", description: "Outgoing message (non-secret chats)" },
  { name: "message_edited", requiredPermission: "messages.read", description: "Message text or caption edited" },
  { name: "message_deleted", requiredPermission: "messages.read", description: "Message deleted" },
  { name: "message_send_failed", requiredPermission: null, description: "Sending a message failed" },
  { name: "message_action", requiredPermission: null, description: "User tapped a nextgram://action/... link belonging to this plugin" },
  { name: "message_reaction", requiredPermission: "messages.read", description: "Message reaction changed" },
  { name: "message_pinned", requiredPermission: "messages.read", description: "Message pinned or unpinned" },
  { name: "message_read", requiredPermission: "messages.read", description: "Messages marked read" },
  { name: "chat_opened", requiredPermission: "chats.read", description: "User opened a chat" },
  { name: "chat_closed", requiredPermission: "chats.read", description: "User closed a chat" },
  { name: "chat_title_changed", requiredPermission: "chats.read", description: "Chat title updated" },
  { name: "chat_member", requiredPermission: "chats.members.read", description: "Chat member joined, left or was banned" },
  { name: "chat_admin_changed", requiredPermission: "chats.members.read", description: "Chat admin rights changed" },
  { name: "theme_changed", requiredPermission: null, description: "App theme changed" },
  { name: "account", requiredPermission: null, description: "Account started or stopped" },
  { name: "plugin_state", requiredPermission: null, description: "A plugin was enabled or disabled" },
  { name: "app_lifecycle", requiredPermission: null, description: "App lifecycle event" },
  { name: "resource_changed", requiredPermission: "ui.resources", description: "Active resource overrides changed" },
  { name: "automation", requiredPermission: "messages.automation", description: "Automation rule status event" },
  { name: "notification", requiredPermission: "notifications.read", description: "Incoming notification event" },
];
