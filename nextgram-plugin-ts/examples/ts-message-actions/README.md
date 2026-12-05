# Message actions example

Demonstrates the message action links, deep links and topic fields added on top
of the v1 API.

## Commands

| Command | Action |
| --- | --- |
| `/actions` | Sends an Approve/Reject link row to the current chat |
| `/actions topic <id>` | Sends the same row into a forum topic |

Tapping a label dispatches a `message_action` event to this plugin. The handler
replies to the action message. If the row was sent with a topic id, the reply
goes to the same topic.

## Settings

The plugin settings screen has two deep-link buttons
(`https://t.me/telegram` and `tg://resolve?domain=telegram`) and a button that
sends a one-action row to the last chat that ran `/actions`.

## Permissions

- `messages.read` for the command text and the action event;
- `messages.send` for replies and demo rows;
- `messages.automation` because replies use `Origin.EVENT`.

The plugin has no background service. `/actions` is delivered only while the
NextGram process is alive.

## Build

```sh
pnpm install
pnpm --filter nextgram-example-ts-message-actions run build
pnpm --filter nextgram-example-ts-message-actions run pack
```

See `docs/plugins/message-actions.md` for the URL format, allowlist and the
Telegram account limitations.
