import test from "node:test";
import assert from "node:assert/strict";
import {
  ACTION_LINK_MAX_ACTIONS,
  actionLinkUrl,
  actionRow,
  onMessageAction,
  parseActionLink,
  sendTextWithActions,
} from "../dist/index.js";

const PLUGIN = "dev.nextgram.example.actions";

test("action links use the nextgram scheme and survive a round trip", () => {
  const url = actionLinkUrl(PLUGIN, "approve", "order 42 & more");
  assert.equal(
    url,
    "nextgram://action/dev.nextgram.example.actions/approve?data=order%2042%20%26%20more",
  );
  assert.deepEqual(parseActionLink(url), {
    pluginId: PLUGIN,
    actionId: "approve",
    data: "order 42 & more",
  });
});

test("action links reject forged and malformed urls", () => {
  assert.equal(parseActionLink("javascript:alert(1)"), null);
  assert.equal(parseActionLink("file:///data/local/tmp/x"), null);
  assert.equal(parseActionLink("https://t.me/example"), null);
  assert.equal(parseActionLink("nextgram://action/ot her/approve"), null);
  assert.equal(parseActionLink("nextgram://action/one/two/three"), null);
  assert.equal(parseActionLink("nextgram://action/../approve"), null);
  assert.equal(parseActionLink("nextgram://action/valid/approve?other=1"), null);
  assert.equal(parseActionLink("nextgram://action/valid/approve?data=%ZZ"), null);
  assert.throws(() =>
    actionLinkUrl(PLUGIN, "approve", "a".repeat(513)),
  );
});

test("action rows expose one tappable label per link", () => {
  const row = actionRow(PLUGIN, [
    { actionId: "approve", label: "Approve" },
    { actionId: "reject", label: "Reject", data: "42" },
  ]);
  assert.equal(row.text, "Approve \u00b7 Reject");
  assert.equal(row.entities.length, 2);
  assert.deepEqual(row.entities[0], {
    type: "TEXT_URL",
    offset: 0,
    length: 7,
    url: actionLinkUrl(PLUGIN, "approve"),
  });
  assert.equal(row.entities[1].offset, 10);
  assert.equal(row.entities[1].length, 6);
});

test("action rows enforce limits", () => {
  assert.throws(() =>
    actionRow(PLUGIN, Array.from({ length: ACTION_LINK_MAX_ACTIONS + 1 }, (_, index) => ({
      actionId: `action${index}`,
      label: `Action ${index}`,
    }))),
  );
  assert.throws(() => actionRow(PLUGIN, [{ actionId: "a", label: "" }]));
  assert.throws(() =>
    actionRow(PLUGIN, [{ actionId: "a", label: "a".repeat(65) }]),
  );
});

test("sendTextWithActions appends a row and shifts entities", async () => {
  let sent;
  const messages = {
    async sendText(request) {
      sent = request;
      return {
        account: request.account,
        dialogId: request.dialogId,
        messageId: 1,
        date: 1,
        senderId: 1,
        senderName: "me",
        outgoing: true,
        kind: "TEXT",
        text: request.text,
        caption: null,
        entities: request.entities,
        secret: false,
      };
    },
  };
  await sendTextWithActions(
    messages,
    PLUGIN,
    {
      account: 0,
      dialogId: 42,
      text: "Pick",
      origin: "PLUGIN_UI",
      topicId: 7,
    },
    [{ actionId: "approve", label: "Approve" }],
  );
  assert.equal(sent.text, "Pick\nApprove");
  assert.equal(sent.topicId, 7);
  assert.equal(sent.entities.length, 1);
  assert.equal(sent.entities[0].offset, 5);
  assert.equal(sent.entities[0].length, 7);
});

test("onMessageAction subscribes to the host event", () => {
  let subscribed;
  const unsubscribe = () => {};
  const events = {
    on(type, listener) {
      subscribed = { type, listener };
      return unsubscribe;
    },
  };
  const result = onMessageAction(events, () => {});
  assert.equal(result, unsubscribe);
  assert.equal(subscribed.type, "message_action");
});
