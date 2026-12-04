export interface Logger {
  debug(message: string, ...arguments_: readonly unknown[]): void;
  info(message: string, ...arguments_: readonly unknown[]): void;
  warn(message: string, ...arguments_: readonly unknown[]): void;
  error(message: string, ...arguments_: readonly unknown[]): void;
}
