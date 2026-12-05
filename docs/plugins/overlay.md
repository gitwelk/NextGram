# Floating overlays

`ui.overlay` adds a host-owned floating layer above the app content without replacing a
screen or opening a separate window. It does not use `SYSTEM_ALERT_WINDOW`. A plugin
registers a declarative tree, the host attaches a transparent `FrameLayout` child to the
`LaunchActivity` content root and positions a small, draggable view inside it.

Use it for a mascot, a floating shortcut, a status pill or a temporary hint. Use
[screens.md](screens.md) and slots when the content belongs to a stock screen.

Status: delivered with the declarative renderer, gestures, position persistence,
protected-surface resolver and script bridge. Java, hybrid and TypeScript plugins use the
same contract.

## 1. Permission

| Permission | Risk | Required for |
| --- | --- | --- |
| `ui.overlay` | high | `AndroidHost.overlay().show` and `ctx.overlays.show` |

The permission is off by default. Consent copy:

> This plugin can draw a floating layer over the app and receive taps, long presses and
> drags on it. The layer can cover parts of the interface. Only install it from an author
> you trust.

The manifest must declare `ui.overlay` and, because overlays are a post-13.4 capability,
a `minHost` range that contains the installed host:

```json
{
  "permissions": ["ui.overlay"],
  "minHost": ">=13.4.0"
}
```

A package without the permission, or a package whose manifest uses an older host range,
is rejected at install. `show` also checks the permission at call time and again on every
refresh. A missing permission throws `PermissionDeniedException` and creates no partial
overlay. Revoking `ui.overlay` removes every live overlay of that plugin immediately.

## 2. Module and imports

```java
import dev.nextgram.plugin.v1.android.AndroidHost;
import dev.nextgram.plugin.v1.android.DeclarativeOverlayAdapter;
import dev.nextgram.plugin.v1.android.OverlayContext;
import dev.nextgram.plugin.v1.android.OverlayGesture;
import dev.nextgram.plugin.v1.android.OverlaySpec;
```

The SDK module is `nextgram-plugin-sdk-android`; the host provides it at runtime. A plugin
must not bundle it.

## 3. API

```java
public interface AndroidHost extends PlatformHost {
    Screens screens();
    OverlayHost overlay();
    Context themedContext();
    void openScreen(PluginScreen screen);
}

public interface OverlayHost {
    int MAX_OVERLAYS_PER_PLUGIN = 3;

    OverlayHandle show(OverlaySpec spec, DeclarativeOverlay overlay);
    int count();
}

public interface OverlayHandle {
    String id();
    void update();
    void dismiss();
    boolean isVisible();
}
```

`OverlaySpec` is immutable:

```java
OverlaySpec spec = OverlaySpec.builder("mascot")
        .sizeDp(96, 96)
        .marginDp(20)
        .anchor(OverlayAnchor.BOTTOM_END)
        .draggable(true)
        .build();
```

| Field | Default | Meaning |
| --- | --- | --- |
| `id` | required | Stable id inside the plugin; used as the position key |
| `widthDp`, `heightDp` | 72 | Exact touch surface, 1–480 dp |
| `marginDp` | 16 | Distance from the anchored edges, 0–256 dp |
| `anchor` | `BOTTOM_END` | `TOP_START`, `TOP_END`, `BOTTOM_START`, `BOTTOM_END`, `CENTER` |
| `draggable` | `true` | Enables drag after the system touch slop |

`show` returns a handle. `update()` asks the plugin for a fresh tree; `dismiss()` removes
the view immediately. `close` on the TypeScript registration has the same effect. At most
three overlays per plugin and twelve in total may be visible.

`OverlayContext`:

```java
public interface OverlayContext {
    Context context();
    PluginContext plugin();
    AppearanceHost appearance();
    int account();
    OverlaySpec spec();
    ScreenInsets insets();
    float density();
    float fontScale();
    boolean isDark();
    int widthPx();
    int heightPx();
    void requestLayout();
    void requestClose();
}
```

`requestLayout()` re-measures the host container. A declarative overlay rebuilds its
tree and repaints at most once per frame; a Java overlay keeps its views and only
re-measures them. `requestClose()` dismisses this overlay. The context never exposes a
dialog id, a message, a title or any secret-chat field.

`DeclarativeOverlay`:

```java
public interface DeclarativeOverlay {
    UiNode createTree(OverlayContext context);
    void onAction(String action, String nodeKey, Object value);
    void onGesture(OverlayGesture gesture, float x, float y);
    void onResume();
    void onPause();
    void onThemeChanged();
    void onAttached();
    void onDetached();
}
```

Extend `DeclarativeOverlayAdapter` when only `createTree` and `onGesture` matter. The
adapter has `offloadTreeCreation()`; return `true` to acquire the tree on a worker thread
and keep the main thread free. Script overlays do this automatically.

## 4. Gestures

The host observes touches on the overlay bounds only:

- `TAP` fires on release when the finger did not move beyond the system touch slop and no
  long press fired. `x` and `y` are local pixels inside the overlay.
- `LONG_PRESS` fires after the system long-press timeout. A later release does not emit a
  tap.
- `DRAG` fires while the finger moves, at most once every 32 ms. `x` and `y` are the new
  top-left corner in host pixels.
- `DRAG_END` fires on release after a drag.

A touch that starts outside the overlay never reaches it. The transparent container is
not clickable, so the stock UI below receives touches outside every overlay. A tap or
long press inside the overlay still lets a clickable declarative child receive its click.

## 5. Position and configuration

The host persists the dragged top-left corner per plugin and overlay id in
`nextgram_plugin_overlay_positions`, in dp. The position survives process restarts,
density changes and rotation. On restore the host clamps the overlay inside the current
content area minus status bar, navigation bar and display cutout insets. The clamp is
re-applied on every layout, so an overlay can never be dragged or restored off-screen.

Without a saved position the overlay uses its `anchor`, mirrored for RTL. `CENTER` is
centred in the available area. Position is physical in the current layout direction after
the first drag.

## 6. Lifecycle and z-order

| Host event | Overlay effect |
| --- | --- |
| `LaunchActivity.onResume` | Container is attached or reattached; views are created |
| `LaunchActivity.onPause` | All overlays are hidden and receive `onPause` |
| `LaunchActivity.onDestroy` | Container and views are destroyed; registry entries stay until unload |
| Configuration change | Insets and bounds are recomputed; positions are re-clamped |
| Theme change | Trees are re-rendered with the new theme tokens |
| `update()` | Content is re-rendered in place |
| `dismiss()` | View is removed; the position remains stored |
| Plugin unload, disable, uninstall, crash disable or safe mode | Every overlay is removed |
| Permission revocation | Every overlay without `ui.overlay` is removed |

The container is the last child of `LaunchActivity.frameLayout`, above the fragment tree
and stock chrome. Dialogs are separate windows, so they stay above overlays. Overlays do
not intercept the back gesture, the action bar or navigation.

## 7. Protected surfaces

Overlays are hidden and receive no callbacks when the current surface is protected:

- `SharedConfig.appLocked` is true or no account is active;
- login, registration, QR login, phone confirmation, two-step verification, passcode,
  biometric unlock or screen lock;
- payment, checkout, Premium, gift, Wallet or Passport;
- a secret chat;
- a call, group call or screen sharing;
- the plugin manager, installer, consent, update, safe mode, crash recovery or trust UI;
- preview and passive-preview mode.

The resolver is the same `PluginScreenPolicy` used for screen replacements. Hiding is
automatic on resume, after navigation and on every registry refresh. Overlay callbacks
receive only the overlay id, action ids, node keys and gesture coordinates. Message text,
sender names, chat titles and secret-chat identifiers are never part of the overlay
contract.

## 8. Theme, RTL and font scale

Declarative overlays use the same renderer as screens and slots. Theme tokens such as
`text.primary` and `accent` resolve from the active theme when the node is built. Radius,
padding, margin and font size are dp values; text size multiplies the system font scale.
Layout direction comes from `LocaleController.isRTL`, so rows, start/end padding and
alignment mirror in RTL. A theme change re-renders the tree.

## 9. Java example

```java
public final class MascotPlugin extends AbstractNextGramPlugin {

    private OverlayHandle mascot;

    @Override
    public void onLoad(PluginContext context) {
        AndroidHost host = context.require(AndroidHost.class);
        OverlaySpec spec = OverlaySpec.builder("mascot")
                .sizeDp(96, 96)
                .anchor(OverlayAnchor.BOTTOM_END)
                .build();
        mascot = host.overlay().show(spec, new DeclarativeOverlayAdapter() {
            @Override
            public UiNode createTree(OverlayContext overlay) {
                return UiNode.column(
                        UiNode.text("🐱"),
                        UiNode.text("meow"));
            }

            @Override
            public void onGesture(OverlayGesture gesture, float x, float y) {
                if (gesture == OverlayGesture.TAP) {
                    mascot.update();
                }
            }
        });
    }

    @Override
    public void onUnload() {
        if (mascot != null) {
            mascot.dismiss();
            mascot = null;
        }
    }
}
```

## 10. TypeScript example

```ts
export default definePlugin({
  onLoad(context) {
    let mood = "idle";
    const handle = context.overlays.show({
      id: "mascot",
      width: 96,
      height: 96,
      anchor: "bottom_end",
      create: () =>
        column({
          style: { width: "match", height: "match", align: "center", radius: 48 },
          children: [text(mood === "idle" ? "🐱" : "😸")],
        }),
      onGesture(gesture) {
        if (gesture === "tap") {
          mood = "happy";
          handle.update();
        }
      },
    });
  },
});
```

The complete example is `nextgram-plugin-ts/examples/ts-mascot`. It shows a cat in a
circle, persists a pet counter, changes mood on tap and long press and remembers its
dragged position.

```sh
nextgram-plugin build
nextgram-plugin pack --unsigned
nextgram-plugin verify build/*.ngp
```

## 11. Script bridge

TypeScript uses the same permission and limits through `ctx.overlays`. Internally the host
renders `__ngp_render("overlay", ...)` and dispatches declarative actions through
`__ngp_overlay_action(id, action, nodeKey, value)`. Gestures arrive as the reserved
`__gesture` action with `{ "gesture": "tap|long_press|drag|drag_end", "x": ..., "y": ... }`.
The prelude maps them to the `onGesture` handler. A script may keep at most three live
handles.

## 12. Limits and failure behavior

- 3 overlays per plugin, 12 in total; a fourth throws `IllegalArgumentException`.
- 480 dp maximum side, 10,000 nodes and the standard declarative-tree limits.
- A factory or tree exception is caught by `PluginGuard`; the overlay stays empty and the
  failure counts toward the automatic plugin disable threshold.
- A slow tree acquisition is off the main thread for script overlays. A tree built on the
  main thread should return within 100 ms.
- Overlays are not a security boundary. A malicious DEX plugin can still attempt
  reflection; see [security.md](security.md).

For screens and slots, see [screens.md](screens.md). For theme tokens, see
[themes.md](themes.md).
