import type { Unsubscribe } from "./ui-host.js";
import type {
  ChatAdminRights,
  DialogSnapshot,
  MessageSnapshot,
  Origin,
  ResourceKind,
} from "./value-objects.js";

export interface MessageReceivedEvent {
  readonly account: number;
  readonly message: MessageSnapshot;
}

export interface MessageSentEvent {
  readonly account: number;
  readonly message: MessageSnapshot;
  readonly origin: Origin;
}

export interface MessageEditedEvent {
  readonly account: number;
  readonly message: MessageSnapshot;
}

export interface MessageDeletedEvent {
  readonly account: number;
  readonly dialogId: number;
  readonly messageIds: readonly number[];
  readonly message?: MessageSnapshot;
}

export interface MessageReactionEvent {
  readonly account: number;
  readonly dialogId: number;
  readonly messageId: number;
  readonly reaction: string;
  readonly senderId: number;
}

export interface MessagePinnedEvent {
  readonly account: number;
  readonly dialogId: number;
  readonly messageId: number;
  readonly pinned: boolean;
}

export interface MessageReadEvent {
  readonly account: number;
  readonly dialogId: number;
  readonly messageIds: readonly number[];
}

export interface MessageSendFailedEvent {
  readonly account: number;
  readonly dialogId: number;
  readonly errorCode: number;
}

export interface ChatOpenedEvent {
  readonly account: number;
  readonly dialog: DialogSnapshot;
}

export interface ChatClosedEvent {
  readonly account: number;
  readonly dialogId: number;
}

export interface ChatTitleChangedEvent {
  readonly account: number;
  readonly dialogId: number;
  readonly title: string;
}

export type ChatMemberChange = "JOINED" | "LEFT" | "BANNED";

export interface ChatMemberEvent {
  readonly account: number;
  readonly dialogId: number;
  readonly userId: number;
  readonly change: ChatMemberChange;
}

export interface ChatAdminChangedEvent {
  readonly account: number;
  readonly dialogId: number;
  readonly userId: number;
  readonly rights: ChatAdminRights;
}

export interface ResourceChangedEvent {
  readonly providerPluginId: string;
  readonly kinds: readonly ResourceKind[];
}

export interface AutomationEvent {
  readonly ruleId: string;
  readonly status: string;
  readonly errorCode: string | null;
}

export interface NotificationEvent {
  readonly account: number;
  readonly dialogId: number;
  readonly title: string;
  readonly text: string;
}

export interface TypingEvent {
  readonly account: number;
  readonly dialogId: number;
  readonly userId: number;
  readonly action: string;
}

export interface UserStatusEvent {
  readonly account: number;
  readonly userId: number;
  readonly online: boolean;
}

export interface MessageActionEvent {
  readonly account: number;
  readonly dialogId: number;
  readonly messageId: number;
  readonly pluginId: string;
  readonly actionId: string;
  readonly data: string;
  readonly timestamp: number;
}

export interface ThemeChangedEvent {
  readonly themeId: string;
  readonly dark: boolean;
  readonly timestamp?: number;
}

export interface AccountEvent {
  readonly account: number;
  readonly type: "STARTED" | "STOPPED" | "SWITCHED";
  readonly timestamp?: number;
}

export interface PluginStateEvent {
  readonly pluginId: string;
  readonly enabled: boolean;
  readonly timestamp?: number;
}

export interface AppLifecycleEvent {
  readonly type: "START" | "RESUME" | "PAUSE" | "STOP";
  readonly timestamp?: number;
}

export interface NextGramEventMap {
  readonly message_received: MessageReceivedEvent;
  readonly message_sent: MessageSentEvent;
  readonly message_edited: MessageEditedEvent;
  readonly message_deleted: MessageDeletedEvent;
  readonly message_reaction: MessageReactionEvent;
  readonly message_pinned: MessagePinnedEvent;
  readonly message_read: MessageReadEvent;
  readonly message_send_failed: MessageSendFailedEvent;
  readonly chat_opened: ChatOpenedEvent;
  readonly chat_closed: ChatClosedEvent;
  readonly chat_title_changed: ChatTitleChangedEvent;
  readonly chat_member: ChatMemberEvent;
  readonly chat_admin_changed: ChatAdminChangedEvent;
  readonly resource_changed: ResourceChangedEvent;
  readonly automation: AutomationEvent;
  readonly notification: NotificationEvent;
  readonly typing: TypingEvent;
  readonly user_status: UserStatusEvent;
  readonly message_action: MessageActionEvent;
  readonly theme_changed: ThemeChangedEvent;
  readonly account: AccountEvent;
  readonly plugin_state: PluginStateEvent;
  readonly app_lifecycle: AppLifecycleEvent;
}

export type NextGramEventType = keyof NextGramEventMap;
export type EventPriority = "low" | "normal" | "high";

export interface Events {
  on<T extends NextGramEventType>(
    type: T,
    listener: (event: NextGramEventMap[T]) => void | Promise<void>,
  ): Unsubscribe;
  on<T extends NextGramEventType>(
    type: T,
    priority: EventPriority,
    listener: (event: NextGramEventMap[T]) => void | Promise<void>,
  ): Unsubscribe;
}

