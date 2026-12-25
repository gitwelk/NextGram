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

export interface MainNavigationStyle {
  readonly widthDp: number;
  readonly heightDp: number;
  readonly placement: "floating" | "docked";
  readonly dragSelectedTab: boolean;
  readonly visualStyle: "liquidGlass" | "material3";
  readonly floatingMarginDp: number;
}

export const PhoneDisplayMode = {
  Default: 0,
  Replace: 1,
  Blur: 2,
  Hide: 3,
  Spoiler: 4,
} as const;

export type PhoneDisplayMode = (typeof PhoneDisplayMode)[keyof typeof PhoneDisplayMode];

export const PhoneDisplayScope = {
  Own: 1,
  Others: 2,
  All: 3,
} as const;

export type PhoneDisplayScope = (typeof PhoneDisplayScope)[keyof typeof PhoneDisplayScope];

export interface PhoneDisplayState {
  readonly mode: PhoneDisplayMode;
  readonly scope: PhoneDisplayScope;
  readonly replacement: string;
}

export interface PhoneDisplaySpec {
  readonly mode: PhoneDisplayMode;
  readonly scope?: PhoneDisplayScope;
  readonly replacement?: string;
}

export interface Appearance {
  blurStrength(): Promise<number>;
  setBlurStrength(strength: number): Promise<void>;
  resetBlurStrength(): Promise<void>;
  avatarShape(): Promise<AvatarShape>;
  setAvatarShape(shape: AvatarShape): Promise<void>;
  resetAvatarShape(): Promise<void>;
  mainNavigation(): Promise<MainNavigationStyle>;
  setMainNavigation(style: Partial<MainNavigationStyle>): Promise<void>;
  resetMainNavigation(): Promise<void>;
  phoneDisplay(): Promise<PhoneDisplayState>;
  setPhoneDisplay(spec: PhoneDisplaySpec): Promise<void>;
  resetPhoneDisplay(): Promise<void>;
  theme(): AppearanceTheme;
  subscribe(listener: () => void): Unsubscribe;
  apply(spec: AppearanceSpec): Promise<void>;
  applyTheme(spec: AppearanceSpec): Promise<void>;
  reset(): Promise<void>;
  resetTheme(): Promise<void>;
  hasTheme(): Promise<boolean>;
  themeColor(token: string, fallback: number): number;
  customColor(key: string, fallback: number): number;
  state(): Promise<AppearanceState>;
}
