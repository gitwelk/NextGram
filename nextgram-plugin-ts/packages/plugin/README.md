# @nextgram/plugin

Typed SDK for NextGram Android TypeScript plugins.

- `definePlugin` installs the plugin at `globalThis.__ngp_plugin__`.
- Full host parity: `host`, `accounts`, `users`, `chats` (search/username/pin/mute/archive),
  `storage.account(id)`, `ui` dialogs (`showToast`, `showConfirm`, `showInput`, `showChoice`,
  `pickChat`, `copyToClipboard`), `appearance`, `privacy`, `deletedMessages`,
  `protectedContent`, `fonts`, `wallpapers`, `screens.openCustom`, `addMessageMenuProvider`.
- Declarative node and canvas helpers, plus `createSettingsStore`.
- Bridge wrapper with `BridgeError`.
- Value objects, permissions, limits and `validateUiTree`.
- `@nextgram/plugin/catalog` with typed constants for permissions, events, icons, theme tokens,
  common raw theme keys, screens/slots, resource allowlists and error codes.
- `@nextgram/plugin/testing` for lifecycle, screen, command, event and storage tests.
- `@nextgram/plugin/trace` for developer-mode bridge tracing.
- `llms.txt` self-contained reference for humans and AI agents.

The package has no `android.*` imports and no runtime dependencies.
