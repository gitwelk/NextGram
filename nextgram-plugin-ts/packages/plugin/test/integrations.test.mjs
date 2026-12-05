import test from "node:test";
import assert from "node:assert/strict";

import {
  PERMISSION_RISK,
  isDefaultGranted,
} from "../dist/index.js";
import { createTestHost } from "../dist/testing.js";

test("integration permissions expose risk and defaults", () => {
  assert.equal(PERMISSION_RISK["files.read"], "low");
  assert.equal(PERMISSION_RISK["files.write"], "high");
  assert.equal(PERMISSION_RISK["clipboard.read"], "high");
  assert.equal(PERMISSION_RISK["clipboard.write"], "low");
  assert.equal(PERMISSION_RISK.location, "high");
  assert.equal(PERMISSION_RISK["contacts.read"], "high");
  assert.equal(PERMISSION_RISK.network, "medium");

  assert.equal(isDefaultGranted("files.read"), true);
  assert.equal(isDefaultGranted("files.write"), false);
  assert.equal(isDefaultGranted("clipboard.write"), true);
  assert.equal(isDefaultGranted("clipboard.read"), false);
  assert.equal(isDefaultGranted("location"), false);
  assert.equal(isDefaultGranted("contacts.read"), false);
});

test("the test host exposes rejecting integration stubs", async () => {
  const host = createTestHost();
  await assert.rejects(host.context.files.list(""), /not available in the test host/);
  await assert.rejects(host.context.clipboard.read(), /not available in the test host/);
  await assert.rejects(host.context.location.lastKnown(), /not available in the test host/);
  await assert.rejects(host.context.contacts.list(), /not available in the test host/);
  await assert.rejects(
    host.context.webSockets.connect({ url: "wss://example.com" }),
    /not available in the test host/,
  );
});

test("the test host accepts integration overrides", async () => {
  const host = createTestHost({
    files: {
      async usage() {
        return { usedBytes: 3, quotaBytes: 20, fileCount: 1 };
      },
    },
  });
  const usage = await host.context.files.usage();
  assert.deepEqual(usage, { usedBytes: 3, quotaBytes: 20, fileCount: 1 });
});
