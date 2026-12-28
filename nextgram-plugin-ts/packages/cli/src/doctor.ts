import { existsSync, readdirSync, readFileSync, statSync } from "node:fs";
import { join, relative, resolve } from "node:path";
import {
  MAX_ICON_BYTES,
  MAX_ICON_DIMENSION,
} from "./limits.js";
import { validateManifest } from "./manifest.js";

const SCREENSHOT_MAX_BYTES = 4 * 1024 * 1024;
const SCREENSHOT_MAX_COUNT = 6;

function readImageDimensions(data: Buffer): { format: "png" | "webp"; width: number; height: number } {
  if (
    data.length >= 24 &&
    data[0] === 0x89 &&
    data[1] === 0x50 &&
    data[2] === 0x4e &&
    data[3] === 0x47
  ) {
    return { format: "png", width: data.readUInt32BE(16), height: data.readUInt32BE(20) };
  }
  if (
    data.length >= 30 &&
    data.toString("ascii", 0, 4) === "RIFF" &&
    data.toString("ascii", 8, 12) === "WEBP"
  ) {
    const chunk = data.toString("ascii", 12, 16);
    if (chunk === "VP8X" && data.length >= 30) {
      return {
        format: "webp",
        width: 1 + (data[24]! | (data[25]! << 8) | (data[26]! << 16)),
        height: 1 + (data[27]! | (data[28]! << 8) | (data[29]! << 16)),
      };
    }
    if (chunk === "VP8 " && data.length >= 30) {
      return {
        format: "webp",
        width: data.readUInt16LE(26) & 0x3fff,
        height: data.readUInt16LE(28) & 0x3fff,
      };
    }
    if (chunk === "VP8L" && data.length >= 25) {
      const bits = data.readUInt32LE(21);
      return {
        format: "webp",
        width: 1 + (bits & 0x3fff),
        height: 1 + ((bits >> 14) & 0x3fff),
      };
    }
  }
  throw new Error("Icon must be a valid PNG or WebP image");
}

export interface DoctorIssue {
  readonly severity: "error" | "warning";
  readonly code: string;
  readonly message: string;
  readonly path?: string;
}

export interface DoctorReport {
  readonly ok: boolean;
  readonly root: string;
  readonly pluginId: string | null;
  readonly issues: readonly DoctorIssue[];
  readonly detectedPermissions: readonly string[];
  readonly declaredPermissions: readonly string[];
}

const API_PERMISSION_PATTERNS: ReadonlyArray<{
  readonly permission: string;
  readonly pattern: RegExp;
  readonly source: string;
}> = [
  { permission: "ui.settings", pattern: /addSettingsEntry\s*\(/, source: "contributions.addSettingsEntry" },
  { permission: "ui.chat", pattern: /addMessageAction\s*\(|addChatToolbarAction\s*\(|addMessageMenuProvider\s*\(/, source: "contributions chat API" },
  { permission: "ui.appearance", pattern: /\.appearance\b|AppearanceHost\.class/, source: "appearance" },
  { permission: "ui.resources", pattern: /\.resources\b|\.fonts\b|\.wallpapers\b|ResourcesHost\.class|FontHost\.class|WallpaperHost\.class/, source: "resources/fonts/wallpapers" },
  { permission: "ui.screens", pattern: /\.screens\.replace\s*\(|ScreenKey\./, source: "screens.replace" },
  { permission: "ui.custom_screens", pattern: /\.screens\.openCustom\s*\(|openScreen\s*\(/, source: "openCustom/openScreen" },
  { permission: "ui.overlay", pattern: /\.overlays\.show\s*\(|\.overlay\s*\(\)/, source: "overlays.show" },
  { permission: "privacy.control", pattern: /\.privacy\b|PrivacyHost\.class/, source: "privacy" },
  { permission: "transfer.speed", pattern: /TransferSpeedHost\.class/, source: "transferSpeed" },
  { permission: "messages.deleted", pattern: /\.deletedMessages\b|DeletedMessagesHost\.class/, source: "deletedMessages" },
  { permission: "protected.content", pattern: /\.protectedContent\b|ProtectedContentHost\.class/, source: "protectedContent" },
  { permission: "messages.automation", pattern: /\.automation\s*\(\)/, source: "automation" },
  { permission: "chats.admin", pattern: /\.chatAdmin\s*\(\)/, source: "chatAdmin" },
  { permission: "users.read", pattern: /\.users\b/, source: "users" },
  { permission: "accounts.list", pattern: /\.accounts\b/, source: "accounts" },
  { permission: "network", pattern: /\.http\b|\.webSockets\b/, source: "http/webSockets" },
  { permission: "contacts.read", pattern: /\.contacts\b/, source: "contacts" },
  { permission: "location", pattern: /\.location\b/, source: "location" },
  { permission: "internal.access", pattern: /InternalHost\.class/, source: "InternalHost" },
];

const UNWIRED_SCREENS = new Set([
  "contacts",
  "chat_topics",
  "chat_edit",
  "chat_members",
  "invite_links",
  "group_create",
  "channel_create",
  "theme",
  "data",
]);

const UNWIRED_SLOTS = new Set([
  "chat_list_item_badge",
  "message_bubble_header",
  "message_bubble_footer",
  "notification_footer",
]);

function walkSources(dir: string, out: string[]): void {
  if (!existsSync(dir)) {
    return;
  }
  for (const entry of readdirSync(dir)) {
    const full = join(dir, entry);
    const stat = statSync(full);
    if (stat.isDirectory()) {
      if (entry === "node_modules" || entry === "build" || entry === "dist" || entry === ".git") {
        continue;
      }
      walkSources(full, out);
    } else if (/\.(ts|js|mjs|java)$/.test(entry)) {
      out.push(full);
    }
  }
}

export function runDoctor(rootDir: string): DoctorReport {
  const root = resolve(rootDir);
  const issues: DoctorIssue[] = [];
  const manifestPath = join(root, "plugin.json");

  if (!existsSync(manifestPath)) {
    issues.push({ severity: "error", code: "E_MANIFEST", message: "plugin.json is missing", path: "plugin.json" });
    return {
      ok: false,
      root,
      pluginId: null,
      issues,
      detectedPermissions: [],
      declaredPermissions: [],
    };
  }

  let rawManifest: unknown;
  try {
    rawManifest = JSON.parse(readFileSync(manifestPath, "utf8"));
  } catch (error) {
    issues.push({
      severity: "error",
      code: "E_MANIFEST",
      message: error instanceof Error ? error.message : String(error),
      path: "plugin.json",
    });
    return {
      ok: false,
      root,
      pluginId: null,
      issues,
      detectedPermissions: [],
      declaredPermissions: [],
    };
  }

  const validation = validateManifest(rawManifest);
  for (const error of validation.errors) {
    issues.push({ severity: "error", code: error.code, message: error.message, path: error.path });
  }

  const manifest = validation.manifest;
  const declaredPermissions = manifest ? [...manifest.permissions] : [];
  const declaredSet = new Set(declaredPermissions);

  if (manifest) {
    const iconPath = join(root, manifest.icon);
    if (!existsSync(iconPath)) {
      issues.push({ severity: "error", code: "E_PAYLOAD", message: `Icon file missing: ${manifest.icon}`, path: manifest.icon });
    } else {
      const iconBytes = readFileSync(iconPath);
      if (iconBytes.length > MAX_ICON_BYTES) {
        issues.push({ severity: "error", code: "E_TOO_LARGE", message: `Icon exceeds ${MAX_ICON_BYTES} bytes`, path: manifest.icon });
      }
      try {
        const dims = readImageDimensions(iconBytes);
        if (dims.width > MAX_ICON_DIMENSION || dims.height > MAX_ICON_DIMENSION) {
          issues.push({
            severity: "error",
            code: "E_TOO_LARGE",
            message: `Icon dimensions ${dims.width}x${dims.height} exceed ${MAX_ICON_DIMENSION}x${MAX_ICON_DIMENSION}`,
            path: manifest.icon,
          });
        }
      } catch (error) {
        issues.push({
          severity: "error",
          code: "E_PAYLOAD",
          message: error instanceof Error ? error.message : String(error),
          path: manifest.icon,
        });
      }
    }

    if (manifest.screenshots) {
      if (manifest.screenshots.length > SCREENSHOT_MAX_COUNT) {
        issues.push({ severity: "error", code: "E_TOO_LARGE", message: `At most ${SCREENSHOT_MAX_COUNT} screenshots allowed`, path: "screenshots" });
      }
      for (const shot of manifest.screenshots) {
        const shotPath = join(root, shot);
        if (!existsSync(shotPath)) {
          issues.push({ severity: "error", code: "E_PAYLOAD", message: `Screenshot missing: ${shot}`, path: shot });
        } else if (statSync(shotPath).size > SCREENSHOT_MAX_BYTES) {
          issues.push({ severity: "error", code: "E_TOO_LARGE", message: `Screenshot exceeds ${SCREENSHOT_MAX_BYTES} bytes`, path: shot });
        }
      }
    }
  }

  const i18nDir = join(root, "i18n");
  if (existsSync(i18nDir)) {
    for (const file of readdirSync(i18nDir)) {
      if (!file.endsWith(".json")) {
        continue;
      }
      const rel = join("i18n", file);
      try {
        JSON.parse(readFileSync(join(i18nDir, file), "utf8"));
      } catch (error) {
        issues.push({
          severity: "error",
          code: "E_INVALID_ARGUMENT",
          message: error instanceof Error ? error.message : String(error),
          path: rel,
        });
      }
    }
  }

  const sourceFiles: string[] = [];
  walkSources(join(root, "src"), sourceFiles);
  const detected = new Set<string>();
  for (const file of sourceFiles) {
    const content = readFileSync(file, "utf8");
    const rel = relative(root, file);
    for (const rule of API_PERMISSION_PATTERNS) {
      if (rule.pattern.test(content)) {
        detected.add(rule.permission);
        if (!declaredSet.has(rule.permission)) {
          issues.push({
            severity: "error",
            code: "E_PERMISSION",
            message: `Source uses ${rule.source} which requires permission "${rule.permission}"`,
            path: rel,
          });
        }
      }
    }
    for (const key of UNWIRED_SCREENS) {
      if (content.includes(`replace("${key}"`) || content.includes(`ScreenKey.${key.toUpperCase()}`)) {
        issues.push({
          severity: "warning",
          code: "E_UNSUPPORTED",
          message: `Screen key "${key}" is catalogued only and not wired in this host build`,
          path: rel,
        });
      }
    }
    for (const key of UNWIRED_SLOTS) {
      if (content.includes(`addSlot("${key}"`) || content.includes(`SlotKey.${key.toUpperCase()}`)) {
        issues.push({
          severity: "warning",
          code: "E_UNSUPPORTED",
          message: `Slot key "${key}" is catalogued only and not wired in this host build`,
          path: rel,
        });
      }
    }
  }

  if (sourceFiles.length > 0) {
    for (const perm of declaredPermissions) {
      const hasRule = API_PERMISSION_PATTERNS.some((rule) => rule.permission === perm);
      if (hasRule && !detected.has(perm)) {
        issues.push({
          severity: "warning",
          code: "E_PERMISSION",
          message: `Permission "${perm}" is declared in plugin.json but no direct usage was detected in src/`,
          path: "plugin.json",
        });
      }
    }
  }

  const ok = !issues.some((issue) => issue.severity === "error");
  return {
    ok,
    root,
    pluginId: manifest?.id ?? null,
    issues,
    detectedPermissions: [...detected].sort(),
    declaredPermissions,
  };
}
