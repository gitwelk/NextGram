# Message actions, deep links and topics

This page covers Telegram-facing actions added on top of the v1 message
capabilities: action links that behave like inline buttons, the deep-link
allowlist, topic replies and the limits of a user account.

## 1. What Telegram user accounts can and cannot do

A signed-in user account cannot send Bot API `reply_markup` keyboards and cannot
receive `callback_query` events. Inline keyboards and bot callbacks belong to bot
accounts; a user message that contained one would be rejected or ignored by the
server.

NextGram therefore renders an equivalent in the message text:

- a row of short labels separated by ` · `;
- every label is a `TEXT_URL` entity pointing at a `nextgram://` URL;
- a tap is intercepted by the host before the browser path and dispatched as a
  plugin event;
- a long press keeps Telegram's normal link behaviour.

This is a host-rendered link row, not a Telegram keyboard. It has no per-button
styling, no callback acknowledgement, no loading state and no server-side button
storage. The `data` value is part of the URL and is visible to anyone who can
copy or inspect the message; it is not a secret channel.

## 2. Action link format

```text
nextgram://action/<pluginId>/<actionId>?data=<url-encoded value>
```

- `pluginId` and `actionId` match `[A-Za-z0-9][A-Za-z0-9._-]{0,127}`.
- The plugin id must equal the id of the plugin that sends or edits the message.
  A plugin cannot create an action link owned by another plugin.
- `data` is optional, at most 512 UTF-16 units, and is percent-encoded as UTF-8.
- The whole URL is capped at 2,048 characters.
- A row accepts 1 to 4 labels; each label is 1 to 64 characters without control
  characters.

The host validates every `nextgram://` entity before a send or edit. A malformed
link, a foreign plugin id, an extra query parameter or an unsupported scheme is
rejected with `E_INVALID_ARGUMENT`. On tap, a malformed or forged
`nextgram://` URL is consumed and ignored instead of being passed to the browser.

The message text is never placed in the event. The event carries only the
account, dialog id, message id, action id and the URL `data` value.

## 3. Java API

```java
List<MessageActionLink> actions = Arrays.asList(
        new MessageActionLink("approve", "Approve", "42"),
        new MessageActionLink("reject", "Reject", "42"));

SendTextRequest request = MessageActionLinks.appendRow(
                SendTextRequest.builder()
                        .account(account)
                        .dialogId(dialogId)
                        .origin(Origin.PLUGIN_UI),
                context.info().id(),
                actions)
        .build();
context.messages().sendText(request);
```

`MessageActionLinks.row(pluginId, actions)` returns the text and entities without
building a request. `MessageActionLinks.buildUrl` and `parse` are the canonical
encoder and parser.

Listen for the event through the Java event bus:

```java
context.events().subscribe(MessageActionEvent.class, event -> {
    // event.dialogId(), event.messageId(), event.actionId(), event.data()
});
```

The event is delivered only to the plugin named in the URL and only while that
plugin is loaded. It is not broadcast to other plugins.

## 4. TypeScript API

```ts
import { parseCommand, sendTextWithActions } from "@nextgram/plugin";

const messages = await context.messages();
await sendTextWithActions(
  messages,
  context.plugin.id,
  {
    account,
    dialogId,
    text: "Choose:",
    origin: "EVENT",
  },
  [
    { actionId: "approve", label: "Approve", data: "42" },
    { actionId: "reject", label: "Reject", data: "42" },
  ],
);
```

The helper appends the row on a new line, shifts the entity offsets and sends the
request through `messages.sendText`. It is exported from `@nextgram/plugin`
through `messages.ts`.

```ts
import { onMessageAction } from "@nextgram/plugin";

onMessageAction(context.events, async (event) => {
  const messages = await context.messages();
  await messages.sendText({
    account: event.account,
    dialogId: event.dialogId,
    text: `You chose ${event.actionId}`,
    replyToMessageId: event.messageId,
    origin: "EVENT",
  });
});
```

`actionLinkUrl`, `parseActionLink` and `actionRow` are exported for plugins that
build their own request or inspect a URL.

## 5. Deep links

`navigation.openLink(url)` is available on a plugin screen context in Java and as
`ctx.navigation.openLink(url)` in TypeScript. TypeScript also keeps `openUrl` as an
alias; the Java `Navigation` interface exposes only `openLink`.

Allowed targets:

- `tg://...`;
- `https://t.me/...`;
- `https://telegram.me/...`.

Everything else is rejected with `E_INVALID_ARGUMENT`: `file:`, `javascript:`,
`http:`, arbitrary schemes, a custom port, user info, a missing path and
malformed URLs. The host opens an allowed URL with `Intent.ACTION_VIEW` on the
main thread and pins the intent to the NextGram package first, so `tg://` and
`t.me` links are handled by Telegram rather than a browser. A generic intent and
then the in-app browser are fallbacks when no handler exists.

A plugin cannot open a deep link from an event handler that has no attached
screen; attach the call to a settings or screen action, as the example does.

## 6. Topics

`SendTextRequest` and `SendMediaRequest` accept `topicId`. `0` and `1` mean no
explicit topic (Telegram's general topic). A positive value must be the id of a
topic top message in the target forum; the host passes it as Telegram's
`reply_to_top_id` together with `forum_topic`. A reply inside a topic can set
both `topicId` and `replyToMessageId`.

```ts
await messages.sendText({
  account,
  dialogId,
  text: "Inside the topic",
  topicId: 123,
  replyToMessageId: 456,
  origin: "EVENT",
});
```

The topic message must be cached in the target dialog. A missing or non-topic
message id returns `E_INVALID_ARGUMENT`; the host never guesses a top message.

## 7. Scheduled sends, reactions, pins, replies and forwards

These paths already exist and are covered by the host checks:

- `scheduleDate` is passed to Telegram as Unix seconds and clamps at
  `Integer.MAX_VALUE`; `0` sends immediately, and past non-zero values are not
  normalized by the host. Scheduled sends obey the same permission and rate
  limits and appear in the scheduled folder.
- `sendReaction` requires `messages.react` and an active chat fragment.
- Pinning is `ChatAdmin.pinMessage` with `chats.admin` and the account's current
  `pinMessages` right; `Messages` does not expose a second pin path.
- `replyToMessageId` requires the target message to be cached and readable;
  secret chats and folders are rejected.
- Forwards require `messages.send` and `messages.modify`; the source and target
  dialogs must differ; the target topic argument is not part of `ForwardRequest`.
- `editText` and `deleteMessages` require `messages.modify`. Editing or deleting
  another sender's message additionally checks the signed-in account's current
  admin rights. `FOR_ALL` on a foreign message also requires `chats.admin`.

Telegram remains authoritative: a server rejection completes with `E_TELEGRAM`
and preserves the server text and code.

## 8. Example

`nextgram-plugin-ts/examples/ts-message-actions` posts an Approve/Reject row with
`/actions`, replies to the tapped action message, supports
`/actions topic <id>`, and exposes settings buttons for the two deep-link forms.
It declares `messages.read`, `messages.send` and `messages.automation`.

## 9. Limitations

- Action events are delivered only while the NextGram process is alive and the
  plugin is loaded; there is no background delivery or replay.
- A tap on an action link in a forwarded message still dispatches to the owning
  plugin with the forwarding chat's dialog id and message id.
- The row is text, so clients that strip text URLs or show link previews may
  render it differently. It is not a bot inline keyboard.
- `data` must not contain secrets, tokens or personal data that the reader of the
  message must not see.
