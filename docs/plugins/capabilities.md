# Capabilities: messages, chats, admin, HTTP, media and notifications

The v1 API grows additively. Existing methods keep their signatures; new methods are
available in Java and, through the bridge, in TypeScript.

## 1. Permission matrix

| API | Permission |
| --- | --- |
| `Messages.getMessage/getMessages/searchMessages` | `messages.read` |
| `Messages.sendText/sendMedia/sendTyping/saveDraft` | `messages.send` |
| `Messages.editText/forwardMessages` | `messages.send` + `messages.modify` |
| `Messages.deleteMessages(FOR_ME)` | `messages.modify` |
| `Messages.deleteMessages(FOR_ALL)` on own message | `messages.modify` |
| `Messages.deleteMessages(FOR_ALL)` on another sender | `messages.modify` + `chats.admin` |
| `Messages.sendReaction` | `messages.react` |
| `Messages.markAsRead` | `telegram.actions` |
| `Chats.getDialog/getDialogs/permissions` | `chats.read` |
| `Chats.getMembers` | `chats.members.read` |
| `Chats.join/leave` | `chats.join` |
| `Chats.createGroup/createChannel` | `chats.create` |
| `ChatAdmin.*` | `chats.admin` |
| `Automation.*` | `messages.automation` plus each action's permission |
| `Events.*` | matching read permission |
| `Interceptors.outgoing` | `messages.send` |
| `Interceptors.notification` | `notifications.manage` |
| `Http.request` | `network` |
| `Files.list/read/stat/usage` | `files.read` |
| `Files.write/mkdir/delete` | `files.write` |
| `Clipboard.read` | `clipboard.read` |
| `Clipboard.write` | `clipboard.write` |
| `Location.lastKnown/requestCurrent` | `location` |
| `Contacts.list` | `contacts.read` |
| `WebSockets.connect` | `network` |
| `Media.pickFile/readAsset` | `media.read` |
| `Media.sendPhoto/sendDocument/sendVoice/sendSticker` | `media.write` + `messages.send` |
| `Notifications.list` | `notifications.read` |
| `Notifications.cancel/update` | `notifications.manage` |
| `ResourcesHost.apply` | `ui.resources`; strings also `ui.strings` |
| `AppearanceHost.setPhoneDisplay/resetPhoneDisplay` | `ui.appearance` |
| `Screens.replace/addSlot` | `ui.screens` plus the screen content permissions |
| `AndroidHost.overlay().show` / `ctx.overlays.show` | `ui.overlay` |
| `InternalHost` | `internal.access` and kind `java`/`hybrid` |

`messages.background` remains known for old packages but is inert. It never grants
automation. `ChatAdmin.pinMessage` is the only pin path; `Messages` does not expose a
second pin method.

Every mutating call rejects secret chats and protected surfaces. Pinning, deleting for
all and admin actions check the signed-in account's `ChatObject` rights before the
upstream call; the server remains authoritative.

## 2. Sending and editing

```java
SendTextRequest request = SendTextRequest.builder()
        .account(account)
        .dialogId(dialogId)
        .text("Hello")
        .replyToMessageId(0)
        .silent(false)
        .origin(Origin.PLUGIN_UI)
        .build();
context.messages().sendText(request);
```

`SendTextRequest` accepts 1–4,096 UTF-16 units. `SendMediaRequest` accepts a photo,
document, voice or sticker with a caption of 0–1,024 units. Entity offsets must be
inside the text and must not overlap. Violations return `E_INVALID_ARGUMENT`.

`Origin.EVENT` and `Origin.SCHEDULE` require `messages.automation`. Rate limits per
plugin and account: sends 20/min and 500/day; edits 30/min; deletes 60/min and
2,000/day; reactions 30/min; forwards 20/min.

`MessageSnapshot.replyToMessageId` carries Telegram's `reply_to_msg_id`; it is `0` for
a message that is not a reply. The TypeScript bridge emits the field only when it is
positive, and the TypeScript type marks it optional.

Pinning is an admin action:

```java
context.chatAdmin().pinMessage(account, dialogId, messageId, true);
```

## 3. Deleting

`DeleteRequest.mode` is `FOR_ME` or `FOR_ALL`. The host never silently changes the
mode. Deleting another user's message for everyone requires `messages.modify`,
`chats.admin` and a current admin right. A denial returns a clear error and changes
nothing.

`ChatAdmin.deleteMessagesForAll` and `Messages.deleteMessages(FOR_ALL)` share the
same rights check, confirmation and audit path.

## 4. Chats and members

```java
List<ChatMemberSnapshot> members =
        context.chats().getMembers(account, dialogId, 50, 0);
ChatPermissionsSnapshot rights =
        context.chats().permissions(account, dialogId);
```

Member lists are bounded and paginated. `join`/`leave` cover public groups and
channels. `createGroup` and `createChannel` require `chats.create`. The host never
bypasses a server restriction; a rejected request completes with `E_TELEGRAM` and the
Telegram error text and code.

`ChatPermissionsSnapshot` exposes `canSend`, `canPost`, `canEdit`, `canDelete`,
`canBan`, `canPin`, `canInvite`, `canPromote`, `canManageTopics`, `admin` and
`creator`. It describes the signed-in account, not the plugin. Command routers use
`canBan` for mute/ban/unban and `canPin` for pin; `admin` satisfies both. A null
snapshot means the chat is unavailable or not loaded, not that every right is granted.

`Chats.getMembers` returns only loaded participants. A `@username` resolver must treat
a missing entry as unresolved rather than as a network lookup, and it needs
`chats.members.read`.

## 5. Chat administration

`ChatAdmin` covers delete-for-all, ban, unban, kick, mute, unmute, promote, demote,
restrict, pin, unpin, title, description, photo, invite links, clear history, delete
chat and slow mode. Destructive actions require a one-time per-plugin confirmation when
automation is enabled; manual calls may show a host confirmation sheet. The manager can
revoke the confirmation.

`ChatAdmin` actions are audited with action, account, dialog id, target id, message ids
and result. Message text is never recorded.

The TypeScript command helpers build on the same calls. `ChatAdmin.muteMember` takes
`untilDate` in Unix seconds; the SDK duration parser returns milliseconds, so the
caller converts with `Math.floor((Date.now() + durationMs) / 1000)`. A command handler
that runs from `message_received` executes only while the Telegram process is alive;
there is no foreground service or WorkManager guarantee, and a missed command is not
replayed.

## 6. HTTP

`Http.request` accepts HTTPS only. Request bodies are capped at 1 MB, responses at 5 MB,
headers at 50 entries and 4 KB per value. Timeouts are 10 s connect, 30 s read, 60 s
total. Redirects default to on with a maximum of 5; every redirect is re-validated and
a redirect to a private address is rejected. Loopback, link-local, private, multicast
and unspecified addresses are rejected before the connection.

Each plugin has an isolated client with no cookies, no shared cache and no automatic
authorization headers. The per-plugin limit is 60 requests/min and 1,000/day. Failures
use `E_NETWORK_POLICY` (policy) or `E_RATE_LIMIT`.

## 7. Media

`Media.pickFile` opens the host picker; `Media.readAsset` reads a packaged asset from
`assets/` with traversal protection. Sending supports photo, document, voice and
sticker with caption, reply, silent and schedule options. Calls, payments and media
streaming are out of scope.

```java
context.media().sendPhoto(SendMediaRequest.builder()
        .account(account)
        .dialogId(dialogId)
        .kind(MediaKind.PHOTO)
        .source(MediaSource.asset("assets/photo.webp"))
        .caption("From a plugin")
        .build());
```

## 8. Notifications

`Notifications.list` returns bounded snapshots with account, dialog id, title, text,
channel id and timestamp. `cancel` and `update` require `notifications.manage`. The notification interceptor can
change title, text and channel id or cancel a per-chat notification; secret-chat
notifications are never delivered to plugins.

## 9. Floating overlays

`AndroidHost.overlay()` (`ctx.overlays` in TypeScript) shows a small declarative view above
the app content without replacing a screen or using `SYSTEM_ALERT_WINDOW`. It requires
`ui.overlay` (high risk, off by default, `minHost` mandatory). A plugin may show three
overlays; the host renders the tree, handles tap, long press and drag, persists the dragged
position and hides the layer on protected surfaces and while the app is backgrounded. A
runtime that loses the permission loses every live overlay immediately.

The declaration, gesture contract, position rules and examples are in
[overlay.md](overlay.md).

## 10. Errors

| Code | Meaning |
| --- | --- |
| `E_PERMISSION` | Permission missing, revoked, or internal access not granted |
| `E_INVALID_ARGUMENT` | Validation failed; no state changed |
| `E_RATE_LIMIT` | Per-plugin rate limit reached |
| `E_QUOTA` | Sandbox quota, file-count or directory-count limit reached |
| `E_TIMEOUT` | A single location fix did not arrive in time |
| `E_LIMIT` | WebSocket connection count or inbound message size limit |
| `E_TELEGRAM` | Telegram server rejected the operation; text and code are preserved |
| `E_NETWORK_POLICY` | URL, address, redirect or size violated the HTTP policy |
| `E_CONFIRMATION_REQUIRED` | Destructive action needs the one-time confirmation |
| `E_AUTOMATION_DISABLED` | Global automation switch is off |
| `E_UNSUPPORTED` | The host build lacks the capability |

## 11. Events

Events are read-only snapshots delivered on the plugin's serial background executor.
Every event carries the account id, except host-global resource and automation events
whose `account()` is `-1`. A plugin without the matching permission never receives the
event, even if it subscribed before the permission was revoked. Secret chats, protected
surfaces and disabled accounts never emit events, and nothing is delivered while the app
is locked.

| Event | Fields | Permission |
| --- | --- | --- |
| `MessageEvent` | account, `RECEIVED`/`SENT`/`EDITED`/`DELETED`, message snapshot | `messages.read` |
| `MessageReactionEvent` | account, dialog id, message id, reaction, sender id | `messages.read` |
| `MessagePinnedEvent` | account, dialog id, message id, pinned | `messages.read` |
| `MessageReadEvent` | account, dialog id, message ids | `messages.read` |
| `ChatOpenedEvent` | account, dialog snapshot | `chats.read` |
| `ChatClosedEvent` | account, dialog id | `chats.read` |
| `ChatTitleChangedEvent` | account, dialog id, title | `chats.read` |
| `ChatMemberEvent` | account, dialog id, user id, `JOINED`/`LEFT`/`BANNED` | `chats.members.read` |
| `ChatAdminChangedEvent` | account, dialog id, user id, admin rights | `chats.members.read` |
| `ResourceChangedEvent` | provider plugin id, resource kinds | `ui.resources` |
| `AutomationEvent` | rule id, status, error code | `messages.automation` |
| `NotificationEvent` | account, dialog id, bounded title and text | `notifications.read` |

Telegram re-sends some updates after a gap. Reaction, pinned, read, member and admin
events are deduplicated by the update sequence or a short reaction window. Member and
admin events carry ids and rights only; names, usernames and phone numbers are never
included. Notification content is bounded to 256 UTF-16 units for the title and 512 for
the text.

## 12. Files and device integrations

`context.files()` is a per-plugin sandbox under
`noBackupFilesDir/plugins/data/<id>/files`, with `files.read`/`files.write`, path
traversal and symlink rejection, atomic writes, a 20 MB quota, a 1 MB file cap, a
512-file and 256-directory bound, and bounded listings. `context.integrations()` adds clipboard text, last-known/single-shot
location, paged contacts and `wss://` WebSockets. Clipboard reads require a focused
window; location and contacts require the matching Android runtime permission; sockets
close on unload, background and `network` revocation. Limits, consent copy and error
codes are in [integrations.md](integrations.md).
