export interface NativeBridge {
  call(method: string, arguments_?: unknown): Promise<unknown>;
}
