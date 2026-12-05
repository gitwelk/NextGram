import {
  badge,
  button,
  canvas,
  card,
  circle,
  clip,
  column,
  definePlugin,
  defineScreen,
  isGesturePayload,
  rect,
  row,
  stack,
  text,
} from "@nextgram/plugin";

export default definePlugin({
  onLoad(context) {
    let dismissals = 0;
    let dismissed = false;
    let gesture = "none";

    context.screens.replace(
      "chat_list",
      defineScreen({
        create: () => {
          const panel = stack({
            key: "blur_panel",
            style: { width: "match", height: 168, radius: 22 },
            children: [
              canvas(
                [
                  clip(0, 0, 360, 168, { radius: 22 }),
                  rect(0, 0, 360, 168, "#3A1F4D", { radius: 22 }),
                  circle(56, 36, 58, "#7A4DE8"),
                  circle(300, 140, 78, "#1FB6A6"),
                  circle(210, 70, 36, "#F7B267"),
                ],
                {
                  key: "blur_backdrop",
                  style: {
                    width: "match",
                    height: "match",
                    radius: 22,
                    backdropBlur: 22,
                    scrim: "#3D000000",
                    dim: 0.12,
                  },
                },
              ),
              column({
                style: { padding: 18, gap: 4 },
                children: [
                  text("Blurred panel", {
                    style: { fontSize: 18, fontWeight: "bold", color: "#FFFFFFFF" },
                  }),
                  text("Android 12+ blurs this layer. Older versions draw a scrim instead.", {
                    style: { fontSize: 13, color: "#E6FFFFFF" },
                  }),
                ],
              }),
            ],
          });

          const effectCard = card({
            key: "effect_card",
            style: {
              padding: 18,
              gap: 4,
              radius: 18,
              background: "#D91B2432",
              border: { width: 1, color: "#33FFFFFF", radius: 18 },
            },
            enter: { effect: "slide", direction: "up", distance: 30, duration: 280 },
            press: { scale: 0.97, alpha: 0.92, duration: 90 },
            haptic: "tap",
            longPressHaptic: "success",
            onPress: "bump",
            onLongPress: "celebrate",
            onDoubleTap: "like",
            onSwipe: "dismiss",
            onTouch: "track",
            a11y: {
              role: "button",
              label: "Effects card",
              hint: "Tap, double tap, long press or swipe",
            },
            children: [
              text("Tap · double tap · long press · swipe", {
                style: { fontSize: 15, fontWeight: "bold", color: "#FFFFFFFF" },
              }),
              text("Swipe right to dismiss, double tap to like.", {
                style: { fontSize: 13, color: "#CCFFFFFF" },
              }),
              text("Gestures are written to the plugin log.", {
                style: { fontSize: 12, color: "#99FFFFFF" },
              }),
            ],
          });

          return stack({
            style: { background: "appearance.surface" },
            children: [
              canvas(
                [
                  circle(40, 120, 140, "#E6ECFA"),
                  circle(320, 520, 120, "#E2F3ED"),
                  circle(180, 320, 90, "#EFE8FA"),
                ],
                {
                  key: "screen_background",
                  style: { width: "match", height: "match" },
                  enter: { effect: "fade", duration: 400 },
                },
              ),
              column({
                style: {
                  width: "match",
                  height: "match",
                  padding: 20,
                  gap: 14,
                  justify: "center",
                },
                children: [
                  row({
                    style: { gap: 8, align: "center" },
                    children: [
                      text("Declarative effects", {
                        style: { fontSize: 22, fontWeight: "bold" },
                      }),
                      badge("LIVE", {
                        animate: { effect: "scale", scale: 1.12, duration: 650, repeat: 3 },
                      }),
                    ],
                  }),
                  panel,
                  dismissed
                    ? text(`Card dismissed by ${dismissals} swipe. Reopen the screen to restore.`, {
                        style: { fontSize: 15 },
                      })
                    : effectCard,
                  row({
                    style: { gap: 8 },
                    children: [
                      button("Dismiss", {
                        onPress: "dismiss",
                        haptic: "warning",
                        style: { flex: 1 },
                      }),
                      button("Reset", {
                        onPress: "reset",
                        haptic: "selection",
                        style: { flex: 1 },
                      }),
                    ],
                  }),
                ],
              }),
            ],
          });
        },
        onAction(action, _nodeKey, value) {
          if (action === "bump") {
            gesture = "tap";
          } else if (action === "like") {
            gesture = "double tap";
          } else if (action === "celebrate") {
            gesture = "long press";
          } else if (action === "dismiss") {
            dismissals += 1;
            dismissed = true;
            gesture = isGesturePayload(value) && value.direction
              ? `swipe ${value.direction}`
              : "dismiss";
          } else if (action === "track" && isGesturePayload(value)) {
            gesture = `touch ${value.action}`;
          } else if (action === "reset") {
            dismissals = 0;
            dismissed = false;
            gesture = "none";
          }
          context.logger.info(`effects action: ${action} (${gesture})`);
          context.ui.invalidate();
        },
      }),
    );
  },
});
