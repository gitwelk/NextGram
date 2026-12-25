export const MAX_FONT_BYTES = 8 * 1024 * 1024;

export interface Fonts {
  applyFromUri(contentUri: string): Promise<void>;
  restore(): Promise<void>;
  clear(): Promise<void>;
  hasStoredFont(): Promise<boolean>;
}
