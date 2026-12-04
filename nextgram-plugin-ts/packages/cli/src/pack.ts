import { existsSync, mkdirSync, readFileSync, statSync, writeFileSync } from "node:fs";
import { dirname, extname, join, resolve } from "node:path";
import { build, type BuildOptions } from "./build.js";
import {
  ALLOWED_ROOTS,
  MAX_DEX_BYTES,
  MAX_ICON_BYTES,
  MAX_MANIFEST_BYTES,
  MAX_PACKAGE_BYTES,
  MAX_README_BYTES,
  MAX_SCRIPT_BYTES,
  MAX_UNCOMPRESSED_BYTES,
  PROHIBITED_EXTENSIONS,
  formatBytes,
} from "./limits.js";
import { readManifest, type PluginManifest } from "./manifest.js";
import { signedZipEntries } from "./sign.js";
import { sha256, walkFiles } from "./util.js";
import { writeZip, type ZipInputEntry } from "./zip.js";

export interface PackOptions extends BuildOptions {
  readonly out?: string;
  readonly key?: string;
  readonly cert?: string;
  readonly unsigned?: boolean;
  readonly opensslPath?: string;
}

export interface PackResult {
  readonly path: string;
  readonly bytes: number;
  readonly sha256: string;
  readonly signed: boolean;
  readonly manifest: PluginManifest;
  readonly entries: readonly string[];
}

export class PackError extends Error {
  readonly code: string;

  constructor(code: string, message: string) {
    super(message);
    this.name = "PackError";
    this.code = code;
  }
}

function validateName(name: string): void {
  if (name.length === 0 || name.length > 512) {
    throw new PackError("E_UNSAFE_PATH", `Invalid package entry: ${name}`);
  }
  if (name.startsWith("/") || name.includes("\\") || name.includes("//")) {
    throw new PackError("E_UNSAFE_PATH", `Unsafe package entry: ${name}`);
  }
  if (name !== name.normalize("NFC")) {
    throw new PackError("E_UNSAFE_PATH", `Entry path is not NFC-normalized: ${name}`);
  }
  for (const segment of name.split("/")) {
    if (segment === "" || segment === "." || segment === "..") {
      throw new PackError("E_UNSAFE_PATH", `Unsafe package entry: ${name}`);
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

function validateContent(name: string, data: Buffer): void {
  const lower = name.toLowerCase();
  if (lower.startsWith("lib/") || lower.includes("/lib/")) {
    throw new PackError("E_PAYLOAD", `Native libraries are not allowed: ${name}`);
  }
  const extension = extname(lower);
  if (PROHIBITED_EXTENSIONS.has(extension)) {
    if (lower !== "script/main.js" && lower !== "android/dex/classes.dex") {
      throw new PackError("E_PAYLOAD", `Prohibited file type: ${name}`);
    }
  }
  if (lower.endsWith(".dex") && lower !== "android/dex/classes.dex") {
    throw new PackError("E_PAYLOAD", `Unexpected DEX file: ${name}`);
  }
  if (lower.startsWith("android/") && lower !== "android/dex/classes.dex") {
    throw new PackError("E_PAYLOAD", `Unexpected Android payload entry: ${name}`);
  }
  if (lower.startsWith("script/") && lower !== "script/main.js") {
    throw new PackError("E_SCRIPT", `Unexpected script entry: ${name}`);
  }
  if (isArchive(data)) {
    throw new PackError("E_PAYLOAD", `Nested archives are not allowed: ${name}`);
  }
}

function addFile(
  files: ZipInputEntry[],
  root: string,
  name: string,
  limit?: number,
): void {
  const path = join(root, name);
  if (!existsSync(path)) {
    throw new PackError("E_PAYLOAD", `Missing package entry: ${name}`);
  }
  if (!statSync(path).isFile()) {
    throw new PackError("E_PAYLOAD", `Package entry is not a file: ${name}`);
  }
  const data = readFileSync(path);
  validateName(name);
  validateContent(name, data);
  if (limit !== undefined && data.length > limit) {
    throw new PackError("E_TOO_LARGE", `Entry exceeds ${formatBytes(limit)}: ${name}`);
  }
  files.push({ name, data });
}

function addDirectory(files: ZipInputEntry[], root: string, directory: string): void {
  const absolute = join(root, directory);
  if (!existsSync(absolute)) {
    return;
  }
  for (const name of walkFiles(absolute, root)) {
    addFile(files, root, name);
  }
}

export function collectPackageEntries(root: string, manifest: PluginManifest): ZipInputEntry[] {
  if (manifest.formatVersion !== 1) {
    throw new PackError("E_FORMAT", "Unsupported manifest format version");
  }
  const files: ZipInputEntry[] = [];
  addFile(files, root, "plugin.json", MAX_MANIFEST_BYTES);

  const hasScript = manifest.kind === "ts" || manifest.kind === "script" || manifest.kind === "hybrid";
  const hasDex = manifest.kind === "code" || manifest.kind === "java" || manifest.kind === "hybrid";
  if (hasScript) {
    addFile(files, root, "script/main.js", MAX_SCRIPT_BYTES);
  }
  if (hasDex) {
    addFile(files, root, "android/dex/classes.dex", MAX_DEX_BYTES);
  }

  addDirectory(files, root, "assets");
  addDirectory(files, root, "i18n");
  for (const name of ["LICENSE", "README.md", "CHANGELOG.md"]) {
    if (existsSync(join(root, name))) {
      addFile(files, root, name, name === "README.md" ? MAX_README_BYTES : undefined);
    }
  }
  if (manifest.changelog !== undefined && !files.some((file) => file.name === manifest.changelog)) {
    const rootEntry = manifest.changelog.split("/")[0];
    if (rootEntry === undefined || !ALLOWED_ROOTS.has(rootEntry)) {
      throw new PackError("E_FORMAT", `Changelog must live under an allowed root: ${manifest.changelog}`);
    }
    addFile(files, root, manifest.changelog, MAX_README_BYTES);
  }
  if (!files.some((file) => file.name === manifest.icon)) {
    throw new PackError("E_PAYLOAD", `Manifest icon is missing: ${manifest.icon}`);
  }
  const icon = files.find((file) => file.name === manifest.icon);
  if (icon !== undefined && icon.data.length > MAX_ICON_BYTES) {
    throw new PackError("E_TOO_LARGE", `Icon exceeds ${formatBytes(MAX_ICON_BYTES)}`);
  }

  const seen = new Set<string>();
  let total = 0;
  for (const file of files) {
    const lower = file.name.toLowerCase();
    if (seen.has(lower)) {
      throw new PackError("E_DUPLICATE_ENTRY", `Duplicate package entry: ${file.name}`);
    }
    seen.add(lower);
    total += file.data.length;
    if (total > MAX_UNCOMPRESSED_BYTES) {
      throw new PackError(
        "E_TOO_LARGE",
        `Uncompressed package exceeds ${formatBytes(MAX_UNCOMPRESSED_BYTES)}`,
      );
    }
  }
  return files.sort((left, right) => (left.name < right.name ? -1 : 1));
}

export function pack(options: PackOptions): PackResult {
  const root = resolve(options.root);
  build(options);
  const manifest = readManifest(root);
  const entries = collectPackageEntries(root, manifest);

  const key = options.key ?? process.env["NEXTGRAM_PLUGIN_KEY"];
  const cert = options.cert ?? process.env["NEXTGRAM_PLUGIN_CERT"];
  const unsigned = options.unsigned === true || process.env["NEXTGRAM_PLUGIN_UNSIGNED"] === "1";
  let finalEntries: readonly ZipInputEntry[] = entries;
  if (!unsigned) {
    if (key === undefined || cert === undefined) {
      throw new PackError(
        "E_SIGNATURE",
        "Signing requires --key and --cert PEM files, or pass --unsigned for developer mode",
      );
    }
    finalEntries = signedZipEntries(entries, {
      key,
      cert,
      ...(options.opensslPath === undefined ? {} : { opensslPath: options.opensslPath }),
    });
  }

  const archive = writeZip(finalEntries);
  if (archive.length > MAX_PACKAGE_BYTES) {
    throw new PackError(
      "E_TOO_LARGE",
      `Package exceeds ${formatBytes(MAX_PACKAGE_BYTES)}`,
    );
  }
  const output = resolve(root, options.out ?? join("build", `${manifest.id}-${manifest.version}.ngp`));
  mkdirSync(dirname(output), { recursive: true });
  writeFileSync(output, archive);

  return {
    path: output,
    bytes: archive.length,
    sha256: sha256(archive),
    signed: !unsigned,
    manifest,
    entries: finalEntries.map((entry) => entry.name),
  };
}
