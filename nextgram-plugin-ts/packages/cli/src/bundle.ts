import { createRequire } from "node:module";
import { existsSync, mkdirSync, readFileSync, statSync } from "node:fs";
import { dirname, extname, join, resolve } from "node:path";
import { MAX_SCRIPT_BYTES, formatBytes } from "./limits.js";
import { commandExists, firstExisting, runCommand } from "./util.js";

export interface BundleOptions {
  readonly root: string;
  readonly entry?: string;
  readonly outfile?: string;
  readonly esbuildPath?: string;
  readonly minify?: boolean;
}

export interface BundleResult {
  readonly entry: string;
  readonly outfile: string;
  readonly bytes: number;
  readonly sourceFiles: readonly string[];
  readonly imports: readonly string[];
}

export class BundleError extends Error {
  readonly code: string;

  constructor(code: string, message: string) {
    super(message);
    this.name = "BundleError";
    this.code = code;
  }
}

const NODE_BUILTINS = new Set([
  "assert",
  "assert/strict",
  "async_hooks",
  "buffer",
  "child_process",
  "cluster",
  "console",
  "constants",
  "crypto",
  "dgram",
  "diagnostics_channel",
  "dns",
  "domain",
  "events",
  "fs",
  "http",
  "http2",
  "https",
  "inspector",
  "module",
  "net",
  "os",
  "path",
  "perf_hooks",
  "process",
  "punycode",
  "querystring",
  "readline",
  "repl",
  "stream",
  "string_decoder",
  "sys",
  "timers",
  "tls",
  "trace_events",
  "tty",
  "url",
  "util",
  "v8",
  "vm",
  "wasi",
  "worker_threads",
  "zlib",
]);

const RESOLVE_EXTENSIONS = [".ts", ".tsx", ".mts", ".cts", ".js", ".jsx", ".mjs", ".cjs", ".json"];
const IMPORT_PATTERN = /\b(?:import|export)\s+(?:[^"'`]*?\s+from\s+)?["']([^"']+)["']/g;
const REQUIRE_PATTERN = /\brequire\s*\(\s*["']([^"']+)["']\s*\)/g;

function sanitize(code: string): string {
  let output = "";
  let index = 0;
  while (index < code.length) {
    const character = code[index]!;
    const next = code[index + 1];
    if (character === "/" && next === "/") {
      while (index < code.length && code[index] !== "\n") {
        output += " ";
        index += 1;
      }
      continue;
    }
    if (character === "/" && next === "*") {
      output += "  ";
      index += 2;
      while (index < code.length && !(code[index] === "*" && code[index + 1] === "/")) {
        output += " ";
        index += 1;
      }
      if (index < code.length) {
        output += "  ";
        index += 2;
      }
      continue;
    }
    if (character === '"' || character === "'" || character === "`") {
      const quote = character;
      output += " ";
      index += 1;
      while (index < code.length) {
        const current = code[index]!;
        output += current === "\n" ? "\n" : " ";
        index += 1;
        if (current === "\\") {
          if (index < code.length) {
            output += " ";
            index += 1;
          }
          continue;
        }
        if (current === quote) {
          break;
        }
      }
      continue;
    }
    output += character;
    index += 1;
  }
  return output;
}

function hasRuntimeRequire(code: string): boolean {
  const pattern = /\brequire\s*\(/g;
  let match: RegExpExecArray | null;
  while ((match = pattern.exec(code)) !== null) {
    const after = code.slice(match.index + match[0].length);
    if (/^\s*(?:\)\s*[:;]|[A-Za-z_$][\w$]*\s*:)/.test(after)) {
      continue;
    }
    return true;
  }
  return false;
}

function checkSpecifier(specifier: string, file: string): void {
  if (specifier.startsWith("node:")) {
    throw new BundleError("E_NODE_IMPORT", `Node built-in import is not allowed: ${specifier} in ${file}`);
  }
  if (NODE_BUILTINS.has(specifier)) {
    throw new BundleError("E_NODE_IMPORT", `Node built-in import is not allowed: ${specifier} in ${file}`);
  }
}

function resolveFile(from: string, specifier: string): string | null {
  const base = resolve(dirname(from), specifier);
  if (existsSync(base) && statSync(base).isFile()) {
    return base;
  }
  if (/\.(?:m|c)?js$/.test(base)) {
    const stem = base.replace(/\.(?:m|c)?js$/, "");
    for (const extension of [".ts", ".tsx", ".mts", ".cts"]) {
      const candidate = `${stem}${extension}`;
      if (existsSync(candidate) && statSync(candidate).isFile()) {
        return candidate;
      }
    }
  }
  for (const extension of RESOLVE_EXTENSIONS) {
    const candidate = `${base}${extension}`;
    if (existsSync(candidate) && statSync(candidate).isFile()) {
      return candidate;
    }
  }
  for (const extension of RESOLVE_EXTENSIONS) {
    const candidate = join(base, `index${extension}`);
    if (existsSync(candidate) && statSync(candidate).isFile()) {
      return candidate;
    }
  }
  return null;
}

function scanGraph(entry: string): { files: string[]; imports: string[] } {
  const visited = new Set<string>();
  const imports = new Set<string>();
  const queue = [entry];

  while (queue.length > 0) {
    const file = queue.pop()!;
    if (visited.has(file)) {
      continue;
    }
    visited.add(file);
    if (extname(file) === ".json") {
      continue;
    }
    const code = readFileSync(file, "utf8");
    const clean = sanitize(code);

    if (/\bimport\s*\(/.test(clean)) {
      throw new BundleError(
        "E_DYNAMIC_IMPORT",
        `Dynamic import is not allowed in a plugin bundle: ${file}`,
      );
    }
    if (/\bimport\s*\.\s*meta\b/.test(clean)) {
      throw new BundleError("E_RUNTIME_ESM", `import.meta is not allowed: ${file}`);
    }
    if (/\bimport\s*\(/.test(clean) || hasRuntimeRequire(clean)) {
      throw new BundleError("E_RUNTIME_ESM", `Runtime module loading is not allowed: ${file}`);
    }
    if (/\bmodule\s*\.\s*exports\b/.test(clean) || /\brequire\s*\./.test(clean)) {
      throw new BundleError("E_RUNTIME_ESM", `CommonJS module access is not allowed: ${file}`);
    }
    if (/\bexports\s*\./.test(clean)) {
      throw new BundleError("E_RUNTIME_ESM", `exports is not allowed: ${file}`);
    }
    if (/\b__dirname\b|\b__filename\b/.test(clean)) {
      throw new BundleError("E_NODE_GLOBAL", `Node globals are not allowed: ${file}`);
    }
    const matches = new Map<string, number>();
    for (const pattern of [IMPORT_PATTERN, REQUIRE_PATTERN]) {
      pattern.lastIndex = 0;
      let match: RegExpExecArray | null;
      while ((match = pattern.exec(code)) !== null) {
        const specifier = match[1];
        if (specifier !== undefined) {
          matches.set(specifier, (matches.get(specifier) ?? 0) + 1);
          imports.add(specifier);
        }
      }
    }

    for (const specifier of matches.keys()) {
      checkSpecifier(specifier, file);
      if (specifier.startsWith(".") || specifier.startsWith("/")) {
        const resolved = resolveFile(file, specifier);
        if (resolved === null) {
          throw new BundleError(
            "E_RESOLVE",
            `Cannot resolve import ${specifier} from ${file}`,
          );
        }
        queue.push(resolved);
      }
    }
  }

  return { files: [...visited].sort(), imports: [...imports].sort() };
}

export function resolveEsbuild(root: string, options: BundleOptions = { root }): string {
  const require = createRequire(import.meta.url);
  let resolved: string | undefined;
  try {
    resolved = require.resolve("esbuild/bin/esbuild");
  } catch {
    resolved = undefined;
  }
  const candidate = firstExisting([
    options.esbuildPath,
    process.env["NEXTGRAM_ESBUILD"],
    join(root, "node_modules", ".bin", "esbuild"),
    resolved,
    commandExists("esbuild") ? "esbuild" : undefined,
  ]);
  if (candidate === null) {
    throw new BundleError(
      "E_TOOLCHAIN",
      "esbuild was not found. Install dependencies or pass --esbuild <path>",
    );
  }
  return candidate;
}

export function bundle(options: BundleOptions): BundleResult {
  const root = resolve(options.root);
  const entry = resolve(root, options.entry ?? "src/index.ts");
  if (!existsSync(entry)) {
    throw new BundleError("E_ENTRY", `Plugin entry does not exist: ${entry}`);
  }
  const outfile = resolve(root, options.outfile ?? "script/main.js");
  const graph = scanGraph(entry);

  const esbuild = resolveEsbuild(root, options);
  mkdirSync(dirname(outfile), { recursive: true });
  const arguments_ = [
    entry,
    "--bundle",
    "--format=iife",
    "--platform=neutral",
    "--target=es2020",
    `--outfile=${outfile}`,
    "--log-level=warning",
    "--charset=utf8",
  ];
  if (options.minify === true) {
    arguments_.push("--minify");
  }
  const result = runCommand(esbuild, arguments_, { cwd: root });
  if (result.status !== 0) {
    throw new BundleError(
      "E_BUNDLE",
      `esbuild failed: ${(result.stderr || result.stdout).trim()}`,
    );
  }

  const output = readFileSync(outfile);
  if (output.length === 0) {
    throw new BundleError("E_BUNDLE", "esbuild produced an empty bundle");
  }
  if (output.length > MAX_SCRIPT_BYTES) {
    throw new BundleError(
      "E_TOO_LARGE",
      `script/main.js exceeds ${formatBytes(MAX_SCRIPT_BYTES)}`,
    );
  }
  const text = output.toString("utf8");
  if (!text.includes("__ngp_plugin__")) {
    throw new BundleError(
      "E_NO_GLOBAL",
      "Bundle does not assign globalThis.__ngp_plugin__; call definePlugin",
    );
  }
  const trimmed = text.replace(/^\s*"use strict";\s*/, "").trimStart();
  if (!/^\(\s*(?:\(\)\s*=>|function\b)/.test(trimmed)) {
    throw new BundleError("E_NOT_IIFE", "Bundle output is not a single IIFE");
  }
  const cleanOutput = sanitize(text);
  if (hasRuntimeRequire(cleanOutput) || /\brequire\s*\./.test(cleanOutput)) {
    throw new BundleError("E_RUNTIME_ESM", "Bundle retains a CommonJS require call");
  }
  if (/\bimport\s*\(/.test(cleanOutput) || /\bimport\s*\.\s*meta\b/.test(cleanOutput)) {
    throw new BundleError("E_RUNTIME_ESM", "Bundle retains a runtime ESM import");
  }
  if (/^\s*(?:import|export)\s/m.test(cleanOutput)) {
    throw new BundleError("E_RUNTIME_ESM", "Bundle retains a top-level ESM statement");
  }

  return {
    entry,
    outfile,
    bytes: output.length,
    sourceFiles: graph.files,
    imports: graph.imports,
  };
}
