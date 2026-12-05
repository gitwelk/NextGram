import type {
  MediaSource,
  MessageSnapshot,
  PickedFile,
  PickFileRequest,
  SendMediaRequest,
} from "./value-objects.js";

export type MediaPlaybackState =
  | "IDLE"
  | "PREPARING"
  | "READY"
  | "PLAYING"
  | "PAUSED"
  | "COMPLETED"
  | "STOPPED"
  | "ERROR";

export type VoiceRecordingState = "STARTING" | "RECORDING" | "STOPPED" | "CANCELLED" | "ERROR";

export interface PlayMediaRequest {
  readonly source: MediaSource;
  readonly volume?: number;
  readonly loop?: boolean;
  readonly startPositionMs?: number;
}

export interface MediaPlayerSnapshot {
  readonly id: string;
  readonly state: MediaPlaybackState;
  readonly positionMs: number;
  readonly durationMs: number;
  readonly volume: number;
  readonly playing: boolean;
}

export interface MediaPlayer {
  readonly id: string;
  play(): Promise<void>;
  pause(): Promise<void>;
  stop(): Promise<void>;
  release(): Promise<void>;
  seek(positionMs: number): Promise<void>;
  position(): Promise<number>;
  duration(): Promise<number>;
  isPlaying(): Promise<boolean>;
  setVolume(volume: number): Promise<void>;
  state(): Promise<MediaPlaybackState>;
  snapshot(): Promise<MediaPlayerSnapshot>;
}

export interface VoiceRecordRequest {
  readonly maxDurationMs?: number;
  readonly maxBytes?: number;
  readonly fileName?: string;
}

export interface RecordedAudio {
  readonly contentUri: string;
  readonly displayName: string;
  readonly mimeType: string;
  readonly size: number;
  readonly durationMs: number;
}

export interface VoiceRecording {
  readonly id: string;
  stop(): Promise<RecordedAudio>;
  cancel(): Promise<void>;
  state(): Promise<VoiceRecordingState>;
  elapsedMs(): Promise<number>;
  sizeBytes(): Promise<number>;
}

export interface CapturePhotoRequest {
  readonly maxBytes?: number;
  readonly fileName?: string;
}

export interface SpeakRequest {
  readonly text: string;
  readonly locale?: string;
  readonly rate?: number;
  readonly pitch?: number;
  readonly utteranceId?: string;
  readonly flushQueue?: boolean;
}

export interface Media {
  pickFile(request: PickFileRequest): Promise<PickedFile>;
  readAsset(path: string): Promise<Uint8Array>;
  sendPhoto(request: SendMediaRequest): Promise<MessageSnapshot>;
  sendDocument(request: SendMediaRequest): Promise<MessageSnapshot>;
  sendVoice(request: SendMediaRequest): Promise<MessageSnapshot>;
  sendSticker(request: SendMediaRequest): Promise<MessageSnapshot>;
  openPlayer(request: PlayMediaRequest): Promise<MediaPlayer>;
  startVoiceRecording(request?: VoiceRecordRequest): Promise<VoiceRecording>;
  capturePhoto(request?: CapturePhotoRequest): Promise<PickedFile>;
  speak(request: SpeakRequest): Promise<void>;
  stopSpeaking(): Promise<void>;
  isSpeaking(): Promise<boolean>;
}
