import { createRequire } from "node:module";
import { existsSync } from "node:fs";
import { join, resolve } from "node:path";
import { bundle, BundleError, type BundleResult } from "./bundle.js";
import { readManifest, type PluginManifest } from "./manifest.js";
import { commandExists, firstExisting, runCommand } from "./util.js";

export interface BuildOptions {
  readonly root: string;
  readonly entry?: string;
  readonly outfile?: string;
  readonly tscPath?: string;
  readonly esbuildPath?: string;
  readonly skipTypecheck?: boolean;
  readonly minify?: boolean;
}

export interface BuildResult {
  readonly root: string;
  readonly manifest: PluginManifest;
  readonly typecheck: "passed" | "skipped";
  readonly bundle?: BundleResult;
  readonly warnings: readonly string[];
}

export class BuildError extends Error {
  readonly code: string;

  constructor(code: string, message: string) {
    super(message);
    this.name = "BuildError";
    this.code = code;
  }
}

export function resolveTsc(root: string, tscPath?: string): string | null {
  const require = createRequire(import.meta.url);
  let resolved: string | undefined;
  try {
    resolved = require.resolve("typescript/bin/tsc");
  } catch {
    resolved = undefined;
  }
  return firstExisting([
    tscPath,
    process.env["NEXTGRAM_TSC"],
    join(root, "node_modules", ".bin", "tsc"),
    resolved,
    commandExists("tsc") ? "tsc" : undefined,
  ]);
}

export function typecheck(options: BuildOptions): "passed" | "skipped" {
  if (options.skipTypecheck === true) {
    return "skipped";
  }
  const root = resolve(options.root);
  const tsc = resolveTsc(root, options.tscPath);
  if (tsc === null) {
    return "skipped";
  }
  const tsconfig = join(root, "tsconfig.json");
  const entry = resolve(root, options.entry ?? "src/index.ts");
  const arguments_ = existsSync(tsconfig)
    ? ["--noEmit", "-p", tsconfig]
    : [
        "--noEmit",
        "--strict",
        "--target",
        "ES2020",
        "--module",
        "ESNext",
        "--moduleResolution",
        "Bundler",
        "--skipLibCheck",
        entry,
      ];
  const result = runCommand(tsc, arguments_, { cwd: root, timeoutMs: 180_000 });
  if (result.status !== 0) {
    throw new BuildError(
      "E_TYPECHECK",
      `TypeScript typecheck failed:\n${(result.stdout || result.stderr).trim()}`,
    );
  }
  return "passed";
}

export function build(options: BuildOptions): BuildResult {
  const root = resolve(options.root);
  let manifest: PluginManifest;
  try {
    manifest = readManifest(root);
  } catch (error) {
    if (error instanceof Error) {
      throw new BuildError("E_MANIFEST", error.message);
    }
    throw error;
  }

  const warnings: string[] = [];
  const needsScript = manifest.kind === "ts" || manifest.kind === "script" || manifest.kind === "hybrid";
  if (!needsScript) {
    return { root, manifest, typecheck: "skipped", warnings };
  }

  const typecheckResult = typecheck(options);
  if (typecheckResult === "skipped" && options.skipTypecheck !== true) {
    warnings.push(
      "TypeScript compiler was not found; build continued without typechecking. Install typescript or pass --tsc.",
    );
  }

  let bundled: BundleResult;
  try {
    bundled = bundle({
      root,
      ...(options.entry === undefined ? {} : { entry: options.entry }),
      ...(options.outfile === undefined ? {} : { outfile: options.outfile }),
      ...(options.esbuildPath === undefined ? {} : { esbuildPath: options.esbuildPath }),
      ...(options.minify === undefined ? {} : { minify: options.minify }),
    });
  } catch (error) {
    if (error instanceof BundleError) {
      throw new BuildError(error.code, error.message);
    }
    throw error;
  }

  return { root, manifest, typecheck: typecheckResult, bundle: bundled, warnings };
}
