export interface ScheduledTask {
  readonly id: string;
}

export type SchedulerCallback = () => void | Promise<void>;

export interface Scheduler {
  after(delayMs: number, task: SchedulerCallback): Promise<ScheduledTask>;
  after(delayMs: number, event: string, payload?: unknown): Promise<ScheduledTask>;
  at(epochMs: number, task: SchedulerCallback): Promise<ScheduledTask>;
  at(epochMs: number, event: string, payload?: unknown): Promise<ScheduledTask>;
  every(periodMs: number, task: SchedulerCallback): Promise<ScheduledTask>;
  every(periodMs: number, event: string, payload?: unknown): Promise<ScheduledTask>;
  cancel(id: string): Promise<void>;
  cancelAll(): Promise<void>;
  runOnMain?(task: SchedulerCallback): Promise<void>;
  runOnBackground?(task: SchedulerCallback): Promise<void>;
}
