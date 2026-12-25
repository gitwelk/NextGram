import type { MessageKind } from "./value-objects.js";

export type GhostIcon = "CROSS" | "EYE" | "TRASH";

export interface GhostConfig {
  readonly enabled: boolean;
  readonly opacityPercent: number;
  readonly icon: GhostIcon;
  readonly retentionDays: number;
  readonly maxBytes: number;
}

export interface GhostStats {
  readonly count: number;
  readonly bytes: number;
  readonly oldestDeletedAt: number;
  readonly newestDeletedAt: number;
}

export interface GhostMessage {
  readonly account: number;
  readonly dialogId: number;
  readonly messageId: number;
  readonly date: number;
  readonly senderId: number;
  readonly senderName: string;
  readonly outgoing: boolean;
  readonly kind: MessageKind;
  readonly text: string | null;
  readonly caption: string | null;
  readonly mediaPath: string | null;
  readonly mediaName: string | null;
  readonly mediaMime: string | null;
  readonly mediaSize: number;
  readonly deletedAt: number;
}

export interface DeletedMessages {
  config(): Promise<GhostConfig>;
  configure(config: Partial<GhostConfig>): Promise<void>;
  stats(): Promise<GhostStats>;
  list(account: number, dialogId: number, offset?: number, limit?: number): Promise<readonly GhostMessage[]>;
  search(account: number, query: string, offset?: number, limit?: number): Promise<readonly GhostMessage[]>;
  delete(account: number, dialogId: number, messageId: number): Promise<void>;
  clear(): Promise<void>;
}
