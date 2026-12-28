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
| `Messages.deleteMessages(FOR_ALL)` | `messages.modify` + `chats.admin` |
| `Messages.sendReaction` | `messages.react` |
| `Messages.markAsRead` | `telegram.actions` |
| `Users.getUser/getCurrentUser/getUsers/searchUsers/getUserBio` | `users.read` (`getCurrentUser` also accepts `accounts.list`) |
| `Chats.getDialog/getDialogs/searchDialogs/getDialogByUsername/permissions` | `chats.read` |
| `Chats.pinDialog/muteDialog/archiveDialog` | `telegram.actions` |
| `Chats.getMembers` | `chats.members.read` |
| `Chats.join/leave` | `chats.join` |
| `Chats.createGroup/createChannel` | `chats.create` |
| `ChatAdmin.*` | `chats.admin` |
| `Automation.*` | `messages.automation` plus each action's permission |
| `DeletedMessagesHost.*` | `messages.deleted` |
| `ProtectedContentHost.isProtected/isProtectedMessage/setUnlockEnabled/saveMedia/copyMessages` | `protected.content`, plus `messages.read`/`messages.send` for content and copying |
| `PluginUi.pickChat` | `chats.read` |
| `PluginUi.showInputDialog/showSingleChoiceDialog` | none |
| `Screens.openCustom` | `ui.custom_screens` |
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
| `WallpaperHost.applyFromUri/restore/setBlur/clear` | `ui.resources` + `media.read` for the picker |
| `FontHost.applyFromUri/restore/clear` | `ui.resources` + `media.read` for the picker |
| `AppearanceHost.setPhoneDisplay/resetPhoneDisplay` | `ui.appearance` |
| `Screens.replace/addSlot` | `ui.screens` plus the screen content permissions |
| `PrivacyHost.*` | `privacy.control` |
| `TransferSpeedHost.*` | `transfer.speed` |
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
plugin and account: sends 20/min and 500/day; deletes 60/min and 2,000/day. Edits,
forwards and reactions have no separate limiter; they still need the permissions above
and a live Telegram connection.

`MessageSnapshot.replyToMessageId` carries Telegram's `reply_to_msg_id`; it is `0` for
a message that is not a reply. The TypeScript bridge emits the field only when it is
positive, and the TypeScript type marks it optional.

Pinning is an admin action:

```java
context.chatAdmin().pinMessage(account, dialogId, messageId, true);
```

## 2.1 Privacy controls

`context.require(PrivacyHost.class)` requires `privacy.control`. It lets a plugin keep
the account invisible, hide typing and upload actions, suppress read receipts and story
views, or hold outgoing messages for up to 120 seconds.

```java
PrivacyHost privacy = context.require(PrivacyHost.class);
privacy.setPresenceMode(PrivacyHost.PRESENCE_INVISIBLE);
privacy.setHideTyping(true);
privacy.setHideReadReceipts(true);
privacy.setHideStoryViews(true);
privacy.setSendDelaySeconds(10);
privacy.goOfflineNow();
```

The host aggregates all loaded providers: a signal stays hidden while any provider
hides it, the strongest presence mode wins, and the largest send delay is used.
Invisible presence also suppresses typing and upload actions, because they would
otherwise reveal that the account is online. The host re-asserts the offline status
after outgoing messages and periodically while the mode stays active. The local client
still marks dialogs and stories as read; only the server-visible counters are suppressed. Presence and delay settings are process-local and reset when the plugin
is disabled. `updateTimerProc` honours the presence mode for every account.

## 2.2 Transfer speed boost

`context.require(TransferSpeedHost.class)` requires `transfer.speed`. It lets a plugin
enable download and upload speed boost independently with levels from `1` to `4` within
Telegram's native connection limits (`8` download and `8` upload connections).

```java
TransferSpeedHost speed = context.require(TransferSpeedHost.class);
speed.setDownloadBoostLevel(4);
speed.setDownloadBoostEnabled(true);
speed.setUploadBoostLevel(3);
speed.setUploadBoostEnabled(true);
```

The host aggregates active providers by keeping the highest enabled level for each
direction. It never lowers a user's existing Premium or server-configured parameters,
backs off upload buffer growth after a flood wait, and clears a provider's contribution
on unload or permission revocation.

## 3. Deleting

`DeleteRequest.mode` is `FOR_ME` or `FOR_ALL`. The host never silently changes the
mode. Any `FOR_ALL` delete requires `messages.modify`, `chats.admin` and a current admin
right, including deletes of the plugin's own message. A denial returns a clear error and
changes nothing.

`ChatAdmin.deleteMessagesForAll` and `Messages.deleteMessages(FOR_ALL)` share the same
rights check and audit path. The confirmation step is not reachable in this build: the
automation confirmation flag has no UI or production caller.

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
restrict, pin, unpin, title, description, photo, clear history, delete chat and slow
mode. `createInviteLink` and `revokeInviteLink` currently fail with `E_TELEGRAM`
(`exportChatInvite`/`editExportedChatInvite` are not wired); `getInviteLinks` returns the
currently exported link when one is cached. The documented one-time confirmation flow is
not reachable in this build: its guard and manager revoke path have no production UI,
and automation `DELETE_FOR_ALL` therefore fails with `E_CONFIRMATION_REQUIRED`.

`ChatAdmin` actions are audited with action, account, dialog id, target id, message ids
and result. Message text is never recorded.

Telegram supports per-member restrictions only in supergroups. `muteMember`,
`banMember`, `unmuteMember` and `unbanMember` called on a basic group upgrade it to a
supergroup first, the same way the stock client does, and then apply the rights to the
new chat.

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
sticker with caption, reply, silent and schedule options. Playback, recording, capture
and TTS are documented in [media.md](media.md). Calls and payments are out of scope.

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

`Notifications.list`, `cancel` and `update` are implemented, but the current host wires
an empty notification store: `list` returns no entries and `cancel`/`update` validate
and then do nothing. The working notification surface is the interceptor, which can
change title, text and channel id or cancel a per-chat notification. Notification
events and interceptor calls are gated by the event filters, but the interceptor chain
itself does not currently reject secret dialogs; treat notification content as readable
by plugins with `notifications.manage`.

## 9. Floating overlays

`AndroidHost.overlay()` (`ctx.overlays` in TypeScript) shows a small declarative view above
the app content without replacing a screen or using `SYSTEM_ALERT_WINDOW`. It requires
`ui.overlay` (high risk, off by default, `minHost` mandatory). A plugin may show three
overlays; the host renders the tree, handles tap, long press and drag, persists the dragged
position and hides the layer on protected surfaces and while the app is backgrounded. A
runtime that loses the permission loses every live overlay immediately.

The declaration, gesture contract, position rules and examples are in
[overlay.md](overlay.md).

## 9.1 Protected content

`ProtectedContentHost` is the explicit exception to the client-side saving and
forwarding block. It requires the critical `protected.content` permission, excludes
secret chats and scheduled or quick-reply messages, and only serves media the account
can already view.

- `isProtected` and `isProtectedMessage` report the chat or message restriction without
  touching content.
- `saveMedia` completes when the file is written to the gallery or Downloads and
  returns `SavedMedia` with the URI, name, MIME type, size and kind. A missing cache
  file is downloaded first with a bounded wait.
- `setUnlockEnabled` toggles the client-side saving, forwarding, copying and screenshot
  restrictions for the plugin while loaded; secret chats stay locked and unload or
  permission revocation restores the restrictions.
- `copyMessages` re-sends supported content as new messages without a forward header.
  This is a client-side copy, not a server forward: Telegram rights still apply and the
  server may reject the send.
- `PluginUi.pickChat` shows the host chat picker for destinations and requires
  `chats.read`.

The permission is never granted automatically. The install sheet shows the critical
risk and requires explicit confirmation; revocation disables the host immediately.

## 10. Errors

| Code | Meaning |
| --- | --- |
| `E_PERMISSION` | Permission missing, revoked, or internal access not granted |
| `E_INVALID_ARGUMENT` | Validation failed; no state changed |
| `E_RATE_LIMITED` | Message or automation rate limit reached |
| `E_RATE_LIMIT` | HTTP or WebSocket rate limit reached |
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
Every event carries the account id, except host-global events (`ResourceChangedEvent`,
`AutomationEvent`, `ThemeChangedEvent`, `AppLifecycleEvent`, `PluginStateEvent`) whose
`account()` is `-1`. A plugin without the matching permission never receives the event,
even if it subscribed before the permission was revoked. Secret chats, protected
surfaces and disabled accounts are filtered by the source-specific gates and by
`PluginEventGate`; `EventBus` itself does not check the app lock.

| Event | Fields | Permission |
| --- | --- | --- |
| `MessageEvent` | account, `RECEIVED`/`SENT`/`EDITED`/`DELETED`, message snapshot | `messages.read` |
| `MessageSendFailedEvent` | account, dialog id, error code, timestamp | `messages.read` |
| `MessageActionEvent` | account, dialog id, message id, plugin id, action id, data | `messages.read` |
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
| `AccountEvent` | account, `STARTED`/`STOPPED`, timestamp | `accounts.list` |
| `AppLifecycleEvent` | lifecycle type, timestamp | none |
| `PluginStateEvent` | plugin id, enabled, timestamp | none |
| `ThemeChangedEvent` | theme id, dark, timestamp | none |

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
