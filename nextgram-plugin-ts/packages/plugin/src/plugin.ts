import type { PluginContext } from "./context.js";
import type { ScreenHandler, SlotHandler } from "./screens.js";

export type PluginKind = "ts" | "java" | "hybrid";
export type AppEventType = "START" | "RESUME" | "PAUSE" | "STOP";

export interface PluginInfo {
  readonly id: string;
  readonly name: string;
  readonly version: string;
  readonly versionCode: number;
  readonly kind: PluginKind;
  readonly author: string;
  readonly description: string;
  readonly license: string;
  readonly builtIn: boolean;
  readonly developer: boolean;
  readonly unsigned: boolean;
}

export interface PermissionRevokedEvent {
  readonly permission: string;
  readonly critical: boolean;
}

export interface AppEvent {
  readonly type: AppEventType;
  readonly timestamp: number;
}

export interface NextGramPlugin {
  onLoad?(context: PluginContext): void | Promise<void>;
  onStart?(): void | Promise<void>;
  onStop?(): void | Promise<void>;
  onUnload?(): void | Promise<void>;
  onAccountStart?(account: number): void | Promise<void>;
  onAccountStop?(account: number): void | Promise<void>;
  onAppEvent?(event: AppEvent): void | Promise<void>;
  onPermissionRevoked?(event: PermissionRevokedEvent): void | Promise<void>;
}

export type PluginDefinition = NextGramPlugin;

export function definePlugin<T extends NextGramPlugin>(plugin: T): T {
  globalThis.__ngp_plugin__ = plugin;
  return plugin;
}

export function defineScreen<T extends ScreenHandler>(handler: T): T {
  return handler;
}

export function defineSlot<T extends SlotHandler>(handler: T): T {
  return handler;
}

export function pluginInfo(
  info: Pick<PluginInfo, "id" | "name" | "version" | "versionCode" | "kind"> &
    Partial<Omit<PluginInfo, "id" | "name" | "version" | "versionCode" | "kind">>,
): PluginInfo {
  return {
    author: "",
    description: "",
    license: "",
    builtIn: false,
    developer: false,
    unsigned: false,
    ...info,
  };
}
