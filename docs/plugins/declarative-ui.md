# Declarative UI

TypeScript plugins describe screens and slots as a JSON tree. The host renders the tree
into framework views, owns lifecycle, insets, back, rotation and recreation, and never
runs plugin code during measure or draw.

Java plugins may also return a tree through `DeclarativeScreen` and
`DeclarativeSlot`. Real `android.view.View` objects remain available to Java and hybrid
plugins through `PluginScreen` and `SlotContribution`.

## 1. Node model

Every node has an optional `key`, a `style`, an `a11y` block, `onLongPress`, `testId`
and one of these `type` values:

| Group | Types |
| --- | --- |
| Layout | `column`, `row`, `stack`, `scroll`, `list`, `grid` |
| Text | `text`, `richText` |
| Media | `image`, `icon`, `avatar` |
| Actions | `button`, `iconButton` |
| Forms | `textField`, `numberField`, `switch`, `slider`, `select`, `checkbox` |
| Decoration | `spacer`, `divider`, `card`, `badge`, `progress` |
| Custom drawing | `canvas` |
| Settings | `settingsPage` (opens a nested settings screen), `section` (section header) |

`list` takes `items` and an optional `itemHeight`; `grid` takes `items` and a positive
`columns`. A `button` or `iconButton` must declare `onPress`. Interactive nodes should
declare an accessibility label.

Limits are enforced before attach:

| Item | Limit |
| --- | --- |
| Nodes per tree | 10,000 |
| Depth | 64 |
| String length | 10,000 characters |
| Canvas operations | 10,000 |
| Serialized tree | 2 MB |

An invalid tree falls back to the stock surface and counts toward the plugin failure
budget.

## 2. Style

Sizes are dp except font sizes, which are sp and are multiplied by the current font
scale. Colors accept `#AARRGGBB`, `#RRGGBB`, semantic tokens from `AppearancePalette`
such as `window.background`, `accent`, `text.primary` and `danger`, and plugin custom
colors as `custom.<key>`. There is no `appearance.*` alias and no border color token.

```ts
interface Style {
  width?: number | "match" | "wrap";
  height?: number | "match" | "wrap";
  minWidth?: number; minHeight?: number; maxWidth?: number; maxHeight?: number;
  padding?: number | Insets; margin?: number | Insets;
  gap?: number; flex?: number;
  align?: "start" | "center" | "end" | "stretch";
  justify?: "start" | "center" | "end" | "spaceBetween" | "spaceAround";
  background?: string; color?: string; border?: Border; radius?: number;
  fontSize?: number; fontWeight?: "regular" | "medium" | "bold";
  fontFamily?: string; textAlign?: "start" | "center" | "end";
  opacity?: number; elevation?: number; visibility?: "visible" | "hidden" | "gone";
  backdropBlur?: number; scrim?: string; dim?: number;
}
```

Use `start`/`end`, never left/right, so the same tree works in RTL. Do not hardcode
pixel values; the host applies density and font scale.

## 3. Actions and state

`onPress`, `onChange`, `onLongPress` and `onGesture` are action ids, not functions.
The host sends `{ action, nodeKey, value }` to the screen or slot handler:

```ts
ctx.screens.replace("chat_list", {
  create: (screen) => column({
    style: { padding: 16, gap: 8 },
    children: [
      text(`Screen: ${screen.key}`),
      button("Refresh", { onPress: "refresh" }),
    ],
  }),
  onAction(action, nodeKey, value) {
    if (action === "refresh") ctx.ui.invalidate();
  },
});
```

The host rebuilds the tree on each invalidation; node `key` values identify actions and
tests, not a keyed diff. `ctx.ui.invalidate()` coalesces rerenders to at most one per
frame. A large list should request bounded pages with `ctx.ui.page(...)` instead of
putting thousands of nodes in one tree.

## 4. Canvas

A `canvas` node carries a retained display list. The host draws it without calling
JavaScript during draw. Supported operations: `save`, `restore`, `translate`, `rotate`,
`scale`, `alpha`, `rect`, `circle`, `line`, `path`, `text`, `image` and `clip`. The
current host draws `rect`, `circle`, `line`, `text` and `clip`; `path` and `image` are
reserved for a later host revision. There is no gradient primitive; draw bands or
overlapping shapes instead.

```ts
canvas([
  rect(0, 0, 200, 120, "window.background", { radius: 16 }),
  circle(60, 60, 32, "accent"),
  textOp("42", 60, 68, 18, "#FFFFFF", { align: "center" }),
], { onGesture: "chart_tap" });
```

Gestures are hit-tested by the host and delivered as UI actions. The action value is a
string with pixel coordinates: `tap:x,y`, `longPress:x,y`, or
`drag:start|move|up|cancel:x,y`. Convert to dp with `context.density` before
comparing with canvas ops. A canvas without accessibility labels fails the demo review:
provide a label on the node or an adjacent text description.

## 5. Screens and slots

```ts
ctx.screens.replace("chat_list", handler);
ctx.screens.addSlot("chat_list_footer", {
  id: "compose",
  height: "wrap",
  order: 10,
  create: () => button("Compose", { onPress: "compose" }),
  onAction(action) { /* ... */ },
});
```

The catalogue and required permissions are listed in [screens.md](screens.md). A
registration is rejected with `E_PERMISSION` when either `ui.screens` or the screen's
content permissions are missing. Protected surfaces are never replaceable.

Settings entries accept the same declarative tree. The host maps `section`, `text`,
`divider`, `switch`, `checkbox`, `textField` (including `multiline`), `numberField`,
`slider`, `select` and `button` nodes to native settings rows; `switch`, `checkbox`,
`slider`, `button` and `settingsPage` accept an optional `subtitle`, and `column`/`scroll`
containers are flattened. Pure visual subtrees (`card`, `row`, `stack`, `grid`, `list`,
`image`, `icon`, `avatar`, `progress`, `canvas`, and styled `richText`) render directly
inside settings sections as declarative previews. `settingsPage` opens a nested settings
screen with the same preference namespace and a trailing navigation chevron. Rows accept
an optional `IconRef` through the `icon` option, and preview images support
`data:image/...`, plugin `assets/...`, and `icon://...` host icons. Row keys are storage
keys, and an action is dispatched back to the entry when a row changes, a button is
pressed, or a preview control fires an action.

```ts
ctx.contributions.addSettingsEntry({
  id: "general",
  title: "My plugin",
  screen: () => column({
    children: [
      toggle(true, { key: "enabled", text: "Enabled", onChange: "enabled" }),
      textField("en", { key: "target", placeholder: "Target language", onChange: "target" }),
    ],
  }),
});
```

## 6. Localization and accessibility

### 6.1 Package maps

A plugin may ship flat string maps under `i18n/`:

```text
i18n/
  default.json       required fallback map
  ru.json            BCP-47 locale map
  pt-BR.json         region-specific locale map
```

Each file is a flat JSON object whose values are strings, up to 128 KB per file. Keys
are shared across all files; a locale file only lists overrides.
Malformed files are ignored and behave as an empty map.

### 6.2 Resolution contract

Every declarative text value is resolved when the host builds the view tree:

- a value that does not start with `@` is used verbatim;
- `@key` looks up `key` in the current locale map, then in `default.json`;
- `@@` escapes a literal `@`: `@@key` renders `@key` and `@@` renders `@`;
- when neither map contains the key, the literal key text is rendered without the
  marker (`@missing.key` becomes `missing.key`);
- a translated value is not resolved a second time;
- the rule applies to `text`, `richText` spans, `button` labels, `textField` values and
  placeholders, `checkbox` and `badge` text, `select` option labels, canvas text ops
  and `a11y` labels, hints and state descriptions.

The locale comes from the Android `Resources` configuration (the first locale in the
current configuration). The host tries the full BCP-47 tag (`pt-BR`), then its language
(`pt`). Locale file names are matched case-insensitively.

### 6.3 Locale changes

The host re-renders screens, slots and overlays when the locale tag or layout direction
changes. Trees are rebuilt from the plugin; keys are not baked into the installed
bundle. An in-app language change therefore needs no process restart. Plugins still
receive `onThemeChanged` separately for theme updates.

### 6.4 Accessibility

Nodes accept `role`, `label`, `hint`, `stateDescription`, `focusable` and `focusOrder`.
The host keeps the system back gesture and offers `onBackPressed` to the plugin first.
Test TalkBack, keyboard navigation, RTL and 200% font scale on every shipped screen.
