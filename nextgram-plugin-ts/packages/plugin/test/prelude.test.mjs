import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import vm from "node:vm";

function loadPrelude(calls) {
  const source = readFileSync(
    new URL(
      "../../../../TMessagesProj/src/main/assets/nextgram/plugin_prelude.js",
      import.meta.url,
    ),
    "utf8",
  );
  const sandbox = {
    __ngp_call(method, payload) {
      calls.push([method, JSON.parse(payload)]);
      return "null";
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
  return context;
}

test("prelude chatAdmin maps positional arguments to bridge requests", async () => {
  const calls = [];
  const context = loadPrelude(calls);
  const admin = await context.chatAdmin();

  admin.muteMember(1, -100, 42, 123);
  admin.unbanMember(1, -100, 42);
  admin.pinMessage(1, -100, 7, true);
  admin.createInviteLink(1, -100, { title: "join", usageLimit: 10 });

  assert.deepEqual(calls[0], [
    "chatAdmin.muteMember",
    { account: 1, dialogId: -100, userId: 42, untilDate: 123 },
  ]);
  assert.deepEqual(calls[1], [
    "chatAdmin.unbanMember",
    { account: 1, dialogId: -100, userId: 42 },
  ]);
  assert.deepEqual(calls[2], [
    "chatAdmin.pinMessage",
    { account: 1, dialogId: -100, messageId: 7, pin: true },
  ]);
  assert.deepEqual(calls[3], [
    "chatAdmin.createInviteLink",
    { account: 1, dialogId: -100, title: "join", usageLimit: 10 },
  ]);
});

test("prelude sends main navigation style through the appearance bridge", async () => {
  const calls = [];
  const { appearance } = loadPrelude(calls);
  const style = {
    widthDp: 320,
    heightDp: 80,
    placement: "floating",
    dragSelectedTab: true,
    visualStyle: "material3",
    floatingMarginDp: 12,
  };

  await appearance.setMainNavigation(style);
  await appearance.mainNavigation();
  await appearance.resetMainNavigation();

  assert.deepEqual(calls, [
    ["appearance.setMainNavigation", style],
    ["appearance.mainNavigation", {}],
    ["appearance.resetMainNavigation", {}],
  ]);
});
