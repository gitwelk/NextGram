import type { Unsubscribe } from "./ui-host.js";

export type AppearanceBase = "light" | "dark" | "amoled";

export interface AppearanceTheme {
  readonly base: AppearanceBase;
  readonly colors: Readonly<Record<string, string>>;
  readonly rawColors: Readonly<Record<string, string>>;
  readonly customColors: Readonly<Record<string, string>>;
}

export interface AppearanceSpec {
  readonly base?: AppearanceBase;
  readonly colors?: Readonly<Record<string, string>>;
  readonly rawColors?: Readonly<Record<string, string>>;
  readonly customColors?: Readonly<Record<string, string>>;
}

export interface AppearanceState {
  readonly active: boolean;
  readonly providerPluginId: string | null;
  readonly appliedAt: number;
}

export interface Appearance {
  theme(): AppearanceTheme;
  subscribe(listener: () => void): Unsubscribe;
  apply(spec: AppearanceSpec): Promise<void>;
  reset(): Promise<void>;
  state(): Promise<AppearanceState>;
}
