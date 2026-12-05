import type { AppearanceTheme } from "./appearance.js";
import type { PluginInfo } from "./plugin.js";
import type { Registration } from "./registration.js";
import type { Insets, UiNode } from "./ui.js";

export type OverlayAnchor = "top_start" | "top_end" | "bottom_start" | "bottom_end" | "center";

export type OverlayGesture = "tap" | "long_press" | "drag" | "drag_end";

export interface OverlayContext {
  readonly id: string;
  readonly spec: {
    readonly id: string;
    readonly width: number;
    readonly height: number;
  };
  readonly insets: Insets;
  readonly density: number;
  readonly fontScale: number;
  readonly isDark: boolean;
  readonly layoutDirection: "ltr" | "rtl";
  readonly width: number;
  readonly height: number;
  plugin(): PluginInfo;
  appearance(): AppearanceTheme;
  requestLayout(): void;
  dismiss(): void;
}

export interface OverlaySpec {
  readonly id?: string;
  readonly width?: number;
  readonly height?: number;
  readonly margin?: number;
  readonly anchor?: OverlayAnchor;
  readonly draggable?: boolean;
  readonly create: (context: OverlayContext) => UiNode;
  readonly onAction?: (action: string, nodeKey?: string, value?: unknown) => void | Promise<void>;
  readonly onGesture?: (gesture: OverlayGesture, x: number, y: number) => void | Promise<void>;
}

export interface OverlayHandle extends Registration {
  readonly id: string;
  update(): void;
  dismiss(): void;
}

export interface Overlays {
  show(spec: OverlaySpec): OverlayHandle;
}
