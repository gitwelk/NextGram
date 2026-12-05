# Declarative effects

Replaces `chat_list` with a screen that exercises declarative animations, haptics,
blurred layers and touch gestures. Requires `ui.screens`, `ui.chatlist` and
`chats.read`.

```sh
pnpm install
pnpm --filter nextgram-example-ts-effects build
pnpm --filter nextgram-example-ts-effects run pack
nextgram-plugin verify build/*.ngp
```

## What to try

| Gesture | Reaction |
| --- | --- |
| Tap the card | Press scale animation and a `tap` haptic |
| Double tap | `like` action with a `doubleTap` payload |
| Long press | `success` haptic and a `celebrate` action |
| Swipe the card | `dismiss` action with direction and velocity |
| Dismiss / Reset | `warning` and `selection` haptics on the buttons |

Every action is printed with `context.logger`, so `adb logcat -s
ngp/dev.nextgram.example.effects` shows the gesture payloads. Declarative trees
are static: the dismissed card and reset state appear the next time the screen is
built, for example after switching tabs and returning.

The card slides in with `enter`, the `LIVE` badge pulses with `animate`, and the
background layer fades in. The blurred panel uses `backdropBlur`, `scrim` and `dim`;
on Android 12+ the host applies a `RenderEffect`, older devices use the scrim.
