# TypeScript plugins

TypeScript is the primary plugin language. Java remains the advanced option for raw
`android.view.View` objects, native threading and the unstable internal facade. A hybrid
package combines both: TypeScript is the primary entry point and orchestrates the
plugin; an optional Java module exposes explicitly registered native methods.

## 1. Kinds

| `kind` | Payload | Entry point | Trust |
| --- | --- | --- | --- |
| `ts` (`script`) | `script/main.js` | default export assigned to `globalThis.__ngp_plugin__` | QuickJS sandbox |
| `java` (`code`) | `android/dex/classes.dex` | `entrypoints.android` implements `NextGramPlugin` | Trusted code |
| `hybrid` | both | TypeScript is primary; the class implements `NextGramNativeModule` | Trusted code, TypeScript part sandboxed |

A package has one id, one signature, one storage namespace and one consent screen.
Hybrid packages show both the TypeScript sandbox badge and the trusted-code warning.

The TypeScript `ScreenKey` union is wider than the host catalogue. The host currently
accepts 14 keys and rejects the rest with an unknown-key error. Use only the keys listed
in [screens.md](screens.md).

## 2. Project layout

```text
my-plugin/
  plugin.json
  package.json
  tsconfig.json
  src/
    index.ts
  assets/
    icon.png
    fonts/
    sounds/
  i18n/
    default.json
    ru.json
  README.md
```

`i18n/default.json` is the fallback flat string map. A file named after the current
BCP-47 locale (or its language) overrides keys. Declarative text values use `@key`;
`@@` escapes a literal `@`.

`@nextgram/plugin` provides the types, typed catalogs (`@nextgram/plugin/catalog`),
`createSettingsStore`, and runtime helpers. `@nextgram/cli` scaffolds (`init`),
validates (`doctor`), inspects catalogs/APIs (`inspect`), generates signing keys
(`keygen`), bundles, validates, packs and signs the package.

Full host parity is available directly on `ctx`:

- `ctx.host`, `ctx.accounts`, `ctx.users` (profiles, search, bio without phone numbers);
- `ctx.storage` (global + `ctx.storage.account(id)`);
- `ctx.ui` (`invalidate`, `showToast`, `showBulletin`, `showDialog`, `showConfirm`,
  `showInput`, `showChoice`, `pickChat`, `copyToClipboard`);
- `ctx.navigation` works from any callback (settings, actions, overlays, events);
- `ctx.appearance` (blur, avatar shape, main navigation, phone masking, themes, custom colors);
- `ctx.privacy`, `ctx.deletedMessages`, `ctx.protectedContent`, `ctx.fonts`, `ctx.wallpapers`;
- `ctx.contributions` (`addSettingsEntry`, `addMessageAction`, `addChatToolbarAction`,
  `addMessageMenuProvider`), all returning cancellable `Registration`;
- `ctx.screens.openCustom(handler)` for plugin-owned declarative full-screen views;
- `ctx.scheduler` supports both callback functions and event names, plus `at` and `cancel(id)`;
- `ctx.files`, `ctx.clipboard`, `ctx.location`, `ctx.contacts`, `ctx.webSockets`.

See [llms.txt](llms.txt) for a concise, self-contained reference.

## 3. Entry point

```ts
import { definePlugin, column, text, button } from "@nextgram/plugin";

export default definePlugin({
  async onLoad(ctx) {
    ctx.contributions.addSettingsEntry({
      id: "admin",
      title: "Chat admin",
      screen: () => column({
        style: { padding: 16, gap: 8 },
        children: [
          text("Admin tools"),
          button("Open members", { onPress: "members" }),
        ],
      }),
    });
  },
});
```

`definePlugin` assigns the plugin object to `globalThis.__ngp_plugin__` when the bundle
is evaluated. The host reads it once, validates the lifecycle functions and calls
`onLoad(ctx)` with a 1 s budget. A rejection, timeout, stack overflow or sandbox
violation is fatal and disables the plugin immediately.

The bundle is a single IIFE. No CommonJS `module.exports`, no runtime ESM `import`, no
`node:*` built-ins. The CLI rejects those at build time.

### Icons and nested settings

Use `settingsPage` inside a settings entry's `screen` to add a row that opens
another settings screen. Page keys must be distinct within the current screen.
Use the same setting keys when moving existing controls so saved values carry over.

```ts
import { column, icons, settingsPage, toggle } from "@nextgram/plugin";

const screen = () => column({
  children: [
    settingsPage("Appearance", {
      key: "appearance",
      icon: icons.host("msg_palette"),
      children: [
        toggle(false, {
          key: "compact",
          text: "Compact mode",
          icon: icons.asset("assets/icons/compact.png"),
        }),
      ],
    }),
  ],
});
```

The `icon` option also works on settings switches, buttons, text fields, selectors,
checkboxes, sliders, and nested `settingsPage` rows. Package custom icons under
`assets/`; a transparent PNG or WebP works well. The host sizes them to 24 dp and tints
them to match the active theme. Pure visual blocks (`card`, `row`, `stack`, `grid`,
`list`, `image`, `icon`, `avatar`, `progress`, `canvas`, styled `richText`) placed
inside a settings screen or `settingsPage` render as live declarative previews styled
with Telegram/NextGram theme tokens.

## 4. Lifecycle

`onLoad` may return a promise and is awaited up to 1 s. `onUnload` runs during teardown
with a 3 s bound. The remaining callbacks are queued to the plugin's JavaScript thread
and never block the UI thread:

`onStart`, `onStop`, `onAccountStart`, `onAccountStop`, `onAppEvent`,
`onPermissionRevoked`.

Render, action, event and lifecycle callbacks have a 1 s budget; interceptors have
50 ms. Declarative screen and slot trees are acquired on a host worker thread, so a
`create()` callback may call `chats` or `messages` without blocking the UI thread. The
host shows a loading container and swaps in the rendered view when the tree is ready.
Settings screens are not offloaded: a TypeScript settings `screen` callback returns a
`UiNode` synchronously, and the host converts it to `SettingsSpec` on the UI thread, so
blocking host reads in that callback can stall the UI thread.

Ordinary callback, factory and interceptor exceptions count toward a three-failure
budget and disable the plugin on the third recorded failure. A fatal failure disables the
plugin immediately on its first occurrence: a failed or rejected `onLoad`, a QuickJS stack
or memory violation, a sandbox violation, or a `native.call` timeout. The audit log records
whether the failure was fatal or ordinary.

## 5. Sandbox

Each TypeScript plugin gets its own QuickJS context on a dedicated thread with a 32 MB heap and a 6 MB stack. There is
no Java, Android, filesystem, socket, module loader or reflection binding. Only the
`__ngp` bridge is visible:

```ts
interface NgpBridge {
  call(method: string, payload: string): Promise<string>;
  emit(event: string, payload: string): void;
  log(level: "debug" | "info" | "warn" | "error", message: string): void;
  ready(): void;
}
```

Payloads are UTF-8 JSON, max 1 MB per request and 4 MB per response. The host rejects a
larger request with `E_INVALID_ARGUMENT` and a larger response with `E_PROTOCOL`. Errors
are `{ code, message, data }`. No host object, function, file handle or thread crosses the
bridge; binary fields are base64 with an explicit MIME type and a size limit.

Host event listeners are delivered through the same bridge. Event callbacks are posted to
the plugin's JavaScript thread. At most 1,000 posted callbacks are queued; an overflowing
queue drops new callbacks and logs a warning. Timers are host-managed, limited to 256 per
plugin, and cancelled on unload.

## 6. Context

```ts
interface PluginContext {
  readonly api: 1;
  readonly plugin: PluginInfo;
  readonly storage: Storage;
  readonly scheduler: Scheduler;
  readonly logger: Logger;
  readonly contributions: Contributions;
  readonly navigation: Navigation;
  readonly ui: Ui;
  readonly screens: Screens;
  readonly overlays: Overlays;
  readonly appearance: Appearance;
  readonly resources: Resources;
  readonly permissions: PluginPermissions;
  readonly events: Events;
  readonly interceptors: Interceptors;
  readonly http: Http;
  readonly media: Media;
  readonly notifications: Notifications;
  readonly files: Files;
  readonly clipboard: Clipboard;
  readonly location: Location;
  readonly contacts: Contacts;
  readonly webSockets: WebSockets;
  readonly native: NativeBridge;
  messages(): Promise<Messages>;
  chats(): Promise<Chats>;
  chatAdmin(): Promise<ChatAdmin>;
  automation(): Promise<Automation>;
  require<T>(token: HostToken<T>): T;
}
```

See [capabilities.md](capabilities.md) for messages, chats, admin, HTTP, media and
notifications; [resources.md](resources.md) for resource overrides;
[declarative-ui.md](declarative-ui.md) for the UI model.

## 7. Hybrid native calls

A hybrid package has exactly one native module and no module argument:

```ts
const result = await ctx.native.call("applyPatch", { value: 1 });
```

The Java module registers method names and JSON schemas. The manifest `nativeMethods`
array and `methods()` must intersect; a method present in only one list is unavailable.
Arguments and returns are JSON values with size, depth and count limits. Calls time out
after 5 s and fail with `E_TIMEOUT`. `ctx.native.call` grants no extra permissions.

```java
public final class MyNativeModule implements NextGramNativeModule {
    @Override public void onLoad(NativeModuleContext context) {}
    @Override public void onUnload() {}
    @Override public Map<String, NativeMethod> methods() {
        return Collections.singletonMap("applyPatch", args -> patch(args));
    }
}
```

## 8. CLI

```bash
nextgram-plugin build     # typecheck, esbuild IIFE, manifest validation
nextgram-plugin pack      # build + deterministic .ngp + signature
nextgram-plugin verify    # same checks as the host verifier
nextgram-plugin dev       # watch, rebuild, optional adb push
```

`build` enforces the 8 MB bundle limit and rejects Node built-ins and dynamic imports.
`pack` writes `plugin.json`, `assets/**`, `script/main.js`, optional
`android/dex/classes.dex` for hybrid, `LICENSE`, `README.md`, `CHANGELOG.md` and
`i18n/**`, then signs with the provided key. `verify` checks roots, sizes, prohibited
extensions, SHA-256 signature entries and the manifest.

Templates live under `nextgram-plugin-ts/templates/`; examples under
`nextgram-plugin-ts/examples/`.

## 9. Limits

| Item | Limit |
| --- | --- |
| Bundle | 8 MB |
| Package | 64 MB |
| Uncompressed total | 192 MB |
| QuickJS heap | 32 MB per plugin |
| Bridge request / response | 1 MB / 4 MB |
| Queued callbacks | 1,000, excess dropped |
| Timers | 256 per plugin |
| Render, action, event, lifecycle callback | 1 s |
| Interceptor | 50 ms |
| `onLoad` | 1 s |
| `native.call` | 5 s |
| Host bridge call wait | 60 s |

## 10. Compatibility

`formatVersion` and `api` stay `1`. `ts` and `hybrid` packages must declare `minHost`
because the runtime is new. Older hosts reject hybrid with `E_UNSUPPORTED_KIND` or
`E_UNSUPPORTED_API`. A host without the native runtime keeps Java plugins working and
rejects TypeScript execution with `E_UNSUPPORTED_API` and the documented copy.

TypeScript, Java and hybrid plugins install, enable, update and reload without a process
restart. When external code is disabled or safe mode is on, the plugin stays pending until
the next boot.
