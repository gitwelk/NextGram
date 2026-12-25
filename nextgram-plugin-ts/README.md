# NextGram plugin TypeScript toolchain

Typed SDK and build toolchain for NextGram Android plugins. TypeScript is the primary
plugin language; Java and hybrid packages are supported by the same manifest and
package format.

## Packages

| Package | Purpose |
| --- | --- |
| `@nextgram/plugin` | Typed bridge, host parity APIs, catalogs (`./catalog`), `createSettingsStore`, declarative UI nodes, value objects, limits and validators |
| `@nextgram/cli` | `nextgram-plugin` init, doctor, inspect, keygen, build, pack, sign, verify and dev commands |

Node.js 22 or newer is required. The workspace uses pnpm.

```sh
pnpm install
pnpm typecheck
pnpm test
pnpm build
pnpm contract
pnpm schema
pnpm catalog
```

## Quick start

```ts
import { button, column, definePlugin, text } from "@nextgram/plugin";

export default definePlugin({
  async onLoad(context) {
    context.screens.replace("chat_list", {
      create: () =>
        column({
          style: { padding: 16, gap: 8 },
          children: [
            text("Custom chat list", { style: { fontSize: 20, fontWeight: "bold" } }),
            button("Settings", { onPress: "open_settings" }),
          ],
        }),
      onAction(action) {
        if (action === "open_settings") {
          context.navigation.openSettings();
        }
      },
    });
  },
});
```

`definePlugin` assigns the plugin object to `globalThis.__ngp_plugin__` at evaluation
time. The CLI emits a single IIFE at `script/main.js`; the host evaluates it once,
reads the global and calls `onLoad`.

All host calls go through `globalThis.__ngp`:

```ts
interface NgpBridge {
  call(method: string, payload: string): Promise<string>;
  emit(event: string, payload: string): void;
  log(level: "debug" | "info" | "warn" | "error", message: string): void;
  ready(): void;
}
```

Failures surface as `BridgeError` with `code`, `message` and `data`.

## Declarative UI

Every node type in the v1 contract is available as a helper: `column`, `row`, `stack`,
`scroll`, `list`, `grid`, `text`, `richText`, `image`, `icon`, `button`,
`iconButton`, `settingsPage`, `settingsSection`, `textField`, `numberField`, `toggle`,
`slider`, `select`, `checkbox`, `spacer`, `divider`, `card`, `avatar`, `badge`,
`progress` and `canvas`.

Canvas display lists use `save`, `restore`, `translate`, `rotate`, `scale`, `alpha`,
`rect`, `circle`, `line`, `path`, `textOp`, `imageOp` and `clip`.

`validateUiTree` enforces 10,000 nodes, depth 64, 10,000 characters per string,
10,000 canvas ops and the 2 MB/4 MB serialized limits.

## Localization

Ship `i18n/default.json` plus optional `i18n/<locale>.json` files as flat string maps.
Prefix a declarative text value with `@` to look up a key; `@@` escapes a literal `@`.
A missing key falls back to the default map and then to the key text. The host
re-renders screens, slots and overlays when the locale or layout direction changes, so
keys are resolved at tree-build time rather than baked into the bundle.

## Developer tools

`@nextgram/plugin/testing` provides a Node-only fake host for screens, commands, events
and storage. `@nextgram/plugin/catalog` exports typed constants for permissions, events,
icons, semantic theme tokens, common raw theme keys, screens/slots and error codes.
`@nextgram/plugin/trace` reads the developer-mode bridge trace. The SDK contract,
schema and catalog checks are reproducible offline:

```sh
pnpm contract:check
pnpm schema:check
pnpm catalog:check
```

A self-contained reference for humans and AI agents is generated at
`packages/plugin/llms.txt` and `docs/plugins/llms.txt`.

See [docs/plugins/developer-tools.md](../docs/plugins/developer-tools.md) for the full
API, privacy rules and examples.

## CLI

```sh
nextgram-plugin init    [dir] --id com.example.hello --template settings
nextgram-plugin doctor  [root] [--json]
nextgram-plugin inspect [topic] [namespace] [--json]
nextgram-plugin keygen  [--out keys] [--type ec|rsa]
nextgram-plugin build   [root] [--out script/main.js]
nextgram-plugin pack    [root] --out package.ngp --key key.pem --cert cert.pem
nextgram-plugin verify  package.ngp
nextgram-plugin dev     [root] --push
```

`init` scaffolds standalone `ts`, `java` and `hybrid` projects (`basic`, `settings`,
`commands`, `appearance`, `screen`, `overlay`, `hybrid`). `doctor` validates
`plugin.json`, assets, `i18n/*.json` and statically checks `src/` API usage against
declared permissions. `inspect` queries the bundled `sdk-catalog.json`,
`sdk-contract.json` and `llms.txt` (`permissions`, `events`, `icons`, `theme-tokens`,
`theme-keys`, `screens`, `slots`, `ui-nodes`, `resources`, `errors`, `limits`,
`api [namespace]`, `llms`). `keygen` generates an EC P-256 or RSA-2048 key and
self-signed X.509 certificate with its SHA-256 fingerprint.

`build`:

- validates `plugin.json`;
- runs `tsc --noEmit` when a compiler is available;
- bundles with esbuild as `format=iife`, `platform=neutral`, `target=es2020`;
- rejects `node:*` and bare Node built-ins, dynamic imports, `require`,
  `module.exports`, runtime ESM and Node globals;
- enforces an 8 MB bundle limit and requires `__ngp_plugin__` in the output.

`pack` builds, collects `plugin.json`, `assets/**`, `script/main.js`, `LICENSE`,
`README.md`, `CHANGELOG.md`, `i18n/**` and an optional
`android/dex/classes.dex`, then writes a deterministic `.ngp` ZIP. Signed packages
contain:

- `META-INF/MANIFEST.MF` with a SHA-256 digest for every content entry;
- `META-INF/NGP.SF` with `SHA-256-Digest-Manifest`;
- `META-INF/NGP.RSA` (or `META-INF/NGP.EC` for EC keys) with a PKCS#7
  detached signature over `NGP.SF`.

Signing requires OpenSSL and RSA (>= 2048) or EC (>= P-256) PEM files. Pass
`--unsigned` for developer mode.

`verify` mirrors the host checks: allowed roots, manifest fields, 64 MB package,
192 MB uncompressed, 8 MB script, 32 MB DEX, prohibited extensions, nested archives,
icon dimensions, DEX magic and SHA-256 signature coverage.

## Manifest

Required: `format: "ngp"`, `formatVersion: 1`, `id`, `name`, semver `version`,
positive `versionCode`, `kind`, `api: 1`, `platforms`, `description`, `author.name`,
`license`, `icon`.

| Kind | Payload | Entry point |
| --- | --- | --- |
| `ts` / `script` | `script/main.js` | `__ngp_plugin__` |
| `java` / `code` | `android/dex/classes.dex` | `entrypoints.android` |
| `hybrid` | both | script plus `entrypoints.android` |

`minHost` is mandatory for TypeScript and hybrid packages and for any capability
added by the v1 SDK release: `ui.resources`, `ui.strings`, `ui.overlay`,
`messages.react`, `messages.automation`, `messages.deleted`, `protected.content`,
`chats.members.read`, `chats.create`, `chats.join`, `chats.admin`, `internal.access`,
`media.playback`, `media.record`, `media.camera`, `media.tts`, `privacy.control`,
`clipboard.read`, `clipboard.write`, `location`, `files.read` and `files.write`.
Supported range forms are exact, caret, tilde, comparators and whitespace-separated
ranges. `*` and `||` are rejected.

`nativeMethods` entries match `^[a-zA-Z][a-zA-Z0-9_]{0,63}$`. `resources` accepts
`font`, `sound`, `wallpaper`, `icon`, `strings`, `haptics`, `motion` and `chrome`.

## Repository layout

```text
packages/plugin      @nextgram/plugin SDK
packages/cli         @nextgram/cli
templates/           typescript, java and hybrid starters
examples/            ts-screen, ts-admin, ts-admin-commands, ts-automation, ts-resources, ts-slot, hybrid-internal
contracts/           generated sdk-contract.json
scripts/             contract generator
```

## Limits

| Item | Limit |
| --- | --- |
| Package | 64 MB |
| Uncompressed | 192 MB |
| `script/main.js` | 8 MB |
| `classes.dex` | 32 MB |
| UI tree | 10,000 nodes, depth 64 |
| UI string | 10,000 characters |
| Canvas display list | 10,000 ops |

The CLI has no runtime dependency on the Android app. The SDK contains no
`android.*` imports and no Java objects cross the bridge.
