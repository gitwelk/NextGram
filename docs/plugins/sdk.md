# SDK and Extension Points

The public SDK is the only supported way for a plugin to touch NextGram. It is
versioned, typed and deliberately smaller than the app's internal API. If a feature is
not in the SDK, a plugin cannot use it; adding a new capability is a deliberate API
change, not a reflection trick.

## 0. Implementation status

This document describes the shipped v1 API. The maximum-capability slice is present in
the tree:

- lifecycle callbacks, plugin info, host info, storage, scheduler, logger, permissions,
  declarative settings, message actions, chat toolbar actions and services;
- `accounts()`, `users()`, `chats()` (including search, username lookup, pin/mute/archive and
  enriched `DialogSnapshot`) and `messages()` with read, send, edit, delete, forward,
  reaction, typing and draft methods;
- `ui()` including `showInputDialog` and `showSingleChoiceDialog`;
- discovery constants: `ErrorCodes`, `HostIcons`, `ResourceIcons` and `ResourceStrings`;
- `chatAdmin()`, `automation()`, `http()`, `media()` and `notifications()`;
- `files()` for the plugin sandbox and `integrations()` for clipboard, location,
  contacts and WebSocket;
- `require(AppearanceHost.class)`, `require(PrivacyHost.class)`,
  `require(ResourcesHost.class)`, `require(WallpaperHost.class)`,
  `require(FontHost.class)`, `require(DeletedMessagesHost.class)`,
  `require(ProtectedContentHost.class)`, `require(AndroidHost.class)` and, for trusted
  kinds only, `require(InternalHost.class)`;
- declarative UI trees, Canvas, screens, slots and the expanded screen catalogue;
- outgoing message and notification interceptors;
- the TypeScript SDK (`@nextgram/plugin`), CLI (`@nextgram/cli`) and QuickJS bridge.

The source of truth for the actual surface is `nextgram-plugin-sdk/`,
`nextgram-plugin-sdk-android/`, `nextgram-plugin-sdk-internal/`, `nextgram-plugin-ts/`
and `TMessagesProj/src/main/java/dev/nextgram/plugin/`.

See [capabilities.md](capabilities.md), [resources.md](resources.md),
[automation.md](automation.md), [declarative-ui.md](declarative-ui.md),
[typescript.md](typescript.md) and [internal-api.md](internal-api.md) for the new
surfaces. The stable `formatVersion` and `api` stay `1`.

## 1. Artifact and packages

| Artifact | Contents | Status |
| --- | --- | --- |
| `dev.nextgram:plugin-sdk-v1` | Core contracts, data snapshots, permissions, settings spec | Available as `nextgram-plugin-sdk` |
| `dev.nextgram:plugin-sdk-v1-android` | Android host, screen/slot contracts, view creation | Available as `nextgram-plugin-sdk-android` |
| `dev.nextgram:plugin-sdk-v1-internal` | Unstable typed facade for trusted Java and hybrid packages | Available as `nextgram-plugin-sdk-internal` |
| `dev.nextgram:plugin-sdk-v1-test` | Fake host, JUnit fixtures (`dev.nextgram.plugin.v1.testing.*`) | Available as `nextgram-plugin-sdk-test` |
| `@nextgram/plugin` | TypeScript types, catalogs and helpers for script plugins | Available in `nextgram-plugin-ts/packages/plugin` |
| `@nextgram/cli` | TypeScript scaffold, doctor, inspect, keygen, build and `.ngp` packaging | Available in `nextgram-plugin-ts/packages/cli` |

The repository modules today are `nextgram-plugin-sdk`,
`nextgram-plugin-sdk-android`, `nextgram-plugin-sdk-internal` and
`nextgram-plugin-sdk-test`. The TypeScript packages live in
`nextgram-plugin-ts/packages`. Run `tools/export-sdk.sh` to export standalone JARs,
contracts, schema and `LLMS.md` for building outside this repository (`NGP_SDK_DIR`).

Packages:

```text
dev.nextgram.plugin.v1              core, platform-neutral
dev.nextgram.plugin.v1.events       event types
dev.nextgram.plugin.v1.services     service types
dev.nextgram.plugin.v1.ui           declarative settings and actions
dev.nextgram.plugin.v1.android      Android views, screens and slots
dev.nextgram.plugin.v1.test         test host (planned)
```

The SDK modules are `compileOnly` for plugins. The host provides the classes at runtime.
A plugin must not bundle `dev.nextgram.plugin.v1.*` classes.

Plugin builds use `compileSdk 36`, `minSdk 23`, Java 17 source and core library
desugaring, matching the host. The Gradle plugin configures D8 with `--min-api 23`.
Plugin authors must test on API 23; the SDK does not guarantee APIs that are missing
from the oldest supported Android version.

The Java SDK is the only Java-facing artifact. The host provides these classes at
runtime. TypeScript plugins use `@nextgram/plugin` and the bridge instead; see
[typescript.md](typescript.md).

## 2. Entry point

```java
package dev.example.hello;

import dev.nextgram.plugin.v1.AbstractNextGramPlugin;
import dev.nextgram.plugin.v1.PluginContext;

public final class HelloPlugin extends AbstractNextGramPlugin {
    @Override
    public void onLoad(PluginContext context) {
        // register contributions
    }
}
```

Rules:

- public class;
- public no-arg constructor;
- implements `NextGramPlugin` or extends `AbstractNextGramPlugin`;
- referenced by `entrypoints.android` in the manifest;
- no static initialization that does heavy work or touches Android UI;
- no Android `Application`, `Activity`, `Service`, `BroadcastReceiver` or
  `ContentProvider` subclasses.

## 3. Lifecycle

```java
public interface NextGramPlugin {
    void onLoad(PluginContext context);
    void onStart();
    void onStop();
    void onUnload();
    void onAccountStart(int account);
    void onAccountStop(int account);
    void onAppEvent(AppEvent event);
    void onPermissionRevoked(String permission);
}
```

Optional callbacks have no-op implementations in `AbstractNextGramPlugin`. Extend it
instead of implementing every method:

```java
public abstract class AbstractNextGramPlugin implements NextGramPlugin {
    @Override public void onStart() {}
    @Override public void onStop() {}
    @Override public void onUnload() {}
    // ...
}
```

The SDK avoids interface default methods because plugins compile to a separate DEX.
On API 23 the platform cannot dispatch a default method inherited from the host
class loader, so default methods would fail at runtime.

| Callback | Thread | When |
| --- | --- | --- |
| `onLoad` | boot loader thread or install caller | Once per process, after verification and class loading |
| `onStart` | main | App foreground, account state ready |
| `onStop` | main | App background |
| `onUnload` | caller of disable, uninstall or reload | Best effort |
| `onAccountStart` | main | A Telegram account becomes active |
| `onAccountStop` | main | A Telegram account becomes inactive |
| `onAppEvent` | main | Coarse app lifecycle events |
| `onPermissionRevoked` | main | The user revoked a permission; stop using the API |

`onLoad` has a 1 s budget; the whole external-plugin startup pass has a 1.5 s budget,
after which the remaining plugins load in a deferred second pass instead of being
dropped. A script `onLoad` that exceeds its budget is a fatal failure and disables the
plugin; ordinary callbacks also have a 1 s deadline and count toward the three-strike
budget. Outgoing and notification interceptors have a 50 ms budget. Java callbacks
cannot be preempted, and slow screen creation over 100 ms is logged only.

## 4. Context

```java
public interface PluginContext {
    PluginInfo info();
    HostInfo host();

    PluginStorage storage();
    PluginScheduler scheduler();
    PluginLogger logger();
    PluginUi ui();

    PluginPermissions permissions();
    Contributions contributions();
    Events events();
    Interceptors interceptors();
    Services services();

    Accounts accounts();
    Chats chats();
    Messages messages();
    ChatAdmin chatAdmin();
    Automation automation();
    Http http();
    Media media();
    Notifications notifications();
    Files files();
    Integrations integrations();

    <T extends PlatformHost> T require(Class<T> type);
}
```

`accounts()`, `chats()` and `messages()` expose both reads and the mutating methods
documented in [capabilities.md](capabilities.md). `Files` and `Integrations` are
described in [integrations.md](integrations.md). `require(...)` supports
`AppearanceHost`, `AndroidHost`, `ResourcesHost`, `WallpaperHost`, `FontHost` and, for
trusted kinds, `InternalHost`; any other platform host throws
`UnsupportedOperationException`.

`PluginContext` is valid until `onUnload`. Do not store it in static fields of the
plugin beyond the plugin's own lifetime; the host may create a new context after a
reload or restart.

## 5. Data snapshots

Plugins never receive `TLRPC.*`, `MessageObject`, `TLObject`, `BaseFragment`,
`ChatActivity` or any other upstream class. The host maps data to immutable snapshots.
This keeps the public API stable when Telegram changes its internals.

Current snapshots: `AccountSnapshot`, `DialogSnapshot` and `MessageSnapshot`.
`UserSnapshot` exists as a type but is not produced by the host. Media and user
snapshots are design targets.

```java
public interface MessageSnapshot {
    int account();
    long dialogId();
    int messageId();
    long date();
    long senderId();
    String senderName();         // nullable, resolved display name
    boolean outgoing();
    MessageKind kind();          // TEXT, PHOTO, VIDEO, FILE, VOICE, STICKER, ...
    String text();               // nullable; requires messages.read
    String caption();            // nullable
    List<MessageEntity> entities();
    boolean secret();            // always false for third-party plugins
    long replyToMessageId();     // 0 when the message is not a reply
}
```

`replyToMessageId` is mapped from Telegram's `reply_to_msg_id`. The bridge omits the
JSON field when it is `0` and the TypeScript type keeps it optional, so existing
snapshot consumers remain compatible.

Account and dialog snapshots follow the same defensive-copy rule. Media and user
snapshots are targets. A plugin cannot mutate Telegram state through a snapshot.

Snapshots do not contain phone numbers, access hashes, auth keys, raw file paths or
secret chat data unless the relevant permission explicitly allows the field.

## 6. Permissions

Permissions are declared in the manifest and granted by the user at install or update.
They gate host API calls. They are not a sandbox for DEX code; see
[security.md](security.md).

```java
public interface PluginPermissions {
    boolean isGranted(String permission);
    void require(String permission) throws PermissionDeniedException;
    Set<String> granted();
}
```

Names are stable strings exposed as constants in `Permissions`.

### 6.1 Permission catalogue

| Permission | Risk | Grants |
| --- | --- | --- |
| `ui.settings` | low | Add a settings entry/screen and the settings header/footer slots |
| `ui.appearance` | low | Blur strength, avatar shape, profile phone masking, theme apply/reset and custom colors through `AppearanceHost` |
| `ui.chat` | medium | Chat toolbar, message actions and the chat header/composer slots |
| `ui.chatlist` | medium | Chat list actions, decorations and the chat list header/footer slots |
| `ui.profile` | medium | Profile actions and the profile header slot |
| `ui.drawer` | low | Reserved; this tree has no classic drawer |
| `ui.composer` | medium | Reserved; attachment/composer actions are not wired |
| `ui.screens` | high | Replace catalogued screens, including `CHAT_LIST`, `CHAT`, `SETTINGS`, `PROFILE` and `MAIN_NAVIGATION` |
| `ui.overlay` | high | Show floating overlay views through `AndroidHost.overlay()` |
| `ui.custom_screens` | low | Open a plugin-owned full-screen view with `AndroidHost.openScreen` |
| `ui.resources` | high | Override fonts, sounds, wallpapers, icons, haptics, motion and chrome |
| `ui.strings` | high | Override allowlisted UI strings |
| `messages.read` | high | Read message text, entities and metadata |
| `messages.send` | high | Send text and media, typing state and drafts |
| `messages.modify` | high | Edit, delete and forward messages |
| `messages.background` | critical | Known but inert; it does not grant automation |
| `messages.react` | medium | Send reactions |
| `messages.automation` | critical | Register automation rules |
| `messages.deleted` | high | Keep deleted messages and media in a local vault and show them in chats |
| `protected.content` | critical | Save media and copy messages from chats that restrict saving and forwarding |
| `chats.read` | medium | Read dialog and chat metadata |
| `chats.members.read` | high | Read chat member lists |
| `chats.create` | high | Create groups and channels |
| `chats.join` | medium | Join and leave chats |
| `chats.admin` | critical | Perform chat-admin actions |
| `internal.access` | critical | Use the unstable internal facade in Java and hybrid packages |
| `users.read` | medium | Read user profiles and `PROFILE`/`CONTACTS` screens |
| `contacts.read` | high | Read the contact list |
| `media.read` | high | Read media metadata, pick files and download media |
| `media.write` | high | Save or share media |
| `media.playback` | low | Play audio and video |
| `media.record` | high | Record voice |
| `media.camera` | high | Capture photos and video |
| `media.tts` | low | Use text-to-speech |
| `notifications.read` | high | Read notification content |
| `notifications.manage` | medium | Modify or cancel notifications |
| `accounts.list` | low | List Telegram accounts |
| `accounts.switch` | medium | Switch the active account |
| `telegram.actions` | high | Mark read, mute, archive, pin and similar actions |
| `privacy.control` | high | Presence, typing, read receipts, story views and outgoing send delay through `PrivacyHost` |
| `transfer.speed` | high | Download and upload speed boost controls through `TransferSpeedHost` |
| `network` | medium | Use the host HTTP and WebSocket APIs |
| `clipboard.read` | high | Read the clipboard through the host API |
| `clipboard.write` | low | Write to the clipboard through the host API |
| `location` | high | Request location through the host API |
| `files.read` | low | Read the plugin sandbox |
| `files.write` | high | Write the plugin sandbox |
| `background` | medium | Run scheduled work while the app process is alive |

Blocked for third-party plugins in v1:

- `secret_chats`
- `passcode`
- `payments`
- `calls`

These names are not grantable. A package that requests them is rejected. System
plugins may use internal APIs for these areas.

`ui.resources`, `ui.strings`, `ui.overlay`, `messages.react`, `messages.automation`,
`messages.deleted`, `protected.content`,
`chats.members.read`, `chats.create`, `chats.join`, `chats.admin`, `internal.access`,
`media.playback`, `media.record`, `media.camera`, `media.tts`, `privacy.control`,
`clipboard.read`, `clipboard.write`, `location`, `files.read` and `files.write` also
require a `minHost` range in the manifest.

### 6.2 Grant defaults

- The global **plugin permission mode** selects defaults on the install screen. **Ask**
  selects none, **Auto** selects low and medium risk, and **Turbo** selects everything up
  to high risk. All selected permissions stay visible.
- Critical permissions are off by default in every mode. `ui.screens` and `ui.overlay`
  are high risk and stay off in **Ask** and **Auto**.
- `messages.background` is shown as a known critical permission but has no effect in this
  build; it never grants automation.
- The kernel-owned **Allow screen replacement plugins** switch defaults on and can
  disable all screen overlays without uninstalling plugins.
- A plugin update that adds permissions requires a new consent. Declining cancels the
  update.
- The user can revoke permissions later in the plugin details screen. The plugin remains
  installed; API calls fail with `PermissionDeniedException`, and the plugin receives
  `onPermissionRevoked`.

### 6.3 API enforcement

Each access object checks the permission before returning data or performing an action.
The check is implemented in the host, not in the plugin.

```java
MessageSnapshot getMessage(int account, long dialogId, int messageId); // messages.read
```

The host logs permission denials with the plugin ID and the API method. Repeated
denials are shown in the plugin details. Enforcement covers contributions, events,
interceptors, appearance apply/reset, screens and slots, messages, chats, chat admin,
automation, HTTP, WebSockets, files, clipboard, location, contacts, media and
notifications. Reading `AppearanceHost.themeColor` and `customColor` is currently not
gated. Do not treat the permission catalogue as a complete sandbox.

## 7. Accounts

Status: read-only delivered. Account switching is not exposed yet.

```java
public interface Accounts {
    List<AccountSnapshot> list();   // accounts.list
    int current();                  // accounts.list
}
```

- Only activated accounts are returned.
- `current()` returns the selected activated account, otherwise the first activated
  account, otherwise `-1`.
- Every data call carries an account id.
- There is no implicit "current account" in the API.
- Background work must specify its account.
- Account switching requires a user action and is not exposed yet.

## 8. Chats and messages

Chats and messages expose reads, sends, edits, deletes, forwarding, reactions and
Telegram actions. `DialogSnapshot` and `MessageSnapshot` are shared by the read API,
message actions and events. The full capability matrix is in
[capabilities.md](capabilities.md).

### 8.1 Read

```java
public interface Chats {
    DialogSnapshot getDialog(int account, long dialogId);              // chats.read
    List<DialogSnapshot> getDialogs(int account, int limit);           // chats.read, max 100
    List<ChatMemberSnapshot> getMembers(int account, long dialogId, int limit, int offset);
    ChatPermissionsSnapshot permissions(int account, long dialogId);
}

public interface Messages {
    MessageSnapshot getMessage(int account, long dialogId, int messageId); // messages.read
    List<MessageSnapshot> getMessages(int account, long dialogId, int limit, int offset);
    List<MessageSnapshot> searchMessages(int account, long dialogId, String query, int limit);
}
```

- Reads are in-memory only. They do not trigger a network history load.
- Search is a bounded, case-insensitive substring search over loaded text and
  captions, not a server-side search.
- Limits and offsets are clamped. Zero returns an empty result.
- Send and delete calls are rate-limited; reads are not.
- Secret chats are filtered out before the API boundary. A plugin cannot request them
  by id, search them, or receive their events.

### 8.2 Send, edit, delete

```java
public interface Messages {
    CompletableFuture<MessageSnapshot> sendText(SendTextRequest request);        // messages.send
    CompletableFuture<MessageSnapshot> sendMedia(SendMediaRequest request);      // messages.send
    CompletableFuture<MessageSnapshot> editText(EditTextRequest request);        // messages.send + messages.modify
    CompletableFuture<Void> deleteMessages(DeleteRequest request);               // messages.modify
    CompletableFuture<List<MessageSnapshot>> forwardMessages(ForwardRequest request);
    CompletableFuture<Void> sendReaction(ReactionRequest request);               // messages.react
    CompletableFuture<Void> markAsRead(int account, long dialogId);              // telegram.actions
    CompletableFuture<Void> sendTyping(int account, long dialogId);              // messages.send
    CompletableFuture<Void> saveDraft(int account, long dialogId, String text);  // messages.send
}
```

`SendTextRequest`:

```java
SendTextRequest.builder()
    .account(0)
    .dialogId(dialogId)
    .text("Hello")
    .replyToMessageId(messageId)   // optional
    .silent(true)                  // optional
    .build();
```

Rules:

- A send initiated by a plugin UI click is user-initiated and runs normally.
- A send whose `Origin` is `EVENT` or `SCHEDULE` requires `messages.automation`. The
  `messages.background` permission does not gate anything in this build.
- The host enforces rate limits: 20 sends/minute and 500/day, and 60 deletes/minute and
  2,000/day per plugin. Edit, forward and reaction have no separate limiter.
- The host records an audit entry for every plugin-initiated mutating call.
- The host rejects sends to secret chats, channels where the account cannot post, and
  messages that violate Telegram limits.
- `deleteMessages(FOR_ALL)` always requires `chats.admin`, including on the plugin's own
  message.

### 8.3 Telegram actions

`markAsRead` lives on `Messages` and requires `telegram.actions`. Mute, archive,
unmute and unarchive are not exposed in v1. Dangerous actions such as leaving a chat,
deleting a chat or transferring ownership are not exposed. Account privacy is only
reachable through `privacy.control`, which covers presence, typing and upload
visibility, read receipts, story views and an outgoing send delay.

### 8.4 Deleted message vault

`messages.deleted` unlocks `require(DeletedMessagesHost.class)`. The host keeps deleted
messages in a plugin-scoped SQLite vault with media files in the plugin data directory,
shows retained messages in the chat with the configured style and prunes the vault.

```java
DeletedMessagesHost vault = context.require(DeletedMessagesHost.class);

vault.configure(GhostConfig.builder()
        .enabled(true)
        .opacityPercent(45)
        .icon(GhostIcon.CROSS)
        .retentionDays(30)
        .maxBytes(256L * 1024L * 1024L)
        .build());

GhostStats stats = vault.stats();
List<GhostMessage> saved = vault.list(account, 0, 0, 50);
vault.delete(account, dialogId, messageId);
vault.clear();
```

- Capture happens when a message is deleted while the vault is enabled. The host stores
  the text, caption, sender, date, dialog, kind and the media file when Telegram already
  has a local copy. Media that was never downloaded cannot be recovered.
- Retained messages are re-inserted into the chat as semi-transparent ghost bubbles with
  the configured marker icon. They are not editable and never reach Telegram.
- `GhostConfig` clamps opacity to 5–100, retention to 0–3650 days and size to
  0–2 GiB. Zero retention means no time limit; zero size means no byte limit.
- `list` and `search` return at most 100 entries per call. `delete` and `clear` are
  asynchronous and run on the plugin executor.
- Secret chats, scheduled messages and quick replies are excluded. The vault is stored
  under `plugins/data/<plugin-id>/` and is removed with plugin data on uninstall.
- Revoking `messages.deleted` unregisters the vault immediately and hides retained
  messages until the permission is granted again.

### 8.5 Protected content

`protected.content` unlocks `require(ProtectedContentHost.class)`. It is the explicit
escape hatch for chats that restrict saving and forwarding. The host still excludes
secret chats and only touches messages the signed-in account can already view. The
permission is critical and stays off in every install mode until the user confirms it.

```java
ProtectedContentHost protectedContent = context.require(ProtectedContentHost.class);

boolean restricted = protectedContent.isProtected(account, dialogId);
boolean messageRestricted =
        protectedContent.isProtectedMessage(account, dialogId, messageId);

protectedContent.saveMedia(account, dialogId, messageId)
        .thenAccept(saved -> logger().info("saved " + saved.uri()));

protectedContent.copyMessages(CopyRequest.builder()
        .account(account)
        .fromDialogId(dialogId)
        .toDialogId(destinationDialogId)
        .messageIds(new int[]{messageId})
        .build());

protectedContent.setUnlockEnabled(true);
```

- `setUnlockEnabled` removes the client-side saving, forwarding, copying and screenshot
  restrictions and attaches them to the plugin lifecycle; unloading the plugin,
  disabling it or revoking `protected.content` restores them. Secret chats and folders
  stay locked.
- `saveMedia` downloads the full media when it is not cached, writes it to the gallery
  or Downloads and resolves with `SavedMedia` (`uri`, `fileName`, `mimeType`, `size`,
  `kind`). It supports photos, videos, GIFs, stickers, voice notes, audio and documents.
- `copyMessages` re-sends text and media as new messages without a forward header. It
  supports text, photos, videos, GIFs, stickers, voice notes, audio, documents,
  locations and venues. Polls, contacts, paid media, service messages and other
  non-copyable types fail with `E_INVALID_ARGUMENT`.
- The destination server can still reject a send. The host does not bypass Telegram
  account or chat rights; it only omits the client-side saving and forwarding block.
- `messages.read` and `messages.send` are also required for reading content and
  re-sending it. Secret chats, scheduled messages and quick replies are excluded.
- `PluginUi.pickChat(account, title)` opens a host chat picker and resolves with the
  chosen dialog id, or `0` when the user cancels. It requires `chats.read`.

### 8.6 Contacts, media and notifications

```java
public interface Contacts {
    int MAX_PAGE_SIZE = 100;
    int MAX_OFFSET = 10_000;

    CompletableFuture<ContactsPage> list(int offset, int limit); // contacts.read
}
```

- Media metadata is carried by `MessageSnapshot.kind()` and `caption()`; `Media` owns
  playback, recording, capture, the picker and TTS. See [media.md](media.md).
- `Notifications` exposes `list`, `cancel` and `update`, but the current host wires an
  empty notification store, so `list` returns no entries and `cancel`/`update` are
  no-ops. The notification interceptor is the working notification surface.
- Secret chat contacts and media are filtered out like messages.

## 9. Events

```java
public interface Events {
    <T extends Event> Subscription subscribe(Class<T> type, EventListener<T> listener);
    <T extends Event> Subscription subscribe(
        Class<T> type, EventPriority priority, EventListener<T> listener);
}

public interface EventListener<T> {
    void onEvent(T event);
}

public interface Subscription extends AutoCloseable {
    @Override void close();
}
```

Events are read-only. They run on the plugin's serial background executor, so a slow
listener does not block the UI or another plugin. Use `PluginScheduler.runOnMain` for UI.
Subscriptions are removed automatically on unload. Events that carry message content
require the matching read permission; without it, the event is not delivered.

Current emission:

| Event | Status |
| --- | --- |
| `AppLifecycleEvent` | `START`, `RESUME`, `PAUSE`, `STOP` emitted; `onStart`/`onStop` are paired |
| `AccountEvent` | emitted on account activation and logout |
| `ChatOpenedEvent` | emitted when a non-secret chat becomes fully visible |
| `ChatClosedEvent` | emitted when a non-secret chat fragment is destroyed |
| `ThemeChangedEvent` | emitted after an appearance apply or reset; duplicates are suppressed |
| `PluginStateEvent` | emitted on enable, disable and uninstall |
| `MessageEvent` | emitted for normal received, sent, edited and deleted messages; secret, scheduled, quick-reply and welcome messages are excluded; received/deleted events are deduplicated |
| `MessageSendFailedEvent` | emitted when a send fails; `errorCode` may be `0` when upstream has no `TL_error` |
| `MessageReactionEvent` | emitted after a reaction update; one event per recent reactor, or one aggregate event when Telegram sends no reactor list; repeated updates are deduplicated briefly |
| `MessagePinnedEvent` | emitted for each message id in a pin or unpin update; replays at the same update sequence are suppressed |
| `MessageReadEvent` | emitted for chat read and read-receipt updates; `messageIds` carries the read messages or the read ceiling when Telegram sends only `max_id` |
| `ChatTitleChangedEvent` | emitted when a non-secret group or channel title changes |
| `ChatMemberEvent` | emitted for `JOINED`, `LEFT` and `BANNED` participant changes; only user ids are included |
| `ChatAdminChangedEvent` | emitted when admin rights change; carries the new rights snapshot, not names or phone numbers |
| `ResourceChangedEvent` | emitted after a resource apply or reset with the provider plugin id and changed kinds |
| `AutomationEvent` | emitted to the owning plugin on rule add, enable, disable, remove and rule runs |
| `NotificationEvent` | emitted after the notification interceptor chain with bounded title and text; never for a secret chat |

Target events:

| Event | Fields |
| --- | --- |
| `AppLifecycleEvent` | `START`, `RESUME`, `PAUSE`, `STOP` |
| `AccountEvent` | account, `STARTED`, `STOPPED` |
| `ChatOpenedEvent` | account, dialog snapshot |
| `ChatClosedEvent` | account, dialog id |
| `ChatTitleChangedEvent` | account, dialog id, title |
| `ChatMemberEvent` | account, dialog id, user id, `JOINED`/`LEFT`/`BANNED` |
| `ChatAdminChangedEvent` | account, dialog id, user id, admin rights |
| `MessageEvent` | account, `RECEIVED`, `SENT`, `EDITED`, `DELETED`, message snapshot |
| `MessageSendFailedEvent` | account, dialog id, error code |
| `MessageReactionEvent` | account, dialog id, message id, reaction, sender id |
| `MessagePinnedEvent` | account, dialog id, message id, pinned |
| `MessageReadEvent` | account, dialog id, message ids |
| `ResourceChangedEvent` | provider plugin id, resource kinds |
| `AutomationEvent` | rule id, status, error code |
| `NotificationEvent` | account, dialog id, bounded title and text |
| `ThemeChangedEvent` | theme id, dark/light |
| `PluginStateEvent` | plugin id, enabled/disabled (plugin manager only) |

Delivery order is priority (`HIGH`, `NORMAL`, `LOW`), then registration order. An
exception in a listener is logged and does not stop other listeners.

Events are not a firehose of every Telegram update. Adding a new event is an API
change with a privacy review. Plugins that need raw update streams cannot get them in
v1; this is deliberate for account safety and API stability.

## 10. Interceptors

Interceptors change an operation. They run synchronously on the operation thread and
must return within 50 ms.

Status: the outgoing text interceptor is wired through `SendMessagesHelper`; only plain
text messages are covered. The notification interceptor is wired through
`NotificationsController` for per-chat notifications. Secret chats are excluded from
both paths.

```java
public interface Interceptors {
    Registration addOutgoingMessageInterceptor(OutgoingMessageInterceptor interceptor);
    Registration addNotificationInterceptor(NotificationInterceptor interceptor);
}

public interface NotificationInterceptor {
    void intercept(NotificationContext context);
}

public interface NotificationContext {
    int account();
    long dialogId();
    String title();
    String text();
    String channelId();
    void setTitle(String title);
    void setText(String text);
    void setChannelId(String channelId);
    void cancel();
    boolean isCancelled();
}

public interface OutgoingMessageInterceptor {
    void intercept(OutgoingMessageContext context);
}

public interface OutgoingMessageContext {
    int account();
    long dialogId();
    String text();
    List<MessageEntity> entities();
    void setText(String text);
    void setEntities(List<MessageEntity> entities);
    void cancel();
    boolean isCancelled();
}
```

Rules:

- `messages.send` is required to modify or cancel an outgoing message;
  `notifications.manage` is required to modify or cancel a notification.
- Interceptors run in priority order; each sees the previous interceptor's changes.
- The 50 ms per-interceptor and 150 ms total budgets are measured, not preemptive. A
  slow chain leaves the operation unmodified and records a timeout.
- Cancelling stops the send and shows the host's normal "message not sent" state.
- Secret chats never reach an interceptor.
- A plugin cannot send a new message from an interceptor; it can only modify or cancel
  the message the user is already sending.
- Interceptors are audited and can be disabled by the user in the plugin details.

## 11. Contributions

Contributions are declarative. The host owns rendering, theming, accessibility and
layout.

```java
public interface Contributions {
    Registration addSettingsEntry(SettingsEntry entry);
    Registration addMessageAction(MessageAction action);
    Registration addChatToolbarAction(ChatToolbarAction action);
    Registration addMessageMenuProvider(MessageMenuProvider provider);

    // phase 2, experimental
    Registration addChatListAction(ChatListAction action);
    Registration addProfileAction(ProfileAction action);
    Registration addDrawerItem(DrawerItem item);
    Registration addComposerAction(ComposerAction action);
    Registration addMessageDecorator(MessageDecorator decorator);
    Registration addDialogDecorator(DialogDecorator decorator);
}
```

Current contributions are `SettingsEntry`, `MessageAction`, `ChatToolbarAction` and
`MessageMenuProvider`. Every item marked phase 2 is absent from the SDK and from the
host.

### 11.0 Message menu

`MessageMenuProvider` replaces the stock message context menu for non-secret chats.
The host keeps rendering, theming, blur, positioning and accessibility; the plugin
returns a declarative layout:

```java
context.contributions().addMessageMenuProvider(menu -> MessageMenuSpec.builder()
    .primary(MessageMenuAction.FORWARD)
    .primary(MessageMenuAction.PIN)
    .primary(MessageMenuAction.SELECT)
    .secondary(MessageMenuAction.REPLY)
    .secondary(MessageMenuAction.DELETE)
    .secondary(MessageMenuAction.COPY)
    .secondary(MessageMenuAction.EDIT)
    .showReactions(true)
    .blurBackground(true)
    .build()
);
```

Supported actions are `REPLY`, `COPY`, `EDIT`, `DELETE`, `FORWARD`, `PIN`, `UNPIN`,
`SELECT`, `SHARE`, `SAVE_TO_GALLERY` and `SAVE_TO_DOWNLOADS`. An action whose stock
option is unavailable for the selected message is hidden. `PIN` falls back to `UNPIN`
when the message is already pinned. `MessageMenuSpec.isEmpty()` or a `null` provider
result keeps the stock menu. `blurBackground` enables the full-screen blur behind the
menu; when false, the stock dim is used. The provider runs synchronously while the menu
opens and must return quickly.

### 11.1 Common descriptors

```java
LocalizedText.of("Translate")
LocalizedText.key("translate.title", "Translate")
IconRef.host("msg_info")
IconRef.asset("assets/translate.webp")
```

- `LocalizedText` resolves from `i18n/<locale>.json`, then `i18n/default.json`, then
  the explicit fallback. The file is a flat JSON object of string keys to strings, up
  to 128 KB.
- Declarative string values use the same maps with the `@key` marker: `@title`
  resolves, `@@name` renders a literal `@name`, and a missing key renders its own text
  without the marker. Resolution happens on every tree build; a locale or
  layout-direction change re-renders screens, slots and overlays without a restart.
- `IconRef.host` uses a host icon name. The set is documented and stable.
- `IconRef.asset` must be a PNG or WebP under `assets/`. Use the plugin's own catalog
  icon so the same artwork appears in the plugin manager and in the settings entry.
- `Registration.close()` removes the contribution immediately.
- IDs are stable within a plugin. Duplicate IDs are rejected.

### 11.2 Settings

```java
context.contributions().addSettingsEntry(
    SettingsEntry.builder("general")
        .title(LocalizedText.of("Hello settings"))
        .subtitle(LocalizedText.of("Greeting options"))
        .icon(IconRef.asset("assets/icon.png"))
        .screen(HelloSettings::new)
        .build()
);
```

The host lists the entry in the NextGram settings screen under the plugin settings
section. A tap opens the declarative screen in a host-owned settings activity, so the
plugin needs no activity or view of its own.

An entry can run an action instead of opening a declarative screen:

```java
SettingsEntry.builder("open-manager")
    .title(LocalizedText.of("Plugins"))
    .action(context -> context.ui().showToast("Plugin manager"))
    .build()
```

A settings screen is declarative. Extend `AbstractSettingsScreen` to skip the
optional `onChanged` callback:

```java
import dev.nextgram.plugin.v1.ui.AbstractSettingsScreen;
import dev.nextgram.plugin.v1.ui.SettingsContext;
import dev.nextgram.plugin.v1.ui.SettingsSpec;

public final class HelloSettings extends AbstractSettingsScreen {
    @Override
    public CharSequence title() {
        return "Hello";
    }

    @Override
    public SettingsSpec build(SettingsContext context) {
        return SettingsSpec.builder()
            .section("general", "General")
            .switchRow("enabled", "Enabled", true)
            .textRow("name", "Your name", "World", false)
            .selectorRow("language", "Language", "English", List.of("English", "Русский"))
            .sliderRow("scale", "Scale", 1, 50, 100)
            .buttonRow("preview", "Preview", ctx -> ctx.ui().showToast("Hello"))
            .infoRow("Changes apply immediately.")
            .build();
    }

    @Override
    public void onChanged(String key) {
        // optional side effects
    }
}
```

Supported rows in v1:

- section header;
- switch;
- text input (opens a host input dialog);
- number input;
- single-choice selector (opens a host bottom sheet);
- integer slider with a minimum, maximum and default value;
- button (with optional subtitle and icon);
- nested settings screen (with optional subtitle, icon and trailing chevron);
- declarative preview block (`previewRow`) rendered with active theme tokens, `assets/...`, `icon://...` and live refresh on slider/switch changes;
- info text;
- divider;
- custom row via `AndroidHost` if the screen is opened as a full plugin screen, not in
  the declarative list.

The host stores values in the plugin's `PluginPreferences`, keyed by the row key. A
plugin can read the same key through `PluginStorage`. This keeps the settings API small
and gives the host control over validation, theming and localization.

Interactive rows accept an optional final `IconRef`. Use `IconRef.host("msg_palette")`
for a built-in icon or `IconRef.asset("assets/icons/compact.png")` for a bitmap shipped
in the plugin. A transparent PNG or WebP works well: the host sizes the icon to 24 dp
and tints it to match the active theme.

Use `screenRow` to open another declarative settings screen. It uses the same
preferences as the parent, so keep the original preference keys when moving rows.

```java
return SettingsSpec.builder()
    .screenRow("appearance", "Appearance", () -> new AbstractSettingsScreen() {
        @Override
        public CharSequence title() {
            return "Appearance";
        }

        @Override
        public SettingsSpec build(SettingsContext context) {
            return SettingsSpec.builder()
                .switchRow("compact", "Compact mode", false, IconRef.asset("assets/icons/compact.png"))
                .build();
        }
    }, IconRef.host("msg_palette"))
    .build();
```

Custom screens use the Android host:

```java
public final class AdvancedScreen implements PluginScreen {
    @Override
    public View onCreateView(ScreenContext context) {
        LinearLayout layout = new LinearLayout(context.context());
        return layout;
    }
}
```

`context.require(AndroidHost.class).openScreen(new AdvancedScreen())` opens it and
requires `ui.custom_screens`. The host owns the activity, fragment, toolbar, insets,
lifecycle and back handling. The plugin returns only the content view. It must not
assume that its view survives a configuration change; state must be saved in plugin
storage or the view's saved state. See [screens.md](screens.md) for the full contract.

### 11.3 Appearance

The appearance permission is declared as `ui.appearance`. Blur values are integers
from 1 to 100, where 50 is the default look, values below 50 weaken the blur and values
above 50 strengthen it.

```java
int strength = context.storage().global().getInt("blur_strength", 50);
context.require(AppearanceHost.class).setBlurStrength(strength);
```

`AppearanceHost` exposes `blurStrength()`, `setBlurStrength(int)` and
`resetBlurStrength()`. Existing screens keep the blur they were built with; new screens
use the new value, and the main panels refresh after the next app restart. Disabling or
uninstalling the plugin restores the default.

#### Main navigation bar

With `ui.appearance`, a plugin can resize and reposition the built-in bottom bar
on the main screen and choose between Liquid Glass and Material Design 3.

```java
AppearanceHost host = context.require(AppearanceHost.class);
host.setMainNavigation(new MainNavigationStyle(
        MainNavigationStyle.WIDTH_FULL, 80, MainNavigationStyle.Placement.DOCKED, true,
        MainNavigationStyle.VisualStyle.MATERIAL_3, MainNavigationStyle.DEFAULT_FLOATING_MARGIN_DP));
```

```ts
await context.appearance.setMainNavigation({
  widthDp: -1,
  heightDp: 80,
  placement: "docked",
  dragSelectedTab: true,
  visualStyle: "material3",
});
```

- `widthDp` is the horizontal width. Use `-1` for the full safe width, `0` for
  automatic sizing, or an integer from 200 to 4096 dp. The host caps the requested
  width at the available space. Automatic sizing follows the tabs in floating mode
  with floating Liquid Glass and fills the safe width in the other configurations.
- `heightDp` is an integer from 48 to 120 dp, with a default of 56 dp. It
  excludes the floating margins and the system navigation inset.
- `placement` defaults to `"floating"`. In `"docked"` mode, the bar sits flush
  with the bottom and its background extends behind the system navigation area.
- `visualStyle` is `"liquidGlass"` by default. Use `"material3"` for a solid
  surface with a compact indicator behind the active tab icon.
- `floatingMarginDp` is an integer from 0 to 24 dp, with a default of 8 dp.
  It applies in floating mode.
- `dragSelectedTab` defaults to `false`. When enabled, hold the active tab and
  drag its selection pill horizontally. Releasing over another tab opens it.
  Long-press menus remain available on inactive tabs.

`mainNavigation()` returns the effective style. Each call to `setMainNavigation`
replaces the full style. Omitted TypeScript fields use the defaults. The last plugin
to set the style owns it. `resetMainNavigation()`, unloading the owner, or revoking
its appearance permission restores the default. Plugins can store preferences in
plugin storage and reapply them after startup.

#### Avatar shape and phone masking

Avatar shape is global. Corner tokens use `AVATAR_SHAPE_CIRCLE`, `AVATAR_SHAPE_SQUIRCLE`,
`AVATAR_SHAPE_ROUNDED`, `AVATAR_SHAPE_SQUARE`, `AVATAR_SHAPE_EXTRA_SMALL`,
`AVATAR_SHAPE_SMALL`, `AVATAR_SHAPE_MEDIUM`, `AVATAR_SHAPE_LARGE` and
`AVATAR_SHAPE_EXTRA_LARGE`. Asymmetric and expressive shapes use
`AVATAR_SHAPE_ARCH`, `AVATAR_SHAPE_LEAF`, `AVATAR_SHAPE_DIAMOND`,
`AVATAR_SHAPE_PENTAGON`, `AVATAR_SHAPE_HEXAGON`, `AVATAR_SHAPE_FLOWER`,
`AVATAR_SHAPE_COOKIE`, `AVATAR_SHAPE_CLOVER` and `AVATAR_SHAPE_BURST`.
The TypeScript SDK exposes the same values as `AvatarShape`:

```java
AppearanceHost host = context.require(AppearanceHost.class);
host.setAvatarShape(AppearanceHost.AVATAR_SHAPE_SQUIRCLE);
int current = host.avatarShape();
host.resetAvatarShape();
```

```ts
const shape = await context.appearance.avatarShape();
await context.appearance.setAvatarShape(AvatarShape.Flower);
```

`avatarShape()` returns the effective shape, including a shape set by another plugin.
Only one plugin owns the shape at a time; the last writer wins and reset affects only
that writer.

Profile phone masking is display-only and never changes the account number:

```java
AppearanceHost host = context.require(AppearanceHost.class);
host.setPhoneDisplay(
        AppearanceHost.PHONE_DISPLAY_BLUR,
        AppearanceHost.PHONE_SCOPE_OWN,
        "+1 555 0100"
);
int mode = host.phoneDisplayMode();
int scope = host.phoneDisplayScope();
String replacement = host.phoneDisplayReplacement();
host.resetPhoneDisplay();
```

Modes are `PHONE_DISPLAY_REPLACE`, `PHONE_DISPLAY_BLUR`, `PHONE_DISPLAY_HIDE` and
`PHONE_DISPLAY_SPOILER`. `PHONE_DISPLAY_BLUR` applies a strong blur that leaves the
number unreadable; `PHONE_DISPLAY_SPOILER` hides the number behind an animated spoiler
that reveals on tap.
Scopes are `PHONE_SCOPE_OWN`, `PHONE_SCOPE_OTHERS` and `PHONE_SCOPE_ALL`. Replacement
text is trimmed to `MAX_PHONE_REPLACEMENT_LENGTH`. Masking covers the phone rows on the
own profile and other user profiles. Only one plugin owns the mask at a time; the last
writer wins and reset affects only that writer. Disabling, uninstalling, revoking or
entering safe mode restores the real number.

A code plugin can apply a complete theme, a semantic palette or a mix of both through
`AppearanceHost`:

```java
AppearanceHost host = context.require(AppearanceHost.class);

host.applyTheme(
    AppearanceTheme.builder(AppearanceTheme.Base.DARK)
        .color(AppearancePalette.WINDOW_BACKGROUND, 0xFF141218)
        .color(AppearancePalette.TEXT_PRIMARY, 0xFFE6E0E9)
        .color(AppearancePalette.ACCENT, 0xFFD0BCFF)
        .rawColor("windowBackgroundWhite", 0xFF141218)
        .customColor("surfaceRaised", 0xFF1B1E24)
        .build()
);

int accent = host.themeColor(AppearancePalette.ACCENT, 0xFFD0BCFF);
int surface = host.customColor("surfaceRaised", 0xFF1B1E24);
host.resetTheme();
```

`applyTheme` requires `ui.appearance`, is marshalled onto the main thread and returns a
`CompletableFuture<Void>` that completes exceptionally on failure. Semantic tokens are
validated by the builder; raw upstream keys are merged after semantic colors and
override them; unknown raw keys are dropped with a warning. Custom colors are scoped to
the plugin and are never written to upstream theme keys. Limits are 256 entries per map
and 128-character keys. See [themes.md](themes.md) for the token set, raw-key rules,
apply/reset semantics, persistence and safe mode.

The legacy palette API is a compatibility wrapper over the same runtime:

```java
host.applyPalette(
    AppearancePalette.builder(AppearancePalette.Base.DARK)
        .color(AppearancePalette.WINDOW_BACKGROUND, 0xFF141218)
        .color(AppearancePalette.TEXT_PRIMARY, 0xFFE6E0E9)
        .color(AppearancePalette.ACCENT, 0xFFD0BCFF)
        .build()
);

host.resetPalette();
boolean active = host.hasPalette();
```

`resetPalette()` reverts to the theme that was active before the palette;
`hasPalette()` reports whether this plugin's palette is currently applied. There is no
theme plugin kind: a code plugin with `ui.appearance` is the only theme provider.

### 11.4 Message actions

```java
context.contributions().addMessageAction(
    MessageAction.builder("translate")
        .title(LocalizedText.of("Translate"))
        .icon(IconRef.host("msg_info"))
        .permission(Permissions.MESSAGES_READ)
        .visible(context -> context.message().text() != null)
        .handler((context, message) -> {
            context.ui().showDialog(
                DialogSpec.builder()
                    .title("Translation")
                    .message("...")
                    .positive("Copy", () -> context.ui().copyToClipboard("..."))
                    .build()
            );
        })
        .build()
);
```

- Actions appear in the existing "More" menu, not as new top-level buttons.
- `visible` runs when the menu is built. It must be fast and must not throw.
- The handler runs on the main thread and must return quickly. Use the scheduler for
  network work.
- An action that opens a screen uses `AndroidHost.openScreen`.
- A plugin cannot reorder or remove core actions.

### 11.5 Chat toolbar actions

```java
context.contributions().addChatToolbarAction(
    ChatToolbarAction.builder("stats")
        .title(LocalizedText.of("Chat stats"))
        .icon(IconRef.host("stats"))
        .permission(Permissions.CHATS_READ)
        .handler((context, dialog) -> { /* open screen */ })
        .build()
);
```

They appear in the chat overflow menu in v1. A pinned toolbar slot is a later feature;
it needs a conflict policy when several plugins want the same slot.

### 11.6 Phase 2 contributions

- `ChatListAction` and `DialogDecorator` add long-press actions and badges/subtitles.
- `ProfileAction` adds overflow actions on profiles.
- `DrawerItem` adds an entry to the main drawer; this tree has no classic drawer, so the
  item is reserved until an upstream drawer exists.
- `ComposerAction` adds an item to the attachment panel.
- `MessageDecorator` adds a badge, footer text or accent; the host draws it, so plugin
  code never runs during scroll or draw.

These are in the design but not in the first implementation. Their APIs will be
finalized against real use cases before shipping.

## 12. Services

Status: the registry is implemented and can store and select providers. No host service
keys, default providers or UI for provider selection exist yet. `TranslationService`,
`TranslationRequest` and `TranslationResult` are types only; the host does not consume
them.

```java
public interface Services {
    <T> Registration register(ServiceKey<T> key, T provider);
    <T> T get(ServiceKey<T> key); // active provider or default
    <T> List<T> all(ServiceKey<T> key);
    <T> void select(ServiceKey<T> key, String providerId); // user action
}
```

Planned public service key (no host provider is registered yet):

| Key | Interface | Default |
| --- | --- | --- |
| `core.translation` | `TranslationService` | Host's translation pipeline |

```java
public interface TranslationService {
    CompletableFuture<TranslationResult> translate(TranslationRequest request);
}
```

Rules:

- A service key is defined by the SDK, not by a plugin.
- The host and built-in plugins register defaults.
- Only one provider is active per key. If several are installed, the user picks one in
  plugin settings.
- A failing provider falls back to the default and is marked unhealthy.
- Plugin-to-plugin interfaces are not public in v1 because separate class loaders would
  create incompatible types. Plugin communication uses host-defined services only.

## 13. Storage

```java
public interface PluginStorage {
    PluginPreferences global();
    PluginPreferences account(int account);
    File filesDir();
    File cacheDir();
    File accountFilesDir(int account);
}

public interface PluginPreferences {
    boolean getBoolean(String key, boolean fallback);
    int getInt(String key, int fallback);
    long getLong(String key, long fallback);
    String getString(String key, String fallback);
    Set<String> getStringSet(String key, Set<String> fallback);
    void put(String key, Object value);
    void remove(String key);
    void clear();
    Map<String, ?> getAll();
    void apply();
    void commit();
}
```

- Storage is private to the plugin and namespaced by the host.
- Global and per-account values are separate.
- `commit()` is synchronous and must not be called on the main thread for large writes.
- Files live under the app's no-backup directory. They are not included in Android
  auto-backup. Data export and import are not implemented yet; uninstall can keep the
  plugin data on the device.
- A future `SecretStorage` will use the Android Keystore. In v1, plugins that store API
  keys must warn the user that the preference file is private but not encrypted.

## 14. Scheduling and logging

```java
public interface PluginScheduler {
    void runOnMain(Runnable task);
    void runOnBackground(Runnable task);
    Cancellable schedule(Runnable task, long delayMs);
    Cancellable schedulePeriodic(Runnable task, long initialDelayMs, long periodMs);
    void cancelAll();
}
```

- Each plugin has a serial background executor.
- Periodic tasks have a 15-minute minimum period and run only while the app process is
  alive in v1.
- Tasks are cancelled on disable/unload.
- A task that throws is logged; it does not kill the executor.
- A task queue is bounded; overflow is logged and rejected.

```java
public interface PluginLogger {
    void debug(String message, Object... args);
    void info(String message, Object... args);
    void warn(String message, Object... args);
    void error(String message, Throwable error);
}
```

Logs use the tag `ngp/<plugin-id>`. The host keeps a ring buffer per plugin, visible in
the plugin details screen. Logs are never uploaded automatically. The user can export
them when reporting a bug. Plugins must not log message contents, phone numbers or
tokens.

## 15. Platform-neutral UI

```java
public interface PluginUi {
    void showToast(CharSequence text);
    void showBulletin(CharSequence text);
    void showDialog(DialogSpec spec);
    CompletableFuture<Boolean> showConfirm(DialogSpec spec);
    void copyToClipboard(CharSequence text); // clipboard.write
}
```

This covers small interactions that do not need a custom view. Anything larger uses
`AndroidHost.openScreen` on Android. UI calls must run on the main thread. The host
applies the current theme and accessibility rules.

Status: toast, bulletin, dialog, confirm and clipboard are implemented. Custom screens
are available through `AndroidHost.openScreen`; appearance through `AppearanceHost`.
`require(...)` supports both hosts.

## 16. UI host (Android)

Status: delivered. The full contract is in [screens.md](screens.md); this section is the
summary.

```java
public interface AndroidHost extends PlatformHost {
    Screens screens();
    OverlayHost overlay();
    Context themedContext();
    void openScreen(PluginScreen screen);
}

public interface Screens {
    Registration replace(ScreenKey key, PluginScreenFactory factory);
    Registration replace(ScreenKey key, DeclarativeScreen screen);
    Registration addSlot(SlotKey key, SlotContribution contribution);
    Registration addSlot(SlotKey key, DeclarativeSlot slot);
    boolean isReplaced(ScreenKey key);
}
```

- `themedContext()` returns a context with the current Telegram theme, density and
  layout direction. It is valid only while the app is in the foreground; do not cache
  it across screens.
- `screens().replace` requires `ui.screens` and accepts the 14 catalogued keys. This
  build wires seams for `CHAT_LIST`, `CHAT`, `SETTINGS`, `PROFILE` and
  `MAIN_NAVIGATION`; the remaining keys register but resolve to stock until their seam
  is added. See [screens.md](screens.md).
- `screens().addSlot` requires the slot permission from the catalogue in
  [screens.md](screens.md): `ui.chatlist` for the chat-list slots, `ui.settings` for the
  settings slots, `ui.chat` for the chat slots, `ui.profile` for the profile slot and
  `ui.screens` for the main-navigation slots.
- `openScreen` requires `ui.custom_screens` and presents a host-owned full-screen
  fragment. The plugin does not control the action bar, insets, transitions or back
  stack. `ScreenContext.screenKey()` is `null` for this screen.
- The host keeps the stock fragment and adds an opaque overlay. The navigation stack
  remains intact; stock sibling views are made invisible and removed from
  accessibility while the plugin view is attached.
- `MAIN_NAVIGATION` covers only the tab bar. There is no drawer key in this tree.
- The host owns accessibility. Plugins must set content descriptions on interactive
  views and use `sp` for text.
- The host may recreate views after configuration changes. Plugin state belongs in
  storage or the view's saved state.
- Protected surfaces never receive plugin views or screen contexts: login, passcode,
  payments, secret chats, installer, consent, safe mode, plugin manager and calls.
  `SharedConfig.appLocked` and inactive accounts also resolve to stock.
- The kernel-owned **Allow screen replacement plugins** switch defaults on and restores
  stock screens without uninstalling plugins.

`PluginScreen` and its lifecycle:

```java
public interface PluginScreen {
    View onCreateView(ScreenContext context);
    void onResume();
    void onPause();
    void onDestroyView();
    boolean onBackPressed();
    void onThemeChanged();
}
```

`PluginScreenAdapter` provides no-op implementations for plugins that only need
`onCreateView`.

The five screen contexts add host data and actions on top of `ScreenContext`:

| Context | Adds |
| --- | --- |
| `ChatListScreenContext` | `chats`, `openChat`, `openSettings`, `openProfile`, `openMainNavigation` |
| `ChatScreenContext` | `dialogId`, `chats`, `messages`, `openProfile`, `sendText`, `close` |
| `SettingsScreenContext` | `openNextGramSettings` |
| `ProfileScreenContext` | `userId`, `title`, `chats`, `openChat` |
| `MainNavigationScreenContext` | `currentTab`, `selectTab`, `openChatList`, `openSettings`, `openProfile` |

No plugin may call `Activity.setContentView`, register its own activity, provide a
`BaseFragment`, or add a view to the Telegram window outside the provided host.

## 17. Script SDK

Status: implemented. The QuickJS runtime, the JavaScript bridge, the TypeScript SDK
(`@nextgram/plugin`) and the CLI (`@nextgram/cli`) ship with this tree. On-device
runtime checks remain a release gate.

Script plugins use a subset of the same model. The JavaScript types mirror the core
snapshots and contributions, but there is no custom view API and no raw Android access.

```ts
import {
  column,
  definePlugin,
  icons,
  textField,
  toggle,
} from "@nextgram/plugin";

export default definePlugin({
  onLoad(ctx) {
    ctx.contributions.addSettingsEntry({
      id: "general",
      title: "Quick Translate",
      icon: icons.host("msg_settings"),
      screen: () => column({
        children: [
          toggle(false, { key: "enabled", text: "Enabled" }),
          textField("en", { key: "target", placeholder: "Target language" }),
        ],
      }),
    });

    ctx.contributions.addMessageAction({
      id: "translate",
      title: "Translate",
      icon: icons.host("msg_language"),
      handler: async ({ message }) => {
        if (!message.text) return;
        const target = (await ctx.storage.get<string>("target")) ?? "en";
        ctx.logger.info(`${target}: ${message.text}`);
      },
    });
  },
});
```

Script capabilities:

- `ctx.storage`, `ctx.scheduler`, `ctx.logger` and `ctx.permissions`;
- `ctx.ui`, `ctx.screens`, `ctx.overlays`, `ctx.contributions` and `ctx.navigation`;
- `ctx.appearance`, `ctx.resources` and `ctx.events`;
- `ctx.interceptors` for outgoing messages and notifications;
- `ctx.messages()`, `ctx.chats()`, `ctx.chatAdmin()` and `ctx.automation()`;
- `ctx.http`, `ctx.media` and `ctx.notifications`;
- `ctx.files`, `ctx.clipboard`, `ctx.location`, `ctx.contacts` and `ctx.webSockets` for
  the sandbox, clipboard, single-shot location, paged contacts and `wss://` sockets;
- `ctx.native.call` for a hybrid package's registered Java methods.

Rules:

- All bridge values are JSON-serializable. No functions, views, files or Android
  objects cross the bridge.
- Async host calls return Promises. The host queue is bounded.
- The script cannot create a thread, timer or network socket directly. Timers are host
  APIs and are cancelled on unload.
- The script cannot use `eval` to escape the sandbox; QuickJS has no host bindings
  outside the bridge.
- A script callback that exceeds the time limit is interrupted and the plugin is
  disabled.
- `onLoad` may return a Promise; the host waits up to 1 s before treating the plugin as
  failed.
- TypeScript, hybrid and Java packages enable, disable and update live. Their DEX is
  loaded again without a process restart.

### 17.1 Chat command helpers

`@nextgram/plugin` exports a command router for event-driven admin plugins. The helpers
do not bypass host checks: every Telegram action still needs the matching permission,
the signed-in account's chat right and the host audit entry.

```ts
import {
  CommandRateLimiter,
  checkCommandRight,
  parseCommand,
  parseDuration,
  resolveCommandTarget,
  sendCommandReply,
} from "@nextgram/plugin";

const token = parseCommand(message.text);
if (token === null) return;
const duration = parseDuration(token.args[0]);
const target = await resolveCommandTarget({
  account: message.account,
  dialogId: message.dialogId,
  replyToMessageId: message.replyToMessageId,
  explicitUserId: 0,
  mention: token.args[1],
  messageSenderId: message.senderId,
  messages,
  chats,
});
const rights = checkCommandRight(await chats.permissions(message.account, message.dialogId), "ban");
const limits = new CommandRateLimiter(context.storage, {
  cooldownMs: 3_000,
  chatWindowMs: 60_000,
  chatLimit: 20,
});
```

- `parseCommand` accepts `.` and `/` prefixes, strips an optional `@botname` suffix,
  lowercases the command name and returns the arguments. Plain text returns `null`.
- `parseDuration` accepts `s`, `m`, `h`, `d` and `w` units. The default bounds are 30
  seconds and 366 days, outside which it returns `E_DURATION`.
- `resolveCommandTarget` uses this precedence: reply target, explicit numeric user id,
  `@username` through `chats.getMembers`, then the command sender. Reply lookup uses
  `messages.getMessage`; mention resolution requires `chats.members.read`, only sees
  loaded participants and fails with `E_TARGET` when the member is missing.
- `checkCommandRight` maps `canBan`, `canPin` and `admin` from
  `ChatPermissionsSnapshot` and returns `E_PERMISSION` with a readable message.
- `CommandRateLimiter` stores a per-command per-user cooldown and a per-chat window in
  plugin storage. It returns `E_COOLDOWN` or `E_RATE_LIMITED` with `retryAfterMs`.
- `sendCommandReply` sends a reply with `Origin.EVENT` by default, so the plugin needs
  `messages.automation`; pass a different origin for a user-initiated path.
- Results are discriminated unions: `{ ok: true, value }` or
  `{ ok: false, code, message, retryAfterMs? }`. `formatCommandResult` produces a
  chat-safe text and `sendCommandReply` truncates to 4,096 UTF-16 units.

A complete example is `nextgram-plugin-ts/examples/ts-admin-commands` with `.mute 5d`,
`.unmute`, `.ban`, `.unban`, `.pin` and `.help`.

The TypeScript package ships the exact v1 types. The CLI compiles with esbuild to a
single IIFE, checks the manifest, and signs the package. See
[typescript.md](typescript.md).

## 18. Threading rules

| Surface | Thread |
| --- | --- |
| `onLoad` / `onUnload` | boot loader thread or install/reload caller; not guaranteed main |
| `onStart`, `onStop`, account events | main |
| UI contribution visibility and click handlers | main |
| Settings build/onChanged | main |
| `PluginScreenFactory` and `PluginScreen` lifecycle | main |
| Events | plugin serial background executor |
| Interceptors | operation thread (often main) |
| Storage API | any thread; `commit()` not on main for large writes |
| `PluginScheduler.runOnMain` | main |
| `PluginScheduler.runOnBackground` | plugin serial background executor |

The host throws `WrongThreadException` when a UI method is called off the main thread.
It does not silently marshal, because silent marshalling hides performance problems.

## 19. Versioning and compatibility

- The API major version is part of the package: `dev.nextgram.plugin.v1`.
- v1 is frozen after the first public release. Breaking changes require `v2`.
- The appearance and screen API is a pre-release hard break. `formatVersion` and `api`
  stay `1`, but `PluginKind.THEME` and `kind: "theme"` are removed. A plugin that
  references either must be rebuilt against the current SDK. Existing code plugins that
  call `AppearanceHost.applyPalette`, `resetPalette`, `hasPalette`, `setBlurStrength` or
  `setAvatarShape` remain compatible; `dev.nextgram.betterblur` 1.0.1 loads without a
  rebuild.
- `nextgram-plugin-sdk-android` is additive. A plugin that does not import
  `dev.nextgram.plugin.v1.android` sees no change.
- Additive changes are allowed:
  - new interfaces;
  - new event types;
  - new permissions (older hosts reject them, so `minHost` is required);
  - new optional fields in specs.
- Removing or changing a method, field or constant is a breaking change.
- Deprecated API stays for at least two host minor releases.
- There are no stability annotations in the SDK. The Java v1 surface is stable; the
  internal facade is explicitly unstable and documented in
  [internal-api.md](internal-api.md).
- Before the first public SDK release, CI should run binary compatibility checks and
  build the sample plugins against the oldest supported SDK.

Manifest compatibility:

- `api` must equal a supported major.
- `minHost` and `maxHost` must include the current host version.
- A plugin built for API 1 runs on every host that supports API 1, regardless of the
  Telegram upstream version, as long as `minHost` matches.

### License

The app and the Java SDK are distributed under GPL-2.0-or-later, matching the
repository `LICENSE`. `LICENSE-EXCEPTION` adds a plugin-linking exception under section 7
of the GPL: a plugin that uses only the documented public API, the Android host contracts
or the TypeScript bridge may be distributed under any license, including a proprietary
one. A plugin that copies or modifies GPL-covered app code, or accesses internals outside
the public API such as `org.telegram.*`, remains subject to the GPL. The TypeScript
packages declare Apache-2.0 in their `package.json` files.

## 20. SDK test kit

Status: planned. Only the host verifier/installer JVM tests exist today.

`dev.nextgram:plugin-sdk-v1-test` provides:

- `FakePluginContext` with in-memory storage, a manual scheduler, fake accounts, fake
  chats/messages and a recording UI;
- `FakeAndroidHost` that records `openScreen` calls and screen/slot registrations;
- JUnit 5 extensions for lifecycle and permission tests;
- manifest fixtures for verifier tests;
- a `PluginContractTest` that checks the entry point, no-arg constructor and lifecycle.

Plugin authors should test:

- load/unload with no accounts;
- permission denied paths;
- empty and large data;
- main-thread budget;
- configuration change and screen recreation;
- update with new permissions.

## 21. Minimal plugin example

```java
package dev.example.hello;

import dev.nextgram.plugin.v1.AbstractNextGramPlugin;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.ui.IconRef;
import dev.nextgram.plugin.v1.ui.LocalizedText;
import dev.nextgram.plugin.v1.ui.MessageAction;
import dev.nextgram.plugin.v1.ui.SettingsEntry;

public final class HelloPlugin extends AbstractNextGramPlugin {
    @Override
    public void onLoad(PluginContext context) {
        context.contributions().addSettingsEntry(
            SettingsEntry.builder("hello")
                .title(LocalizedText.of("Hello NextGram"))
                .subtitle(LocalizedText.of("A minimal plugin"))
                .icon(IconRef.host("settings"))
                .screen(HelloSettings::new)
                .build()
        );

        context.contributions().addMessageAction(
            MessageAction.builder("hello-message")
                .title(LocalizedText.of("Say hello"))
                .icon(IconRef.host("msg_info"))
                .permission(Permissions.MESSAGES_READ)
                .handler((action, message) -> {
                    String name = message.senderName();
                    action.ui().showToast("Hello, " + name);
                })
                .build()
        );
    }
}
```

The corresponding package contains `plugin.json`, `android/dex/classes.dex`,
`assets/icon.png` and the signature files. The full example manifest is in
[examples/hello-plugin/plugin.json](examples/hello-plugin/plugin.json).

That manifest declares `ui.settings`, `ui.chat` and `messages.read`. Add
`ui.appearance` to apply a theme through `AppearanceHost`, or `ui.screens` to replace a
screen through `Screens`. Appearance has no package payload and no theme manifest field;
see [themes.md](themes.md) and [screens.md](screens.md).
