import type { AutomationRule, RuleRunResult, RuleStatus } from "./value-objects.js";

export interface Automation {
  addRule(rule: AutomationRule): Promise<string>;
  rules(): Promise<readonly RuleStatus[]>;
  setRuleEnabled(id: string, enabled: boolean): Promise<void>;
  removeRule(id: string): Promise<void>;
  runRule(id: string): Promise<RuleRunResult>;
}
