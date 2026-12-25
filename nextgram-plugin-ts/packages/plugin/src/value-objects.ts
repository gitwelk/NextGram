export type MessageKind =
  | "TEXT"
  | "PHOTO"
  | "VIDEO"
  | "FILE"
  | "VOICE"
  | "STICKER"
  | "GIF"
  | "LOCATION"
  | "CONTACT"
  | "POLL"
  | "SERVICE"
  | "OTHER";

export type MessageEntityType =
  | "BOLD"
  | "ITALIC"
  | "UNDERLINE"
  | "STRIKETHROUGH"
  | "SPOILER"
  | "CODE"
  | "PRE"
  | "BLOCKQUOTE"
  | "TEXT_URL"
  | "MENTION"
  | "HASHTAG"
  | "CASHTAG"
  | "BOT_COMMAND"
  | "URL"
  | "EMAIL"
  | "PHONE"
  | "CUSTOM_EMOJI"
  | "OTHER";

export interface MessageEntity {
  readonly type: MessageEntityType;
  readonly offset: number;
  readonly length: number;
  readonly url?: string;
}

export interface MessageSnapshot {
  readonly account: number;
  readonly dialogId: number;
  readonly messageId: number;
  readonly date: number;
  readonly senderId: number;
  readonly senderName: string;
  readonly outgoing: boolean;
  readonly kind: MessageKind;
  readonly text: string | null;
  readonly caption: string | null;
  readonly entities: readonly MessageEntity[];
  readonly secret: boolean;
  readonly replyToMessageId?: number;
}

export interface DialogSnapshot {
  readonly account: number;
  readonly dialogId: number;
  readonly title: string;
  readonly group: boolean;
  readonly channel: boolean;
  readonly secret: boolean;
  readonly unreadCount?: number;
  readonly pinned?: boolean;
  readonly muted?: boolean;
  readonly archived?: boolean;
  readonly username?: string;
  readonly lastMessageDate?: number;
  readonly participantsCount?: number;
  readonly folderId?: number;
}

export interface UserSnapshot {
  readonly id: number;
  readonly displayName: string;
  readonly username: string;
  readonly bot: boolean;
  readonly firstName?: string;
  readonly lastName?: string;
  readonly verified?: boolean;
  readonly premium?: boolean;
  readonly scam?: boolean;
  readonly fake?: boolean;
  readonly mutualContact?: boolean;
  readonly online?: boolean;
  readonly lastSeenEpochSec?: number;
}

export interface AccountSnapshot {
  readonly id: number;
  readonly displayName: string;
  readonly active: boolean;
}

export type Origin = "USER" | "PLUGIN_UI" | "EVENT" | "SCHEDULE";
export type DeleteMode = "FOR_ME" | "FOR_ALL";
export type MediaKind = "PHOTO" | "DOCUMENT" | "VOICE" | "STICKER";

export interface SendTextRequest {
  readonly account: number;
  readonly dialogId: number;
  readonly text: string;
  readonly entities?: readonly MessageEntity[];
  readonly replyToMessageId?: number;
  readonly topicId?: number;
  readonly silent?: boolean;
  readonly scheduleDate?: number;
  readonly origin: Origin;
}

export interface SendMediaRequest {
  readonly account: number;
  readonly dialogId: number;
  readonly kind: MediaKind;
  readonly source: MediaSource;
  readonly caption?: string;
  readonly replyToMessageId?: number;
  readonly topicId?: number;
  readonly silent?: boolean;
  readonly scheduleDate?: number;
  readonly origin: Origin;
}

export interface EditTextRequest {
  readonly account: number;
  readonly dialogId: number;
  readonly messageId: number;
  readonly text: string;
  readonly entities?: readonly MessageEntity[];
}

export interface DeleteRequest {
  readonly account: number;
  readonly dialogId: number;
  readonly messageIds: readonly number[];
  readonly mode: DeleteMode;
  readonly origin: Origin;
}

export interface ForwardRequest {
  readonly account: number;
  readonly fromDialogId: number;
  readonly toDialogId: number;
  readonly messageIds: readonly number[];
  readonly silent?: boolean;
}

export interface ReactionRequest {
  readonly account: number;
  readonly dialogId: number;
  readonly messageId: number;
  readonly reaction: string;
  readonly remove: boolean;
}

export type MediaSource =
  | { readonly type: "asset"; readonly path: string }
  | {
      readonly type: "file";
      readonly contentUri: string;
      readonly mimeType?: string;
      readonly fileName?: string;
    }
  | {
      readonly type: "bytes";
      readonly base64: string;
      readonly mimeType: string;
      readonly fileName: string;
    };

const BASE64_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";

function encodeBase64(bytes: Uint8Array): string {
  let output = "";
  for (let index = 0; index < bytes.length; index += 3) {
    const first = bytes[index] ?? 0;
    const second = bytes[index + 1] ?? 0;
    const third = bytes[index + 2] ?? 0;
    const block = (first << 16) | (second << 8) | third;
    output += BASE64_ALPHABET[(block >> 18) & 63];
    output += BASE64_ALPHABET[(block >> 12) & 63];
    output += index + 1 < bytes.length ? BASE64_ALPHABET[(block >> 6) & 63] : "=";
    output += index + 2 < bytes.length ? BASE64_ALPHABET[block & 63] : "=";
  }
  return output;
}

function decodeBase64(value: string): Uint8Array {
  const normalized = value.replace(/\s+/g, "");
  const padding = normalized.endsWith("==") ? 2 : normalized.endsWith("=") ? 1 : 0;
  const output = new Uint8Array(Math.floor((normalized.length * 3) / 4) - padding);
  let buffer = 0;
  let bits = 0;
  let offset = 0;
  for (const character of normalized) {
    if (character === "=") {
      break;
    }
    const decoded = BASE64_ALPHABET.indexOf(character);
    if (decoded < 0) {
      throw new TypeError("Invalid base64 input");
    }
    buffer = (buffer << 6) | decoded;
    bits += 6;
    if (bits >= 8) {
      bits -= 8;
      output[offset] = (buffer >> bits) & 0xff;
      offset += 1;
    }
  }
  return output;
}

export const mediaSource = {
  asset(path: string): MediaSource {
    return { type: "asset", path };
  },
  file(contentUri: string, mimeType?: string, fileName?: string): MediaSource {
    return { type: "file", contentUri, mimeType, fileName };
  },
  bytes(bytes: Uint8Array, mimeType: string, fileName: string): MediaSource {
    return {
      type: "bytes",
      base64: encodeBase64(bytes),
      mimeType,
      fileName,
    };
  },
} as const;

export function base64ToBytes(value: string): Uint8Array {
  return decodeBase64(value);
}

export function bytesToBase64(value: Uint8Array): string {
  return encodeBase64(value);
}

export interface ChatAdminRights {
  readonly changeInfo: boolean;
  readonly postMessages: boolean;
  readonly editMessages: boolean;
  readonly deleteMessages: boolean;
  readonly banUsers: boolean;
  readonly inviteUsers: boolean;
  readonly pinMessages: boolean;
  readonly addAdmins: boolean;
  readonly anonymous: boolean;
  readonly manageCall: boolean;
  readonly manageTopics: boolean;
}

export interface ChatBannedRights {
  readonly viewMessages: boolean;
  readonly sendMessages: boolean;
  readonly sendMedia: boolean;
  readonly sendStickers: boolean;
  readonly sendGifs: boolean;
  readonly sendGames: boolean;
  readonly sendInline: boolean;
  readonly embedLinks: boolean;
  readonly sendPolls: boolean;
  readonly changeInfo: boolean;
  readonly inviteUsers: boolean;
  readonly pinMessages: boolean;
  readonly manageTopics: boolean;
  readonly untilDate: number;
}

export interface ChatMemberSnapshot {
  readonly userId: number;
  readonly displayName: string;
  readonly username: string;
  readonly bot: boolean;
  readonly admin: boolean;
  readonly creator: boolean;
  readonly joinedDate: number;
  readonly rights: ChatAdminRights | null;
}

export interface ChatPermissionsSnapshot {
  readonly canSend: boolean;
  readonly canPost: boolean;
  readonly canEdit: boolean;
  readonly canDelete: boolean;
  readonly canBan: boolean;
  readonly canPin: boolean;
  readonly canInvite: boolean;
  readonly canPromote: boolean;
  readonly canManageTopics: boolean;
  readonly admin: boolean;
  readonly creator: boolean;
}

export interface InviteLink {
  readonly link: string;
  readonly title: string;
  readonly creatorId: number;
  readonly date: number;
  readonly expireDate: number;
  readonly usageLimit: number;
  readonly usage: number;
  readonly requestNeeded: boolean;
  readonly revoked: boolean;
}

export interface InviteLinkRequest {
  readonly title?: string;
  readonly expireDate?: number;
  readonly usageLimit?: number;
  readonly requestNeeded?: boolean;
}

export interface CreateGroupRequest {
  readonly title: string;
  readonly userIds: readonly number[];
  readonly photo?: MediaSource;
}

export interface CreateChannelRequest {
  readonly title: string;
  readonly about?: string;
  readonly photo?: MediaSource;
  readonly megagroup?: boolean;
}

export type DialogType = "USER" | "GROUP" | "CHANNEL" | "BOT";

export type TriggerType =
  | "MESSAGE_RECEIVED"
  | "MESSAGE_SENT"
  | "MESSAGE_EDITED"
  | "MESSAGE_DELETED"
  | "MEMBER_JOINED"
  | "MEMBER_LEFT"
  | "MEMBER_BANNED"
  | "SCHEDULE"
  | "MANUAL";

export type TriggerTypeAlias =
  | "message_received"
  | "message_sent"
  | "message_edited"
  | "message_deleted"
  | "member_joined"
  | "member_left"
  | "member_banned"
  | "schedule"
  | "manual";

export type ActionType =
  | "SEND_TEXT"
  | "SEND_MEDIA"
  | "DELETE"
  | "DELETE_FOR_ALL"
  | "FORWARD"
  | "REACT"
  | "NOTIFY"
  | "CALL_HANDLER";

export type ActionTypeAlias =
  | "send_text"
  | "send_media"
  | "delete"
  | "delete_for_all"
  | "forward"
  | "react"
  | "notify"
  | "call_handler";

export type ConditionOp = "ALL" | "ANY" | "NOT" | "EQUALS" | "PREFIX" | "CONTAINS" | "WILDCARD";

export interface RuleTrigger {
  readonly type: TriggerType | TriggerTypeAlias;
  readonly accountIds?: readonly number[];
  readonly dialogIds?: readonly number[];
  readonly intervalMs?: number;
  readonly atEpochMs?: number;
}

export interface RuleCondition {
  readonly op: ConditionOp;
  readonly field?: string;
  readonly value?: string;
  readonly children?: readonly RuleCondition[];
}

export interface RuleFilter {
  readonly dialogTypes?: readonly DialogType[];
  readonly senderIds?: readonly number[];
  readonly kinds?: readonly MessageKind[];
  readonly outgoing?: boolean;
  readonly condition?: RuleCondition;
}

export interface RuleAction {
  readonly type: ActionType | ActionTypeAlias;
  readonly text?: string;
  readonly messageId?: number;
  readonly reaction?: string;
  readonly targetDialogId?: number;
  readonly handlerName?: string;
  readonly media?: MediaSource;
}

export interface RuleLimits {
  readonly maxRunsPerMinute?: number;
  readonly maxRunsPerDay?: number;
  readonly stopOnError?: boolean;
}

export interface AutomationRule {
  readonly id: string;
  readonly enabled: boolean;
  readonly trigger: RuleTrigger;
  readonly filter?: RuleFilter;
  readonly actions: readonly RuleAction[];
  readonly limits?: RuleLimits;
}

export interface RuleStatus {
  readonly id: string;
  readonly enabled: boolean;
  readonly lastRunAt: number;
  readonly nextRunAt: number;
  readonly lastError: string | null;
  readonly runsToday: number;
}

export interface RuleRunResult {
  readonly ran: boolean;
  readonly actionsRun: number;
  readonly errorCode: string | null;
  readonly completedAt: number;
}

export interface HttpRequest {
  readonly method: string;
  readonly url: string;
  readonly headers?: Readonly<Record<string, string>>;
  readonly body?: Uint8Array;
  readonly timeoutMs?: number;
  readonly followRedirects?: boolean;
}

export interface HttpResponse {
  readonly status: number;
  readonly headers: Readonly<Record<string, readonly string[]>>;
  readonly body: Uint8Array;
  readonly contentType: string;
}

export interface PickFileRequest {
  readonly kind: MediaKind;
  readonly maxBytes?: number;
  readonly mimeTypes?: readonly string[];
}

export interface PickedFile {
  readonly contentUri: string;
  readonly displayName: string;
  readonly mimeType: string;
  readonly size: number;
}

export interface NotificationSnapshot {
  readonly id: number;
  readonly account: number;
  readonly dialogId: number;
  readonly title: string;
  readonly text: string;
  readonly channelId: string;
  readonly postedAt: number;
}

export interface NotificationUpdate {
  readonly title?: string;
  readonly text?: string;
  readonly iconKey?: string;
  readonly sound?: string;
  readonly silent?: boolean;
}

export interface ScreenListItem {
  readonly id: string;
  readonly title: string;
  readonly subtitle?: string;
  readonly icon?: string;
  readonly selected: boolean;
}

export interface OutgoingMessage {
  readonly account: number;
  readonly dialogId: number;
  readonly text: string;
  readonly caption: string;
  readonly kind: MessageKind;
  readonly media?: MediaSource;
}

export interface NotificationDraft {
  readonly account: number;
  readonly dialogId: number;
  readonly title: string;
  readonly text: string;
  readonly channelId: string;
  readonly cancelled: boolean;
}

export type FontRole = "regular" | "medium" | "bold" | "italic" | "mono" | "code";
export type SoundRole = "notification" | "inAppSent" | "inAppReceived" | "reaction" | "ringtone";
export type HapticRole =
  | "selection"
  | "success"
  | "warning"
  | "error"
  | "messageSent"
  | "messageReceived";
export type MotionRole = "fast" | "normal" | "slow" | "screenEnter" | "screenExit" | "listItem";
export type ResourceKind =
  | "FONT"
  | "SOUND"
  | "WALLPAPER"
  | "ICON"
  | "STRINGS"
  | "HAPTICS"
  | "MOTION"
  | "CHROME";

export type WallpaperSpec =
  | {
      readonly type: "asset";
      readonly path: string;
      readonly blur?: number;
      readonly dim?: number;
    }
  | {
      readonly type: "gradient";
      readonly colors: readonly string[];
      readonly rotation: number;
      readonly blur?: number;
      readonly dim?: number;
    }
  | {
      readonly type: "solid";
      readonly color: string;
      readonly blur?: number;
      readonly dim?: number;
    };

export interface ChromeSpec {
  readonly statusBarColor: number;
  readonly navigationBarColor: number;
  readonly lightIcons: boolean;
}

export interface MotionSpec {
  readonly durationMs: number;
  readonly easing: number;
}

export interface AppResources {
  readonly fonts?: Partial<Readonly<Record<FontRole, string>>>;
  readonly fontScale?: number;
  readonly sounds?: Partial<Readonly<Record<SoundRole, string>>>;
  readonly wallpaper?: WallpaperSpec;
  readonly icons?: Readonly<Record<string, string>>;
  readonly strings?: Readonly<Record<string, string>>;
  readonly haptics?: Partial<Readonly<Record<HapticRole, readonly number[]>>>;
  readonly motion?: Partial<Readonly<Record<MotionRole, MotionSpec>>>;
  readonly chrome?: ChromeSpec;
}

export interface ResourceState {
  readonly active: boolean;
  readonly providerPluginId: string | null;
  readonly kinds: readonly ResourceKind[];
  readonly appliedAt: number;
}
