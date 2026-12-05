import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import vm from "node:vm";

import {
  PERMISSION_RISK,
  isDefaultGranted,
  mediaSource,
} from "../dist/index.js";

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
      if (method === "media.openPlayer") {
        return JSON.stringify({ id: "player-1" });
      }
      if (method === "media.recordStart") {
        return JSON.stringify({ id: "voice-1" });
      }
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

test("media permissions expose risk and defaults", () => {
  assert.equal(PERMISSION_RISK["media.playback"], "low");
  assert.equal(PERMISSION_RISK["media.record"], "high");
  assert.equal(PERMISSION_RISK["media.camera"], "high");
  assert.equal(PERMISSION_RISK["media.tts"], "low");
  assert.equal(isDefaultGranted("media.playback"), true);
  assert.equal(isDefaultGranted("media.record"), false);
  assert.equal(isDefaultGranted("media.camera"), false);
  assert.equal(isDefaultGranted("media.tts"), true);
});

test("mediaSource helpers keep the bridge shape", () => {
  assert.deepEqual(mediaSource.asset("assets/tone.wav"), {
    type: "asset",
    path: "assets/tone.wav",
  });
  const file = mediaSource.file("content://picked/1", "image/png", "picked.png");
  assert.equal(file.type, "file");
  assert.equal(file.contentUri, "content://picked/1");
  assert.equal(file.mimeType, "image/png");
  assert.equal(file.fileName, "picked.png");
});

test("prelude media player and recorder map to bridge methods", async () => {
  const calls = [];
  const context = loadPrelude(calls);

  const player = await context.media.openPlayer({
    source: { type: "asset", path: "assets/tone.wav" },
  });
  await player.play();
  await player.pause();
  await player.seek(1200);
  await player.setVolume(0.5);
  await player.release();

  const recording = await context.media.startVoiceRecording({ maxDurationMs: 3000 });
  await recording.stop();
  await recording.cancel();

  await context.media.capturePhoto({ maxBytes: 1024 });
  await context.media.speak({ text: "hello" });
  await context.media.stopSpeaking();
  await context.media.isSpeaking();

  const methods = calls.map(([method]) => method);
  assert.deepEqual(methods, [
    "media.openPlayer",
    "media.play",
    "media.pause",
    "media.seek",
    "media.setVolume",
    "media.release",
    "media.recordStart",
    "media.recordStop",
    "media.recordCancel",
    "media.capturePhoto",
    "media.speak",
    "media.stopSpeaking",
    "media.isSpeaking",
  ]);
  assert.equal(calls[0][1].source.path, "assets/tone.wav");
  assert.equal(calls[3][1].positionMs, 1200);
  assert.equal(calls[4][1].volume, 0.5);
});
