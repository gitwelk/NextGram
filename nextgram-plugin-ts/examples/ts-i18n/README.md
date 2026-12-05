# Localized chat list

Replaces `chat_list` with a screen whose text comes from flat i18n maps:

- `i18n/default.json` is the fallback map;
- `i18n/ru.json` is used when the current Android locale is Russian;
- `@title` resolves a key, `@@username` renders the literal `@username`, and
  `@missing.key` falls back to `missing.key` when neither map has the key;
- `@only.default` is present only in the default map, so it falls back there under
  Russian.

```sh
pnpm install
pnpm --filter nextgram-example-ts-i18n build
pnpm --filter nextgram-example-ts-i18n run pack
nextgram-plugin verify build/*.ngp
```

## What to try

Switch the system or in-app language to Russian and back. The screen is rebuilt with
the new locale without an app restart. The button also changes local state and rebuilds
the tree, which proves keys are resolved on every build rather than baked into the
bundle.

The example shows four probe lines below the divider:

| Text in the plugin | Expected result |
| --- | --- |
| `@probe.localized` | Russian in `ru`, English in other locales |
| `@only.default` | Default English text under every locale |
| `@@username` | Literal `@username` |
| `@missing.key` | Literal `missing.key` |
