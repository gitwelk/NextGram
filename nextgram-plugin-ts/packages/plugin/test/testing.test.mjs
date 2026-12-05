import test from "node:test";
import assert from "node:assert/strict";
import { CommandRateLimiter, icons, settingsPage, toggle, validateUiTree } from "../dist/index.js";
import { createTestHost, loadPlugin, testMessage } from "../dist/testing.js";

test("test host loads a plugin and exposes its settings", async () => {
  const host = await loadPlugin({
    async onLoad(context) {
      await context.storage.set("greeting", "hello");
      context.contributions.addSettingsEntry({
        id: "hello",
        title: "Hello",
        screen: () => ({ type: "column", children: [{ type: "text", text: "Settings" }] }),
      });
    },
  });

  assert.equal(await host.context.storage.get("greeting"), "hello");
  assert.deepEqual(host.storage.snapshot(), { greeting: "hello" });
  assert.deepEqual(host.settingsEntries().map((entry) => entry.id), ["hello"]);
  assert.equal(host.renderSettings("hello").type, "column");

  await host.dispose();
});

test("nested settings serialize their own rows and icon references", () => {
  const tree = settingsPage("Appearance", {
    key: "appearance",
    icon: icons.host("msg_palette"),
    children: [
      settingsPage("Layout", {
        key: "layout",
        children: [
          toggle(false, {
            key: "compact",
            text: "Compact mode",
            icon: icons.asset("assets/icons/compact.png"),
          }),
        ],
      }),
    ],
  });
  const result = validateUiTree(tree);

  assert.equal(result.ok, true);
  assert.equal(result.depth, 3);
  assert.deepEqual(JSON.parse(JSON.stringify(tree)).children[0].children[0].icon, {
    type: "asset",
    path: "assets/icons/compact.png",
  });
  assert.equal(validateUiTree({ ...tree, key: "" }).ok, false);
  assert.equal(validateUiTree({ ...tree, icon: { type: "asset" } }).ok, false);
});

test("test host runs a message action through a fake messages service", async () => {
  const sent = [];
  const host = await loadPlugin({
    onLoad(context) {
      context.contributions.addMessageAction({
        id: "reply",
        title: "Reply",
        async handler({ message }) {
          const messages = await context.messages();
          await messages.sendText({
            account: message.account,
            dialogId: message.dialogId,
            text: "pong",
            origin: "PLUGIN_UI",
          });
        },
      });
    },
  }, {
    messages: {
      async sendText(request) {
        sent.push(request);
        return testMessage({ text: request.text });
      },
    },
  });

  await host.runMessageAction("reply", testMessage({ account: 1, dialogId: 2, text: "ping" }));

  assert.equal(sent.length, 1);
  assert.equal(sent[0].text, "pong");
  assert.equal(sent[0].dialogId, 2);

  await host.dispose();
});

test("test host delivers events and runs scheduled tasks", async () => {
  const seen = [];
  const host = await loadPlugin({
    onLoad(context) {
      context.events.on("message_received", (event) => {
        seen.push(event.message.text);
      });
      context.scheduler.after(1_000, "message_received", {
        account: 0,
        message: testMessage({ text: "tick" }),
      });
    },
  });

  await host.emit("message_received", { account: 0, message: testMessage({ text: "now" }) });
  assert.deepEqual(seen, ["now"]);
  assert.equal(host.scheduler.pending.length, 1);

  await host.scheduler.runAll();
  assert.deepEqual(seen, ["now", "tick"]);

  await host.dispose();
});

test("test host renders a screen and dispatches its action", async () => {
  const actions = [];
  const host = await loadPlugin({
    onLoad(context) {
      context.screens.replace("settings", {
        create() {
          return { type: "column", children: [{ type: "text", text: "Screen" }] };
        },
        onAction(action, nodeKey, value) {
          actions.push([action, nodeKey, value]);
        },
      });
    },
  });

  assert.equal(host.renderScreen("settings").type, "column");
  await host.runScreenAction("settings", "save", "name", "Ada");

  assert.deepEqual(actions, [["save", "name", "Ada"]]);

  await host.dispose();
});

test("test host storage works with CommandRateLimiter", async () => {
  const host = createTestHost();
  const limiter = new CommandRateLimiter(host.context.storage, {
    cooldownMs: 5_000,
    chatWindowMs: 60_000,
    chatLimit: 10,
  });
  const key = { command: "mute", account: 1, dialogId: -100, userId: 42 };

  assert.equal((await limiter.consume(key, 1_000)).ok, true);
  const limited = await limiter.consume(key, 2_000);
  assert.equal(limited.ok, false);
  assert.equal(limited.code, "E_COOLDOWN");

  await host.dispose();
});
