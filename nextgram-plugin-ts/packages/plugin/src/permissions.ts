export type Permission =
  | "ui.settings"
  | "ui.appearance"
  | "ui.resources"
  | "ui.strings"
  | "ui.chat"
  | "ui.chatlist"
  | "ui.profile"
  | "ui.drawer"
  | "ui.composer"
  | "ui.screens"
  | "ui.overlay"
  | "ui.custom_screens"
  | "messages.read"
  | "messages.send"
  | "messages.modify"
  | "messages.react"
  | "messages.automation"
  | "messages.deleted"
  | "protected.content"
  | "messages.background"
  | "chats.read"
  | "chats.members.read"
  | "chats.create"
  | "chats.join"
  | "chats.admin"
  | "users.read"
  | "contacts.read"
  | "media.read"
  | "media.write"
  | "media.playback"
  | "media.record"
  | "media.camera"
  | "media.tts"
  | "notifications.read"
  | "notifications.manage"
  | "accounts.list"
  | "accounts.switch"
  | "telegram.actions"
  | "privacy.control"
  | "transfer.speed"
  | "network"
  | "clipboard.read"
  | "clipboard.write"
  | "location"
  | "files.read"
  | "files.write"
  | "background"
  | "internal.access";

export type PermissionRisk = "low" | "medium" | "high" | "critical";

export const PERMISSION_RISK: Readonly<Record<Permission, PermissionRisk>> = {
  "ui.settings": "low",
  "ui.appearance": "low",
  "ui.resources": "high",
  "ui.strings": "high",
  "ui.chat": "medium",
  "ui.chatlist": "medium",
  "ui.profile": "medium",
  "ui.drawer": "low",
  "ui.composer": "medium",
  "ui.screens": "high",
  "ui.overlay": "high",
  "ui.custom_screens": "low",
  "messages.read": "high",
  "messages.send": "high",
  "messages.modify": "high",
  "messages.react": "medium",
  "messages.automation": "critical",
  "messages.deleted": "high",
  "protected.content": "critical",
  "messages.background": "critical",
  "chats.read": "medium",
  "chats.members.read": "high",
  "chats.create": "high",
  "chats.join": "medium",
  "chats.admin": "critical",
  "users.read": "medium",
  "contacts.read": "high",
  "media.read": "high",
  "media.write": "high",
  "media.playback": "low",
  "media.record": "high",
  "media.camera": "high",
  "media.tts": "low",
  "notifications.read": "high",
  "notifications.manage": "medium",
  "accounts.list": "low",
  "accounts.switch": "medium",
  "telegram.actions": "high",
  "privacy.control": "high",
  "transfer.speed": "high",
  network: "medium",
  "clipboard.read": "high",
  "clipboard.write": "low",
  location: "high",
  "files.read": "low",
  "files.write": "high",
  background: "medium",
  "internal.access": "critical",
};

export const BLOCKED_PERMISSIONS = ["secret_chats", "passcode", "payments", "calls"] as const;

export type BlockedPermission = (typeof BLOCKED_PERMISSIONS)[number];

export function isPermission(value: string): value is Permission {
  return Object.prototype.hasOwnProperty.call(PERMISSION_RISK, value);
}

export function isBlockedPermission(value: string): value is BlockedPermission {
  return (BLOCKED_PERMISSIONS as readonly string[]).includes(value);
}

export function isDefaultGranted(permission: Permission): boolean {
  return PERMISSION_RISK[permission] === "low";
}
