import type { AccountSnapshot } from "./value-objects.js";

export interface HostInfo {
  readonly versionName: string;
  readonly versionCode: number;
  readonly apiVersion: number;
  readonly androidSdk: number;
}

export interface Accounts {
  list(): Promise<readonly AccountSnapshot[]>;
  current(): Promise<number>;
}
