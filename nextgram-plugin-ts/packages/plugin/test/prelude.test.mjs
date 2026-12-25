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

test("prelude routes accounts, users, chats actions, ui dialogs and per-account storage", async () => {
  const calls = [];
  const context = loadPrelude(calls);
  const chats = await context.chats();

  await context.accounts.list();
  await context.accounts.current();
  await context.users.getUser(0, 7);
  await context.users.getCurrentUser(0);
  await context.users.getUsers(0, [1, 2]);
  await context.users.searchUsers(0, "ali", 10);
  await context.users.getUserBio(0, 7);
  await chats.searchDialogs(0, "dev", 20);
  await chats.getDialogByUsername(0, "@nextgram");
  await chats.pinDialog(0, -100, true);
  await chats.muteDialog(0, -100, 3600);
  await chats.archiveDialog(0, -100, true);
  await context.ui.showToast("hi");
  await context.ui.showInput({ title: "Name", hint: "Enter" });
  await context.ui.showChoice({ title: "Pick", options: ["A", "B"] });
  await context.storage.account(1).set("key", "value");

  assert.deepEqual(calls, [
    ["accounts.list", {}],
    ["accounts.current", {}],
    ["users.getUser", { account: 0, userId: 7 }],
    ["users.getCurrentUser", { account: 0 }],
    ["users.getUsers", { account: 0, userIds: [1, 2] }],
    ["users.searchUsers", { account: 0, query: "ali", limit: 10 }],
    ["users.getUserBio", { account: 0, userId: 7 }],
    ["chats.searchDialogs", { account: 0, query: "dev", limit: 20 }],
    ["chats.getDialogByUsername", { account: 0, username: "@nextgram" }],
    ["chats.pinDialog", { account: 0, dialogId: -100, pinned: true }],
    ["chats.muteDialog", { account: 0, dialogId: -100, muteUntil: 3600 }],
    ["chats.archiveDialog", { account: 0, dialogId: -100, archived: true }],
    ["ui.showToast", { text: "hi" }],
    ["ui.showInput", { title: "Name", hint: "Enter" }],
    ["ui.showChoice", { title: "Pick", options: ["A", "B"] }],
    ["storage.set", { account: 1, key: "key", value: "value" }],
  ]);
});

test("prelude routes privacy, deletedMessages, protectedContent, fonts, wallpapers and full appearance", async () => {
  const calls = [];
  const context = loadPrelude(calls);

  await context.privacy.setPresenceMode(1);
  await context.privacy.setHideTyping(true);
  await context.deletedMessages.stats();
  await context.deletedMessages.configure({ enabled: true, opacityPercent: 50 });
  await context.protectedContent.isProtected(0, -100);
  await context.fonts.hasStoredFont();
  await context.wallpapers.setBlur(12);
  await context.appearance.setBlurStrength(40);
  await context.appearance.setPhoneDisplay({ mode: 2, scope: 1, replacement: "" });
  await context.appearance.state();
  await context.screens.openCustom({ create: () => ({ type: "column", children: [] }) });

  assert.deepEqual(calls.map((item) => item[0]), [
    "privacy.setPresenceMode",
    "privacy.setHideTyping",
    "deletedMessages.stats",
    "deletedMessages.configure",
    "protectedContent.isProtected",
    "fonts.hasStoredFont",
    "wallpapers.setBlur",
    "appearance.setBlurStrength",
    "appearance.setPhoneDisplay",
    "appearance.state",
    "screens.openCustom",
  ]);
});

test("prelude contributions return cancellable registrations and invoke message action handler", async () => {
  const calls = [];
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
  sandbox.__ngp_plugin__ = { onLoad(value) { context = value; } };
  vm.runInContext("__ngp_boot()", sandbox);

  let received = null;
  const actionReg = context.contributions.addMessageAction({
    id: "ping",
    title: { default: "Ping" },
    handler(actionCtx) { received = actionCtx; },
  });
  sandbox.__ngp_action("message_action", "ping", "ping", "", JSON.stringify({ account: 0, messageId: 9 }));
  assert.equal(received.account, 0);
  assert.equal(received.message.messageId, 9);
  actionReg.cancel();
  assert.equal(actionReg.active, false);

  const menuReg = context.contributions.addMessageMenuProvider(() => ({ primary: ["REPLY", "COPY"] }));
  const menuJson = sandbox.__ngp_message_menu(menuReg.id, JSON.stringify({ dialogId: -1 }));
  assert.deepEqual(JSON.parse(menuJson), { primary: ["REPLY", "COPY"] });
  menuReg.cancel();
  assert.equal(calls.some((item) => item[0] === "contributions.removeMessageAction"), true);
  assert.equal(calls.some((item) => item[0] === "contributions.removeMessageMenu"), true);
});

test("prelude scheduler supports callbacks, event names and cancellation", async () => {
  const calls = [];
  const context = loadPrelude(calls);

  const task = await context.scheduler.after(500, () => {});
  assert.ok(task.id);
  await context.scheduler.cancel(task.id);
  assert.deepEqual(calls.map((item) => item[0]), ["scheduler.after", "scheduler.cancel"]);
});
