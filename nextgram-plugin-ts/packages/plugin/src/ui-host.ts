import type { UiNode } from "./ui.js";

export type Unsubscribe = () => void;

export interface PageRequest {
  readonly screen: string;
  readonly cursor?: string;
  readonly limit: number;
}

export interface DialogSpec {
  readonly title?: string;
  readonly message?: string;
  readonly positive?: string;
  readonly negative?: string;
  readonly destructive?: boolean;
}

export interface InputDialogOptions {
  readonly title?: string;
  readonly message?: string;
  readonly initialValue?: string;
  readonly hint?: string;
  readonly positive?: string;
  readonly negative?: string;
}

export interface ChoiceDialogOptions {
  readonly title?: string;
  readonly options: readonly string[];
  readonly selectedIndex?: number;
}

export interface Ui {
  invalidate(): void;
  page(request: PageRequest): Promise<readonly UiNode[]>;
  showToast(text: string): Promise<void>;
  showBulletin(text: string): Promise<void>;
  showDialog(spec: DialogSpec): Promise<void>;
  showConfirm(spec: DialogSpec): Promise<boolean>;
  showInput(options: InputDialogOptions): Promise<string | null>;
  showChoice(options: ChoiceDialogOptions): Promise<number>;
  pickChat(account: number, title?: string): Promise<number>;
  copyToClipboard(text: string): Promise<void>;
}
