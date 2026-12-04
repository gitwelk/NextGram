import { readFileSync } from "node:fs";
import { extname } from "node:path";
import {
  ALLOWED_META_INF,
  ALLOWED_ROOTS,
  MAX_COMPRESSION_RATIO,
  MAX_DEX_BYTES,
  MAX_ENTRIES,
  MAX_ENTRY_BYTES,
  MAX_ICON_BYTES,
  MAX_ICON_DIMENSION,
  MAX_MANIFEST_BYTES,
  MAX_PACKAGE_BYTES,
  MAX_README_BYTES,
  MAX_SCRIPT_BYTES,
  MAX_UNCOMPRESSED_BYTES,
  PROHIBITED_EXTENSIONS,
  formatBytes,
} from "./limits.js";
import { validateManifest, type PluginManifest } from "./manifest.js";
import { verifyDetached } from "./sign.js";
import { commandExists, sha256 } from "./util.js";
import { readZip, type ZipArchive, type ZipArchiveEntry } from "./zip.js";

export interface VerifyOptions {
  readonly hostVersion?: string;
  readonly opensslPath?: string;
}

export interface VerifyResult {
  readonly path: string;
  readonly size: number;
  readonly sha256: string;
  readonly manifest: PluginManifest;
  readonly entries: number;
  readonly uncompressedSize: number;
  readonly signed: boolean;
  readonly icon: { readonly width: number; readonly height: number; readonly format: "png" | "webp" };
  readonly warnings: readonly string[];
}

export class VerifyError extends Error {
  readonly code: string;

  constructor(code: string, message: string) {
    super(message);
    this.name = "VerifyError";
    this.code = code;
  }
}

function fail(code: string, message: string): never {
  throw new VerifyError(code, message);
}

function validateName(name: string): void {
  if (name.length === 0 || name.length > 512) {
    fail("E_UNSAFE_PATH", `Invalid entry name: ${name}`);
  }
  if (name.startsWith("/") || name.includes("\\") || name.includes("//")) {
    fail("E_UNSAFE_PATH", `Unsafe entry path: ${name}`);
  }
  if (name !== name.normalize("NFC")) {
    fail("E_UNSAFE_PATH", `Entry path is not NFC-normalized: ${name}`);
  }
  for (const character of name) {
    const code = character.codePointAt(0) ?? 0;
    if (code < 0x20 || code === 0x7f) {
      fail("E_UNSAFE_PATH", "Control characters in entry name");
    }
  }
  for (const segment of name.split("/")) {
    if (segment === "" || segment === "." || segment === "..") {
      fail("E_UNSAFE_PATH", `Unsafe entry path: ${name}`);
    }
  }
}

function isArchive(data: Uint8Array): boolean {
  if (
    data.length >= 4 &&
    data[0] === 0x50 &&
    data[1] === 0x4b &&
    (data[2] === 3 || data[2] === 5 || data[2] === 7) &&
    (data[3] === 4 || data[3] === 6 || data[3] === 8)
  ) {
    return true;
  }
  if (data.length >= 2 && data[0] === 0x1f && data[1] === 0x8b) {
    return true;
  }
  if (
    data.length >= 6 &&
    data[0] === 0x37 &&
    data[1] === 0x7a &&
    data[2] === 0xbc &&
    data[3] === 0xaf &&
    data[4] === 0x27 &&
    data[5] === 0x1c
  ) {
    return true;
  }
  if (data.length >= 6 && data[0] === 0xfd && data[1] === 0x37 && data[2] === 0x7a && data[3] === 0x58) {
    return true;
  }
  if (data.length >= 3 && data[0] === 0x42 && data[1] === 0x5a && data[2] === 0x68) {
    return true;
  }
  return false;
}

function validateContent(name: string, entry: ZipArchiveEntry): void {
  const lower = name.toLowerCase();
  if (lower.startsWith("lib/") || lower.includes("/lib/")) {
    fail("E_PAYLOAD", `Native libraries are not allowed: ${name}`);
  }
  const extension = extname(lower);
  if (PROHIBITED_EXTENSIONS.has(extension)) {
    if (lower !== "script/main.js" && lower !== "android/dex/classes.dex") {
      fail("E_PAYLOAD", `Prohibited file type: ${name}`);
    }
  }
  if (lower.endsWith(".dex") && lower !== "android/dex/classes.dex") {
    fail("E_PAYLOAD", `Unexpected DEX file: ${name}`);
  }
  if (lower.startsWith("android/") && lower !== "android/dex/classes.dex") {
    fail("E_PAYLOAD", `Unexpected Android payload entry: ${name}`);
  }
  if (lower.startsWith("script/") && lower !== "script/main.js") {
    fail("E_SCRIPT", `Unexpected script entry: ${name}`);
  }
  if (!lower.startsWith("META-INF/") && isArchive(entry.data)) {
    fail("E_PAYLOAD", `Nested archives are not allowed: ${name}`);
  }
}

function parseJarManifest(text: string): {
  main: Map<string, string>;
  sections: Map<string, Map<string, string>>;
} {
  const main = new Map<string, string>();
  const sections = new Map<string, Map<string, string>>();
  let current: Map<string, string> = main;
  let lastKey: string | null = null;
  const lines = text.replace(/\r\n/g, "\n").replace(/\r/g, "\n").split("\n");
  for (const line of lines) {
    if (line.length === 0) {
      current = new Map();
      lastKey = null;
      continue;
    }
    if (line.startsWith(" ") && lastKey !== null) {
      const previous = current.get(lastKey) ?? "";
      current.set(lastKey, previous + line.slice(1));
      continue;
    }
    const separator = line.indexOf(":");
    if (separator <= 0) {
      continue;
    }
    const key = line.slice(0, separator).trim();
    const value = line.slice(separator + 1).replace(/^ /, "");
    current.set(key, value);
    lastKey = key;
    if (key === "Name") {
      const name = value;
      current = new Map();
      current.set(key, name);
      sections.set(name, current);
    }
  }
  return { main, sections };
}

function digestMatches(data: Uint8Array, expected: string): boolean {
  const actual = Buffer.from(sha256(data), "hex").toString("base64");
  return actual === expected;
}

function validateIcon(data: Buffer): VerifyResult["icon"] {
  if (data.length < 12) {
    fail("E_PAYLOAD", "Icon is not a valid image");
  }
  if (data[0] === 0x89 && data[1] === 0x50 && data[2] === 0x4e && data[3] === 0x47) {
    if (data.length < 24) {
      fail("E_PAYLOAD", "Icon is not a valid PNG image");
    }
    const width = data.readInt32BE(16);
    const height = data.readInt32BE(20);
    if (width <= 0 || height <= 0 || width > MAX_ICON_DIMENSION || height > MAX_ICON_DIMENSION) {
      fail("E_PAYLOAD", "Icon dimensions are too large");
    }
    return { width, height, format: "png" };
  }
  if (
    data[0] === 0x52 &&
    data[1] === 0x49 &&
    data[2] === 0x46 &&
    data[3] === 0x46 &&
    data[8] === 0x57 &&
    data[9] === 0x45 &&
    data[10] === 0x42 &&
    data[11] === 0x50
  ) {
    return { width: 0, height: 0, format: "webp" };
  }
  fail("E_PAYLOAD", "Icon must be PNG or WebP");
}

function validateDex(entry: ZipArchiveEntry): void {
  if (entry.size > MAX_DEX_BYTES) {
    fail("E_DEX", "classes.dex exceeds 32 MB");
  }
  const data = entry.data;
  if (
    data.length < 8 ||
    data[0] !== 0x64 ||
    data[1] !== 0x65 ||
    data[2] !== 0x78 ||
    data[3] !== 0x0a
  ) {
    fail("E_DEX", "Invalid DEX magic");
  }
  const version = data.toString("ascii", 4, 7);
  if (version < "035" || version > "039") {
    fail("E_DEX", `Unsupported DEX version ${version}`);
  }
}

function verifySignature(
  archive: ZipArchive,
  warnings: string[],
  options: VerifyOptions,
): boolean {
  const hasSf = archive.has("META-INF/NGP.SF");
  const hasBlock = archive.has("META-INF/NGP.RSA") || archive.has("META-INF/NGP.EC");
  if (!hasSf && !hasBlock) {
    warnings.push("Package is unsigned; it is installable only in developer mode");
    return false;
  }
  if (!hasSf || !hasBlock) {
    fail("E_SIGNATURE", "Signature block is incomplete");
  }
  const manifestEntry = archive.get("META-INF/MANIFEST.MF");
  const sfEntry = archive.get("META-INF/NGP.SF");
  const blockEntry = archive.get("META-INF/NGP.RSA") ?? archive.get("META-INF/NGP.EC");
  if (manifestEntry === undefined || sfEntry === undefined || blockEntry === undefined) {
    fail("E_SIGNATURE", "Signature entries are missing");
  }
  const manifestText = manifestEntry.data.toString("utf8");
  const parsed = parseJarManifest(manifestText);
  for (const entry of archive.entries.values()) {
    if (entry.name.startsWith("META-INF/")) {
      continue;
    }
    const section = parsed.sections.get(entry.name);
    const digest = section?.get("SHA-256-Digest");
    if (digest === undefined) {
      fail("E_SIGNATURE", `Entry is not covered by a SHA-256 digest: ${entry.name}`);
    } else if (!digestMatches(entry.data, digest)) {
      fail("E_SIGNATURE", `Entry digest mismatch: ${entry.name}`);
    }
  }

  const sfText = sfEntry.data.toString("utf8");
  const sf = parseJarManifest(sfText);
  const expected = sf.main.get("SHA-256-Digest-Manifest");
  if (expected === undefined) {
    fail("E_SIGNATURE", "A SHA-256 manifest digest is required");
  }
  if (!digestMatches(manifestEntry.data, expected)) {
    fail("E_SIGNATURE", "Manifest digest mismatch");
  }
  if (commandExists(options.opensslPath ?? "openssl")) {
    if (!verifyDetached(sfEntry.data, blockEntry.data, {
      ...(options.opensslPath === undefined ? {} : { opensslPath: options.opensslPath }),
    })) {
      fail("E_SIGNATURE", "Signature block does not verify");
    }
  } else {
    warnings.push("OpenSSL was not found; PKCS#7 signature block was not cryptographically verified");
  }
  return true;
}

export function verify(path: string, options: VerifyOptions = {}): VerifyResult {
  let file: Buffer;
  try {
    file = readFileSync(path);
  } catch {
    fail("E_IO", `Package file does not exist: ${path}`);
  }
  if (file.length === 0) {
    fail("E_NOT_ZIP", "Empty package");
  }
  if (file.length > MAX_PACKAGE_BYTES) {
    fail("E_TOO_LARGE", `Package exceeds ${formatBytes(MAX_PACKAGE_BYTES)}`);
  }

  let archive: ZipArchive;
  try {
    archive = readZip(file);
  } catch (error) {
    fail("E_NOT_ZIP", error instanceof Error ? error.message : "Malformed ZIP archive");
  }
  if (archive.names.length === 0) {
    fail("E_NOT_ZIP", "Package is empty");
  }
  if (archive.names.length > MAX_ENTRIES) {
    fail("E_TOO_LARGE", "Package has too many entries");
  }
  if (archive.uncompressedSize > MAX_UNCOMPRESSED_BYTES) {
    fail("E_TOO_LARGE", "Uncompressed package exceeds 192 MB");
  }

  const lowerNames = new Set<string>();
  for (const name of archive.names) {
    const entry = archive.get(name)!;
    if (entry.directory) {
      fail("E_UNSAFE_PATH", `Directory entries are not allowed: ${name}`);
    }
    validateName(name);
    const lower = name.toLowerCase();
    if (lowerNames.has(lower)) {
      fail("E_DUPLICATE_ENTRY", `Duplicate entry: ${name}`);
    }
    lowerNames.add(lower);
    if (entry.size > MAX_ENTRY_BYTES) {
      fail("E_TOO_LARGE", `Entry exceeds 64 MB: ${name}`);
    }
    if (name === "script/main.js" && entry.size > MAX_SCRIPT_BYTES) {
      fail("E_TOO_LARGE", "script/main.js exceeds 8 MB");
    }
    if (name === "plugin.json" && entry.size > MAX_MANIFEST_BYTES) {
      fail("E_MANIFEST", "plugin.json is too large");
    }
    if (
      entry.size > 1024 &&
      entry.compressedSize > 0 &&
      entry.size / entry.compressedSize > MAX_COMPRESSION_RATIO
    ) {
      fail("E_TOO_LARGE", `Suspicious compression ratio: ${name}`);
    }
    const root = name.includes("/") ? name.slice(0, name.indexOf("/")) : name;
    if (!ALLOWED_ROOTS.has(root) && root !== "theme") {
      fail("E_FORMAT", `Unknown package entry: ${name}`);
    }
    if (root === "theme") {
      fail("E_FORMAT", `Unexpected theme entry: ${name}`);
    }
    if (name.startsWith("META-INF/")) {
      if (!ALLOWED_META_INF.has(name)) {
        fail("E_SIGNATURE", `Unexpected META-INF entry: ${name}`);
      }
      if (entry.size > 64 * 1024) {
        fail("E_SIGNATURE", "Signature entry is too large");
      }
    } else {
      validateContent(name, entry);
    }
  }

  const manifestEntry = archive.get("plugin.json");
  if (manifestEntry === undefined) {
    fail("E_MANIFEST", "plugin.json is missing");
  }
  let manifest: PluginManifest;
  try {
    const parsed: unknown = JSON.parse(manifestEntry.data.toString("utf8"));
    const result = validateManifest(parsed, {
      ...(options.hostVersion === undefined ? {} : { hostVersion: options.hostVersion }),
    });
    if (!result.ok || result.manifest === undefined) {
      fail("E_MANIFEST", result.errors.map((error) => error.message).join("; "));
    }
    manifest = result.manifest;
  } catch (error) {
    if (error instanceof VerifyError) {
      throw error;
    }
    fail("E_MANIFEST", error instanceof Error ? error.message : "Invalid plugin.json");
  }

  const hasScript = manifest.kind === "ts" || manifest.kind === "script" || manifest.kind === "hybrid";
  const hasDex = manifest.kind === "code" || manifest.kind === "java" || manifest.kind === "hybrid";
  if (hasScript && !archive.has("script/main.js")) {
    fail("E_PAYLOAD", "Script payload is missing");
  }
  if (hasDex && !archive.has("android/dex/classes.dex")) {
    fail("E_PAYLOAD", "Code payload is missing");
  }
  if (!hasDex && archive.has("android/dex/classes.dex")) {
    fail("E_PAYLOAD", "Unexpected Android payload");
  }
  if (!hasScript && archive.has("script/main.js")) {
    fail("E_PAYLOAD", "Unexpected script payload");
  }
  if (manifest.script !== undefined && !archive.has(manifest.script)) {
    fail("E_PAYLOAD", `Missing package entry: ${manifest.script}`);
  }
  if (manifest.entrypoints !== undefined && !archive.has("android/dex/classes.dex")) {
    fail("E_PAYLOAD", "entrypoints.android requires android/dex/classes.dex");
  }
  for (const referenced of [manifest.icon, manifest.changelog ?? null]) {
    if (referenced !== null && !archive.has(referenced)) {
      fail("E_PAYLOAD", `Missing package entry: ${referenced}`);
    }
  }
  for (const screenshot of manifest.screenshots ?? []) {
    if (!archive.has(screenshot)) {
      fail("E_PAYLOAD", `Missing screenshot entry: ${screenshot}`);
    }
  }
  const iconEntry = archive.get(manifest.icon);
  if (iconEntry === undefined) {
    fail("E_PAYLOAD", "Icon is missing");
  }
  if (iconEntry.size > MAX_ICON_BYTES) {
    fail("E_TOO_LARGE", "Icon exceeds 2 MB");
  }
  const icon = validateIcon(iconEntry.data);

  const readme = archive.get("README.md");
  if (readme !== undefined && readme.size > MAX_README_BYTES) {
    fail("E_TOO_LARGE", "README.md is too large");
  }
  const changelog = archive.get("CHANGELOG.md");
  if (changelog !== undefined && changelog.size > MAX_README_BYTES) {
    fail("E_TOO_LARGE", "CHANGELOG.md is too large");
  }
  const dex = archive.get("android/dex/classes.dex");
  if (dex !== undefined) {
    validateDex(dex);
  }

  const warnings: string[] = [];
  const script = archive.get("script/main.js");
  if (script !== undefined && !script.data.toString("utf8").includes("__ngp_plugin__")) {
    warnings.push("script/main.js does not contain a literal __ngp_plugin__ assignment");
  }
  const signed = verifySignature(archive, warnings, options);

  return {
    path,
    size: file.length,
    sha256: sha256(file),
    manifest,
    entries: archive.names.length,
    uncompressedSize: archive.uncompressedSize,
    signed,
    icon,
    warnings,
  };
}
