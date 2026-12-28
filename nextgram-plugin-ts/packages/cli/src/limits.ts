export const MAX_PACKAGE_BYTES = 64 * 1024 * 1024;
export const MAX_UNCOMPRESSED_BYTES = 192 * 1024 * 1024;
export const MAX_ENTRIES = 4096;
export const MAX_ENTRY_BYTES = 64 * 1024 * 1024;
export const MAX_MANIFEST_BYTES = 256 * 1024;
export const MAX_SCRIPT_BYTES = 8 * 1024 * 1024;
export const MAX_DEX_BYTES = 32 * 1024 * 1024;
export const MAX_ICON_BYTES = 2 * 1024 * 1024;
export const MAX_ICON_DIMENSION = 1024;
export const MAX_README_BYTES = 128 * 1024;
export const MAX_COMPRESSION_RATIO = 200;
export const MAX_UI_NODES = 10_000;
export const MAX_UI_DEPTH = 64;
export const MAX_STRING_LENGTH = 10_000;
export const MAX_CANVAS_OPS = 10_000;

export const ALLOWED_ROOTS = new Set([
  "plugin.json",
  "LICENSE",
  "CHANGELOG.md",
  "README.md",
  "android",
  "script",
  "assets",
  "i18n",
  "META-INF",
]);

export const ALLOWED_META_INF = new Set([
  "META-INF/MANIFEST.MF",
  "META-INF/NGP.SF",
  "META-INF/NGP.RSA",
  "META-INF/NGP.EC",
]);

export const PROHIBITED_EXTENSIONS = new Set([
  ".so",
  ".dylib",
  ".dll",
  ".apk",
  ".jar",
  ".ngp",
  ".sh",
  ".bat",
  ".cmd",
  ".ps1",
  ".svg",
  ".html",
  ".htm",
  ".js",
  ".mjs",
  ".cjs",
  ".xml",
  ".zip",
  ".gz",
  ".tar",
]);

export const RESOURCE_KINDS = [
  "font",
  "sound",
  "wallpaper",
  "icon",
  "strings",
  "haptics",
  "motion",
  "chrome",
] as const;

export const KNOWN_PERMISSIONS = new Set([
  "ui.settings",
  "ui.appearance",
  "ui.resources",
  "ui.strings",
  "ui.chat",
  "ui.chatlist",
  "ui.profile",
  "ui.drawer",
  "ui.composer",
  "ui.screens",
  "ui.overlay",
  "ui.custom_screens",
  "messages.read",
  "messages.send",
  "messages.modify",
  "messages.react",
  "messages.automation",
  "messages.deleted",
  "protected.content",
  "messages.background",
  "chats.read",
  "chats.members.read",
  "chats.create",
  "chats.join",
  "chats.admin",
  "users.read",
  "contacts.read",
  "media.read",
  "media.write",
  "media.playback",
  "media.record",
  "media.camera",
  "media.tts",
  "notifications.read",
  "notifications.manage",
  "accounts.list",
  "accounts.switch",
  "telegram.actions",
  "privacy.control",
  "transfer.speed",
  "network",
  "clipboard.read",
  "clipboard.write",
  "location",
  "files.read",
  "files.write",
  "background",
  "internal.access",
]);

export const BLOCKED_PERMISSIONS = new Set([
  "secret_chats",
  "passcode",
  "payments",
  "calls",
]);

export const NEW_PERMISSIONS = new Set([
  "ui.resources",
  "ui.strings",
  "ui.overlay",
  "messages.react",
  "chats.members.read",
  "chats.create",
  "chats.join",
  "chats.admin",
  "messages.automation",
  "messages.deleted",
  "protected.content",
  "media.playback",
  "media.record",
  "media.camera",
  "media.tts",
  "privacy.control",
  "transfer.speed",
  "clipboard.read",
  "clipboard.write",
  "location",
  "files.read",
  "files.write",
  "internal.access",
]);

export function formatBytes(bytes: number): string {
  if (bytes < 1024) {
    return `${bytes} B`;
  }
  if (bytes < 1024 * 1024) {
    return `${(bytes / 1024).toFixed(1)} KiB`;
  }
  return `${(bytes / (1024 * 1024)).toFixed(2)} MiB`;
}
