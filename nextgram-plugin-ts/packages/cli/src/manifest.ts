import { readFileSync } from "node:fs";
import { join } from "node:path";
import {
  BLOCKED_PERMISSIONS,
  KNOWN_PERMISSIONS,
  NEW_PERMISSIONS,
  RESOURCE_KINDS,
} from "./limits.js";

export type ManifestKind = "code" | "script" | "java" | "ts" | "hybrid";
export type ResourceKind = (typeof RESOURCE_KINDS)[number];

export interface ManifestAuthor {
  readonly name: string;
  readonly telegram?: string;
  readonly url?: string;
}

export interface ManifestEntrypoints {
  readonly android: string;
}

export interface PluginManifest {
  readonly format: "ngp";
  readonly formatVersion: 1;
  readonly id: string;
  readonly name: string;
  readonly version: string;
  readonly versionCode: number;
  readonly kind: ManifestKind;
  readonly api: 1;
  readonly platforms: readonly string[];
  readonly description: string;
  readonly author: ManifestAuthor;
  readonly license: string;
  readonly icon: string;
  readonly permissions: readonly string[];
  readonly script?: string;
  readonly entrypoints?: ManifestEntrypoints;
  readonly nativeMethods?: readonly string[];
  readonly minHost?: string;
  readonly maxHost?: string;
  readonly resources?: readonly ResourceKind[];
  readonly homepage?: string;
  readonly source?: string;
  readonly support?: string;
  readonly changelog?: string;
  readonly screenshots?: readonly string[];
  readonly experimental?: boolean;
  readonly deprecated?: boolean;
}

export interface ManifestIssue {
  readonly code: string;
  readonly message: string;
  readonly path: string;
}

export interface ManifestValidation {
  readonly ok: boolean;
  readonly errors: readonly ManifestIssue[];
  readonly manifest?: PluginManifest;
}

export class ManifestError extends Error {
  readonly code = "E_MANIFEST";
  readonly issues: readonly ManifestIssue[];

  constructor(issues: readonly ManifestIssue[]) {
    super(issues[0]?.message ?? "Invalid plugin manifest");
    this.name = "ManifestError";
    this.issues = issues;
  }
}

const ID_PATTERN = /^[a-z][a-z0-9]*(\.[a-z0-9][a-z0-9_-]*)+$/;
const CLASS_PATTERN = /^[a-zA-Z_$][a-zA-Z0-9_$]*(\.[a-zA-Z_$][a-zA-Z0-9_$]*)*$/;
const SEMVER_PATTERN =
  /^(0|[1-9]\d*)\.(0|[1-9]\d*)\.(0|[1-9]\d*)(?:-[0-9A-Za-z.-]+)?(?:\+[0-9A-Za-z.-]+)?$/;
const RANGE_VERSION_PATTERN = /^(0|[1-9]\d*)\.(0|[1-9]\d*)\.(0|[1-9]\d*)$/;
const NATIVE_METHOD_PATTERN = /^[a-zA-Z][a-zA-Z0-9_]{0,63}$/;
const RESERVED_CLASS_PREFIXES = [
  "java.",
  "javax.",
  "android.",
  "dalvik.",
  "org.telegram.",
  "dev.nextgram.plugin.",
  "dev.nextgram.builtin.",
];

function issue(
  errors: ManifestIssue[],
  code: string,
  message: string,
  path: string,
): void {
  errors.push({ code, message, path });
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}

function requiredString(
  object: Record<string, unknown>,
  field: string,
  errors: ManifestIssue[],
  minimum: number,
  maximum: number,
): string | undefined {
  const value = object[field];
  if (typeof value !== "string") {
    issue(errors, "E_MANIFEST", `Field ${field} must be a string`, field);
    return undefined;
  }
  const length = [...value].length;
  if (length < minimum || length > maximum) {
    issue(
      errors,
      "E_MANIFEST",
      `Field ${field} must be ${minimum}-${maximum} characters`,
      field,
    );
    return undefined;
  }
  return value;
}

function optionalString(
  object: Record<string, unknown>,
  field: string,
  errors: ManifestIssue[],
  maximum = 2048,
): string | undefined {
  const value = object[field];
  if (value === undefined) {
    return undefined;
  }
  if (typeof value !== "string" || value.length > maximum) {
    issue(errors, "E_MANIFEST", `Field ${field} must be a string`, field);
    return undefined;
  }
  return value;
}

function optionalHttps(
  object: Record<string, unknown>,
  field: string,
  errors: ManifestIssue[],
): string | undefined {
  const value = optionalString(object, field, errors);
  if (value !== undefined && !value.startsWith("https://")) {
    issue(errors, "E_MANIFEST", `Field ${field} must be an HTTPS URL`, field);
    return undefined;
  }
  return value;
}

function stringArray(
  object: Record<string, unknown>,
  field: string,
  errors: ManifestIssue[],
): string[] | undefined {
  const value = object[field];
  if (value === undefined) {
    return undefined;
  }
  if (!Array.isArray(value)) {
    issue(errors, "E_MANIFEST", `Field ${field} must be an array`, field);
    return undefined;
  }
  const result: string[] = [];
  value.forEach((item, index) => {
    if (typeof item !== "string") {
      issue(errors, "E_MANIFEST", `Field ${field}[${index}] must be a string`, field);
      return;
    }
    result.push(item);
  });
  return result;
}

function safePath(value: string): boolean {
  if (value.length === 0 || value.length > 256) {
    return false;
  }
  if (value.startsWith("/") || value.includes("\\") || value.includes("//")) {
    return false;
  }
  if (value !== value.normalize("NFC")) {
    return false;
  }
  return value.split("/").every((segment) => segment !== "" && segment !== "." && segment !== "..");
}

interface Version {
  readonly major: number;
  readonly minor: number;
  readonly patch: number;
}

export function parseVersion(value: string): Version | null {
  const match = SEMVER_PATTERN.exec(value);
  if (match === null) {
    return null;
  }
  return {
    major: Number(match[1]),
    minor: Number(match[2]),
    patch: Number(match[3]),
  };
}

export function compareVersions(left: string, right: string): number {
  const first = parseVersion(left);
  const second = parseVersion(right);
  if (first === null || second === null) {
    throw new Error("Invalid semver version");
  }
  const segments: readonly [number, number][] = [
    [first.major, second.major],
    [first.minor, second.minor],
    [first.patch, second.patch],
  ];
  for (const [a, b] of segments) {
    if (a !== b) {
      return a < b ? -1 : 1;
    }
  }
  return 0;
}

interface Comparator {
  readonly operator: "=" | ">" | ">=" | "<" | "<=";
  readonly version: Version;
}

function versionText(version: Version): string {
  return `${version.major}.${version.minor}.${version.patch}`;
}

function comparator(operator: Comparator["operator"], version: Version): Comparator {
  return { operator, version };
}

function expandToken(token: string): Comparator[] | null {
  let operator: "^" | "~" | ">=" | ">" | "<=" | "<" | "=" = "=";
  let value = token;
  for (const prefix of ["^", "~", ">=", ">", "<=", "<", "="] as const) {
    if (token.startsWith(prefix)) {
      operator = prefix;
      value = token.slice(prefix.length);
      break;
    }
  }
  if (!RANGE_VERSION_PATTERN.test(value)) {
    return null;
  }
  const version = parseVersion(value);
  if (version === null) {
    return null;
  }
  if (operator === "^") {
    return [comparator(">=", version), comparator("<", { major: version.major + 1, minor: 0, patch: 0 })];
  }
  if (operator === "~") {
    return [comparator(">=", version), comparator("<", { major: version.major, minor: version.minor + 1, patch: 0 })];
  }
  return [comparator(operator, version)];
}

export function parseRange(range: string): readonly Comparator[] | null {
  if (range.length === 0 || range.includes("||") || range.includes("*")) {
    return null;
  }
  const tokens = range.trim().split(/\s+/);
  const result: Comparator[] = [];
  for (const token of tokens) {
    const expanded = expandToken(token);
    if (expanded === null) {
      return null;
    }
    result.push(...expanded);
  }
  return result;
}

export function matchesRange(version: string, range: string): boolean {
  const comparators = parseRange(range);
  if (comparators === null || parseVersion(version) === null) {
    return false;
  }
  for (const entry of comparators) {
    const comparison = compareVersions(version, versionText(entry.version));
    switch (entry.operator) {
      case "=":
        if (comparison !== 0) return false;
        break;
      case ">":
        if (comparison <= 0) return false;
        break;
      case ">=":
        if (comparison < 0) return false;
        break;
      case "<":
        if (comparison >= 0) return false;
        break;
      case "<=":
        if (comparison > 0) return false;
        break;
    }
  }
  return true;
}

export function canonicalKind(kind: ManifestKind): "code" | "script" | "hybrid" {
  if (kind === "java") {
    return "code";
  }
  if (kind === "ts") {
    return "script";
  }
  return kind;
}

export function validateManifest(
  input: unknown,
  options: { readonly hostVersion?: string } = {},
): ManifestValidation {
  const errors: ManifestIssue[] = [];
  if (!isRecord(input)) {
    return {
      ok: false,
      errors: [{ code: "E_MANIFEST", message: "Manifest root must be an object", path: "root" }],
    };
  }

  if (input["format"] !== "ngp") {
    issue(errors, "E_FORMAT", "Unsupported package format", "format");
  }
  if (input["formatVersion"] !== 1) {
    issue(errors, "E_FORMAT", "Unsupported format version", "formatVersion");
  }
  if (input["api"] !== 1) {
    issue(errors, "E_UNSUPPORTED_API", "Unsupported plugin API version", "api");
  }

  const id = requiredString(input, "id", errors, 3, 128);
  if (id !== undefined) {
    if (!ID_PATTERN.test(id)) {
      issue(errors, "E_MANIFEST", "Invalid plugin id", "id");
    }
    if (id.startsWith("app.nextgram.")) {
      issue(errors, "E_MANIFEST", "The app.nextgram namespace is reserved", "id");
    }
  }

  requiredString(input, "name", errors, 1, 64);
  const version = requiredString(input, "version", errors, 1, 128);
  if (version !== undefined && !SEMVER_PATTERN.test(version)) {
    issue(errors, "E_MANIFEST", "Invalid version", "version");
  }
  const versionCode = input["versionCode"];
  if (typeof versionCode !== "number" || !Number.isInteger(versionCode) || versionCode <= 0) {
    issue(errors, "E_MANIFEST", "versionCode must be a positive integer", "versionCode");
  }

  const kindValue = input["kind"];
  const kinds: readonly string[] = ["code", "script", "java", "ts", "hybrid"];
  if (typeof kindValue !== "string" || !kinds.includes(kindValue)) {
    issue(errors, "E_UNSUPPORTED_KIND", "Unknown plugin kind", "kind");
  }
  const kind = kindValue as ManifestKind;
  const isScript = kind === "script" || kind === "ts";
  const isCode = kind === "code" || kind === "java";
  const isHybrid = kind === "hybrid";

  const platforms = stringArray(input, "platforms", errors);
  if (platforms === undefined || platforms.length === 0) {
    issue(errors, "E_PLATFORM", "platforms must not be empty", "platforms");
  } else {
    for (const platform of platforms) {
      if (platform !== "android" && platform !== "desktop" && platform !== "*") {
        issue(errors, "E_PLATFORM", `Unknown platform: ${platform}`, "platforms");
      }
    }
    if ((isCode || isHybrid) && !platforms.includes("android")) {
      issue(errors, "E_PLATFORM", "Code plugin does not support Android", "platforms");
    }
  }

  requiredString(input, "description", errors, 1, 2000);
  const author = input["author"];
  if (!isRecord(author)) {
    issue(errors, "E_MANIFEST", "author must be an object", "author");
  } else {
    requiredString(author, "name", errors, 1, 128);
    optionalString(author, "telegram", errors);
    optionalHttps(author, "url", errors);
  }
  requiredString(input, "license", errors, 1, 128);

  const icon = requiredString(input, "icon", errors, 1, 256);
  if (icon !== undefined) {
    const lower = icon.toLowerCase();
    if (!safePath(icon) || !icon.startsWith("assets/")) {
      issue(errors, "E_MANIFEST", "Icon must live under assets/", "icon");
    } else if (!lower.endsWith(".png") && !lower.endsWith(".webp")) {
      issue(errors, "E_MANIFEST", "Icon must be a PNG or WebP image", "icon");
    }
  }

  const permissions = stringArray(input, "permissions", errors) ?? [];
  const seenPermissions = new Set<string>();
  for (const permission of permissions) {
    if (BLOCKED_PERMISSIONS.has(permission)) {
      issue(errors, "E_PERMISSION", `Blocked permission: ${permission}`, "permissions");
    } else if (!KNOWN_PERMISSIONS.has(permission)) {
      issue(errors, "E_PERMISSION", `Unknown permission: ${permission}`, "permissions");
    }
    if (seenPermissions.has(permission)) {
      issue(errors, "E_MANIFEST", `Duplicate permission: ${permission}`, "permissions");
    }
    seenPermissions.add(permission);
  }
  if (isScript && seenPermissions.has("internal.access")) {
    issue(errors, "E_PERMISSION", "Script plugins cannot request internal.access", "permissions");
  }

  const script = optionalString(input, "script", errors, 256);
  if (isScript || isHybrid) {
    if (script === undefined) {
      issue(errors, "E_PAYLOAD", "Script payload is required", "script");
    } else if (script !== "script/main.js") {
      issue(errors, "E_PAYLOAD", "Script must be script/main.js", "script");
    }
  } else if (script !== undefined) {
    issue(errors, "E_PAYLOAD", "Code plugins must not declare a script", "script");
  }

  const entrypointsValue = input["entrypoints"];
  let entrypoints: ManifestEntrypoints | undefined;
  if (entrypointsValue !== undefined) {
    if (!isRecord(entrypointsValue)) {
      issue(errors, "E_MANIFEST", "entrypoints must be an object", "entrypoints");
    } else {
      const android = requiredString(entrypointsValue, "android", errors, 1, 256);
      if (android !== undefined) {
        entrypoints = { android };
      }
    }
  }
  if (isCode || isHybrid) {
    if (entrypoints === undefined) {
      issue(errors, "E_MANIFEST", "entrypoints.android is required", "entrypoints.android");
    } else if (!CLASS_PATTERN.test(entrypoints.android)) {
      issue(errors, "E_MANIFEST", "Invalid entry class name", "entrypoints.android");
    } else {
      for (const prefix of RESERVED_CLASS_PREFIXES) {
        if (entrypoints.android.startsWith(prefix)) {
          issue(errors, "E_MANIFEST", "Entry class uses a reserved package", "entrypoints.android");
        }
      }
    }
  } else if (entrypoints !== undefined) {
    issue(errors, "E_MANIFEST", "Script plugins must not declare entrypoints", "entrypoints");
  }

  const nativeMethods = stringArray(input, "nativeMethods", errors);
  if (nativeMethods !== undefined) {
    if (!isHybrid) {
      issue(errors, "E_MANIFEST", "nativeMethods is only valid for hybrid plugins", "nativeMethods");
    }
    const seen = new Set<string>();
    for (const nativeMethod of nativeMethods) {
      if (!NATIVE_METHOD_PATTERN.test(nativeMethod)) {
        issue(errors, "E_MANIFEST", `Invalid native method: ${nativeMethod}`, "nativeMethods");
      }
      if (seen.has(nativeMethod)) {
        issue(errors, "E_MANIFEST", `Duplicate native method: ${nativeMethod}`, "nativeMethods");
      }
      seen.add(nativeMethod);
    }
  }

  const resources = stringArray(input, "resources", errors);
  if (resources !== undefined) {
    const seen = new Set<string>();
    for (const resource of resources) {
      if (!(RESOURCE_KINDS as readonly string[]).includes(resource)) {
        issue(errors, "E_MANIFEST", `Unknown resource kind: ${resource}`, "resources");
      }
      if (seen.has(resource)) {
        issue(errors, "E_MANIFEST", `Duplicate resource kind: ${resource}`, "resources");
      }
      seen.add(resource);
    }
  }

  const minHost = optionalString(input, "minHost", errors, 128);
  if (minHost !== undefined && parseRange(minHost) === null) {
    issue(errors, "E_MANIFEST", "minHost is not a valid semver range", "minHost");
  }
  const maxHost = optionalString(input, "maxHost", errors, 128);
  if (maxHost !== undefined && parseRange(maxHost) === null) {
    issue(errors, "E_MANIFEST", "maxHost is not a valid semver range", "maxHost");
  }

  const usesNewCapability =
    isScript ||
    isHybrid ||
    resources !== undefined ||
    nativeMethods !== undefined ||
    permissions.some((permission) => NEW_PERMISSIONS.has(permission));
  if (usesNewCapability && minHost === undefined) {
    issue(errors, "E_MANIFEST", "minHost is required for TypeScript, hybrid and new capabilities", "minHost");
  }

  if (options.hostVersion !== undefined) {
    if (minHost !== undefined && !matchesRange(options.hostVersion, minHost)) {
      issue(
        errors,
        "E_UNSUPPORTED_API",
        `Plugin requires NextGram ${minHost}`,
        "minHost",
      );
    }
    if (maxHost !== undefined && !matchesRange(options.hostVersion, maxHost)) {
      issue(errors, "E_UNSUPPORTED_API", "Plugin does not support this NextGram version", "maxHost");
    }
  }

  for (const field of ["homepage", "source", "support"] as const) {
    optionalHttps(input, field, errors);
  }
  const changelog = optionalString(input, "changelog", errors, 256);
  if (changelog !== undefined && !safePath(changelog)) {
    issue(errors, "E_MANIFEST", "Invalid changelog path", "changelog");
  }
  const screenshots = stringArray(input, "screenshots", errors);
  if (screenshots !== undefined) {
    if (screenshots.length > 6) {
      issue(errors, "E_MANIFEST", "Too many screenshots", "screenshots");
    }
    for (const screenshot of screenshots) {
      if (!safePath(screenshot)) {
        issue(errors, "E_MANIFEST", `Invalid screenshot path: ${screenshot}`, "screenshots");
      }
    }
  }
  for (const field of ["experimental", "deprecated"] as const) {
    if (input[field] !== undefined && typeof input[field] !== "boolean") {
      issue(errors, "E_MANIFEST", `${field} must be a boolean`, field);
    }
  }

  if (errors.length > 0) {
    return { ok: false, errors };
  }

  const manifest: PluginManifest = {
    format: "ngp",
    formatVersion: 1,
    id: id!,
    name: input["name"] as string,
    version: version!,
    versionCode: versionCode as number,
    kind,
    api: 1,
    platforms: platforms ?? [],
    description: input["description"] as string,
    author: author as unknown as ManifestAuthor,
    license: input["license"] as string,
    icon: icon!,
    permissions,
    ...(script === undefined ? {} : { script }),
    ...(entrypoints === undefined ? {} : { entrypoints }),
    ...(nativeMethods === undefined ? {} : { nativeMethods }),
    ...(minHost === undefined ? {} : { minHost }),
    ...(maxHost === undefined ? {} : { maxHost }),
    ...(resources === undefined ? {} : { resources: resources as ResourceKind[] }),
    ...(input["homepage"] === undefined ? {} : { homepage: input["homepage"] as string }),
    ...(input["source"] === undefined ? {} : { source: input["source"] as string }),
    ...(input["support"] === undefined ? {} : { support: input["support"] as string }),
    ...(changelog === undefined ? {} : { changelog }),
    ...(screenshots === undefined ? {} : { screenshots }),
    ...(input["experimental"] === undefined ? {} : { experimental: input["experimental"] as boolean }),
    ...(input["deprecated"] === undefined ? {} : { deprecated: input["deprecated"] as boolean }),
  };
  return { ok: true, errors: [], manifest };
}

export function assertManifest(
  input: unknown,
  options: { readonly hostVersion?: string } = {},
): PluginManifest {
  const result = validateManifest(input, options);
  if (!result.ok || result.manifest === undefined) {
    throw new ManifestError(result.errors);
  }
  return result.manifest;
}

export function parseManifest(
  text: string,
  options: { readonly hostVersion?: string } = {},
): PluginManifest {
  let parsed: unknown;
  try {
    parsed = JSON.parse(text);
  } catch (error) {
    const message = error instanceof Error ? error.message : "Invalid JSON";
    throw new ManifestError([{ code: "E_MANIFEST", message, path: "root" }]);
  }
  return assertManifest(parsed, options);
}

export function readManifest(
  root: string,
  options: { readonly hostVersion?: string } = {},
): PluginManifest {
  return parseManifest(readFileSync(join(root, "plugin.json"), "utf8"), options);
}
