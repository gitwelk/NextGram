import { existsSync, readFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const here = dirname(fileURLToPath(import.meta.url));

function findDataFile(name: string, fallbackRelative: string): string {
  const bundled = join(here, "data", name);
  if (existsSync(bundled)) {
    return bundled;
  }
  const repo = join(here, fallbackRelative);
  if (existsSync(repo)) {
    return repo;
  }
  throw new Error(`SDK data file not found: ${name}`);
}

function loadJson(name: string, fallbackRelative: string): Record<string, unknown> {
  return JSON.parse(readFileSync(findDataFile(name, fallbackRelative), "utf8")) as Record<string, unknown>;
}

export function inspectTopic(topic: string, argument?: string, asJson = false): string {
  const normalized = (topic || "overview").toLowerCase();
  if (normalized === "llms") {
    return readFileSync(findDataFile("llms.txt", "../../../../packages/plugin/llms.txt"), "utf8");
  }
  if (normalized === "api") {
    const contract = loadJson("sdk-contract.json", "../../../../contracts/sdk-contract.json");
    const namespaces = (contract.namespaces ?? {}) as Record<string, unknown>;
    if (argument) {
      if (!(argument in namespaces)) {
        throw new Error(`Unknown API namespace: ${argument}. Available: ${Object.keys(namespaces).sort().join(", ")}`);
      }
      return asJson
        ? `${JSON.stringify({ namespace: argument, exports: namespaces[argument] }, null, 2)}\n`
        : `${JSON.stringify(namespaces[argument], null, 2)}\n`;
    }
    const list = Object.keys(namespaces).sort();
    return asJson ? `${JSON.stringify({ namespaces: list }, null, 2)}\n` : `${list.join("\n")}\n`;
  }

  const catalog = loadJson("sdk-catalog.json", "../../../../contracts/sdk-catalog.json");
  let value: unknown;
  switch (normalized) {
    case "overview":
      value = {
        api: catalog.api,
        targetHost: catalog.targetHost,
        permissions: (catalog.permissions as unknown[] | undefined)?.length ?? 0,
        events: (catalog.events as unknown[] | undefined)?.length ?? 0,
        screens: (catalog.screens as unknown[] | undefined)?.length ?? 0,
        slots: (catalog.slots as unknown[] | undefined)?.length ?? 0,
        uiNodes: (catalog.uiNodes as unknown[] | undefined)?.length ?? 0,
        topics: [
          "overview", "permissions", "events", "icons", "theme-tokens",
          "theme-keys", "screens", "slots", "ui-nodes", "resources",
          "errors", "limits", "api [namespace]", "llms",
        ],
      };
      break;
    case "permissions":
      value = catalog.permissions;
      break;
    case "events":
      value = catalog.events;
      break;
    case "icons":
      value = catalog.hostIcons;
      break;
    case "theme-tokens":
      value = (catalog.appearance as Record<string, unknown> | undefined)?.tokens;
      break;
    case "theme-keys":
      value = (catalog.appearance as Record<string, unknown> | undefined)?.commonRawKeys;
      break;
    case "screens":
      value = catalog.screens;
      break;
    case "slots":
      value = catalog.slots;
      break;
    case "ui-nodes":
      value = { nodes: catalog.uiNodes, canvasOps: catalog.canvasOps, limits: catalog.uiLimits };
      break;
    case "resources":
      value = catalog.resources;
      break;
    case "errors":
      value = catalog.errors;
      break;
    case "limits":
      value = { manifest: (catalog.manifest as Record<string, unknown> | undefined)?.limits, ui: catalog.uiLimits };
      break;
    default:
      throw new Error(`Unknown inspect topic: ${topic}`);
  }
  return `${JSON.stringify(value, null, 2)}\n`;
}
