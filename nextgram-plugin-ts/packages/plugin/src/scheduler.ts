export interface ScheduledTask {
  readonly id: string;
}

export interface Scheduler {
  after(delayMs: number, event: string, payload?: unknown): Promise<ScheduledTask>;
  at(epochMs: number, event: string, payload?: unknown): Promise<ScheduledTask>;
  every(periodMs: number, event: string, payload?: unknown): Promise<ScheduledTask>;
  cancel(id: string): Promise<void>;
  cancelAll(): Promise<void>;
}
