import type {
  MessageSnapshot,
  PickedFile,
  PickFileRequest,
  SendMediaRequest,
} from "./value-objects.js";

export interface Media {
  pickFile(request: PickFileRequest): Promise<PickedFile>;
  readAsset(path: string): Promise<Uint8Array>;
  sendPhoto(request: SendMediaRequest): Promise<MessageSnapshot>;
  sendDocument(request: SendMediaRequest): Promise<MessageSnapshot>;
  sendVoice(request: SendMediaRequest): Promise<MessageSnapshot>;
  sendSticker(request: SendMediaRequest): Promise<MessageSnapshot>;
}
