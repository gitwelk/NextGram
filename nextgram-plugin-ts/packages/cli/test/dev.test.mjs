import test from "node:test";
import assert from "node:assert/strict";
import {
  deviceInboxDirectory,
  devicePackagePath,
  pushCommands,
  reloadCommand,
} from "../dist/dev.js";

test("device inbox lives inside the debug app files directory", () => {
  assert.equal(
    deviceInboxDirectory(),
    "/sdcard/Android/data/app.nextgram.dev.beta/files/plugin-inbox",
  );
  assert.equal(
    devicePackagePath("dev.example.tools"),
    "/sdcard/Android/data/app.nextgram.dev.beta/files/plugin-inbox/dev.example.tools.ngp",
  );
});

test("push commands create the inbox and target the plugin package", () => {
  assert.deepEqual(pushCommands("/tmp/dev.example.tools.ngp", "dev.example.tools"), [
    ["shell", "mkdir", "-p", deviceInboxDirectory()],
    [
      "push",
      "/tmp/dev.example.tools.ngp",
      "/sdcard/Android/data/app.nextgram.dev.beta/files/plugin-inbox/dev.example.tools.ngp",
    ],
  ]);
});

test("reload uses an explicit exported dev receiver broadcast", () => {
  assert.deepEqual(reloadCommand("dev.example.tools"), [
    "shell",
    "am",
    "broadcast",
    "-a",
    "dev.nextgram.plugin.action.DEV_INBOX_INSTALL",
    "-n",
    "app.nextgram.dev.beta/dev.nextgram.plugin.host.PluginDevInboxReceiver",
    "--es",
    "plugin_id",
    "dev.example.tools",
  ]);
});

test("unsafe plugin ids cannot escape the inbox", () => {
  assert.throws(() => devicePackagePath("../escape"), /Invalid plugin id/);
  assert.throws(() => devicePackagePath("dev/example"), /Invalid plugin id/);
  assert.throws(() => devicePackagePath(""), /Invalid plugin id/);
  assert.throws(() => devicePackagePath("dev example"), /Invalid plugin id/);
});
