import type {
  AppResources,
  ChromeSpec,
  FontRole,
  HapticRole,
  MotionSpec,
  MotionRole,
  ResourceState,
  SoundRole,
  WallpaperSpec,
} from "./value-objects.js";

export interface Resources {
  apply(resources: AppResources): Promise<void>;
  reset(): Promise<void>;
  isActive(): Promise<boolean>;
  state(): Promise<ResourceState>;
}

export const wallpaper = {
  asset(path: string, options: { readonly blur?: number; readonly dim?: number } = {}): WallpaperSpec {
    return { type: "asset", path, ...options };
  },
  gradient(
    colors: readonly string[],
    rotation: number,
    options: { readonly blur?: number; readonly dim?: number } = {},
  ): WallpaperSpec {
    return { type: "gradient", colors, rotation, ...options };
  },
  solid(
    color: string,
    options: { readonly blur?: number; readonly dim?: number } = {},
  ): WallpaperSpec {
    return { type: "solid", color, ...options };
  },
} as const;

export const chrome = (
  statusBarColor: number,
  navigationBarColor: number,
  lightIcons: boolean,
): ChromeSpec => ({
  statusBarColor,
  navigationBarColor,
  lightIcons,
});

export const motion = (durationMs: number, easing: number): MotionSpec => ({ durationMs, easing });

type FontMap = Partial<Readonly<Record<FontRole, string>>>;
type SoundMap = Partial<Readonly<Record<SoundRole, string>>>;
type HapticMap = Partial<Readonly<Record<HapticRole, readonly number[]>>>;
type MotionMap = Partial<Readonly<Record<MotionRole, MotionSpec>>>;

export interface ResourceBuilder {
  font(role: FontRole, assetPath: string): ResourceBuilder;
  fontScale(scale: number): ResourceBuilder;
  sound(role: SoundRole, assetPath: string): ResourceBuilder;
  wallpaper(spec: WallpaperSpec): ResourceBuilder;
  icon(key: string, assetPath: string): ResourceBuilder;
  string(key: string, value: string): ResourceBuilder;
  haptic(role: HapticRole, pattern: readonly number[]): ResourceBuilder;
  motion(role: MotionRole, spec: MotionSpec): ResourceBuilder;
  chrome(spec: ChromeSpec): ResourceBuilder;
  build(): AppResources;
}

export function resourceSet(): ResourceBuilder {
  const fonts: Record<string, string> = {};
  const sounds: Record<string, string> = {};
  const icons: Record<string, string> = {};
  const strings: Record<string, string> = {};
  const haptics: Record<string, readonly number[]> = {};
  const motions: Record<string, MotionSpec> = {};
  let scale: number | undefined;
  let wallpaperSpec: WallpaperSpec | undefined;
  let chromeSpec: ChromeSpec | undefined;

  const builder: ResourceBuilder = {
    font(role, assetPath) {
      fonts[role] = assetPath;
      return builder;
    },
    fontScale(value) {
      scale = value;
      return builder;
    },
    sound(role, assetPath) {
      sounds[role] = assetPath;
      return builder;
    },
    wallpaper(spec) {
      wallpaperSpec = spec;
      return builder;
    },
    icon(key, assetPath) {
      icons[key] = assetPath;
      return builder;
    },
    string(key, value) {
      strings[key] = value;
      return builder;
    },
    haptic(role, pattern) {
      haptics[role] = pattern;
      return builder;
    },
    motion(role, spec) {
      motions[role] = spec;
      return builder;
    },
    chrome(spec) {
      chromeSpec = spec;
      return builder;
    },
    build(): AppResources {
      return {
        fonts: fonts as FontMap,
        sounds: sounds as SoundMap,
        icons,
        strings,
        haptics: haptics as HapticMap,
        motion: motions as MotionMap,
        ...(scale === undefined ? {} : { fontScale: scale }),
        ...(wallpaperSpec === undefined ? {} : { wallpaper: wallpaperSpec }),
        ...(chromeSpec === undefined ? {} : { chrome: chromeSpec }),
      };
    },
  };
  return builder;
}
