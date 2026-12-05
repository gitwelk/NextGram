# Floating mascot

Shows a cat in a circle above the app content. The overlay is draggable, reacts to taps
and long presses, and the host remembers its position per plugin and overlay id.

Requires `ui.overlay` and `minHost >=13.4.0`.

```sh
pnpm install
pnpm --filter nextgram-example-ts-mascot build
pnpm --filter nextgram-example-ts-mascot pack
nextgram-plugin verify build/*.ngp
```

## Gestures

| Gesture | Reaction |
| --- | --- |
| Tap | Cat becomes happy, increments the persisted pet counter and shows `purr` |
| Long press | Switches between sleepy (`zzz`) and idle (`meow`) |
| Drag | Moves the circle after the system touch slop; the position is saved |
| Restart / rotation | The saved position is restored and clamped to the screen |

The overlay is hidden on protected surfaces (secret chats, passcode lock, calls,
payments, login, installer and plugin manager) and while the app is in the background.
It never receives message text, chat titles or secret-chat data.

## Layout

- `width` and `height` are dp and bound the touch surface exactly.
- `anchor` is `bottom_end` by default and mirrors in RTL.
- The host clamps the circle inside system bar insets.
- At most three overlays per plugin are allowed; this example shows one.
