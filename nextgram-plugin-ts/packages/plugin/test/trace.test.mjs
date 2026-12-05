import test from "node:test";
import assert from "node:assert/strict";
import { installNgpBridge } from "../dist/index.js";
import { bridgeTrace } from "../dist/trace.js";

test("bridge trace wrapper reads and controls the host trace", async () => {
  const calls = [];
  installNgpBridge({
    async call(method, payload) {
      const request = JSON.parse(payload);
      calls.push([method, request]);
      if (request.action === "read") {
        return JSON.stringify({
          enabled: true,
          entries: [{
            at: 1,
            pluginId: "dev.nextgram.test",
            method: "messages.getMessages",
            durationMs: 3,
            requestBytes: 40,
            responseBytes: 120,
            outcome: "ok",
            errorCode: null,
          }],
        });
      }
      if (request.action === "clear") {
        return "";
      }
      return JSON.stringify(true);
    },
    emit() {},
    log() {},
    ready() {},
  });

  try {
    assert.equal(await bridgeTrace.enable(), true);
    const snapshot = await bridgeTrace.read(10);
    assert.equal(snapshot.enabled, true);
    assert.equal(snapshot.entries[0].method, "messages.getMessages");
    assert.equal(await bridgeTrace.disable(), true);
    await bridgeTrace.clear();

    assert.deepEqual(calls, [
      ["debug.trace", { action: "enable" }],
      ["debug.trace", { action: "read", limit: 10 }],
      ["debug.trace", { action: "disable" }],
      ["debug.trace", { action: "clear" }],
    ]);
  } finally {
    globalThis.__ngp = undefined;
  }
});
