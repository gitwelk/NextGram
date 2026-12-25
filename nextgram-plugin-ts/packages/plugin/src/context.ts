import type { Accounts, HostInfo } from "./accounts.js";
import type { Appearance } from "./appearance.js";
import type { Automation } from "./automation.js";
import type { ChatAdmin } from "./admin.js";
import type { Chats } from "./chats.js";
import type { Contributions } from "./contributions.js";
import type { DeletedMessages } from "./deleted-messages.js";
import type { Events } from "./events.js";
import type { Fonts } from "./fonts.js";
import type { Http } from "./http.js";
import type {
  Clipboard,
  Contacts,
  Files,
  Location,
  WebSockets,
} from "./integrations.js";
import type { Interceptors } from "./interceptors.js";
import type { Logger } from "./logger.js";
import type { Media } from "./media.js";
import type { Messages } from "./messages.js";
import type { NativeBridge } from "./native.js";
import type { Navigation } from "./navigation.js";
import type { Notifications } from "./notifications.js";
import type { Overlays } from "./overlay.js";
import type { PluginInfo } from "./plugin.js";
import type { Privacy } from "./privacy.js";
import type { ProtectedContent } from "./protected-content.js";
import type { Resources } from "./resources.js";
import type { Scheduler } from "./scheduler.js";
import type { Screens } from "./screens.js";
import type { ScopedStorage } from "./storage.js";
import type { Ui } from "./ui-host.js";
import type { Users } from "./users.js";
import type { Wallpapers } from "./wallpapers.js";

declare const hostTokenBrand: unique symbol;

export interface HostToken<T> {
  readonly key: string;
  readonly [hostTokenBrand]?: T;
}

export function hostToken<T>(key: string): HostToken<T> {
  return { key };
}

export interface PluginPermissions {
  isGranted(permission: string): boolean;
  require(permission: string): void;
  granted(): readonly string[];
}

export interface PluginContext {
  readonly api: 1;
  readonly plugin: PluginInfo;
  readonly host: HostInfo;
  readonly storage: ScopedStorage;
  readonly scheduler: Scheduler;
  readonly logger: Logger;
  readonly contributions: Contributions;
  readonly navigation: Navigation;
  readonly ui: Ui;
  readonly screens: Screens;
  readonly overlays: Overlays;
  readonly appearance: Appearance;
  readonly privacy: Privacy;
  readonly deletedMessages: DeletedMessages;
  readonly protectedContent: ProtectedContent;
  readonly fonts: Fonts;
  readonly wallpapers: Wallpapers;
  readonly resources: Resources;
  readonly permissions: PluginPermissions;
  readonly events: Events;
  readonly interceptors: Interceptors;
  readonly http: Http;
  readonly media: Media;
  readonly notifications: Notifications;
  readonly files: Files;
  readonly clipboard: Clipboard;
  readonly location: Location;
  readonly contacts: Contacts;
  readonly webSockets: WebSockets;
  readonly native: NativeBridge;
  readonly accounts: Accounts;
  readonly users: Users;
  messages(): Promise<Messages>;
  chats(): Promise<Chats>;
  chatAdmin(): Promise<ChatAdmin>;
  automation(): Promise<Automation>;
  require<T>(token: HostToken<T>): T;
}
