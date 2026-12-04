import { MAX_REQUEST_BYTES, MAX_RESPONSE_BYTES, utf8ByteLength } from "./limits.js";
import type { NextGramPlugin } from "./plugin.js";

export type BridgeLogLevel = "debug" | "info" | "warn" | "error";

export interface NgpBridge {
  call(method: string, payload: string): Promise<string>;
  emit(event: string, payload: string): void;
  log(level: BridgeLogLevel, message: string): void;
  ready(): void;
}

declare global {
  var __ngp: NgpBridge | undefined;
  var __ngp_plugin__: NextGramPlugin | undefined;
}

export class BridgeError extends Error {
  readonly code: string;
  readonly data: unknown;

  constructor(code: string, message: string, data?: unknown) {
    super(message);
    this.name = "BridgeError";
    this.code = code;
    this.data = data;
  }

  toJSON(): { code: string; message: string; data: unknown } {
    return { code: this.code, message: this.message, data: this.data };
  }
}

export function installNgpBridge(bridge: NgpBridge): void {
  globalThis.__ngp = bridge;
}

export function getBridge(): NgpBridge {
  const bridge = globalThis.__ngp;
  if (bridge === undefined) {
    throw new BridgeError("E_BRIDGE", "NextGram host bridge is not available");
  }
  return bridge;
}

function normalizeBridgeFailure(error: unknown): BridgeError {
  if (error instanceof BridgeError) {
    return error;
  }
  if (typeof error === "object" && error !== null) {
    const candidate = error as { code?: unknown; message?: unknown; data?: unknown };
    if (typeof candidate.code === "string") {
      const message = typeof candidate.message === "string" ? candidate.message : candidate.code;
      return new BridgeError(candidate.code, message, candidate.data);
    }
  }
  if (error instanceof Error) {
    return new BridgeError("E_BRIDGE", error.message);
  }
  return new BridgeError("E_BRIDGE", "NextGram host bridge call failed");
}

function serializePayload(payload: unknown): string {
  if (payload === undefined) {
    return "{}";
  }
  try {
    return JSON.stringify(payload);
  } catch {
    throw new BridgeError("E_INVALID_ARGUMENT", "Bridge payload is not JSON serializable");
  }
}

export async function callBridge<T>(method: string, payload?: unknown): Promise<T> {
  const serialized = serializePayload(payload);
  if (utf8ByteLength(serialized) > MAX_REQUEST_BYTES) {
    throw new BridgeError("E_INVALID_ARGUMENT", "Bridge request exceeds 1 MB");
  }
  let response: string;
  try {
    response = await getBridge().call(method, serialized);
  } catch (error) {
    throw normalizeBridgeFailure(error);
  }
  if (utf8ByteLength(response) > MAX_RESPONSE_BYTES) {
    throw new BridgeError("E_PROTOCOL", "Bridge response exceeds 4 MB");
  }
  if (response.length === 0) {
    return undefined as T;
  }
  try {
    return JSON.parse(response) as T;
  } catch {
    throw new BridgeError("E_PROTOCOL", `Bridge returned invalid JSON for ${method}`);
  }
}

export function emitBridge(event: string, payload?: unknown): void {
  const serialized = serializePayload(payload);
  if (utf8ByteLength(serialized) > MAX_REQUEST_BYTES) {
    throw new BridgeError("E_INVALID_ARGUMENT", "Event payload exceeds 1 MB");
  }
  getBridge().emit(event, serialized);
}

export function logBridge(level: BridgeLogLevel, message: string): void {
  getBridge().log(level, message);
}

export function bridgeReady(): void {
  getBridge().ready();
}
