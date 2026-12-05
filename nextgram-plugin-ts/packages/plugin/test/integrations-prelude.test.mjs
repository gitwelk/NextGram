import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import vm from "node:vm";

function loadPrelude(responses) {
  const source = readFileSync(
    new URL(
      "../../../../TMessagesProj/src/main/assets/nextgram/plugin_prelude.js",
      import.meta.url,
    ),
    "utf8",
  );
  const calls = [];
  const sandbox = {
    __ngp_call(method, payload) {
      calls.push([method, JSON.parse(payload)]);
      return responses[method] ?? "null";
    },
    __ngp_info: { granted: [] },
  };
  vm.createContext(sandbox);
  vm.runInContext(source, sandbox);

  let context = null;
  sandbox.__ngp_plugin__ = {
    onLoad(value) {
      context = value;
    },
  };
  vm.runInContext("__ngp_boot()", sandbox);
  return { context, sandbox, calls };
}

test("files bridge encodes and decodes bytes", async () => {
  const { context, calls } = loadPrelude({
    "files.read": JSON.stringify("QUJD"),
    "files.write": JSON.stringify({
      name: "a.bin",
      path: "a.bin",
      directory: false,
      size: 3,
      modifiedAt: 1,
    }),
  });

  const bytes = await context.files.read("a.bin");
  assert.deepEqual(Array.from(bytes), [65, 66, 67]);

  const stat = await context.files.write("a.bin", new Uint8Array([65, 66, 67]));
  assert.equal(stat.size, 3);
  assert.deepEqual(calls[0], ["files.read", { path: "a.bin" }]);
  assert.deepEqual(calls[1], ["files.write", { path: "a.bin", dataBase64: "QUJD" }]);
});

test("clipboard, location and contacts map to bridge requests", async () => {
  const { context, calls } = loadPrelude({
    "clipboard.read": JSON.stringify("hello"),
    "location.lastKnown": JSON.stringify({
      latitude: 1,
      longitude: 2,
      accuracyMeters: 3,
      time: 4,
      provider: "gps",
    }),
    "contacts.list": JSON.stringify({ contacts: [], offset: 50, hasMore: true }),
  });

  assert.equal(await context.clipboard.read(), "hello");
  const fix = await context.location.lastKnown();
  assert.equal(fix.provider, "gps");
  const page = await context.contacts.list({ offset: 50, limit: 25 });
  assert.equal(page.hasMore, true);
  assert.deepEqual(calls[2], ["contacts.list", { offset: 50, limit: 25 }]);
});

test("websocket callbacks run from synthetic events", async () => {
  const { context, sandbox, calls } = loadPrelude({
    "webSockets.connect": JSON.stringify({ id: "ws-1", state: "CONNECTING" }),
  });
  const events = [];
  const connection = await context.webSockets.connect({
    url: "wss://example.com/socket",
    listener: {
      onOpen: () => events.push("open"),
      onText: (_socket, text) => events.push(`text:${text}`),
      onBinary: (_socket, data) => events.push(`binary:${data.length}`),
      onClosed: (_socket, code) => events.push(`closed:${code}`),
      onFailure: (_socket, code) => events.push(`failure:${code}`),
    },
  });

  assert.equal(connection.state, "CONNECTING");
  sandbox.__ngp_event(JSON.stringify({ type: "__websocket", payload: { id: "ws-1", event: "open" } }));
  assert.equal(connection.state, "OPEN");
  sandbox.__ngp_event(JSON.stringify({ type: "__websocket", payload: { id: "ws-1", event: "text", text: "hi" } }));
  sandbox.__ngp_event(JSON.stringify({
    type: "__websocket",
    payload: { id: "ws-1", event: "binary", dataBase64: "QUJD" },
  }));
  sandbox.__ngp_event(JSON.stringify({
    type: "__websocket",
    payload: { id: "ws-1", event: "closed", code: 1000, reason: "done" },
  }));

  assert.deepEqual(events, ["open", "text:hi", "binary:3", "closed:1000"]);
  assert.deepEqual(calls[0], [
    "webSockets.connect",
    { url: "wss://example.com/socket" },
  ]);
});

test("websocket failure state is visible", async () => {
  const { context, sandbox } = loadPrelude({
    "webSockets.connect": JSON.stringify({ id: "ws-2", state: "CONNECTING" }),
  });
  const events = [];
  const connection = await context.webSockets.connect({
    url: "wss://example.com/socket",
    listener: {
      onFailure: (_socket, code) => events.push(code),
    },
  });

  sandbox.__ngp_event(JSON.stringify({
    type: "__websocket",
    payload: { id: "ws-2", event: "failure", code: "E_NETWORK", message: "down" },
  }));

  assert.deepEqual(events, ["E_NETWORK"]);
  assert.equal(connection.state, "FAILED");
});
