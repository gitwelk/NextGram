import type { IconRef } from "./contributions.js";

export type Dimension = number | "match" | "wrap";
export type Alignment = "start" | "center" | "end" | "stretch";
export type Justification = "start" | "center" | "end" | "spaceBetween" | "spaceAround";
export type FontWeight = "regular" | "medium" | "bold";
export type TextAlignment = "start" | "center" | "end";
export type Visibility = "visible" | "hidden" | "gone";
export type MotionEffect = "fade" | "slide" | "scale";
export type MotionDirection = "start" | "end" | "up" | "down";
export type MotionEasing = "linear" | "decelerate" | "accelerate" | "overshoot";
export type HapticFeedbackRole =
  | "tap"
  | "selection"
  | "longPress"
  | "success"
  | "warning"
  | "error";
export type SwipeDirection = "start" | "end" | "up" | "down";
export type TouchPhase = "down" | "move" | "up" | "cancel";
export type GestureAction = TouchPhase | "swipe" | "doubleTap" | "longPress";
export type AccessibilityRole =
  | "button"
  | "link"
  | "switch"
  | "checkbox"
  | "slider"
  | "text"
  | "heading"
  | "image"
  | "list"
  | "listItem";

export interface Insets {
  readonly top?: number;
  readonly right?: number;
  readonly bottom?: number;
  readonly left?: number;
  readonly start?: number;
  readonly end?: number;
}

export interface Border {
  readonly width: number;
  readonly color: string;
  readonly radius?: number;
}

export interface SelectOption {
  readonly value: string;
  readonly label: string;
}

export interface TextSpan {
  readonly text: string;
  readonly bold?: boolean;
  readonly italic?: boolean;
  readonly mono?: boolean;
  readonly color?: string;
  readonly onPress?: string;
}

export interface Motion {
  readonly effect: MotionEffect;
  readonly duration?: number;
  readonly delay?: number;
  readonly distance?: number;
  readonly scale?: number;
  readonly direction?: MotionDirection;
  readonly repeat?: number;
  readonly easing?: MotionEasing;
}

export interface PressFeedback {
  readonly scale?: number;
  readonly alpha?: number;
  readonly duration?: number;
}

export interface GesturePayload {
  readonly action: GestureAction;
  readonly x: number;
  readonly y: number;
  readonly pressure: number;
  readonly direction?: SwipeDirection;
  readonly velocity?: number;
}

export interface Style {
  readonly width?: Dimension;
  readonly height?: Dimension;
  readonly minWidth?: number;
  readonly minHeight?: number;
  readonly maxWidth?: number;
  readonly maxHeight?: number;
  readonly padding?: number | Insets;
  readonly margin?: number | Insets;
  readonly gap?: number;
  readonly flex?: number;
  readonly align?: Alignment;
  readonly justify?: Justification;
  readonly background?: string;
  readonly color?: string;
  readonly border?: Border;
  readonly radius?: number;
  readonly fontSize?: number;
  readonly fontWeight?: FontWeight;
  readonly fontFamily?: string;
  readonly textAlign?: TextAlignment;
  readonly opacity?: number;
  readonly elevation?: number;
  readonly visibility?: Visibility;
  readonly backdropBlur?: number;
  readonly scrim?: string;
  readonly dim?: number;
}

export interface A11y {
  readonly role?: AccessibilityRole;
  readonly label?: string;
  readonly hint?: string;
  readonly stateDescription?: string;
  readonly focusable?: boolean;
  readonly focusOrder?: number;
}

export interface NodeBase {
  readonly key?: string;
  readonly style?: Style;
  readonly a11y?: A11y;
  readonly onPress?: string;
  readonly onLongPress?: string;
  readonly onSwipe?: string;
  readonly onDoubleTap?: string;
  readonly onTouch?: string;
  readonly enter?: Motion;
  readonly animate?: Motion;
  readonly press?: PressFeedback;
  readonly haptic?: HapticFeedbackRole;
  readonly longPressHaptic?: HapticFeedbackRole;
  readonly testId?: string;
}

export interface ColumnNode extends NodeBase {
  readonly type: "column";
  readonly children?: readonly UiNode[];
}

export interface RowNode extends NodeBase {
  readonly type: "row";
  readonly children?: readonly UiNode[];
}

export interface StackNode extends NodeBase {
  readonly type: "stack";
  readonly children?: readonly UiNode[];
}

export interface ScrollNode extends NodeBase {
  readonly type: "scroll";
  readonly children?: readonly UiNode[];
}

export interface ListNode extends NodeBase {
  readonly type: "list";
  readonly items: readonly UiNode[];
  readonly itemHeight?: number;
}

export interface GridNode extends NodeBase {
  readonly type: "grid";
  readonly items: readonly UiNode[];
  readonly columns: number;
}

export interface TextNode extends NodeBase {
  readonly type: "text";
  readonly text: string;
}

export interface RichTextNode extends NodeBase {
  readonly type: "richText";
  readonly spans: readonly TextSpan[];
}

export interface ImageNode extends NodeBase {
  readonly type: "image";
  readonly src: string;
}

export interface IconNode extends NodeBase {
  readonly type: "icon";
  readonly name: string;
}

export interface ButtonNode extends NodeBase {
  readonly type: "button";
  readonly text: string;
  readonly subtitle?: string;
  readonly icon?: IconRef;
  readonly onPress?: string;
}

export interface IconButtonNode extends NodeBase {
  readonly type: "iconButton";
  readonly icon: string;
  readonly onPress?: string;
}

export interface SettingsPageNode extends NodeBase {
  readonly type: "settingsPage";
  readonly key: string;
  readonly text: string;
  readonly subtitle?: string;
  readonly children: readonly UiNode[];
  readonly icon?: IconRef;
}

export interface SectionNode extends NodeBase {
  readonly type: "section";
  readonly text: string;
}

export interface TextFieldNode extends NodeBase {
  readonly type: "textField";
  readonly value: string;
  readonly placeholder?: string;
  readonly multiline?: boolean;
  readonly icon?: IconRef;
  readonly onChange?: string;
}

export interface NumberFieldNode extends NodeBase {
  readonly type: "numberField";
  readonly value: number;
  readonly text?: string;
  readonly placeholder?: string;
  readonly min?: number;
  readonly max?: number;
  readonly icon?: IconRef;
  readonly onChange?: string;
}

export interface SwitchNode extends NodeBase {
  readonly type: "switch";
  readonly value: boolean;
  readonly text?: string;
  readonly subtitle?: string;
  readonly icon?: IconRef;
  readonly onChange?: string;
}

export interface SliderNode extends NodeBase {
  readonly type: "slider";
  readonly value: number;
  readonly min: number;
  readonly max: number;
  readonly text?: string;
  readonly icon?: IconRef;
  readonly onChange?: string;
}

export interface SelectNode extends NodeBase {
  readonly type: "select";
  readonly value: string;
  readonly options: readonly SelectOption[];
  readonly text?: string;
  readonly icon?: IconRef;
  readonly onChange?: string;
}

export interface CheckboxNode extends NodeBase {
  readonly type: "checkbox";
  readonly value: boolean;
  readonly label?: string;
  readonly subtitle?: string;
  readonly icon?: IconRef;
  readonly onChange?: string;
}

export interface SpacerNode extends NodeBase {
  readonly type: "spacer";
}

export interface DividerNode extends NodeBase {
  readonly type: "divider";
}

export interface CardNode extends NodeBase {
  readonly type: "card";
  readonly children?: readonly UiNode[];
}

export interface AvatarNode extends NodeBase {
  readonly type: "avatar";
  readonly name?: string;
  readonly src?: string;
}

export interface BadgeNode extends NodeBase {
  readonly type: "badge";
  readonly text: string;
}

export interface ProgressNode extends NodeBase {
  readonly type: "progress";
  readonly value: number;
}

export interface CanvasNode extends NodeBase {
  readonly type: "canvas";
  readonly ops: readonly CanvasOp[];
  readonly onGesture?: string;
}

export type UiNode =
  | ColumnNode
  | RowNode
  | StackNode
  | ScrollNode
  | ListNode
  | GridNode
  | TextNode
  | RichTextNode
  | ImageNode
  | IconNode
  | ButtonNode
  | IconButtonNode
  | SettingsPageNode
  | SectionNode
  | TextFieldNode
  | NumberFieldNode
  | SwitchNode
  | SliderNode
  | SelectNode
  | CheckboxNode
  | SpacerNode
  | DividerNode
  | CardNode
  | AvatarNode
  | BadgeNode
  | ProgressNode
  | CanvasNode;

export type UiNodeType = UiNode["type"];

export interface SaveOp {
  readonly op: "save";
}

export interface RestoreOp {
  readonly op: "restore";
}

export interface TranslateOp {
  readonly op: "translate";
  readonly x: number;
  readonly y: number;
}

export interface RotateOp {
  readonly op: "rotate";
  readonly degrees: number;
}

export interface ScaleOp {
  readonly op: "scale";
  readonly x: number;
  readonly y: number;
}

export interface AlphaOp {
  readonly op: "alpha";
  readonly value: number;
}

export interface RectOp {
  readonly op: "rect";
  readonly x: number;
  readonly y: number;
  readonly w: number;
  readonly h: number;
  readonly color: string;
  readonly radius?: number;
}

export interface CircleOp {
  readonly op: "circle";
  readonly x: number;
  readonly y: number;
  readonly r: number;
  readonly color: string;
}

export interface LineOp {
  readonly op: "line";
  readonly x1: number;
  readonly y1: number;
  readonly x2: number;
  readonly y2: number;
  readonly color: string;
  readonly width: number;
}

export interface PathOp {
  readonly op: "path";
  readonly d: string;
  readonly color: string;
  readonly width?: number;
  readonly fill?: boolean;
}

export interface CanvasTextOp {
  readonly op: "text";
  readonly text: string;
  readonly x: number;
  readonly y: number;
  readonly size: number;
  readonly color: string;
  readonly align?: TextAlignment;
}

export interface CanvasImageOp {
  readonly op: "image";
  readonly src: string;
  readonly x: number;
  readonly y: number;
  readonly w: number;
  readonly h: number;
}

export interface ClipOp {
  readonly op: "clip";
  readonly x: number;
  readonly y: number;
  readonly w: number;
  readonly h: number;
  readonly radius?: number;
}

export type CanvasOp =
  | SaveOp
  | RestoreOp
  | TranslateOp
  | RotateOp
  | ScaleOp
  | AlphaOp
  | RectOp
  | CircleOp
  | LineOp
  | PathOp
  | CanvasTextOp
  | CanvasImageOp
  | ClipOp;

export type CanvasOpName = CanvasOp["op"];

export type NodeOptions = NodeBase;
export type ContainerOptions = NodeBase & { readonly children?: readonly UiNode[] };
export type ListOptions = NodeBase & {
  readonly items: readonly UiNode[];
  readonly itemHeight?: number;
};
export type GridOptions = NodeBase & {
  readonly items: readonly UiNode[];
  readonly columns: number;
};
export type TextOptions = NodeBase;
export type RichTextOptions = NodeBase;
export type ImageOptions = NodeBase;
export type IconOptions = NodeBase;
export type ButtonOptions = NodeBase & {
  readonly onPress?: string;
  readonly subtitle?: string;
  readonly icon?: IconRef;
};
export type IconButtonOptions = NodeBase & { readonly onPress?: string };
export type SettingsPageOptions = NodeBase & {
  readonly key: string;
  readonly subtitle?: string;
  readonly children: readonly UiNode[];
  readonly icon?: IconRef;
};
export type TextFieldOptions = NodeBase & {
  readonly placeholder?: string;
  readonly multiline?: boolean;
  readonly onChange?: string;
  readonly icon?: IconRef;
};
export type NumberFieldOptions = NodeBase & {
  readonly text?: string;
  readonly placeholder?: string;
  readonly min?: number;
  readonly max?: number;
  readonly onChange?: string;
  readonly icon?: IconRef;
};
export type SwitchOptions = NodeBase & {
  readonly onChange?: string;
  readonly text?: string;
  readonly subtitle?: string;
  readonly icon?: IconRef;
};
export type SliderOptions = NodeBase & {
  readonly min: number;
  readonly max: number;
  readonly onChange?: string;
  readonly text?: string;
  readonly icon?: IconRef;
};
export type SelectOptions = NodeBase & {
  readonly onChange?: string;
  readonly text?: string;
  readonly icon?: IconRef;
};
export type CheckboxOptions = NodeBase & {
  readonly label?: string;
  readonly subtitle?: string;
  readonly onChange?: string;
  readonly icon?: IconRef;
};
export type AvatarOptions = NodeBase & {
  readonly name?: string;
  readonly src?: string;
};
export type CanvasOptions = NodeBase & { readonly onGesture?: string };

export function column(options: ContainerOptions = {}): ColumnNode {
  return { type: "column", ...options };
}

export function row(options: ContainerOptions = {}): RowNode {
  return { type: "row", ...options };
}

export function stack(options: ContainerOptions = {}): StackNode {
  return { type: "stack", ...options };
}

export function scroll(options: ContainerOptions = {}): ScrollNode {
  return { type: "scroll", ...options };
}

export function list(options: ListOptions): ListNode {
  return { type: "list", ...options };
}

export function grid(options: GridOptions): GridNode {
  return { type: "grid", ...options };
}

export function text(value: string, options: TextOptions = {}): TextNode {
  return { type: "text", text: value, ...options };
}

export function richText(spans: readonly TextSpan[], options: RichTextOptions = {}): RichTextNode {
  return { type: "richText", spans, ...options };
}

export function image(src: string, options: ImageOptions = {}): ImageNode {
  return { type: "image", src, ...options };
}

export function icon(name: string, options: IconOptions = {}): IconNode {
  return { type: "icon", name, ...options };
}

export function button(label: string, options: ButtonOptions = {}): ButtonNode {
  return { type: "button", text: label, ...options };
}

export function iconButton(iconName: string, options: IconButtonOptions = {}): IconButtonNode {
  return { type: "iconButton", icon: iconName, ...options };
}

export function settingsPage(title: string, options: SettingsPageOptions): SettingsPageNode {
  return { type: "settingsPage", text: title, ...options };
}

export function settingsSection(title: string, options: NodeOptions = {}): SectionNode {
  return { type: "section", text: title, ...options };
}

export function textField(value: string, options: TextFieldOptions = {}): TextFieldNode {
  return { type: "textField", value, ...options };
}

export function numberField(value: number, options: NumberFieldOptions = {}): NumberFieldNode {
  return { type: "numberField", value, ...options };
}

export function toggle(value: boolean, options: SwitchOptions = {}): SwitchNode {
  return { type: "switch", value, ...options };
}

export function slider(value: number, options: SliderOptions): SliderNode {
  return { type: "slider", value, ...options };
}

export function select(
  value: string,
  choices: readonly SelectOption[],
  options: SelectOptions = {},
): SelectNode {
  return { type: "select", value, options: choices, ...options };
}

export function checkbox(value: boolean, options: CheckboxOptions = {}): CheckboxNode {
  return { type: "checkbox", value, ...options };
}

export function spacer(options: NodeOptions = {}): SpacerNode {
  return { type: "spacer", ...options };
}

export function divider(options: NodeOptions = {}): DividerNode {
  return { type: "divider", ...options };
}

export function card(options: ContainerOptions = {}): CardNode {
  return { type: "card", ...options };
}

export function avatar(options: AvatarOptions = {}): AvatarNode {
  return { type: "avatar", ...options };
}

export function badge(value: string, options: NodeOptions = {}): BadgeNode {
  return { type: "badge", text: value, ...options };
}

export function progress(value: number, options: NodeOptions = {}): ProgressNode {
  return { type: "progress", value, ...options };
}

export function canvas(ops: readonly CanvasOp[], options: CanvasOptions = {}): CanvasNode {
  return { type: "canvas", ops, ...options };
}

export function isGesturePayload(value: unknown): value is GesturePayload {
  if (typeof value !== "object" || value === null) {
    return false;
  }
  const candidate = value as Partial<GesturePayload>;
  return (
    typeof candidate.action === "string" &&
    typeof candidate.x === "number" &&
    typeof candidate.y === "number" &&
    typeof candidate.pressure === "number"
  );
}

export function save(): SaveOp {
  return { op: "save" };
}

export function restore(): RestoreOp {
  return { op: "restore" };
}

export function translate(x: number, y: number): TranslateOp {
  return { op: "translate", x, y };
}

export function rotate(degrees: number): RotateOp {
  return { op: "rotate", degrees };
}

export function scale(x: number, y: number): ScaleOp {
  return { op: "scale", x, y };
}

export function alpha(value: number): AlphaOp {
  return { op: "alpha", value };
}

export function rect(
  x: number,
  y: number,
  width: number,
  height: number,
  color: string,
  options: { readonly radius?: number } = {},
): RectOp {
  return { op: "rect", x, y, w: width, h: height, color, ...options };
}

export function circle(x: number, y: number, radius: number, color: string): CircleOp {
  return { op: "circle", x, y, r: radius, color };
}

export function line(
  x1: number,
  y1: number,
  x2: number,
  y2: number,
  color: string,
  width: number,
): LineOp {
  return { op: "line", x1, y1, x2, y2, color, width };
}

export function path(
  d: string,
  color: string,
  options: { readonly width?: number; readonly fill?: boolean } = {},
): PathOp {
  return { op: "path", d, color, ...options };
}

export function textOp(
  value: string,
  x: number,
  y: number,
  size: number,
  color: string,
  options: { readonly align?: TextAlignment } = {},
): CanvasTextOp {
  return { op: "text", text: value, x, y, size, color, ...options };
}

export function imageOp(
  src: string,
  x: number,
  y: number,
  width: number,
  height: number,
): CanvasImageOp {
  return { op: "image", src, x, y, w: width, h: height };
}

export function clip(
  x: number,
  y: number,
  width: number,
  height: number,
  options: { readonly radius?: number } = {},
): ClipOp {
  return { op: "clip", x, y, w: width, h: height, ...options };
}
