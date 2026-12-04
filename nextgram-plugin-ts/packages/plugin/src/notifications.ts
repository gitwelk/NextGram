import type { NotificationSnapshot, NotificationUpdate } from "./value-objects.js";

export interface Notifications {
  list(account: number): Promise<readonly NotificationSnapshot[]>;
  cancel(account: number, notificationId: number): Promise<void>;
  update(account: number, notificationId: number, update: NotificationUpdate): Promise<void>;
}
