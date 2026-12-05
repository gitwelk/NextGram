# Retained canvas

Replaces `chat_list` with a canvas screen built from a retained display list. The host
draws the ops without calling JavaScript during measure or draw; taps, long presses and
drags arrive as UI actions after the frame.

```sh
pnpm install
pnpm --filter nextgram-example-ts-canvas build
pnpm --filter nextgram-example-ts-canvas run pack
nextgram-plugin verify build/*.ngp
```

## What to try

| Gesture | Reaction |
| --- | --- |
| Tap a disc | Hit-tests the disc and increments the tap count |
| Drag a disc | Hits the disc on the drag start point and moves it while the pointer is held |
| Long press a disc | Adds a bonus and updates the status line |
| Tap the background | Reports a background tap |
| `Reset` | Restores the three discs and the counter |

The canvas payload is a string in the form `tap:x,y`, `longPress:x,y` or
`drag:start|move|up|cancel:x,y`, with pixel coordinates. The example converts to dp with
`context.density` before hit-testing, because canvas ops use dp.

The display list uses solid bands as a gradient stand-in: v1 canvas ops do not include a
gradient primitive. `path` and `image` ops exist in the model but the host currently
draws neither, so this example does not use them.

The screen is deliberately static between gestures: the retained list is rebuilt only
after an action calls `context.ui.invalidate()`.
