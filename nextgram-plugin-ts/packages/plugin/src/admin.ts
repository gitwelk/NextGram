import type {
  ChatAdminRights,
  ChatBannedRights,
  InviteLink,
  InviteLinkRequest,
  MediaSource,
} from "./value-objects.js";

export interface ChatAdmin {
  deleteMessagesForAll(account: number, dialogId: number, messageIds: readonly number[]): Promise<void>;
  banMember(account: number, dialogId: number, userId: number, untilDate: number): Promise<void>;
  unbanMember(account: number, dialogId: number, userId: number): Promise<void>;
  kickMember(account: number, dialogId: number, userId: number): Promise<void>;
  muteMember(account: number, dialogId: number, userId: number, untilDate: number): Promise<void>;
  unmuteMember(account: number, dialogId: number, userId: number): Promise<void>;
  promoteMember(
    account: number,
    dialogId: number,
    userId: number,
    rights: ChatAdminRights,
  ): Promise<void>;
  demoteMember(account: number, dialogId: number, userId: number): Promise<void>;
  restrictMember(
    account: number,
    dialogId: number,
    userId: number,
    rights: ChatBannedRights,
  ): Promise<void>;
  pinMessage(account: number, dialogId: number, messageId: number, pin: boolean): Promise<void>;
  setTitle(account: number, dialogId: number, title: string): Promise<void>;
  setDescription(account: number, dialogId: number, description: string): Promise<void>;
  setPhoto(account: number, dialogId: number, photo: MediaSource): Promise<void>;
  createInviteLink(
    account: number,
    dialogId: number,
    request: InviteLinkRequest,
  ): Promise<InviteLink>;
  revokeInviteLink(account: number, dialogId: number, link: string): Promise<void>;
  getInviteLinks(account: number, dialogId: number): Promise<readonly InviteLink[]>;
  clearHistory(account: number, dialogId: number): Promise<void>;
  deleteChat(account: number, dialogId: number): Promise<void>;
  setSlowMode(account: number, dialogId: number, seconds: number): Promise<void>;
}
