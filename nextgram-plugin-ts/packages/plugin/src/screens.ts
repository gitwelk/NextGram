import type { AppearanceTheme } from "./appearance.js";
import type { PluginInfo } from "./plugin.js";
import type { Navigation } from "./navigation.js";
import type { Registration } from "./registration.js";
import type { ResourceState } from "./value-objects.js";
import type { Insets, UiNode } from "./ui.js";

export type ScreenKey =
  | "chat_list"
  | "chat"
  | "settings"
  | "profile"
  | "main_navigation"
  | "contacts"
  | "chat_topics"
  | "chat_edit"
  | "chat_members"
  | "invite_links"
  | "group_create"
  | "channel_create"
  | "theme"
  | "data"
  | "language"
  | "stickers"
  | "featured_stickers"
  | "wallpaper"
  | "proxy"
  | "cache"
  | "auto_delete"
  | "lite_mode"
  | "boosts"
  | "statistics"
  | "peer_color"
  | "channel_wallpaper"
  | "filters"
  | "filter_edit"
  | "filter_chats"
  | "archived_stickers"
  | "member_requests"
  | "chat_reactions"
  | "chat_rights"
  | "header_settings"
  | "data_usage";

export type SlotKey =
  | "chat_list_header"
  | "chat_list_footer"
  | "settings_header"
  | "settings_footer"
  | "chat_header"
  | "chat_composer"
  | "profile_header"
  | "main_navigation_start"
  | "main_navigation_end"
  | "message_bubble_footer"
  | "message_bubble_header"
  | "chat_list_item_badge"
  | "notification_footer";

export interface ScreenContext {
  readonly key: ScreenKey;
  readonly dialogId?: number;
  readonly insets: Insets;
  readonly density: number;
  readonly fontScale: number;
  readonly isDark: boolean;
  readonly layoutDirection: "ltr" | "rtl";
  plugin(): PluginInfo;
  appearance(): AppearanceTheme;
  resources(): ResourceState;
  navigation(): Navigation;
  requestLayout(): void;
}

export interface SlotContext extends ScreenContext {
  readonly slot: SlotKey;
  readonly surface: string;
}

export interface ScreenHandler {
  create(context: ScreenContext): UiNode;
  onAction?(action: string, nodeKey?: string, value?: unknown): void | Promise<void>;
  onResume?(): void;
  onPause?(): void;
  onDestroy?(): void;
  onThemeChanged?(): void;
  onBackPressed?(): boolean;
}

export interface SlotHandler {
  create(context: SlotContext): UiNode;
  onAction?(action: string, nodeKey?: string, value?: unknown): void | Promise<void>;
}

export interface SlotSpec {
  readonly id?: string;
  readonly order?: number;
  readonly height?: number | "wrap" | "match";
  readonly create: (context: SlotContext) => UiNode;
  readonly onAction?: (action: string, nodeKey?: string, value?: unknown) => void | Promise<void>;
}

export interface Screens {
  replace(screen: ScreenKey, handler: ScreenHandler): Registration;
  addSlot(slot: SlotKey, spec: SlotSpec): Registration;
  openCustom(handler: ScreenHandler): Promise<void>;
  open?(screen: ScreenKey, parameters?: Readonly<Record<string, unknown>>): void;
}
