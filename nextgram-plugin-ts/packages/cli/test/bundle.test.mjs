import test from "node:test";
import assert from "node:assert/strict";
import { existsSync, mkdtempSync, readFileSync, rmSync, writeFileSync, mkdirSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { fileURLToPath } from "node:url";
import { bundle, BundleError } from "../dist/bundle.js";

const workspace = fileURLToPath(new URL("../../..", import.meta.url));
const pluginIndex = join(workspace, "packages", "plugin", "src", "index.ts");

function esbuildPath() {
  const candidates = [
    process.env.NEXTGRAM_ESBUILD,
    join(workspace, "node_modules", ".bin", "esbuild"),
    join(workspace, "packages", "cli", "node_modules", ".bin", "esbuild"),
  ];
  return candidates.find((candidate) => candidate !== undefined && existsSync(candidate));
}

function fixture(name, source) {
  const directory = mkdtempSync(join(tmpdir(), `ngp-${name}-`));
  mkdirSync(join(directory, "src"), { recursive: true });
  writeFileSync(join(directory, "src", "index.ts"), source);
  return directory;
}

function expectCode(fn, code) {
  try {
    fn();
    assert.fail("expected bundle to fail");
  } catch (error) {
    assert.ok(error instanceof BundleError);
    assert.equal(error.code, code);
  }
}

test("rejects node:* imports", () => {
  const directory = fixture(
    "node-import",
    'import { readFile } from "node:fs/promises";\nexport const read = readFile;\n',
  );
  try {
    expectCode(
      () =>
        bundle({
          root: directory,
          entry: "src/index.ts",
          ...(esbuildPath() === undefined ? {} : { esbuildPath: esbuildPath() }),
        }),
      "E_NODE_IMPORT",
    );
  } finally {
    rmSync(directory, { recursive: true, force: true });
  }
});

test("rejects bare Node built-ins", () => {
  const directory = fixture("bare-node", 'import path from "path";\nexport default path;\n');
  try {
    expectCode(
      () =>
        bundle({
          root: directory,
          entry: "src/index.ts",
          ...(esbuildPath() === undefined ? {} : { esbuildPath: esbuildPath() }),
        }),
      "E_NODE_IMPORT",
    );
  } finally {
    rmSync(directory, { recursive: true, force: true });
  }
});

test("rejects dynamically computed imports", () => {
  const directory = fixture(
    "dynamic-import",
    'export async function load(name: string) {\n  return import(name);\n}\n',
  );
  try {
    expectCode(
      () =>
        bundle({
          root: directory,
          entry: "src/index.ts",
          ...(esbuildPath() === undefined ? {} : { esbuildPath: esbuildPath() }),
        }),
      "E_DYNAMIC_IMPORT",
    );
  } finally {
    rmSync(directory, { recursive: true, force: true });
  }
});

test("rejects require and module.exports", () => {
  const directory = fixture(
    "runtime-esm",
    'const fs = require("fs");\nmodule.exports = { fs };\n',
  );
  try {
    expectCode(
      () =>
        bundle({
          root: directory,
          entry: "src/index.ts",
          ...(esbuildPath() === undefined ? {} : { esbuildPath: esbuildPath() }),
        }),
      "E_RUNTIME_ESM",
    );
  } finally {
    rmSync(directory, { recursive: true, force: true });
  }
});

test("produces a single IIFE that sets __ngp_plugin__", (context) => {
  const esbuild = esbuildPath();
  if (esbuild === undefined) {
    context.skip("esbuild is not installed");
    return;
  }
  const directory = fixture(
    "valid",
    `import { definePlugin, column, text } from ${JSON.stringify(pluginIndex)};
export default definePlugin({
  onLoad() {
    const tree = column({ children: [text("hello")] });
    if (tree.type !== "column") throw new Error("bad tree");
  },
});
`,
  );
  try {
    const result = bundle({
      root: directory,
      entry: "src/index.ts",
      esbuildPath: esbuild,
    });
    const output = readFileSync(result.outfile, "utf8");
    assert.ok(output.includes("__ngp_plugin__"));
    assert.ok(/^\(\s*(?:\(\)\s*=>|function\b)/.test(output.trimStart()));
    assert.ok(result.bytes > 100);
  } finally {
    rmSync(directory, { recursive: true, force: true });
  }
});
