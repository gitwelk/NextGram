import type { Registration } from "./registration.js";
import type { MessageSnapshot } from "./value-objects.js";
import type { UiNode } from "./ui.js";

export type LocalizedText = string | Readonly<Record<string, string>>;

export type IconRef =
  | { readonly type: "host"; readonly name: string }
  | { readonly type: "asset"; readonly path: string };

export const icons = {
  host(name: string): IconRef {
    return { type: "host", name };
  },
  asset(path: string): IconRef {
    return { type: "asset", path };
  },
} as const;

export interface SettingsScreen {
  (): UiNode;
  onAction?(action: string, value?: unknown): void | Promise<void>;
}

export interface SettingsEntry {
  readonly id: string;
  readonly title: LocalizedText;
  readonly subtitle?: LocalizedText;
  readonly icon?: IconRef;
  readonly screen?: SettingsScreen;
  readonly action?: string;
  readonly onAction?: (action: string, value?: unknown) => void | Promise<void>;
}

export interface MessageActionContext {
  readonly message: MessageSnapshot;
  readonly account: number;
}

export interface MessageAction {
  readonly id: string;
  readonly title: LocalizedText;
  readonly icon?: IconRef;
  readonly permission?: string;
  readonly visible?: (context: MessageActionContext) => boolean;
  readonly handler: (context: MessageActionContext) => void | Promise<void>;
}

export interface ChatToolbarActionContext {
  readonly account: number;
  readonly dialogId: number;
  readonly selectedMessageIds: readonly number[];
}

export interface ChatToolbarAction {
  readonly id: string;
  readonly title: LocalizedText;
  readonly icon?: IconRef;
  readonly permission?: string;
  readonly visible?: (context: ChatToolbarActionContext) => boolean;
  readonly handler: (context: ChatToolbarActionContext) => void | Promise<void>;
}

export interface Contributions {
  addSettingsEntry(entry: SettingsEntry): Registration;
  addMessageAction(action: MessageAction): Registration;
  addChatToolbarAction(action: ChatToolbarAction): Registration;
}
