import type { Accounts, HostInfo } from "./accounts.js";
import type { ChatAdmin } from "./admin.js";
import type {
  Appearance,
  AppearanceSpec,
  AppearanceState,
  AppearanceTheme,
  AvatarShape,
  MainNavigationStyle,
  PhoneDisplayMode,
  PhoneDisplayScope,
  PhoneDisplaySpec,
  PhoneDisplayState,
} from "./appearance.js";
import type { Automation } from "./automation.js";
import { BridgeError } from "./bridge.js";
import type { Chats } from "./chats.js";
import type { PluginContext, HostToken, PluginPermissions } from "./context.js";
import type {
  ChatToolbarAction,
  ChatToolbarActionContext,
  Contributions,
  MessageAction,
  MessageMenuProvider,
  SettingsEntry,
} from "./contributions.js";
import type { DeletedMessages } from "./deleted-messages.js";
import type { Events, EventPriority, NextGramEventMap, NextGramEventType } from "./events.js";
import type { Fonts } from "./fonts.js";
import type { Http } from "./http.js";
import type { Clipboard, Contacts, Files, Location, WebSockets } from "./integrations.js";
import type { Interceptors, NotificationInterceptor, OutgoingInterceptor } from "./interceptors.js";
import type { Logger } from "./logger.js";
import type { Media } from "./media.js";
import type { Messages } from "./messages.js";
import type { NativeBridge } from "./native.js";
import type { Navigation } from "./navigation.js";
import type { Notifications } from "./notifications.js";
import type { Overlays } from "./overlay.js";
import type { NextGramPlugin, PluginInfo } from "./plugin.js";
import { pluginInfo } from "./plugin.js";
import type { Privacy } from "./privacy.js";
import type { ProtectedContent } from "./protected-content.js";
import { registration } from "./registration.js";
import type { Registration } from "./registration.js";
import type { Resources } from "./resources.js";
import type { ScheduledTask, Scheduler, SchedulerCallback } from "./scheduler.js";
import type { ScreenContext, ScreenHandler, ScreenKey, Screens, SlotKey, SlotSpec } from "./screens.js";
import type { ScopedStorage, Storage } from "./storage.js";
import type { Ui } from "./ui-host.js";
import type { Users } from "./users.js";
import type { AccountSnapshot, DialogSnapshot, MessageSnapshot, ResourceState, UserSnapshot } from "./value-objects.js";
import type { Wallpapers } from "./wallpapers.js";

export interface TestStorage extends ScopedStorage {
  snapshot(): Readonly<Record<string, unknown>>;
}

export interface TestPermissions extends PluginPermissions {
  grant(permission: string): void;
  revoke(permission: string): void;
}

export interface TestLogEntry {
  readonly level: "debug" | "info" | "warn" | "error";
  readonly message: string;
  readonly arguments: readonly unknown[];
}

export interface TestScheduledTask {
  readonly id: string;
  readonly event?: string;
  readonly callback?: SchedulerCallback;
  readonly payload: unknown;
  readonly periodic: boolean;
  readonly delayMs: number;
}

export interface TestScheduler extends Scheduler {
  readonly pending: readonly TestScheduledTask[];
  runAll(): Promise<void>;
}

export interface NavigationCall {
  readonly method: string;
  readonly arguments: readonly unknown[];
}

export interface TestNavigation extends Navigation {
  readonly calls: readonly NavigationCall[];
}

export interface TestUi extends Ui {
  readonly invalidations: number;
  readonly toasts: readonly string[];
  readonly bulletins: readonly string[];
  readonly clipboard: readonly string[];
}

export interface TestHostOptions {
  readonly plugin?: Partial<PluginInfo>;
  readonly host?: Partial<HostInfo>;
  readonly permissions?: readonly string[];
  readonly storage?: Readonly<Record<string, unknown>>;
  readonly accounts?: Partial<Accounts>;
  readonly users?: Partial<Users>;
  readonly messages?: Partial<Messages>;
  readonly chats?: Partial<Chats>;
  readonly chatAdmin?: Partial<ChatAdmin>;
  readonly automation?: Partial<Automation>;
  readonly http?: Partial<Http>;
  readonly media?: Partial<Media>;
  readonly notifications?: Partial<Notifications>;
  readonly files?: Partial<Files>;
  readonly clipboard?: Partial<Clipboard>;
  readonly location?: Partial<Location>;
  readonly contacts?: Partial<Contacts>;
  readonly webSockets?: Partial<WebSockets>;
  readonly native?: Partial<NativeBridge>;
  readonly appearance?: Partial<Appearance>;
  readonly privacy?: Partial<Privacy>;
  readonly deletedMessages?: Partial<DeletedMessages>;
  readonly protectedContent?: Partial<ProtectedContent>;
  readonly fonts?: Partial<Fonts>;
  readonly wallpapers?: Partial<Wallpapers>;
  readonly resources?: Partial<Resources>;
  readonly navigation?: Partial<Navigation>;
  readonly ui?: Partial<Ui>;
}

export interface TestHost {
  readonly context: PluginContext;
  readonly storage: TestStorage;
  readonly permissions: TestPermissions;
  readonly scheduler: TestScheduler;
  readonly navigation: TestNavigation;
  readonly ui: TestUi;
  readonly logs: readonly TestLogEntry[];
  readonly listenerErrors: readonly unknown[];
  settingsEntries(): readonly SettingsEntry[];
  messageActions(): readonly MessageAction[];
  chatToolbarActions(): readonly ChatToolbarAction[];
  messageMenuProviders(): readonly MessageMenuProvider[];
  customScreens(): readonly ScreenHandler[];
  renderScreen(key: ScreenKey): ReturnType<ScreenHandler["create"]>;
  runScreenAction(key: ScreenKey, action: string, nodeKey?: string, value?: unknown): Promise<void>;
  renderSlot(slot: SlotKey, id?: string): ReturnType<SlotSpec["create"]>;
  runSlotAction(slot: SlotKey, id: string | undefined, action: string, nodeKey?: string, value?: unknown): Promise<void>;
  renderSettings(id: string): ReturnType<NonNullable<SettingsEntry["screen"]>>;
  runSettingsAction(id: string, action: string, value?: unknown): Promise<void>;
  runMessageAction(id: string, message: MessageSnapshot): Promise<void>;
  runChatToolbarAction(id: string, context: ChatToolbarActionContext): Promise<void>;
  emit<T extends NextGramEventType>(type: T, event: NextGramEventMap[T]): Promise<void>;
  dispose(): Promise<void>;
}

export function testUser(overrides: Partial<UserSnapshot> = {}): UserSnapshot {
  return {
    id: 1,
    displayName: "Test user",
    username: "testuser",
    bot: false,
    ...overrides,
  };
}

export function testAccount(overrides: Partial<AccountSnapshot> = {}): AccountSnapshot {
  return {
    id: 0,
    displayName: "Test account",
    active: true,
    ...overrides,
  };
}

export function testMessage(overrides: Partial<MessageSnapshot> = {}): MessageSnapshot {
  return {
    account: 0,
    dialogId: -100,
    messageId: 1,
    date: 0,
    senderId: 1,
    senderName: "Test user",
    outgoing: false,
    kind: "TEXT",
    text: "hello",
    caption: null,
    entities: [],
    secret: false,
    ...overrides,
  };
}

export function testDialog(overrides: Partial<DialogSnapshot> = {}): DialogSnapshot {
  return {
    account: 0,
    dialogId: -100,
    title: "Test chat",
    group: true,
    channel: false,
    secret: false,
    ...overrides,
  };
}

export function createTestHost(options: TestHostOptions = {}): TestHost {
  return buildHost(options, undefined);
}

export async function loadPlugin(
  plugin: NextGramPlugin,
  options: TestHostOptions = {},
): Promise<TestHost> {
  const host = buildHost(options, plugin);
  try {
    await plugin.onLoad?.(host.context);
  } catch (error) {
    await host.dispose().catch(() => undefined);
    throw error;
  }
  return host;
}

function buildHost(options: TestHostOptions, plugin: NextGramPlugin | undefined): TestHost {
  const info = pluginInfo({
    id: options.plugin?.id ?? "dev.nextgram.test",
    name: options.plugin?.name ?? "Test plugin",
    version: options.plugin?.version ?? "1.0.0",
    versionCode: options.plugin?.versionCode ?? 1,
    kind: options.plugin?.kind ?? "ts",
    ...options.plugin,
  });

  const accountStores = new Map<number, Storage>();

  function createMemoryStorage(store: Map<string, unknown>): Storage {
    return {
      async get<T = unknown>(key: string): Promise<T | null> {
        return store.has(key) ? (cloneValue(store.get(key)) as T) : null;
      },
      async set(key, value) {
        store.set(key, cloneValue(value));
      },
      async remove(key) {
        store.delete(key);
      },
      async has(key) {
        return store.has(key);
      },
      async keys() {
        return [...store.keys()];
      },
      async clear() {
        store.clear();
      },
    };
  }

  const values = new Map<string, unknown>();
  for (const [key, value] of Object.entries(options.storage ?? {})) {
    values.set(key, cloneValue(value));
  }
  const storage: TestStorage = Object.assign(createMemoryStorage(values), {
    account(accountId: number): Storage {
      let existing = accountStores.get(accountId);
      if (!existing) {
        existing = createMemoryStorage(new Map<string, unknown>());
        accountStores.set(accountId, existing);
      }
      return existing;
    },
    snapshot() {
      return Object.fromEntries([...values].map(([key, value]) => [key, cloneValue(value)]));
    },
  });

  const granted = new Set(options.permissions ?? []);
  const permissions: TestPermissions = {
    isGranted(permission) {
      return granted.has(permission);
    },
    require(permission) {
      if (!granted.has(permission)) {
        throw new BridgeError("E_PERMISSION", permission);
      }
    },
    granted() {
      return [...granted];
    },
    grant(permission) {
      granted.add(permission);
    },
    revoke(permission) {
      granted.delete(permission);
    },
  };

  const logs: TestLogEntry[] = [];
  const logger: Logger = {
    debug(message, ...arguments_) {
      logs.push({ level: "debug", message, arguments: arguments_ });
    },
    info(message, ...arguments_) {
      logs.push({ level: "info", message, arguments: arguments_ });
    },
    warn(message, ...arguments_) {
      logs.push({ level: "warn", message, arguments: arguments_ });
    },
    error(message, ...arguments_) {
      logs.push({ level: "error", message, arguments: arguments_ });
    },
  };

  const listeners = new Map<string, Array<{
    readonly priority: EventPriority;
    readonly order: number;
    readonly listener: (event: unknown) => void | Promise<void>;
  }>>();
  const listenerErrors: unknown[] = [];
  let listenerSequence = 0;

  async function emitRaw(type: string, event: unknown): Promise<void> {
    const entries = [...(listeners.get(type) ?? [])].sort(
      (left, right) => priorityRank(left.priority) - priorityRank(right.priority) || left.order - right.order,
    );
    for (const entry of entries) {
      try {
        await entry.listener(event);
      } catch (error) {
        listenerErrors.push(error);
      }
    }
  }

  const events = {
    on(
      type: string,
      priorityOrListener: EventPriority | ((event: unknown) => void | Promise<void>),
      maybeListener?: (event: unknown) => void | Promise<void>,
    ) {
      const priority = typeof priorityOrListener === "string" ? priorityOrListener : "normal";
      const listener = typeof priorityOrListener === "function" ? priorityOrListener : maybeListener;
      if (listener === undefined) {
        throw new TypeError("Event listener is required");
      }
      const entry = {
        priority,
        order: listenerSequence++,
        listener,
      };
      const current = listeners.get(type) ?? [];
      current.push(entry);
      listeners.set(type, current);
      return () => {
        const remaining = (listeners.get(type) ?? []).filter((candidate) => candidate !== entry);
        if (remaining.length === 0) {
          listeners.delete(type);
        } else {
          listeners.set(type, remaining);
        }
      };
    },
  } as unknown as Events;

  const tasks = new Map<string, TestScheduledTask>();
  let taskSequence = 0;

  function schedule(
    taskOrEvent: SchedulerCallback | string,
    payload: unknown,
    delayMs: number,
    periodic: boolean,
  ): Promise<ScheduledTask> {
    const id = `test-${++taskSequence}`;
    if (typeof taskOrEvent === "function") {
      tasks.set(id, { id, callback: taskOrEvent, payload, periodic, delayMs });
    } else {
      tasks.set(id, { id, event: taskOrEvent, payload, periodic, delayMs });
    }
    return Promise.resolve({ id });
  }

  const scheduler: TestScheduler = {
    get pending() {
      return [...tasks.values()];
    },
    after(delayMs: number, taskOrEvent: SchedulerCallback | string, payload?: unknown) {
      return schedule(taskOrEvent, payload, delayMs, false);
    },
    at(epochMs: number, taskOrEvent: SchedulerCallback | string, payload?: unknown) {
      return schedule(taskOrEvent, payload, Math.max(0, epochMs - Date.now()), false);
    },
    every(periodMs: number, taskOrEvent: SchedulerCallback | string, payload?: unknown) {
      return schedule(taskOrEvent, payload, periodMs, true);
    },
    async cancel(id) {
      tasks.delete(id);
    },
    async cancelAll() {
      tasks.clear();
    },
    async runAll() {
      for (const task of [...tasks.values()]) {
        if (!task.periodic) {
          tasks.delete(task.id);
        }
        if (task.callback !== undefined) {
          await task.callback();
        } else if (task.event !== undefined) {
          await emitRaw(task.event, task.payload);
        }
      }
    },
    async runOnMain(task: SchedulerCallback) {
      await task();
    },
    async runOnBackground(task: SchedulerCallback) {
      await task();
    },
  };

  const navigationCalls: NavigationCall[] = [];
  function recordNavigation(method: string, arguments_: readonly unknown[]): void {
    navigationCalls.push({ method, arguments: arguments_ });
  }
  const navigation: TestNavigation = Object.assign(
    {
      get calls(): readonly NavigationCall[] {
        return navigationCalls;
      },
    },
    {
      openSettings() {
        recordNavigation("openSettings", []);
      },
      openScreen(screen: ScreenKey, parameters?: Readonly<Record<string, unknown>>) {
        recordNavigation("openScreen", [screen, parameters]);
      },
      openChat(dialogId: number, account?: number) {
        recordNavigation("openChat", [dialogId, account]);
      },
      openProfile(userId: number, account?: number) {
        recordNavigation("openProfile", [userId, account]);
      },
      openPluginSettings() {
        recordNavigation("openPluginSettings", []);
      },
      openUrl(url: string) {
        recordNavigation("openUrl", [url]);
      },
      openLink(url: string) {
        recordNavigation("openLink", [url]);
      },
      back() {
        recordNavigation("back", []);
        return false;
      },
    } satisfies Navigation,
    options.navigation ?? {},
  ) as TestNavigation;

  let invalidationCount = 0;
  const toasts: string[] = [];
  const bulletins: string[] = [];
  const clipboardItems: string[] = [];
  const ui = Object.assign(
    {
      get invalidations(): number {
        return invalidationCount;
      },
      get toasts(): readonly string[] {
        return toasts;
      },
      get bulletins(): readonly string[] {
        return bulletins;
      },
      get clipboard(): readonly string[] {
        return clipboardItems;
      },
    },
    {
      invalidate() {
        invalidationCount++;
      },
      page() {
        return Promise.reject(new BridgeError("E_UNSUPPORTED", "ui.page is not available in the test host"));
      },
      async showToast(text: string) {
        toasts.push(text);
      },
      async showBulletin(text: string) {
        bulletins.push(text);
      },
      async showDialog() {
      },
      async showConfirm() {
        return true;
      },
      async showInput() {
        return null;
      },
      async showChoice() {
        return -1;
      },
      async pickChat() {
        return 0;
      },
      async copyToClipboard(text: string) {
        clipboardItems.push(text);
      },
    } satisfies Ui,
    options.ui ?? {},
  ) as TestUi;

  const settings: Array<{ readonly value: SettingsEntry; readonly handle: Registration }> = [];
  const messageActions: Array<{ readonly value: MessageAction; readonly handle: Registration }> = [];
  const chatToolbarActions: Array<{ readonly value: ChatToolbarAction; readonly handle: Registration }> = [];
  const menuProviders: Array<{ readonly value: MessageMenuProvider; readonly handle: Registration }> = [];
  const openedCustomScreens: ScreenHandler[] = [];

  function addContribution<T extends { readonly id: string }>(
    target: Array<{ readonly value: T; readonly handle: Registration }>,
    kind: string,
    value: T,
  ): Registration {
    if (target.some((entry) => entry.value.id === value.id)) {
      throw new BridgeError("E_INVALID_ARGUMENT", `Duplicate ${kind} id: ${value.id}`);
    }
    const handle = registration.create(value.id, () => {
      const index = target.findIndex((entry) => entry.value === value);
      if (index >= 0) {
        target.splice(index, 1);
      }
    });
    target.push({ value, handle });
    return handle;
  }

  const contributions: Contributions = {
    addSettingsEntry(entry) {
      return addContribution(settings, "settings", entry);
    },
    addMessageAction(action) {
      return addContribution(messageActions, "message action", action);
    },
    addChatToolbarAction(action) {
      return addContribution(chatToolbarActions, "chat toolbar action", action);
    },
    addMessageMenuProvider(provider) {
      const id = `menu-${menuProviders.length + 1}`;
      const handle = registration.create(id, () => {
        const index = menuProviders.findIndex((entry) => entry.value === provider);
        if (index >= 0) {
          menuProviders.splice(index, 1);
        }
      });
      menuProviders.push({ value: provider, handle });
      return handle;
    },
  };

  const screens = new Map<ScreenKey, { readonly handler: ScreenHandler; readonly handle: Registration }>();
  const slots = new Map<string, { readonly slot: SlotKey; readonly spec: SlotSpec; readonly handle: Registration }>();

  const screenApi: Screens = {
    replace(screen, handler) {
      screens.get(screen)?.handle.close();
      const handle = registration.create(screen, () => {
        screens.delete(screen);
      });
      screens.set(screen, { handler, handle });
      return handle;
    },
    addSlot(slot, spec) {
      const id = spec.id ?? "slot";
      const key = `${slot}:${id}`;
      slots.get(key)?.handle.close();
      const handle = registration.create(key, () => {
        slots.delete(key);
      });
      slots.set(key, { slot, spec, handle });
      return handle;
    },
    async openCustom(handler) {
      openedCustomScreens.push(handler);
    },
  };

  let blurStrength = 50;
  let phoneDisplayState: PhoneDisplayState = { mode: 0 as PhoneDisplayMode, scope: 3 as PhoneDisplayScope, replacement: "" };

  let avatarShape: AvatarShape = 0;
  const defaultMainNavigation: MainNavigationStyle = {
    widthDp: 0,
    heightDp: 56,
    placement: "floating",
    dragSelectedTab: false,
    visualStyle: "liquidGlass",
    floatingMarginDp: 8,
  };
  let mainNavigation = defaultMainNavigation;
  let appearanceState: AppearanceState = { active: false, providerPluginId: null, appliedAt: 0 };
  let theme: AppearanceTheme = { base: "light", colors: {}, rawColors: {}, customColors: {} };
  const appearanceListeners = new Set<() => void>();
  const appearance: Appearance = Object.assign(
    {
      async blurStrength() {
        return blurStrength;
      },
      async setBlurStrength(strength: number) {
        blurStrength = Math.max(1, Math.min(100, strength));
      },
      async resetBlurStrength() {
        blurStrength = 50;
      },
      async avatarShape() {
        return avatarShape;
      },
      async setAvatarShape(shape: AvatarShape) {
        avatarShape = shape;
      },
      async resetAvatarShape() {
        avatarShape = 0;
      },
      async mainNavigation() {
        return { ...mainNavigation };
      },
      async setMainNavigation(style: Partial<MainNavigationStyle>) {
        const {
          widthDp = defaultMainNavigation.widthDp,
          heightDp = defaultMainNavigation.heightDp,
          placement = defaultMainNavigation.placement,
          dragSelectedTab = defaultMainNavigation.dragSelectedTab,
          visualStyle = defaultMainNavigation.visualStyle,
          floatingMarginDp = defaultMainNavigation.floatingMarginDp,
        } = style;
        if (widthDp !== 0 && widthDp !== -1 && (!Number.isInteger(widthDp) || widthDp < 200 || widthDp > 4096)) {
          throw new RangeError("Main navigation width must be -1, 0, or 200 to 4096 dp");
        }
        if (!Number.isInteger(heightDp) || heightDp < 48 || heightDp > 120) {
          throw new RangeError("Main navigation height must be 48 to 120 dp");
        }
        if (placement !== "floating" && placement !== "docked") {
          throw new RangeError("Unknown main navigation placement");
        }
        if (typeof dragSelectedTab !== "boolean") {
          throw new TypeError("dragSelectedTab must be a boolean");
        }
        if (visualStyle !== "liquidGlass" && visualStyle !== "material3") {
          throw new RangeError("Unknown main navigation visual style");
        }
        if (!Number.isInteger(floatingMarginDp) || floatingMarginDp < 0 || floatingMarginDp > 24) {
          throw new RangeError("Main navigation floating margin must be 0 to 24 dp");
        }
        mainNavigation = { widthDp, heightDp, placement, dragSelectedTab, visualStyle, floatingMarginDp };
      },
      async resetMainNavigation() {
        mainNavigation = defaultMainNavigation;
      },
      async phoneDisplay() {
        return { ...phoneDisplayState };
      },
      async setPhoneDisplay(spec: PhoneDisplaySpec) {
        phoneDisplayState = {
          mode: spec.mode,
          scope: spec.scope ?? (3 as PhoneDisplayScope),
          replacement: spec.replacement ?? "",
        };
      },
      async resetPhoneDisplay() {
        phoneDisplayState = { mode: 0 as PhoneDisplayMode, scope: 3 as PhoneDisplayScope, replacement: "" };
      },
      theme() {
        return theme;
      },
      subscribe(listener: () => void) {
        appearanceListeners.add(listener);
        return () => {
          appearanceListeners.delete(listener);
        };
      },
      async apply(spec: AppearanceSpec) {
        theme = {
          base: spec.base ?? "light",
          colors: spec.colors ?? {},
          rawColors: spec.rawColors ?? {},
          customColors: spec.customColors ?? {},
        };
        appearanceState = { active: true, providerPluginId: info.id, appliedAt: Date.now() };
        for (const listener of appearanceListeners) {
          listener();
        }
      },
      async applyTheme(spec: AppearanceSpec) {
        await appearance.apply(spec);
      },
      async reset() {
        theme = { base: "light", colors: {}, rawColors: {}, customColors: {} };
        appearanceState = { active: false, providerPluginId: null, appliedAt: 0 };
        for (const listener of appearanceListeners) {
          listener();
        }
      },
      async resetTheme() {
        await appearance.reset();
      },
      async hasTheme() {
        return appearanceState.active;
      },
      themeColor(_token: string, fallback: number) {
        return fallback;
      },
      customColor(_key: string, fallback: number) {
        return fallback;
      },
      async state() {
        return appearanceState;
      },
    } satisfies Appearance,
    options.appearance ?? {},
  ) as Appearance;

  let resourcesState: ResourceState = { active: false, providerPluginId: null, kinds: [], appliedAt: 0 };
  const resources: Resources = Object.assign(
    {
      async apply() {
        resourcesState = { active: true, providerPluginId: info.id, kinds: [], appliedAt: Date.now() };
      },
      async reset() {
        resourcesState = { active: false, providerPluginId: null, kinds: [], appliedAt: 0 };
      },
      async isActive() {
        return resourcesState.active;
      },
      async state() {
        return resourcesState;
      },
    } satisfies Resources,
    options.resources ?? {},
  ) as Resources;

  const outgoingInterceptors = new Set<OutgoingInterceptor>();
  const notificationInterceptors = new Set<NotificationInterceptor>();
  const interceptors: Interceptors = {
    outgoing(interceptor) {
      outgoingInterceptors.add(interceptor);
      return () => {
        outgoingInterceptors.delete(interceptor);
      };
    },
    notification(interceptor) {
      notificationInterceptors.add(interceptor);
      return () => {
        notificationInterceptors.delete(interceptor);
      };
    },
  };

  function screenContext(key: ScreenKey): ScreenContext {
    return {
      key,
      insets: { top: 0, right: 0, bottom: 0, left: 0 },
      density: 1,
      fontScale: 1,
      isDark: false,
      layoutDirection: "ltr",
      plugin: () => info,
      appearance: () => theme,
      resources: () => resourcesState,
      navigation: () => navigation,
      requestLayout: () => {
        invalidationCount++;
      },
    };
  }

  function entry(id: string): SettingsEntry {
    const found = settings.find((candidate) => candidate.value.id === id);
    if (found === undefined) {
      throw new BridgeError("E_INVALID_ARGUMENT", `No settings entry: ${id}`);
    }
    return found.value;
  }

  function renderSettings(id: string) {
    const screen = entry(id).screen;
    if (screen === undefined) {
      throw new BridgeError("E_INVALID_ARGUMENT", `Settings entry has no screen: ${id}`);
    }
    return screen();
  }

  function renderScreen(key: ScreenKey) {
    const found = screens.get(key);
    if (found === undefined) {
      throw new BridgeError("E_INVALID_ARGUMENT", `No screen handler: ${key}`);
    }
    return found.handler.create(screenContext(key));
  }

  function renderSlot(slot: SlotKey, id = "slot") {
    const found = slots.get(`${slot}:${id}`);
    if (found === undefined) {
      throw new BridgeError("E_INVALID_ARGUMENT", `No slot handler: ${slot}:${id}`);
    }
    return found.spec.create({ ...screenContext("chat"), slot, surface: slot });
  }

  const overlays: Overlays = {
    show(spec) {
      const id = spec.id ?? "overlay";
      let active = true;
      return {
        id,
        get active(): boolean {
          return active;
        },
        update(): void {
        },
        dismiss(): void {
          active = false;
        },
        close(): void {
          active = false;
        },
      };
    },
  };

  const hostInfo: HostInfo = {
    versionName: options.host?.versionName ?? "13.4.6",
    versionCode: options.host?.versionCode ?? 13460,
    apiVersion: options.host?.apiVersion ?? 1,
    androidSdk: options.host?.androidSdk ?? 36,
  };

  let disposed = false;
  const host: TestHost = {
    context: {
      api: 1,
      plugin: info,
      host: hostInfo,
      storage,
      scheduler,
      logger,
      contributions,
      navigation,
      ui,
      screens: screenApi,
      overlays,
      appearance,
      privacy: asyncApi("privacy", options.privacy),
      deletedMessages: asyncApi("deletedMessages", options.deletedMessages),
      protectedContent: asyncApi("protectedContent", options.protectedContent),
      fonts: asyncApi("fonts", options.fonts),
      wallpapers: asyncApi("wallpapers", options.wallpapers),
      resources,
      permissions,
      events,
      interceptors,
      http: asyncApi("http", options.http),
      media: asyncApi("media", options.media),
      notifications: asyncApi("notifications", options.notifications),
      files: asyncApi("files", options.files),
      clipboard: asyncApi("clipboard", options.clipboard),
      location: asyncApi("location", options.location),
      contacts: asyncApi("contacts", options.contacts),
      webSockets: asyncApi("webSockets", options.webSockets),
      native: asyncApi("native", options.native),
      accounts: asyncApi("accounts", options.accounts),
      users: asyncApi("users", options.users),
      messages: () => Promise.resolve(asyncApi("messages", options.messages)),
      chats: () => Promise.resolve(asyncApi("chats", options.chats)),
      chatAdmin: () => Promise.resolve(asyncApi("chatAdmin", options.chatAdmin)),
      automation: () => Promise.resolve(asyncApi("automation", options.automation)),
      require<T>(_token: HostToken<T>): T {
        throw new BridgeError("E_UNSUPPORTED", "Host token is not available in the test host");
      },
    },
    storage,
    permissions,
    scheduler,
    navigation,
    ui,
    logs,
    listenerErrors,
    settingsEntries: () => settings.map((candidate) => candidate.value),
    messageActions: () => messageActions.map((candidate) => candidate.value),
    chatToolbarActions: () => chatToolbarActions.map((candidate) => candidate.value),
    messageMenuProviders: () => menuProviders.map((candidate) => candidate.value),
    customScreens: () => openedCustomScreens,
    renderScreen,
    async runScreenAction(key, action, nodeKey, value) {
      const found = screens.get(key);
      if (found === undefined) {
        throw new BridgeError("E_INVALID_ARGUMENT", `No screen handler: ${key}`);
      }
      await found.handler.onAction?.(action, nodeKey, value);
    },
    renderSlot,
    async runSlotAction(slot, id, action, nodeKey, value) {
      const found = slots.get(`${slot}:${id ?? "slot"}`);
      if (found === undefined) {
        throw new BridgeError("E_INVALID_ARGUMENT", `No slot handler: ${slot}:${id ?? "slot"}`);
      }
      await found.spec.onAction?.(action, nodeKey, value);
    },
    renderSettings,
    async runSettingsAction(id, action, value) {
      const found = entry(id);
      await found.onAction?.(action, value);
      await found.screen?.onAction?.(action, value);
    },
    async runMessageAction(id, message) {
      const found = messageActions.find((candidate) => candidate.value.id === id);
      if (found === undefined) {
        throw new BridgeError("E_INVALID_ARGUMENT", `No message action: ${id}`);
      }
      await found.value.handler({ message, account: message.account });
    },
    async runChatToolbarAction(id, context) {
      const found = chatToolbarActions.find((candidate) => candidate.value.id === id);
      if (found === undefined) {
        throw new BridgeError("E_INVALID_ARGUMENT", `No chat toolbar action: ${id}`);
      }
      await found.value.handler(context);
    },
    async emit(type, event) {
      await emitRaw(type, event);
    },
    async dispose() {
      if (disposed) {
        return;
      }
      disposed = true;
      try {
        await plugin?.onUnload?.();
      } finally {
        scheduler.cancelAll();
        listeners.clear();
        for (const candidate of settings.splice(0)) {
          candidate.handle.close();
        }
        for (const candidate of messageActions.splice(0)) {
          candidate.handle.close();
        }
        for (const candidate of chatToolbarActions.splice(0)) {
          candidate.handle.close();
        }
        for (const candidate of screens.values()) {
          candidate.handle.close();
        }
        screens.clear();
        for (const candidate of slots.values()) {
          candidate.handle.close();
        }
        slots.clear();
        outgoingInterceptors.clear();
        notificationInterceptors.clear();
        appearanceListeners.clear();
      }
    },
  };

  return host;
}

function cloneValue<T>(value: T): T {
  if (value === undefined) {
    return value;
  }
  return JSON.parse(JSON.stringify(value)) as T;
}

function priorityRank(priority: EventPriority): number {
  switch (priority) {
    case "high":
      return 0;
    case "low":
      return 2;
    default:
      return 1;
  }
}

function asyncApi<T extends object>(name: string, overrides: Partial<T> | undefined): T {
  const values = (overrides ?? {}) as T;
  return new Proxy(values, {
    get(target, property, receiver) {
      if (typeof property === "symbol") {
        return undefined;
      }
      if (property === "then" || property === "catch" || property === "finally") {
        return undefined;
      }
      if (Object.prototype.hasOwnProperty.call(target, property)) {
        return Reflect.get(target, property, receiver);
      }
      return () => Promise.reject(new BridgeError(
        "E_UNSUPPORTED",
        `${name}.${property} is not available in the test host`,
      ));
    },
  });
}
