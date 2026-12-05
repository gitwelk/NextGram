import { callBridge } from "./bridge.js";

export type BridgeTraceOutcome = "ok" | "error";

export interface BridgeTraceEntry {
  readonly at: number;
  readonly pluginId: string;
  readonly method: string;
  readonly durationMs: number;
  readonly requestBytes: number;
  readonly responseBytes: number;
  readonly outcome: BridgeTraceOutcome;
  readonly errorCode: string | null;
}

export interface BridgeTraceSnapshot {
  readonly enabled: boolean;
  readonly entries: readonly BridgeTraceEntry[];
}

async function setTraceEnabled(enabled: boolean): Promise<boolean> {
  return callBridge<boolean>("debug.trace", { action: enabled ? "enable" : "disable" });
}

export const bridgeTrace = {
  enable(): Promise<boolean> {
    return setTraceEnabled(true);
  },
  disable(): Promise<boolean> {
    return setTraceEnabled(false);
  },
  async read(limit = 50): Promise<BridgeTraceSnapshot> {
    const snapshot = await callBridge<BridgeTraceSnapshot>("debug.trace", { action: "read", limit });
    return {
      enabled: snapshot?.enabled === true,
      entries: Array.isArray(snapshot?.entries) ? snapshot.entries : [],
    };
  },
  async clear(): Promise<void> {
    await callBridge("debug.trace", { action: "clear" });
  },
} as const;
