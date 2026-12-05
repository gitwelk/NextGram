# @nextgram/plugin

Typed SDK for NextGram Android TypeScript plugins.

- `definePlugin` installs the plugin at `globalThis.__ngp_plugin__`.
- Declarative node and canvas helpers.
- Bridge wrapper with `BridgeError`.
- Value objects, permissions, limits and `validateUiTree`.
- `@nextgram/plugin/testing` for lifecycle, screen, command, event and storage tests.
- `@nextgram/plugin/trace` for developer-mode bridge tracing.

The package has no `android.*` imports and no runtime dependencies.
