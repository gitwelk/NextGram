import {
  button,
  canvas,
  circle,
  clip,
  column,
  definePlugin,
  defineScreen,
  line,
  rect,
  restore,
  row,
  save,
  text,
  textOp,
} from "@nextgram/plugin";

interface Shape {
  readonly id: string;
  readonly label: string;
  readonly radius: number;
  readonly color: string;
  x: number;
  y: number;
}

interface CanvasGesture {
  readonly kind: "tap" | "longPress" | "drag";
  readonly phase?: "start" | "move" | "up" | "cancel";
  readonly x: number;
  readonly y: number;
}

const BOARD_WIDTH = 360;
const BOARD_HEIGHT = 360;

const shapes: Shape[] = [
  { id: "amber", label: "A", radius: 34, color: "#F5B85C", x: 80, y: 120 },
  { id: "mint", label: "B", radius: 28, color: "#5FD3B3", x: 230, y: 100 },
  { id: "violet", label: "C", radius: 40, color: "#A78BFA", x: 170, y: 250 },
];

let taps = 0;
let status = "Tap a disc to count it, drag it to move it";
let density = 1;
let dragId: string | null = null;
let dragOffsetX = 0;
let dragOffsetY = 0;

export default definePlugin({
  onLoad(context) {
    context.screens.replace(
      "chat_list",
      defineScreen({
        create(screen) {
          density = screen.density;
          return column({
            style: { padding: 16, gap: 12, background: "appearance.surface" },
            children: [
              text("Retained canvas", { style: { fontSize: 22, fontWeight: "bold" } }),
              text(status, { style: { fontSize: 14, color: "appearance.textSecondary" } }),
              canvas(
                [
                  save(),
                  clip(0, 0, BOARD_WIDTH, BOARD_HEIGHT, { radius: 24 }),
                  ...gradientBands(),
                  line(0, 180, BOARD_WIDTH, 180, "#2E4D70", 1),
                  line(180, 0, 180, BOARD_HEIGHT, "#2E4D70", 1),
                  ...shapes.flatMap((shape) => [
                    circle(shape.x, shape.y, shape.radius, shape.color),
                    textOp(shape.label, shape.x, shape.y + 7, 20, "#102033", { align: "center" }),
                  ]),
                  textOp(`TAPS ${taps}`, BOARD_WIDTH / 2, 36, 15, "#B9D2EA", { align: "center" }),
                  restore(),
                ],
                {
                  key: "canvas_board",
                  style: { width: "match", height: BOARD_HEIGHT, radius: 24 },
                  onGesture: "board",
                  onLongPress: "board_long",
                  a11y: {
                    role: "button",
                    label: "Interactive canvas with three draggable discs",
                    hint: "Tap a disc to count a tap, drag a disc to move it, long press for a bonus",
                  },
                },
              ),
              row({
                style: { gap: 8 },
                children: [
                  button("Tap check", {
                    onPress: "tap_check",
                    style: { flex: 1 },
                  }),
                  button("Reset", {
                    onPress: "reset",
                    style: { flex: 1 },
                  }),
                ],
              }),
              text(`Tap count: ${taps}`),
            ],
          });
        },
        onAction(action, _nodeKey, value) {
          if (action === "reset") {
            taps = 0;
            status = "Board reset";
            shapes[0]!.x = 80;
            shapes[0]!.y = 120;
            shapes[1]!.x = 230;
            shapes[1]!.y = 100;
            shapes[2]!.x = 170;
            shapes[2]!.y = 250;
            dragId = null;
            context.ui.invalidate();
            return;
          }
          if (action === "tap_check") {
            taps += 1;
            status = "Counted from a declarative button";
            context.ui.invalidate();
            return;
          }
          const gesture = parseCanvasGesture(value);
          if (gesture === null) {
            return;
          }
          const x = gesture.x / density;
          const y = gesture.y / density;
          if (action === "board_long") {
            const shape = hitTest(x, y);
            if (shape !== null) {
              taps += 10;
              status = `Long press on ${shape.label}: bonus +10`;
            }
            context.ui.invalidate();
            return;
          }
          if (gesture.kind === "tap") {
            const shape = hitTest(x, y);
            if (shape !== null) {
              taps += 1;
              status = `Tapped ${shape.label}`;
            } else {
              status = "Background tap";
            }
            context.ui.invalidate();
            return;
          }
          if (gesture.kind !== "drag") {
            return;
          }
          if (gesture.phase === "start") {
            const shape = hitTest(x, y);
            if (shape !== null) {
              dragId = shape.id;
              dragOffsetX = x - shape.x;
              dragOffsetY = y - shape.y;
              status = `Dragging ${shape.label}`;
            }
            return;
          }
          if (gesture.phase === "move" && dragId !== null) {
            const shape = shapes.find((candidate) => candidate.id === dragId);
            if (shape !== undefined) {
              shape.x = clamp(x - dragOffsetX, shape.radius, BOARD_WIDTH - shape.radius);
              shape.y = clamp(y - dragOffsetY, shape.radius, BOARD_HEIGHT - shape.radius);
              context.ui.invalidate();
            }
            return;
          }
          if (gesture.phase === "up" || gesture.phase === "cancel") {
            const shape = shapes.find((candidate) => candidate.id === dragId);
            if (shape !== undefined) {
              status = `${shape.label} moved to ${Math.round(shape.x)},${Math.round(shape.y)}`;
            }
            dragId = null;
            context.ui.invalidate();
          }
        },
      }),
    );
  },
});

function gradientBands(): ReturnType<typeof rect>[] {
  const bands = [
    "#14263D",
    "#172B45",
    "#1A304D",
    "#1D3555",
    "#203A5D",
    "#234065",
    "#26466D",
    "#294C75",
    "#2C527D",
    "#2F5885",
    "#325E8D",
    "#356495",
  ];
  return bands.map((color, index) => rect(0, index * 30, BOARD_WIDTH, 30, color));
}

function hitTest(x: number, y: number): Shape | null {
  for (let index = shapes.length - 1; index >= 0; index -= 1) {
    const shape = shapes[index];
    if (shape === undefined) {
      continue;
    }
    const dx = x - shape.x;
    const dy = y - shape.y;
    if (dx * dx + dy * dy <= shape.radius * shape.radius) {
      return shape;
    }
  }
  return null;
}

function clamp(value: number, minimum: number, maximum: number): number {
  return Math.min(maximum, Math.max(minimum, value));
}

function parseCanvasGesture(value: unknown): CanvasGesture | null {
  if (typeof value !== "string") {
    return null;
  }
  const parts = value.split(":");
  if (parts.length === 2 && (parts[0] === "tap" || parts[0] === "longPress")) {
    const point = parsePoint(parts[1]);
    return point === null ? null : { kind: parts[0], x: point.x, y: point.y };
  }
  if (parts.length === 3 && parts[0] === "drag" && isDragPhase(parts[1])) {
    const point = parsePoint(parts[2]);
    return point === null
      ? null
      : { kind: "drag", phase: parts[1], x: point.x, y: point.y };
  }
  return null;
}

function parsePoint(value: string | undefined): { x: number; y: number } | null {
  if (value === undefined) {
    return null;
  }
  const parts = value.split(",");
  if (parts.length !== 2) {
    return null;
  }
  const x = Number(parts[0]);
  const y = Number(parts[1]);
  return Number.isFinite(x) && Number.isFinite(y) ? { x, y } : null;
}

function isDragPhase(
  value: string | undefined,
): value is "start" | "move" | "up" | "cancel" {
  return value === "start" || value === "move"
    || value === "up" || value === "cancel";
}
