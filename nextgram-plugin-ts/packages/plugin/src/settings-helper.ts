import type { Storage } from "./storage.js";

export type SettingsDefaults = Readonly<Record<string, unknown>>;

export interface SettingsStore<T extends SettingsDefaults> {
  get<K extends keyof T & string>(key: K): Promise<T[K]>;
  set<K extends keyof T & string>(key: K, value: T[K]): Promise<void>;
  loadAll(): Promise<{ readonly [K in keyof T]: T[K] }>;
  reset<K extends keyof T & string>(key: K): Promise<void>;
  resetAll(): Promise<void>;
}

export function createSettingsStore<T extends SettingsDefaults>(
  storage: Storage,
  defaults: T,
): SettingsStore<T> {
  const keys = Object.keys(defaults) as Array<keyof T & string>;

  async function readValue<K extends keyof T & string>(key: K): Promise<T[K]> {
    const value = await storage.get(key);
    const fallback = defaults[key];
    if (value === null || value === undefined) {
      return fallback;
    }
    if (typeof value !== typeof fallback) {
      return fallback;
    }
    return value as T[K];
  }

  return {
    get: readValue,
    async set(key, value) {
      await storage.set(key, value);
    },
    async loadAll() {
      const result = {} as Record<string, unknown>;
      const entries = await Promise.all(keys.map(async (key) => [key, await readValue(key)] as const));
      for (const [key, value] of entries) {
        result[key] = value;
      }
      return result as { readonly [K in keyof T]: T[K] };
    },
    async reset(key) {
      await storage.remove(key);
    },
    async resetAll() {
      await Promise.all(keys.map((key) => storage.remove(key)));
    },
  };
}
