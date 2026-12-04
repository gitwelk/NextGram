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
  getMembers(
    account: number,
    dialogId: number,
    limit: number,
    offset: number,
  ): Promise<readonly ChatMemberSnapshot[]>;
  permissions(account: number, dialogId: number): Promise<ChatPermissionsSnapshot>;
  join(account: number, dialogId: number): Promise<void>;
  leave(account: number, dialogId: number): Promise<void>;
  createGroup(request: CreateGroupRequest): Promise<DialogSnapshot>;
  createChannel(request: CreateChannelRequest): Promise<DialogSnapshot>;
}
