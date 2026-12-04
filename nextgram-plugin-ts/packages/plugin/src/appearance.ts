import type { Unsubscribe } from "./ui-host.js";

export type AppearanceBase = "light" | "dark" | "amoled";

export const AvatarShape = {
  Circle: 0,
  Squircle: 1,
  Rounded: 2,
  Square: 3,
  ExtraSmall: 4,
  Small: 5,
  Medium: 6,
  Large: 7,
  ExtraLarge: 8,
  Arch: 9,
  Leaf: 10,
  Diamond: 11,
  Pentagon: 12,
  Hexagon: 13,
  Flower: 14,
  Cookie: 15,
  Clover: 16,
  Burst: 17,
} as const;

export type AvatarShape = (typeof AvatarShape)[keyof typeof AvatarShape];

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
  avatarShape(): Promise<AvatarShape>;
  setAvatarShape(shape: AvatarShape): Promise<void>;
  resetAvatarShape(): Promise<void>;
  theme(): AppearanceTheme;
  subscribe(listener: () => void): Unsubscribe;
  apply(spec: AppearanceSpec): Promise<void>;
  reset(): Promise<void>;
  state(): Promise<AppearanceState>;
}
