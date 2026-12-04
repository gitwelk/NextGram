import type { UiNode } from "./ui.js";

export type Unsubscribe = () => void;

export interface PageRequest {
  readonly screen: string;
  readonly cursor?: string;
  readonly limit: number;
}

export interface Ui {
  invalidate(): void;
  page(request: PageRequest): Promise<readonly UiNode[]>;
}
