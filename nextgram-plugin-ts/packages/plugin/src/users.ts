import type { UserSnapshot } from "./value-objects.js";

export interface Users {
  getUser(account: number, userId: number): Promise<UserSnapshot | null>;
  getCurrentUser(account: number): Promise<UserSnapshot | null>;
  getUsers(account: number, userIds: readonly number[]): Promise<readonly UserSnapshot[]>;
  searchUsers(account: number, query: string, limit: number): Promise<readonly UserSnapshot[]>;
  getUserBio(account: number, userId: number): Promise<string | null>;
}
