export const PresenceMode = {
  Normal: 0,
  Invisible: 1,
  AlwaysOnline: 2,
} as const;

export type PresenceMode = (typeof PresenceMode)[keyof typeof PresenceMode];

export const MAX_SEND_DELAY_SECONDS = 120;

export interface Privacy {
  presenceMode(): Promise<PresenceMode>;
  setPresenceMode(mode: PresenceMode): Promise<void>;
  hideTyping(): Promise<boolean>;
  setHideTyping(hide: boolean): Promise<void>;
  hideReadReceipts(): Promise<boolean>;
  setHideReadReceipts(hide: boolean): Promise<void>;
  hideStoryViews(): Promise<boolean>;
  setHideStoryViews(hide: boolean): Promise<void>;
  sendDelaySeconds(): Promise<number>;
  setSendDelaySeconds(seconds: number): Promise<void>;
  goOfflineNow(): Promise<void>;
  goOnlineNow(): Promise<void>;
}
