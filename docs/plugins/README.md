# NextGram Plugin System

Design draft for the plugin platform of NextGram Android. This document set is the
source of truth for implementation. It describes the runtime, the `.ngp` package
format, the SDK, the permission model, the security stance and the rollout plan.

Status: **core implementation in progress**. The current Android client is Telegram
for Android 13.4.0 with NextGram branding (`app.nextgram.dev`, Java 17, `minSdk 23`).
The v1 code-plugin path is implemented end to end: signed `.ngp` verification,
atomic install/update/uninstall, DEX loading, settings and chat contributions, the
plugin manager UI and unit tests. A built-in plugin loader is also in place; the
first compiled-in plugin, Plugin Manager, contributes its own settings entry and is
locked as a core plugin. The Community plugin is the first non-core built-in feature:
it owns the channel, source and about screen and can be disabled live. Script and
theme runtimes, the catalog and the full host API remain deferred.

## Trying the current implementation

1. Build the app: `./gradlew :TMessagesProj_App:assembleDebug --offline`.
2. Build the sample plugin:
   `docs/plugins/tools/build-ngp.sh docs/plugins/examples/hello-plugin hello.ngp`.
   The tool compiles the sources, produces DEX at `--min-api 23` and signs the
   package; see [examples/README.md](examples/README.md).
3. Install the APK and open the `.ngp` from a file manager, from a chat document or
   through **NextGram Settings → Plugins → Install from file**. The install screen
   lists the publisher key fingerprint, version, permissions and the trusted-code
   warning before anything is written.
4. Enable the plugin in the plugin manager, then open its settings screen from the
   manager or from the contributed row in NextGram Settings. Code plugins ask for a
   restart; contributions appear after the next boot.
5. Disable, re-enable or uninstall from the manager. Three caught failures disable a
   plugin; two interrupted boots enable safe mode, which skips external code.

Tests: `./gradlew :TMessagesProj:testDebugUnitTest --offline --tests
'dev.nextgram.plugin.host.*'` covers manifest validation, signature and path
verification, and installer behavior.

## The idea

Everything is a plugin.

- The core kernel provides only what cannot be replaced safely: process lifecycle,
  authentication, MTProto, storage, crypto, calls, media pipeline, navigation shell
  and the plugin runtime.
- Every feature that can be isolated safely is a plugin. Built-in features are
  compiled into the APK and use the same contracts as external plugins. Most of them
  can be disabled.
- External plugins are distributed as `.ngp` files. A plugin can be sent to a chat,
  downloaded from a catalog or opened from a file manager, then installed after an
  explicit confirmation.
- Plugins are written in Kotlin or Java, compiled to DEX and loaded at runtime.
  Simpler plugins can be written in TypeScript and run inside a sandboxed JavaScript
  engine. Themes are declarative and contain no code.

This is a platform, not a bag of Xposed hooks. The public API is typed, versioned and
does not expose `org.telegram.*` internals. Upstream Telegram code is touched only at
a small number of reviewed seams.

## Plugin kinds

| Kind | Author writes | Payload | Runtime | UI |
| --- | --- | --- | --- | --- |
| `code` | Kotlin or Java | `android/dex/classes.dex` | Isolated `DexClassLoader` | Native views, declarative settings, contributions |
| `script` | TypeScript | `script/main.js` | QuickJS context, host bridge | Declarative settings and actions only |
| `theme` | JSON + assets | `theme/theme.json` | Host parser, no code | Colors, fonts, wallpapers, icons |

All three use the same `.ngp` container and the same manifest. The `kind` field selects
the payload. A future desktop client can add a platform payload without changing the
container format.

TypeScript is a source language, not a runtime format. A script plugin is compiled to
`script/main.js` at build time; the `.ngp` file contains JavaScript, not `.ts` sources.
The client does not ship a TypeScript compiler.

## Baseline decisions

| Topic | Decision |
| --- | --- |
| Runtime loading | External code is loaded at runtime from `.ngp`; no rebuild required |
| Built-in features | Compiled into the APK, registered through the same plugin contracts |
| Code format | DEX, one `classes.dex` per plugin in v1, no native libraries |
| Script format | TypeScript compiled to a single JavaScript bundle, executed by QuickJS; runtime ships in Phase 3 |
| Themes | Declarative `.ngp` kind, no code, hot-applied |
| API style | Typed extension points, events, contributions and services; no reflection hooks |
| API versioning | Versioned package `dev.nextgram.plugin.v1`, semver, binary compatibility |
| Package format | ZIP container, `.ngp`, MIME `application/vnd.nextgram.plugin+zip` |
| Signing | Mandatory for normal installs, self-signed identity, key pinned per plugin ID |
| Permissions | Declared in the manifest, granted by the user, enforced by the host API |
| Sandbox | Script plugins are sandboxed; DEX plugins are trusted code, not sandboxed |
| DEX default | Code plugins are allowed by default with an explicit trusted-code warning |
| Secret chats | API-filtered for third-party plugins; a malicious DEX plugin can still reflect |
| SDK license | GPL-3.0 with a plugin-linking exception; exact legal wording under review |
| Install/update | Restart required for code plugins in v1; themes apply immediately |
| Distribution | Chat attachments and a signed catalog; update checks are opt-in |
| Desktop | Android first; container and manifest are platform-neutral |
| Upstream | Thin seams only; feature logic lives in `dev.nextgram.*` packages |

## Why DEX plugins are not sandboxed

On Android, an in-process `DexClassLoader` plugin has the same access as the host app.
It can use reflection, open sockets, read app-private files and call hidden APIs.
Permissions can only gate the host SDK calls; they cannot stop malicious code.

The design is honest about this:

- Installing a DEX plugin is equivalent to installing a trusted modification. The
  install screen says so.
- DEX plugins are allowed by default, and the plugin manager can disable all external
  code plugins. The warning is not hidden behind a developer setting.
- Plugins are signed, and updates must use the same signing key.
- Secret chats, authentication, passcode, payments and the plugin installer itself are
  protected surfaces. Their data and UI are not exposed through the API. A malicious
  DEX plugin can still attempt reflection; that residual risk is documented.
- The official catalog can mark reviewed plugins, but no badge is a guarantee.
- Script plugins are the safer tier for untrusted authors: QuickJS has no Android
  bindings and every capability goes through the host bridge.

See [security.md](security.md) for the full threat model.

## Documents

| Document | Contents |
| --- | --- |
| [architecture.md](architecture.md) | Kernel, lifecycle, class loading, seams, built-in plugins, threading, failure isolation |
| [package-format.md](package-format.md) | `.ngp` container, manifest, signing, validation, install and update flows, chat integration |
| [sdk.md](sdk.md) | Public API, extension points, UI model, events, services, permissions, script API, versioning |
| [themes.md](themes.md) | Declarative theme package, color tokens, fonts, wallpapers, icons, validation |
| [security.md](security.md) | Threat model, trust boundaries, protected surfaces, permissions, safe mode, plugin policy |
| [roadmap.md](roadmap.md) | Phases, deliverables, acceptance criteria, risks and open questions |
| [schema/plugin.schema.json](schema/plugin.schema.json) | JSON Schema for `plugin.json` |
| [examples/hello-plugin/plugin.json](examples/hello-plugin/plugin.json) | Minimal code plugin manifest |

## Vocabulary

- **Kernel** — the always-present host: boot, registry, installer, class loading,
  permissions, hooks, services, storage and recovery.
- **Built-in plugin** — a feature compiled into the APK. It uses the plugin contracts
  and appears in the plugin manager. Some built-ins are critical and locked.
- **External plugin** — a plugin loaded from an `.ngp` package at runtime.
- **Package** — one `.ngp` file.
- **Plugin ID** — immutable reverse-DNS identifier, for example `dev.example.hello`.
- **Contribution** — a declared UI or behavior item: settings screen, menu action,
  toolbar action, decorator.
- **Service** — a replaceable implementation of a host-defined interface.
- **Seam** — a small adapter in upstream Telegram code that calls the kernel. Seams are
  the only places where upstream files are modified.
- **Protected surface** — a screen or data set that third-party plugins cannot access:
  authentication, passcode, payments, secret chats, plugin trust UI.

## Open questions

These do not block the design, but must be settled before the corresponding release:

1. The exact legal wording of the GPL-3.0 plugin-linking exception.
2. Catalog governance: who reviews "verified" plugins, how takedowns work, and whether
   community indexes are first-class.
3. The final MIME type and catalog domain. `application/vnd.nextgram.plugin+zip` and
   `plugins.nextgram.dev` are placeholders until the domain is live.
