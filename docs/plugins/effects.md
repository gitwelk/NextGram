# Effects, haptics and gestures

Declarative nodes can animate, play haptics, blur their layer and receive touch
gestures. Everything runs in host code: no plugin JavaScript executes during
measure, layout or draw.

All properties below are optional and work on any node in a screen, slot or
overlay tree. Screen-level effects are expressed on the root node of the tree.

## 1. Motion

```ts
interface Motion {
  readonly effect: "fade" | "slide" | "scale";
  readonly duration?: number;
  readonly delay?: number;
  readonly distance?: number;
  readonly scale?: number;
  readonly direction?: "start" | "end" | "up" | "down";
  readonly repeat?: number;
  readonly easing?: "linear" | "decelerate" | "accelerate" | "overshoot";
}

interface PressFeedback {
  readonly scale?: number;
  readonly alpha?: number;
  readonly duration?: number;
}
```

| Property | When it runs | Defaults |
| --- | --- | --- |
| `enter` | Once, when the node is attached | `fade`, 200 ms, no delay |
| `animate` | On attach; `fade` and `scale` repeat `repeat` cycles (0 and 1 mean one cycle), `slide` runs once as an enter animation and ignores `repeat` | `fade` |
| `press` | On touch down, restored on touch up or cancel | scale `0.96`, 90 ms |

`enter.distance` is dp and applies to `slide`; `enter.scale` is the starting scale
for `scale`, where `0.92` means the node grows from 92%. For `animate` the `scale`
value is the peak of the pulse. `direction` mirrors in RTL.

```ts
card({
  enter: { effect: "slide", direction: "up", distance: 28, duration: 260 },
  press: { scale: 0.97, duration: 90 },
  haptic: "tap",
  children: [text("Tap me")],
});
```

Limits are validated before attach: duration and delay up to 3 s, slide distance
up to 400 dp, scale from 0.05 to 4, and at most 10 repeat cycles. Out-of-range
values reject the tree and count toward the plugin failure budget.

The host skips motion when the system animator duration scale is zero or the
device is in power-save mode. The final state is then applied immediately, so
content never stays invisible.

## 2. Haptics

```ts
haptic?: "tap" | "selection" | "longPress" | "success" | "warning" | "error";
longPressHaptic?: "tap" | "selection" | "longPress" | "success" | "warning" | "error";
```

`haptic` plays on touch up for a tap and `longPressHaptic` when a long press is
recognized. Haptics use the platform feedback API; the system Touch feedback and
haptics settings are respected because the host does not bypass the global
setting. Devices without a vibrator simply do nothing.

The host maps roles to platform constants and falls back to older constants on
API levels below 30:

| Role | Intent |
| --- | --- |
| `tap` | Keyboard-like tap |
| `selection` | Clock tick for selection changes |
| `longPress` | Long-press buzz |
| `success` | Confirmation |
| `warning` | Gesture end / soft warning |
| `error` | Rejection |

## 3. Blur, scrim and dim

```ts
interface Style {
  backdropBlur?: number;
  scrim?: string;
  dim?: number;
}
```

| Property | Meaning |
| --- | --- |
| `backdropBlur` | Blur radius in dp, 0–100. Applies a `RenderEffect` blur to the node layer on Android 12 (API 31) and newer. |
| `scrim` | Colour drawn over the node content. Accepts `#AARRGGBB`, `#RRGGBB` or appearance tokens. |
| `dim` | Black overlay from 0 to 1, drawn over the node content. |

On API levels below 31 the blur is replaced by a translucent scrim (unless an
explicit `scrim` or `dim` is already set), so the hierarchy never depends on a
missing platform feature. The blur is a GPU layer effect on the node's own
content: keep it on decorative background nodes (a `canvas`, an `image` or a
dedicated `stack` layer) and place text in a sibling node so the text stays
sharp. It softens that decoration; it does not sample the screen behind the
node. Each blurred node costs one offscreen layer; avoid blurring long lists or
more than a couple of nodes per screen.

`scrim` and `dim` are foreground overlays: they tint children of the node too.
Put them on a dedicated layer when only the surface should be tinted. They work
on every API level and compose with an existing background, border and radius.

```ts
stack({
  style: { width: "match", height: 160, radius: 20 },
  children: [
    canvas([rect(0, 0, 320, 160, "#3A1F4D", { radius: 20 })], {
      style: {
        width: "match",
        height: "match",
        radius: 20,
        backdropBlur: 20,
        scrim: "#33000000",
        dim: 0.1,
      },
    }),
    column({ style: { padding: 16 }, children: [text("Frosted panel")] }),
  ],
});
```

## 4. Touch gestures

| Property | Fires when |
| --- | --- |
| `onPress` | The node is tapped. `button` and `iconButton` use the native click path; other nodes use the host tap detector. |
| `onLongPress` | The touch is held beyond the platform long-press timeout. |
| `onSwipe` | A fling leaves the node bounds with enough travel. |
| `onDoubleTap` | Two taps within the platform double-tap timeout. |
| `onTouch` | Raw `down`, `move`, `up` and `cancel` phases. |

All five are action ids. The host delivers them through the usual screen, slot or
overlay action queue, so the callback runs on the plugin script thread rather
than the UI thread.

Touch and gesture actions receive a payload:

```ts
interface GesturePayload {
  readonly action: "down" | "move" | "up" | "cancel" | "swipe" | "doubleTap" | "longPress";
  readonly x: number;
  readonly y: number;
  readonly pressure: number;
  readonly direction?: "start" | "end" | "up" | "down";
  readonly velocity?: number;
}
```

`x` and `y` are dp relative to the node, `pressure` is 0–1, `direction` and
`velocity` (dp/s) are present for swipes. Use `isGesturePayload(value)` to narrow
the `unknown` action value.

```ts
onAction(action, nodeKey, value) {
  if (action === "dismiss" && isGesturePayload(value) && value.action === "swipe") {
    ctx.ui.invalidate();
  }
}
```

Hit-testing is per node: a gesture is delivered only if the initial `down` was
inside the node's bounds. Gestures do not consume the event, so native buttons,
switches and scrolling keep working. When a node has `onDoubleTap`, its
`onPress` waits for the double-tap timeout: a single tap fires `onPress` once and
a double tap fires only `onDoubleTap`. Raw `move` events are throttled to about
50 ms to keep the bridge queue bounded. Touch actions on `canvas` keep the
existing canvas gesture path.

## 5. Example

`nextgram-plugin-ts/examples/ts-effects` builds a `chat_list` screen with a
sliding card, a pulsing badge, a blurred panel, tap/long-press haptics and
swipe/double-tap actions:

```sh
cd nextgram-plugin-ts
pnpm install
pnpm --filter nextgram-example-ts-effects build
pnpm --filter nextgram-example-ts-effects run pack
nextgram-plugin verify examples/ts-effects/build/*.ngp
```
