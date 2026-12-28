import type { MessageKind, MessageSnapshot } from "./value-objects.js";

export interface CopyRequest {
  readonly account: number;
  readonly fromDialogId: number;
  readonly toDialogId: number;
  readonly messageIds: readonly number[];
  readonly silent?: boolean;
}

export interface SavedMedia {
  readonly uri: string;
  readonly fileName: string | null;
  readonly mimeType: string | null;
  readonly size: number;
  readonly kind: MessageKind;
}

export interface ProtectedContent {
  isProtected(account: number, dialogId: number): Promise<boolean>;
  isProtectedMessage(account: number, dialogId: number, messageId: number): Promise<boolean>;
  setUnlockEnabled(enabled: boolean): Promise<void>;
  saveMedia(account: number, dialogId: number, messageId: number): Promise<SavedMedia>;
  copyMessages(request: CopyRequest): Promise<readonly MessageSnapshot[]>;
}
