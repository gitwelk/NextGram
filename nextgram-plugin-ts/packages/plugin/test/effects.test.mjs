import test from "node:test";
import assert from "node:assert/strict";
import { card, isGesturePayload } from "../dist/index.js";

test("declarative effect options reach the node", () => {
  const node = card({
    key: "demo",
    enter: { effect: "slide", direction: "up", distance: 24, duration: 240 },
    animate: { effect: "scale", scale: 1.05, repeat: 2 },
    press: { scale: 0.96, alpha: 0.9, duration: 80 },
    haptic: "success",
    longPressHaptic: "warning",
    onSwipe: "dismiss",
    onDoubleTap: "like",
    onTouch: "track",
    style: { backdropBlur: 18, scrim: "#33000000", dim: 0.2 },
  });
  assert.equal(node.enter?.effect, "slide");
  assert.equal(node.animate?.repeat, 2);
  assert.equal(node.press?.scale, 0.96);
  assert.equal(node.haptic, "success");
  assert.equal(node.longPressHaptic, "warning");
  assert.equal(node.onSwipe, "dismiss");
  assert.equal(node.onDoubleTap, "like");
  assert.equal(node.onTouch, "track");
  assert.equal(node.style?.backdropBlur, 18);
  assert.equal(node.style?.dim, 0.2);
});

test("gesture payload guard accepts host payloads", () => {
  assert.equal(
    isGesturePayload({ action: "swipe", x: 12, y: 30, pressure: 0.5, direction: "end", velocity: 900 }),
    true,
  );
  assert.equal(isGesturePayload({ action: "up", x: 1, y: 2, pressure: 0 }), true);
});

test("gesture payload guard rejects foreign values", () => {
  assert.equal(isGesturePayload(null), false);
  assert.equal(isGesturePayload("swipe"), false);
  assert.equal(isGesturePayload({ action: "swipe", x: 1 }), false);
});
