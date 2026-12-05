export interface FileEntry {
  readonly name: string;
  readonly path: string;
  readonly directory: boolean;
  readonly size: number;
  readonly modifiedAt: number;
}

export interface FileStat {
  readonly name: string;
  readonly path: string;
  readonly directory: boolean;
  readonly size: number;
  readonly modifiedAt: number;
}

export interface FileUsage {
  readonly usedBytes: number;
  readonly quotaBytes: number;
  readonly fileCount: number;
}

export interface FileListOptions {
  readonly offset?: number;
  readonly limit?: number;
}

export interface Files {
  list(path?: string, options?: FileListOptions): Promise<readonly FileEntry[]>;
  read(path: string): Promise<Uint8Array>;
  write(path: string, data: Uint8Array): Promise<FileStat>;
  delete(path: string): Promise<void>;
  stat(path: string): Promise<FileStat>;
  mkdir(path: string): Promise<void>;
  usage(): Promise<FileUsage>;
}

export interface Clipboard {
  read(): Promise<string>;
  write(text: string): Promise<void>;
}

export interface LocationSnapshot {
  readonly latitude: number;
  readonly longitude: number;
  readonly accuracyMeters: number;
  readonly time: number;
  readonly provider: string;
}

export interface LocationRequest {
  readonly highAccuracy?: boolean;
  readonly timeoutMs?: number;
}

export interface Location {
  lastKnown(): Promise<LocationSnapshot>;
  requestCurrent(request?: LocationRequest): Promise<LocationSnapshot>;
}

export interface ContactSnapshot {
  readonly id: number;
  readonly displayName: string;
  readonly phoneNumbers: readonly string[];
}

export interface ContactsPage {
  readonly contacts: readonly ContactSnapshot[];
  readonly offset: number;
  readonly hasMore: boolean;
}

export interface ContactsListOptions {
  readonly offset?: number;
  readonly limit?: number;
}

export interface Contacts {
  list(options?: ContactsListOptions): Promise<ContactsPage>;
}

export type WebSocketState = "CONNECTING" | "OPEN" | "CLOSING" | "CLOSED" | "FAILED";

export interface WebSocketConnection {
  readonly id: string;
  readonly state: WebSocketState;
  sendText(text: string): Promise<void>;
  sendBinary(data: Uint8Array): Promise<void>;
  close(code?: number, reason?: string): Promise<void>;
}

export interface WebSocketListener {
  onOpen?(connection: WebSocketConnection): void;
  onText?(connection: WebSocketConnection, text: string): void;
  onBinary?(connection: WebSocketConnection, data: Uint8Array): void;
  onClosed?(connection: WebSocketConnection, code: number, reason: string): void;
  onFailure?(connection: WebSocketConnection, code: string, message: string): void;
}

export interface WebSocketRequest {
  readonly url: string;
  readonly headers?: Readonly<Record<string, string>>;
  readonly protocols?: readonly string[];
  readonly listener?: WebSocketListener;
}

export interface WebSockets {
  connect(request: WebSocketRequest): Promise<WebSocketConnection>;
}
