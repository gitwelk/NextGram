import test from "node:test";
import assert from "node:assert/strict";
import { createSettingsStore } from "../dist/index.js";
import { createTestHost } from "../dist/testing.js";

test("createSettingsStore reads defaults, persists updates and resets", async () => {
  const host = createTestHost();
  const store = createSettingsStore(host.storage, {
    enabled: true,
    retries: 3,
    label: "hello",
  });

  assert.deepEqual(await store.loadAll(), {
    enabled: true,
    retries: 3,
    label: "hello",
  });

  await store.set("enabled", false);
  await store.set("retries", 7);
  await host.storage.set("label", 42);

  assert.deepEqual(await store.loadAll(), {
    enabled: false,
    retries: 7,
    label: "hello",
  });

  await store.resetAll();
  assert.deepEqual(await store.loadAll(), {
    enabled: true,
    retries: 3,
    label: "hello",
  });
});
