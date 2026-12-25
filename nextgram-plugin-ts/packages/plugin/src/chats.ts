import type {
  ChatMemberSnapshot,
  ChatPermissionsSnapshot,
  CreateChannelRequest,
  CreateGroupRequest,
  DialogSnapshot,
} from "./value-objects.js";

export interface Chats {
  getDialog(account: number, dialogId: number): Promise<DialogSnapshot | null>;
  getDialogs(account: number, limit: number): Promise<readonly DialogSnapshot[]>;
  searchDialogs(account: number, query: string, limit: number): Promise<readonly DialogSnapshot[]>;
  getDialogByUsername(account: number, username: string): Promise<DialogSnapshot | null>;
  getMembers(
    account: number,
    dialogId: number,
    limit: number,
    offset: number,
  ): Promise<readonly ChatMemberSnapshot[]>;
  permissions(account: number, dialogId: number): Promise<ChatPermissionsSnapshot>;
  pinDialog(account: number, dialogId: number, pinned: boolean): Promise<void>;
  muteDialog(account: number, dialogId: number, muteUntil: number): Promise<void>;
  archiveDialog(account: number, dialogId: number, archived: boolean): Promise<void>;
  join(account: number, dialogId: number): Promise<void>;
  leave(account: number, dialogId: number): Promise<void>;
  createGroup(request: CreateGroupRequest): Promise<DialogSnapshot>;
  createChannel(request: CreateChannelRequest): Promise<DialogSnapshot>;
}
