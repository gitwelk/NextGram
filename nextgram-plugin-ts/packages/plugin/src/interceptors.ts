import type { NotificationDraft, OutgoingMessage } from "./value-objects.js";
import type { Unsubscribe } from "./ui-host.js";

export type OutgoingInterceptor = (
  message: OutgoingMessage,
) => OutgoingMessage | null | Promise<OutgoingMessage | null>;

export type NotificationInterceptor = (
  notification: NotificationDraft,
) => NotificationDraft | null | Promise<NotificationDraft | null>;

export interface Interceptors {
  outgoing(interceptor: OutgoingInterceptor): Unsubscribe;
  notification(interceptor: NotificationInterceptor): Unsubscribe;
}
