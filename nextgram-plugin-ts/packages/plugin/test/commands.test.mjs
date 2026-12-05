import test from "node:test";
import assert from "node:assert/strict";
import {
  CommandRateLimiter,
  checkCommandRight,
  commandFailure,
  commandSuccess,
  formatCommandResult,
  formatDuration,
  parseCommand,
  parseDuration,
  parseTargetArgument,
  resolveCommandTarget,
  sendCommandReply,
} from "../dist/index.js";

function memoryStorage() {
  const values = new Map();
  return {
    async get(key) {
      return values.has(key) ? structuredClone(values.get(key)) : null;
    },
    async set(key, value) {
      values.set(key, structuredClone(value));
    },
    async remove(key) {
      values.delete(key);
    },
    async has(key) {
      return values.has(key);
    },
    async keys() {
      return [...values.keys()];
    },
    async clear() {
      values.clear();
    },
  };
}

function permissions(overrides = {}) {
  return {
    canSend: true,
    canPost: true,
    canEdit: true,
    canDelete: true,
    canBan: false,
    canPin: false,
    canInvite: false,
    canPromote: false,
    canManageTopics: false,
    admin: false,
    creator: false,
    ...overrides,
  };
}

test("parseCommand accepts dot and slash prefixes", () => {
  assert.deepEqual(parseCommand("  .MuTe 5d @alice"), {
    prefix: ".",
    name: "mute",
    args: ["5d", "@alice"],
    raw: "MuTe 5d @alice",
  });
  assert.deepEqual(parseCommand("/pin 42"), {
    prefix: "/",
    name: "pin",
    args: ["42"],
    raw: "pin 42",
  });
  assert.deepEqual(parseCommand(".help@NextGramBot"), {
    prefix: ".",
    name: "help",
    args: [],
    raw: "help@NextGramBot",
  });
});

test("parseCommand rejects plain text and empty commands", () => {
  assert.equal(parseCommand("hello"), null);
  assert.equal(parseCommand(" . "), null);
  assert.equal(parseCommand(".bad-name"), null);
  assert.equal(parseCommand(null), null);
});

test("parseDuration converts supported units", () => {
  assert.deepEqual(parseDuration("30m"), { ok: true, value: 1_800_000 });
  assert.deepEqual(parseDuration("2h"), { ok: true, value: 7_200_000 });
  assert.deepEqual(parseDuration("5d"), { ok: true, value: 432_000_000 });
  assert.deepEqual(parseDuration("1w"), { ok: true, value: 604_800_000 });
  assert.deepEqual(parseDuration(" 2H "), { ok: true, value: 7_200_000 });
});

test("parseDuration enforces bounds and syntax", () => {
  assert.equal(parseDuration("5").ok, false);
  assert.equal(parseDuration("5x").ok, false);
  assert.equal(parseDuration("0m").ok, false);
  assert.equal(parseDuration("400d").ok, false);
  assert.equal(parseDuration(null).code, "E_DURATION");
  assert.equal(parseDuration("10s").ok, false);
  assert.deepEqual(parseDuration("10s", { minMs: 1_000 }), { ok: true, value: 10_000 });
});

test("formatDuration uses the largest exact unit", () => {
  assert.equal(formatDuration(300_000), "5m");
  assert.equal(formatDuration(86_400_000), "1d");
  assert.equal(formatDuration(604_800_000), "1w");
  assert.equal(formatDuration(1_500), "1500ms");
});

test("parseTargetArgument distinguishes ids and mentions", () => {
  assert.deepEqual(parseTargetArgument("12345"), { kind: "user", userId: 12345 });
  assert.deepEqual(parseTargetArgument("@Alice"), { kind: "mention", username: "alice" });
  assert.equal(parseTargetArgument("alice"), null);
  assert.equal(parseTargetArgument("-1"), null);
  assert.equal(parseTargetArgument("0"), null);
});

test("resolveCommandTarget prefers the reply target", async () => {
  const messages = {
    async getMessage(account, dialogId, messageId) {
      assert.equal(account, 1);
      assert.equal(dialogId, -100);
      assert.equal(messageId, 10);
      return { senderId: 77, senderName: "Bob" };
    },
  };
  const chats = {
    async getMembers() {
      assert.fail("member lookup must not run when a reply exists");
    },
  };
  const result = await resolveCommandTarget({
    account: 1,
    dialogId: -100,
    replyToMessageId: 10,
    explicitUserId: 88,
    mention: "alice",
    messages,
    chats,
  });
  assert.deepEqual(result, {
    ok: true,
    value: { userId: 77, displayName: "Bob", source: "reply" },
  });
});

test("resolveCommandTarget fails when the reply is missing", async () => {
  const result = await resolveCommandTarget({
    account: 1,
    dialogId: -100,
    replyToMessageId: 10,
    messages: { async getMessage() { return null; } },
  });
  assert.equal(result.ok, false);
  assert.equal(result.code, "E_TARGET");
});

test("resolveCommandTarget uses explicit ids before mentions", async () => {
  const result = await resolveCommandTarget({
    account: 1,
    dialogId: -100,
    explicitUserId: 88,
    mention: "alice",
    chats: {
      async getMembers() {
        assert.fail("member lookup must not run for an explicit id");
      },
    },
  });
  assert.equal(result.ok, true);
  assert.equal(result.value.userId, 88);
  assert.equal(result.value.source, "explicit");
});

test("resolveCommandTarget resolves mentions through members", async () => {
  const chats = {
    async getMembers(account, dialogId, limit, offset) {
      assert.equal(account, 1);
      assert.equal(dialogId, -100);
      assert.equal(limit, 200);
      assert.equal(offset, 0);
      return [
        { userId: 55, username: "Alice", displayName: "Alice" },
        { userId: 56, username: "carol", displayName: "Carol" },
      ];
    },
  };
  const result = await resolveCommandTarget({
    account: 1,
    dialogId: -100,
    mention: "@alice",
    chats,
  });
  assert.deepEqual(result, {
    ok: true,
    value: { userId: 55, displayName: "Alice", source: "mention" },
  });
});

test("resolveCommandTarget reports unknown mentions and missing lookups", async () => {
  const unknown = await resolveCommandTarget({
    account: 1,
    dialogId: -100,
    mention: "dave",
    chats: { async getMembers() { return []; } },
  });
  assert.equal(unknown.ok, false);
  assert.equal(unknown.code, "E_TARGET");
  assert.match(unknown.message, /@dave/);

  const unavailable = await resolveCommandTarget({
    account: 1,
    dialogId: -100,
    mention: "dave",
  });
  assert.equal(unavailable.ok, false);
  assert.equal(unavailable.code, "E_TARGET");

  const denied = await resolveCommandTarget({
    account: 1,
    dialogId: -100,
    mention: "dave",
    chats: {
      async getMembers() {
        throw new Error("E_PERMISSION: chats.members.read");
      },
    },
  });
  assert.equal(denied.ok, false);
  assert.equal(denied.code, "E_PERMISSION");
  assert.equal(denied.message, "chats.members.read");
});

test("resolveCommandTarget falls back to the command sender", async () => {
  const result = await resolveCommandTarget({
    account: 1,
    dialogId: -100,
    messageSenderId: 42,
  });
  assert.deepEqual(result, {
    ok: true,
    value: { userId: 42, displayName: "", source: "self" },
  });

  const none = await resolveCommandTarget({ account: 1, dialogId: -100 });
  assert.equal(none.ok, false);
  assert.equal(none.code, "E_TARGET");
});

test("checkCommandRight uses canBan, canPin and admin", () => {
  assert.equal(checkCommandRight(permissions(), "ban").code, "E_PERMISSION");
  assert.equal(checkCommandRight(permissions({ canBan: true }), "ban").ok, true);
  assert.equal(checkCommandRight(permissions({ admin: true }), "ban").ok, true);
  assert.equal(checkCommandRight(permissions(), "pin").code, "E_PERMISSION");
  assert.equal(checkCommandRight(permissions({ canPin: true }), "pin").ok, true);
  assert.equal(checkCommandRight(permissions(), "admin").code, "E_PERMISSION");
  assert.equal(checkCommandRight(null, "ban").code, "E_PERMISSION");
});

test("CommandRateLimiter enforces per-user cooldown", async () => {
  const limiter = new CommandRateLimiter(memoryStorage(), {
    cooldownMs: 5_000,
    chatWindowMs: 60_000,
    chatLimit: 10,
  });
  const key = { command: "mute", account: 1, dialogId: -100, userId: 42 };

  const first = await limiter.consume(key, 1_000);
  assert.equal(first.ok, true);

  const second = await limiter.consume(key, 2_000);
  assert.equal(second.ok, false);
  assert.equal(second.code, "E_COOLDOWN");
  assert.equal(second.retryAfterMs, 4_000);

  const later = await limiter.consume(key, 7_000);
  assert.equal(later.ok, true);
});

test("CommandRateLimiter enforces per-chat limits across users", async () => {
  const limiter = new CommandRateLimiter(memoryStorage(), {
    cooldownMs: 0,
    chatWindowMs: 60_000,
    chatLimit: 2,
  });

  assert.equal((await limiter.consume({ command: "help", account: 1, dialogId: -100, userId: 1 }, 1_000)).ok, true);
  assert.equal((await limiter.consume({ command: "help", account: 1, dialogId: -100, userId: 2 }, 2_000)).ok, true);

  const limited = await limiter.consume(
    { command: "help", account: 1, dialogId: -100, userId: 3 },
    3_000,
  );
  assert.equal(limited.ok, false);
  assert.equal(limited.code, "E_RATE_LIMITED");
  assert.equal(limited.retryAfterMs, 58_000);

  const otherChat = await limiter.consume(
    { command: "help", account: 1, dialogId: -200, userId: 3 },
    3_000,
  );
  assert.equal(otherChat.ok, true);
});

test("CommandRateLimiter reports storage failures", async () => {
  const storage = {
    async get() {
      throw new Error("disk full");
    },
    async set() {},
  };
  const limiter = new CommandRateLimiter(storage);
  const result = await limiter.consume({
    command: "mute",
    account: 1,
    dialogId: -100,
    userId: 42,
  });
  assert.equal(result.ok, false);
  assert.equal(result.code, "E_STORAGE");
  assert.match(result.message, /disk full/);
});

test("command results format and reply", async () => {
  assert.equal(formatCommandResult(commandSuccess(undefined)), "Done.");
  assert.equal(
    formatCommandResult(commandFailure("E_PERMISSION", "missing right")),
    "Error (E_PERMISSION): missing right",
  );

  const sent = [];
  const messages = {
    async sendText(request) {
      sent.push(request);
      return { messageId: 1 };
    },
  };
  await sendCommandReply(
    messages,
    { account: 1, dialogId: -100, replyToMessageId: 9 },
    commandFailure("E_TARGET", "no target"),
  );
  await sendCommandReply(
    messages,
    { account: 1, dialogId: -100, replyToMessageId: 0, origin: "PLUGIN_UI" },
    commandSuccess(undefined),
    "Muted Bob.",
  );

  assert.equal(sent[0].text, "Error (E_TARGET): no target");
  assert.equal(sent[0].replyToMessageId, 9);
  assert.equal(sent[0].origin, "EVENT");
  assert.equal(sent[1].text, "Muted Bob.");
  assert.equal("replyToMessageId" in sent[1], false);
  assert.equal(sent[1].origin, "PLUGIN_UI");
});
