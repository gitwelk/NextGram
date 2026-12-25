import {
  MAX_CANVAS_OPS,
  MAX_CANVAS_SERIALIZED_BYTES,
  MAX_STRING_LENGTH,
  MAX_UI_DEPTH,
  MAX_UI_NODES,
  MAX_UI_SERIALIZED_BYTES,
  utf8ByteLength,
} from "./limits.js";
import type { UiNode } from "./ui.js";

export type UiValidationCode =
  | "E_UI_NODE"
  | "E_UI_TYPE"
  | "E_UI_CHILDREN"
  | "E_UI_DEPTH"
  | "E_UI_NODE_COUNT"
  | "E_UI_CYCLE"
  | "E_UI_STRING"
  | "E_UI_VALUE"
  | "E_UI_CANVAS_OP"
  | "E_UI_CANVAS_COUNT"
  | "E_UI_SIZE";

export interface UiValidationIssue {
  readonly code: UiValidationCode;
  readonly message: string;
  readonly path: string;
}

export interface UiValidationResult {
  readonly ok: boolean;
  readonly issues: readonly UiValidationIssue[];
  readonly nodeCount: number;
  readonly depth: number;
  readonly canvasOps: number;
  readonly serializedBytes: number;
}

export class UiValidationError extends Error {
  readonly code = "E_UI_INVALID";
  readonly issues: readonly UiValidationIssue[];

  constructor(issues: readonly UiValidationIssue[]) {
    super(issues[0]?.message ?? "Invalid UI tree");
    this.name = "UiValidationError";
    this.issues = issues;
  }
}

const NODE_TYPES = new Set<string>([
  "column",
  "row",
  "stack",
  "scroll",
  "list",
  "grid",
  "text",
  "richText",
  "image",
  "icon",
  "button",
  "iconButton",
  "settingsPage",
  "section",
  "textField",
  "numberField",
  "switch",
  "slider",
  "select",
  "checkbox",
  "spacer",
  "divider",
  "card",
  "avatar",
  "badge",
  "progress",
  "canvas",
]);

const CANVAS_OPS = new Set<string>([
  "save",
  "restore",
  "translate",
  "rotate",
  "scale",
  "alpha",
  "rect",
  "circle",
  "line",
  "path",
  "text",
  "image",
  "clip",
]);

const CONTAINER_TYPES = new Set<string>(["column", "row", "stack", "scroll", "card", "settingsPage"]);
const STRING_FIELDS = new Set<string>([
  "key",
  "testId",
  "onLongPress",
  "text",
  "subtitle",
  "src",
  "name",
  "onPress",
  "label",
  "placeholder",
  "onChange",
  "onGesture",
]);

function record(value: unknown): Record<string, unknown> | null {
  return typeof value === "object" && value !== null ? (value as Record<string, unknown>) : null;
}

function stringLength(value: string): number {
  return [...value].length;
}

function checkString(
  value: unknown,
  field: string,
  path: string,
  issues: UiValidationIssue[],
): void {
  if (value === undefined) {
    return;
  }
  if (typeof value !== "string") {
    issues.push({
      code: "E_UI_VALUE",
      message: `${field} must be a string`,
      path: `${path}.${field}`,
    });
    return;
  }
  if (stringLength(value) > MAX_STRING_LENGTH) {
    issues.push({
      code: "E_UI_STRING",
      message: `${field} exceeds ${MAX_STRING_LENGTH} characters`,
      path: `${path}.${field}`,
    });
  }
}

function checkNumber(
  value: unknown,
  field: string,
  path: string,
  issues: UiValidationIssue[],
): void {
  if (value !== undefined && (typeof value !== "number" || !Number.isFinite(value))) {
    issues.push({
      code: "E_UI_VALUE",
      message: `${field} must be a finite number`,
      path: `${path}.${field}`,
    });
  }
}

function checkBoolean(
  value: unknown,
  field: string,
  path: string,
  issues: UiValidationIssue[],
): void {
  if (value !== undefined && typeof value !== "boolean") {
    issues.push({
      code: "E_UI_VALUE",
      message: `${field} must be a boolean`,
      path: `${path}.${field}`,
    });
  }
}

function isStyle(value: unknown, path: string, issues: UiValidationIssue[]): void {
  if (value === undefined) {
    return;
  }
  const style = record(value);
  if (style === null) {
    issues.push({ code: "E_UI_VALUE", message: "style must be an object", path });
    return;
  }
  for (const key of ["opacity", "elevation", "gap", "flex", "radius", "fontSize"]) {
    checkNumber(style[key], key, path, issues);
  }
  for (const key of ["background", "color", "fontFamily"]) {
    checkString(style[key], key, path, issues);
  }
}

function isA11y(value: unknown, path: string, issues: UiValidationIssue[]): void {
  if (value === undefined) {
    return;
  }
  const a11y = record(value);
  if (a11y === null) {
    issues.push({ code: "E_UI_VALUE", message: "a11y must be an object", path });
    return;
  }
  for (const key of ["label", "hint", "stateDescription"]) {
    checkString(a11y[key], key, path, issues);
  }
  checkBoolean(a11y["focusable"], "focusable", path, issues);
  checkNumber(a11y["focusOrder"], "focusOrder", path, issues);
}

function checkCanvasOp(op: unknown, path: string, issues: UiValidationIssue[]): void {
  const value = record(op);
  if (value === null || typeof value["op"] !== "string" || !CANVAS_OPS.has(value["op"])) {
    issues.push({ code: "E_UI_CANVAS_OP", message: "Unknown canvas op", path });
    return;
  }
  const name = value["op"];
  for (const key of ["x", "y", "w", "h", "r", "x1", "y1", "x2", "y2", "width", "size", "degrees", "value", "radius"]) {
    checkNumber(value[key], key, path, issues);
  }
  for (const key of ["color", "text", "src", "d"]) {
    checkString(value[key], key, path, issues);
  }
  if (name === "path") {
    checkBoolean(value["fill"], "fill", path, issues);
  }
  if (name === "alpha" && typeof value["value"] === "number" && (value["value"] < 0 || value["value"] > 1)) {
    issues.push({ code: "E_UI_VALUE", message: "alpha must be between 0 and 1", path });
  }
}

interface WalkState {
  nodes: number;
  depth: number;
  canvasOps: number;
  canvasBytes: number;
}

function walkNode(
  node: unknown,
  depth: number,
  path: string,
  state: WalkState,
  issues: UiValidationIssue[],
): void {
  const value = record(node);
  if (value === null) {
    issues.push({ code: "E_UI_NODE", message: "Node must be an object", path });
    return;
  }
  state.nodes += 1;
  if (state.nodes > MAX_UI_NODES) {
    if (state.nodes === MAX_UI_NODES + 1) {
      issues.push({
        code: "E_UI_NODE_COUNT",
        message: `UI tree exceeds ${MAX_UI_NODES} nodes`,
        path,
      });
    }
    return;
  }
  state.depth = Math.max(state.depth, depth);
  if (depth > MAX_UI_DEPTH) {
    if (depth === MAX_UI_DEPTH + 1) {
      issues.push({
        code: "E_UI_DEPTH",
        message: `UI tree exceeds depth ${MAX_UI_DEPTH}`,
        path,
      });
    }
    return;
  }

  const type = value["type"];
  if (typeof type !== "string" || !NODE_TYPES.has(type)) {
    issues.push({ code: "E_UI_TYPE", message: "Unknown UI node type", path });
    return;
  }

  for (const field of STRING_FIELDS) {
    checkString(value[field], field, path, issues);
  }
  const icon = value["icon"];
  if (type === "iconButton") {
    checkString(icon, "icon", path, issues);
  } else if (icon !== undefined) {
    const ref = record(icon);
    const field = ref?.["type"] === "host" ? "name" : ref?.["type"] === "asset" ? "path" : null;
    if (field === null || typeof ref?.[field] !== "string" || ref[field].trim() === "") {
      issues.push({ code: "E_UI_VALUE", message: "Invalid icon reference", path: `${path}.icon` });
    } else {
      checkString(ref[field], field, `${path}.icon`, issues);
    }
  }
  if (type === "settingsPage") {
    for (const field of ["key", "text"]) {
      const label = value[field];
      if (typeof label !== "string" || label.trim() === "") {
        issues.push({ code: "E_UI_VALUE", message: `Settings page requires ${field}`, path });
      }
    }
    if (!Array.isArray(value["children"])) {
      issues.push({ code: "E_UI_CHILDREN", message: "Settings page requires a children array", path });
      return;
    }
  }
  isStyle(value["style"], `${path}.style`, issues);
  isA11y(value["a11y"], `${path}.a11y`, issues);

  if (type === "slider") {
    checkNumber(value["value"], "value", path, issues);
    checkNumber(value["min"], "min", path, issues);
    checkNumber(value["max"], "max", path, issues);
    if (
      typeof value["min"] === "number" &&
      typeof value["max"] === "number" &&
      value["min"] > value["max"]
    ) {
      issues.push({ code: "E_UI_VALUE", message: "slider min exceeds max", path });
    }
  } else if (type === "progress") {
    checkNumber(value["value"], "value", path, issues);
  } else if (type === "switch" || type === "checkbox") {
    checkBoolean(value["value"], "value", path, issues);
  }

  if (type === "select") {
    const options = value["options"];
    if (!Array.isArray(options)) {
      issues.push({ code: "E_UI_VALUE", message: "select options must be an array", path });
    } else {
      options.forEach((option, index) => {
        const entry = record(option);
        if (entry === null) {
          issues.push({
            code: "E_UI_VALUE",
            message: "select option must be an object",
            path: `${path}.options[${index}]`,
          });
          return;
        }
        checkString(entry["value"], "value", `${path}.options[${index}]`, issues);
        checkString(entry["label"], "label", `${path}.options[${index}]`, issues);
      });
    }
  }

  if (type === "richText") {
    const spans = value["spans"];
    if (!Array.isArray(spans)) {
      issues.push({ code: "E_UI_VALUE", message: "richText spans must be an array", path });
    } else {
      spans.forEach((span, index) => {
        const entry = record(span);
        if (entry === null) {
          issues.push({
            code: "E_UI_VALUE",
            message: "text span must be an object",
            path: `${path}.spans[${index}]`,
          });
          return;
        }
        checkString(entry["text"], "text", `${path}.spans[${index}]`, issues);
        for (const field of ["bold", "italic", "mono"]) {
          checkBoolean(entry[field], field, `${path}.spans[${index}]`, issues);
        }
        checkString(entry["color"], "color", `${path}.spans[${index}]`, issues);
        checkString(entry["onPress"], "onPress", `${path}.spans[${index}]`, issues);
      });
    }
  }

  if (type === "canvas") {
    const ops = value["ops"];
    if (!Array.isArray(ops)) {
      issues.push({ code: "E_UI_CANVAS_OP", message: "canvas ops must be an array", path });
      return;
    }
    state.canvasOps += ops.length;
    state.canvasBytes += utf8ByteLength(JSON.stringify(ops) ?? "[]");
    if (state.canvasOps > MAX_CANVAS_OPS) {
      issues.push({
        code: "E_UI_CANVAS_COUNT",
        message: `Canvas display list exceeds ${MAX_CANVAS_OPS} ops`,
        path,
      });
      return;
    }
    ops.forEach((op, index) => checkCanvasOp(op, `${path}.ops[${index}]`, issues));
    return;
  }

  let children: unknown;
  if (CONTAINER_TYPES.has(type)) {
    children = value["children"];
  } else if (type === "list" || type === "grid") {
    children = value["items"];
  }
  if (children === undefined) {
    return;
  }
  if (!Array.isArray(children)) {
    issues.push({ code: "E_UI_CHILDREN", message: "Node children must be an array", path });
    return;
  }
  children.forEach((child, index) =>
    walkNode(child, depth + 1, `${path}.children[${index}]`, state, issues),
  );
}

export function validateUiTree(root: unknown): UiValidationResult {
  const issues: UiValidationIssue[] = [];
  const state: WalkState = {
    nodes: 0,
    depth: 0,
    canvasOps: 0,
    canvasBytes: 0,
  };
  walkNode(root, 1, "root", state, issues);

  let serializedBytes = 0;
  try {
    serializedBytes = utf8ByteLength(JSON.stringify(root) ?? "");
  } catch {
    issues.push({ code: "E_UI_CYCLE", message: "UI tree is not serializable", path: "root" });
  }
  if (serializedBytes > MAX_UI_SERIALIZED_BYTES) {
    issues.push({
      code: "E_UI_SIZE",
      message: `UI tree exceeds ${MAX_UI_SERIALIZED_BYTES} bytes`,
      path: "root",
    });
  }
  if (state.canvasOps > MAX_CANVAS_OPS) {
    issues.push({
      code: "E_UI_CANVAS_COUNT",
      message: `Canvas display list exceeds ${MAX_CANVAS_OPS} ops`,
      path: "root",
    });
  }
  if (state.canvasBytes > MAX_CANVAS_SERIALIZED_BYTES) {
    issues.push({
      code: "E_UI_SIZE",
      message: `Canvas display list exceeds ${MAX_CANVAS_SERIALIZED_BYTES} bytes`,
      path: "root",
    });
  }

  return {
    ok: issues.length === 0,
    issues,
    nodeCount: state.nodes,
    depth: state.depth,
    canvasOps: state.canvasOps,
    serializedBytes,
  };
}

export function assertUiTree(root: unknown): asserts root is UiNode {
  const result = validateUiTree(root);
  if (!result.ok) {
    throw new UiValidationError(result.issues);
  }
}
