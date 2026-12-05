import type {
  DeleteRequest,
  EditTextRequest,
  ForwardRequest,
  MessageSnapshot,
  ReactionRequest,
  SendMediaRequest,
  SendTextRequest,
} from "./value-objects.js";

export * from "./actions.js";

export interface Messages {
  getMessage(account: number, dialogId: number, messageId: number): Promise<MessageSnapshot | null>;
  getMessages(
    account: number,
    dialogId: number,
    limit: number,
    offset: number,
  ): Promise<readonly MessageSnapshot[]>;
  searchMessages(
    account: number,
    dialogId: number,
    query: string,
    limit: number,
  ): Promise<readonly MessageSnapshot[]>;
  sendText(request: SendTextRequest): Promise<MessageSnapshot>;
  sendMedia(request: SendMediaRequest): Promise<MessageSnapshot>;
  editText(request: EditTextRequest): Promise<MessageSnapshot>;
  deleteMessages(request: DeleteRequest): Promise<void>;
  forwardMessages(request: ForwardRequest): Promise<readonly MessageSnapshot[]>;
  sendReaction(request: ReactionRequest): Promise<void>;
  markAsRead(account: number, dialogId: number): Promise<void>;
  sendTyping(account: number, dialogId: number): Promise<void>;
  saveDraft(account: number, dialogId: number, text: string): Promise<void>;
}
