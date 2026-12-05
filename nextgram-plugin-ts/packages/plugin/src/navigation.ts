import type { ScreenKey } from "./screens.js";

export interface Navigation {
  openSettings(): void;
  openScreen(screen: ScreenKey, parameters?: Readonly<Record<string, unknown>>): void;
  openChat(dialogId: number, account?: number): void;
  openProfile(userId: number, account?: number): void;
  openPluginSettings(): void;
  openLink(url: string): void;
  openUrl(url: string): void;
  back(): boolean;
}
