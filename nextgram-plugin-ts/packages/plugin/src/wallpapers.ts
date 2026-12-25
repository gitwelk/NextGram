export const WALLPAPER_DEFAULT_BLUR = 1;
export const WALLPAPER_MIN_BLUR = 1;
export const WALLPAPER_MAX_BLUR = 100;

export interface Wallpapers {
  applyFromUri(contentUri: string, blur?: number): Promise<void>;
  restore(blur?: number): Promise<void>;
  setBlur(blur: number): Promise<void>;
  clear(): Promise<void>;
  hasStoredWallpaper(): Promise<boolean>;
  blur(): Promise<number>;
}
