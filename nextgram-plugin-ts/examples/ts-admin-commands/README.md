# Admin commands example

A chat command router built on `@nextgram/plugin`. It listens to
`message_received`, parses `.` and `/` commands, checks the signed-in account's
rights through `chats.permissions`, and executes the action through `chatAdmin`.

## Commands

| Command | Action | Required right |
| --- | --- | --- |
| `.mute <duration> [@user\|id]` | Mute the replied, mentioned or explicit member until the duration expires | `canBan` or `admin` |
| `.unmute [@user\|id]` | Remove a mute | `canBan` or `admin` |
| `.ban [@user\|id]` | Permanently ban the replied, mentioned or explicit member | `canBan` or `admin` |
| `.unban [@user\|id]` | Remove a ban | `canBan` or `admin` |
| `.pin` or `.pin <message id>` | Pin the replied message or a message id | `canPin` or `admin` |
| `.help` | Show the command list | none |

Durations accept `s`, `m`, `h`, `d` and `w`. The SDK accepts 30 seconds to 366
days. Examples: `.mute 30m`, `.mute 5d @alice`, `.mute 2h 123456789`.

Target precedence is reply, explicit numeric id, `@username` resolved through
`chats.getMembers`, then the sender. The example refuses to target the command
sender, so a destructive command needs a reply, a mention or an explicit id.

Every reply uses `Origin.EVENT` and therefore requires `messages.automation`.
Cooldowns and per-chat command limits are stored through `context.storage`.

## Permissions

The manifest declares:

- `messages.read` for the received message snapshot and reply lookup;
- `messages.send` and `messages.automation` for chat replies;
- `chats.read` for `chats.permissions`;
- `chats.members.read` for `@username` resolution;
- `chats.admin` for mute, ban and pin.

Grant `chats.admin` in the manager. The signed-in account must also hold the matching
admin right in the group. `messages.automation` is declared because replies use
`Origin.EVENT`; the host checks that grant on every event-origin send. The per-plugin
automation toggle gates rule execution, not `message_received` delivery, so this
example does not depend on a rule being enabled.

## Setup

```sh
pnpm install
pnpm --filter nextgram-example-ts-admin-commands run build
pnpm --filter nextgram-example-ts-admin-commands run pack
```

Install the resulting package, grant the permissions, enable the plugin and the
automation toggle, then send `.help` in a group where the account is an admin.

## Execution window

Commands run from `message_received`, which is delivered only while the Telegram
process is alive. If Android kills the process, the plugin receives no events and
does not execute commands; this example adds no foreground service, WorkManager
job or other background guarantee. A missed command is not replayed.

See `docs/plugins/automation.md` for the process-lifecycle limitation.
