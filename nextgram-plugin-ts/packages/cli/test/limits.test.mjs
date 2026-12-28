import test from "node:test";
import assert from "node:assert/strict";
import {
  MAX_CANVAS_OPS,
  MAX_UI_DEPTH,
  MAX_UI_NODES,
  column,
  text,
  canvas,
  rect,
  validateUiTree,
} from "../../plugin/dist/index.js";
import {
  MAX_CANVAS_OPS as CLI_MAX_CANVAS_OPS,
  MAX_UI_NODES as CLI_MAX_UI_NODES,
} from "../dist/limits.js";

test("UI limit constants are aligned between SDK and CLI", () => {
  assert.equal(CLI_MAX_UI_NODES, MAX_UI_NODES);
  assert.equal(CLI_MAX_CANVAS_OPS, MAX_CANVAS_OPS);
});

test("rejects more than 10,000 nodes", () => {
  const children = Array.from({ length: MAX_UI_NODES + 1 }, (_, index) => text(String(index)));
  const result = validateUiTree(column({ children }));
  assert.equal(result.ok, false);
  assert.ok(result.issues.some((issue) => issue.code === "E_UI_NODE_COUNT"));
});

test("rejects depth beyond 64", () => {
  let node = text("leaf");
  for (let index = 0; index < MAX_UI_DEPTH; index += 1) {
    node = column({ children: [node] });
  }
  const result = validateUiTree(node);
  assert.equal(result.ok, false);
  assert.ok(result.issues.some((issue) => issue.code === "E_UI_DEPTH"));
});

test("rejects strings over 10,000 characters", () => {
  const result = validateUiTree(text("x".repeat(10_001)));
  assert.equal(result.ok, false);
  assert.ok(result.issues.some((issue) => issue.code === "E_UI_STRING"));
});

test("rejects more than 10,000 canvas ops", () => {
  const ops = Array.from({ length: MAX_CANVAS_OPS + 1 }, () => rect(0, 0, 1, 1, "#000000"));
  const result = validateUiTree(canvas(ops));
  assert.equal(result.ok, false);
  assert.ok(result.issues.some((issue) => issue.code === "E_UI_CANVAS_COUNT"));
});

test("accepts a tree at the documented limits", () => {
  const ops = Array.from({ length: MAX_CANVAS_OPS }, () => rect(0, 0, 1, 1, "#000000"));
  const result = validateUiTree(canvas(ops));
  assert.equal(result.ok, true);
  assert.equal(result.canvasOps, MAX_CANVAS_OPS);
});

test("new permissions are known and require minHost", async () => {
  const { KNOWN_PERMISSIONS, NEW_PERMISSIONS } = await import("../dist/limits.js");
  for (const permission of [
    "ui.resources",
    "ui.strings",
    "ui.overlay",
    "messages.react",
    "messages.automation",
    "messages.deleted",
    "protected.content",
    "chats.members.read",
    "chats.create",
    "chats.join",
    "chats.admin",
    "internal.access",
    "media.playback",
    "media.record",
    "media.camera",
    "media.tts",
    "privacy.control",
    "transfer.speed",
    "files.read",
    "files.write",
    "clipboard.read",
    "clipboard.write",
    "location",
  ]) {
    assert.ok(KNOWN_PERMISSIONS.has(permission), permission);
    assert.ok(NEW_PERMISSIONS.has(permission), permission);
  }
});
