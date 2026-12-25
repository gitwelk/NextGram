# Developer tools

Developer tools are opt-in and exist to make TypeScript plugins observable and testable
without a device. They are not a new runtime: the same bridge, permissions and package
verifier stay in force.

Hot reload and the in-app plugin debug panel need a debug build and developer mode
(**Plugins → Security → Developer mode**). Release builds neither export the developer
inbox nor show the panel.

## 1. Bridge tracing

Tracing records the bridge envelope, never its contents. A trace entry contains:

- plugin id;
- bridge method name;
- duration in milliseconds;
- request and response size in UTF-8 bytes;
- outcome (`ok` or `error`) and the error code.

Message text, names, phone numbers, tokens, URLs, file contents, storage values and
secret-chat data are never recorded. The host writes one logcat line per entry with the
tag `ngp-trace`; the same entries are kept in a 200-entry ring buffer.

Tracing is off by default and requires developer mode
(**Plugins → Security → Developer mode**). It must also be enabled explicitly by a
plugin. The check is one volatile boolean per bridge call while disabled.

```ts
import { bridgeTrace } from "@nextgram/plugin/trace";

await bridgeTrace.enable();

const snapshot = await bridgeTrace.read(50);
for (const entry of snapshot.entries) {
  // entry: at, pluginId, method, durationMs, requestBytes, responseBytes,
  //        outcome, errorCode
}

await bridgeTrace.disable();
await bridgeTrace.clear();
```

`read()` returns the most recent entries for the calling plugin, newest first. The limit
is bounded to 200. `enable()` and `disable()` return the effective state; both return
`false` outside developer mode. The calls themselves are not traced.

Host inspection:

```bash
adb logcat -s ngp-trace
```

The ring buffer is also exposed inside the host as
`dev.nextgram.plugin.debug.BridgeTrace.snapshot(pluginId, limit)` for the debug panel
described in §5. Tracing failures never fail a bridge call: recording is best effort.

For a manual run, install a development plugin with the permission set it already needs,
enable tracing from `onLoad`, then use the plugin. A redacted sample:

```text
ngp-trace: plugin=dev.example.tools method=storage.get durationMs=0 requestBytes=17 responseBytes=9 outcome=ok
ngp-trace: plugin=dev.example.tools method=messages.getMessages durationMs=3 requestBytes=44 responseBytes=812 outcome=ok
ngp-trace: plugin=dev.example.tools method=chatAdmin.muteMember durationMs=1 requestBytes=61 responseBytes=0 outcome=error code=E_PERMISSION
```

## 2. Schema and type generation

`contracts/sdk-contract.json` is the reviewed SDK surface. It is generated from the
emitted `packages/plugin/dist/*.d.ts` files:

```bash
cd nextgram-plugin-ts
pnpm contract        # rewrite contracts/sdk-contract.json from dist/*.d.ts
pnpm contract:check  # fail when the contract is stale
```

A deterministic schema map is then derived from the contract:

```bash
pnpm schema         # rewrite packages/plugin/src/generated/sdk-schema.ts
pnpm schema:check   # fail when the generated file is stale or manually edited
```

`pnpm test` runs the contract, schema and catalog drift checks, so a type or metadata
change without regenerating fails CI. The generated files are not hand-maintained. Do
not edit them; edit the plugin types or `catalog.ts`, then run `pnpm contract`,
`pnpm schema` and `pnpm catalog`.

The generated `contracts/sdk-catalog.json` and `llms.txt` (`packages/plugin/llms.txt` and
`docs/plugins/llms.txt`) are also bundled into `@nextgram/cli` so `nextgram-plugin`
works standalone without the app source tree:

```bash
nextgram-plugin init my-plugin --id com.example.hello --template settings
nextgram-plugin doctor my-plugin
nextgram-plugin inspect permissions --json
nextgram-plugin inspect llms
nextgram-plugin keygen --out keys
```

For standalone Java/hybrid builds outside `NextGram-android`, run
`tools/export-sdk.sh` to assemble `build/nextgram-sdk/` (JARs, `build-ngp.sh`,
`sdk-catalog.json`, `sdk-contract.json`, `plugin.schema.json`, `LLMS.md`) and pass
`NGP_SDK_DIR=/path/to/nextgram-sdk/libs` to `build-ngp.sh`.

The check runs offline. It uses only the local `typescript` dependency and the committed
contract. The schema output is sorted by module, export and member name, so the same
contract always produces byte-identical output.

Schema coverage: every exported interface, type, function, class, constant and enum per
module, including interface members and their optional flag. The `limits` object from
the contract is copied into the map.

## 3. Test harness

`@nextgram/plugin/testing` is a Node-only fake host. It has no Android dependency and no
runtime dependency beyond the SDK. Plugins call the same `PluginContext` API they use on
device.

```ts
import { createTestHost, loadPlugin, testMessage } from "@nextgram/plugin/testing";
```

The public surface is deliberately small:

| API | Purpose |
| --- | --- |
| `createTestHost(options?)` | Fake context without loading a plugin |
| `loadPlugin(plugin, options?)` | Create the host and await `onLoad`; `dispose()` calls `onUnload` |
| `testMessage(overrides?)` | Text message snapshot with defaults |
| `testDialog(overrides?)` | Group dialog snapshot with defaults |
| `host.context` | The `PluginContext` passed to the plugin |
| `host.storage` | In-memory `Storage`; `snapshot()` returns a copy |
| `host.permissions` | Granted set; `grant()` and `revoke()` for permission tests |
| `host.logs` | Recorded `debug`, `info`, `warn` and `error` lines |
| `host.listenerErrors` | Exceptions thrown by event listeners |
| `host.scheduler` | Manual scheduler; `pending` and `runAll()` |
| `host.emit(type, event)` | Deliver an SDK event to listeners in priority order |
| `host.renderScreen(key)` | Call the registered screen's `create()` |
| `host.runScreenAction(...)` | Call the screen's `onAction` |
| `host.renderSlot(slot, id?)` | Call the registered slot's `create()` |
| `host.runSlotAction(...)` | Call the slot's `onAction` |
| `host.renderSettings(id)` | Call the settings screen factory |
| `host.runSettingsAction(...)` | Call the settings entry and screen actions |
| `host.runMessageAction(id, message)` | Run a registered message action |
| `host.runChatToolbarAction(id, context)` | Run a registered chat toolbar action |
| `host.navigation.calls` | Recorded navigation calls |
| `host.ui.invalidations` | Count of `ui.invalidate()` calls |

`TestHostOptions` accepts partial overrides for `plugin`, `permissions`, `storage`,
`messages`, `chats`, `chatAdmin`, `automation`, `http`, `media`, `notifications`,
`files`, `clipboard`, `location`, `contacts`, `webSockets`, `native`, `appearance`,
`resources`, `navigation` and `ui`. A capability method that is not overridden rejects
with `E_UNSUPPORTED`; it does not silently return fake data.

### 3.1 Lifecycle, settings and storage

```ts
import test from "node:test";
import assert from "node:assert/strict";
import { loadPlugin } from "@nextgram/plugin/testing";

test("registers a settings screen and persists a value", async () => {
  const host = await loadPlugin({
    async onLoad(ctx) {
      await ctx.storage.set("greeting", "hello");
      ctx.contributions.addSettingsEntry({
        id: "hello",
        title: "Hello",
        screen: () => ({ type: "column", children: [{ type: "text", text: "Settings" }] }),
      });
    },
  });

  assert.equal(await host.context.storage.get("greeting"), "hello");
  assert.equal(host.renderSettings("hello").type, "column");

  await host.dispose();
});
```

### 3.2 Message actions with a fake service

```ts
const sent: unknown[] = [];
const host = await loadPlugin({
  onLoad(ctx) {
    ctx.contributions.addMessageAction({
      id: "reply",
      title: "Reply",
      async handler({ message }) {
        await (await ctx.messages()).sendText({
          account: message.account,
          dialogId: message.dialogId,
          text: "pong",
          origin: "PLUGIN_UI",
        });
      },
    });
  },
}, {
  messages: {
    async sendText(request) {
      sent.push(request);
      return testMessage({ text: request.text });
    },
  },
});

await host.runMessageAction("reply", testMessage({ text: "ping" }));
assert.equal((sent[0] as { text: string }).text, "pong");
```

### 3.3 Events and scheduled tasks

```ts
const seen: string[] = [];
const host = await loadPlugin({
  onLoad(ctx) {
    ctx.events.on("message_received", (event) => {
      seen.push(event.message.text ?? "");
    });
    ctx.scheduler.after(1_000, "message_received", {
      account: 0,
      message: testMessage({ text: "tick" }),
    });
  },
});

await host.emit("message_received", { account: 0, message: testMessage({ text: "now" }) });
await host.scheduler.runAll();
assert.deepEqual(seen, ["now", "tick"]);
```

### 3.4 Screens

```ts
const host = await loadPlugin({
  onLoad(ctx) {
    ctx.screens.replace("settings", {
      create: () => ({ type: "column", children: [{ type: "text", text: "Screen" }] }),
      onAction(action) {
        actions.push(action);
      },
    });
  },
});

host.renderScreen("settings");
await host.runScreenAction("settings", "save");
```

### 3.5 Command helpers

The harness does not emulate Telegram. Pass fake `chats` and `messages` services to
`resolveCommandTarget`, and use `host.context.storage` for `CommandRateLimiter`:

```ts
const host = createTestHost();
const limiter = new CommandRateLimiter(host.context.storage, {
  cooldownMs: 3_000,
  chatWindowMs: 60_000,
  chatLimit: 20,
});
```

The package test suite runs these examples in
`packages/plugin/test/testing.test.mjs`.

## 4. Hot reload

The runtime exposes a reload primitive:

```java
PluginReloadResult result = PluginRuntime.get().reload("dev.example.tools");
if (result.isReloaded()) {
  // second onLoad from the current payload
}
```

`reload` unloads the loaded instance, then loads the installed payload again. Storage,
granted permissions, enabled state and the installed files are unchanged. A load failure
goes through the normal failure accounting (`PluginInstaller.recordCrash`), so repeated
failures can disable the plugin. Reload is a no-op with a status result for an unknown
plugin, a built-in plugin, a disabled plugin, safe mode, disabled external code and a
revoked version. `Status.FAILED` carries the error detail.

The TypeScript CLI drives it end to end:

```bash
cd my-plugin
nextgram-plugin dev --push        # rebuild on every change
```

Unsigned development packages also need `--unsigned` (or `--key` and `--cert`), for
example `nextgram-plugin dev --push --unsigned`.

After a successful build and pack, `dev --push`:

1. creates `/sdcard/Android/data/app.nextgram.dev.beta/files/plugin-inbox`;
2. pushes the package to
   `/sdcard/Android/data/app.nextgram.dev.beta/files/plugin-inbox/<plugin-id>.ngp`;
3. sends an explicit broadcast to
   `app.nextgram.dev.beta/dev.nextgram.plugin.host.PluginDevInboxReceiver` with the action
   `dev.nextgram.plugin.action.DEV_INBOX_INSTALL`;
4. the receiver verifies the debug inbox, installs the package through `PluginInstaller`
   and calls `PluginRuntime.reload`.

Developer mode must already be enabled in the app. Otherwise the receiver rejects the
broadcast and the CLI reports a failed reload.

Every push normally reuses the package `versionCode`. The installer accepts an equal
`versionCode` with different content only when the request comes from the developer inbox
in developer mode; normal installs still reject that case. Bump `versionCode` for anything
that should remain installable outside the dev loop.

Each step logs `pushed …` and `reloaded …`, or a clear `inbox creation failed …` /
`adb push failed …` / `reload failed …` line. `--push` remains opt-in; without it the
command only builds (and `pack` runs only for a push). Use `--adb <path>` or
`NEXTGRAM_ADB` when adb is not on `PATH`, and set `ANDROID_SERIAL` when more than one
device or emulator is attached.

The manual trigger for an already-pushed package is:

```bash
adb shell am broadcast \
  -a dev.nextgram.plugin.action.DEV_INBOX_INSTALL \
  -n app.nextgram.dev.beta/dev.nextgram.plugin.host.PluginDevInboxReceiver \
  --es plugin_id dev.example.tools
```

The debug app package is `app.nextgram.dev.beta`; other build variants are not targeted by
the CLI.

## 5. Debug panel

`NextGramPluginDetailsActivity` shows a **Developer** section only when the build is a
debug build and developer mode is on. It contains:

- **Bridge tracing** toggle and **Clear trace**;
- **Reload plugin**, with the reload status in a toast;
- the newest 20 `BridgeTrace` entries for that plugin: method, time, duration in
  milliseconds, request/response bytes and outcome or error code.

The panel reads the same ring buffer as `bridgeTrace.read()` and `adb logcat -s ngp-trace`.
It never shows message text, names, phone numbers or storage values: those are not part of
a trace entry.

## 6. Security guards

The receiver is declared only in the debug manifest
(`TMessagesProj/src/debug/AndroidManifest.xml`), so release builds do not contain it. It is
exported because `adb shell` sends the broadcast, and it enforces at runtime:

- `BuildVars.DEBUG_VERSION` and the developer-mode preference must both be on;
- the sender must be root (uid 0) or the adb shell (uid 2000); other apps and users are
  rejected. A shell `am broadcast` reports `-1` with no sender package, which is accepted
  only in that exact combination, so an installed app cannot impersonate it. Sender
  inspection requires Android 14 (API 34), so the dev inbox is disabled on older builds;
- only one install runs at a time; a concurrent broadcast is rejected;
- the action must be the dedicated install action;
- the plugin id must be an ASCII id with no path separators;
- the file must be a direct child of `context.getExternalFilesDir("plugin-inbox")`, named
  `<plugin-id>.ngp`, with canonical paths checked against directory escapes;
- the package id must match the requested plugin id;
- install still runs through `NgpVerifier` and `PluginInstaller`, and unsigned packages
  still require developer mode.

The receiver returns only bounded reasons (`install failed`, `reload failed`, `package id
mismatch`, and similar); exception text stays in the `ngp-dev-inbox` logcat tag.

Trust trade-off: while developer mode is enabled on a debug build, the adb shell user on
the device can ask the receiver to install a package that is already inside the
app-private inbox. The inbox is sandboxed to this app, the file must have been placed
there (normally by adb), and the feature is absent from release builds. Do not treat a
developer build as a hardened distribution channel.

## 7. Limitations

- The harness does not run QuickJS, the prelude or Android. It tests plugin logic, not
  host packaging.
- JSON values are cloned through `JSON.parse(JSON.stringify(value))`, matching bridge
  serialization.
- Timers are manual. Nothing runs until `scheduler.runAll()` is called.
- Interceptors are registered but not executed automatically; the harness does not
  emulate outgoing sends or notifications. Test the interceptor function directly.
- The test host does not check real manifest permissions, rate limits or audit policy.
  Permission checks are opt-in through `TestHostOptions.permissions` and
  `host.permissions`.
- Hot reload restarts the plugin instance. In-memory state, registered timers and
  subscriptions are rebuilt by `onLoad`; storage survives. Reload is refused in safe mode,
  with external code disabled, for a revoked version, for disabled and built-in plugins.

