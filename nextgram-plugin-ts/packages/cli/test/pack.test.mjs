import test from "node:test";
import assert from "node:assert/strict";
import { spawnSync } from "node:child_process";
import { existsSync, mkdtempSync, mkdirSync, readFileSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { fileURLToPath } from "node:url";
import { pack, PackError } from "../dist/pack.js";
import { verify } from "../dist/verify.js";

const workspace = fileURLToPath(new URL("../../..", import.meta.url));
const pluginIndex = join(workspace, "packages", "plugin", "src", "index.ts");

const PNG = Buffer.from(
  "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==",
  "base64",
);

function esbuildPath() {
  const candidates = [
    process.env.NEXTGRAM_ESBUILD,
    join(workspace, "node_modules", ".bin", "esbuild"),
    join(workspace, "packages", "cli", "node_modules", ".bin", "esbuild"),
  ];
  return candidates.find((candidate) => candidate !== undefined && candidate.length > 0 && existsSync(candidate));
}

function createPlugin() {
  const directory = mkdtempSync(join(tmpdir(), "ngp-pack-"));
  mkdirSync(join(directory, "src"), { recursive: true });
  mkdirSync(join(directory, "assets"), { recursive: true });
  writeFileSync(join(directory, "assets", "icon.png"), PNG);
  writeFileSync(join(directory, "README.md"), "# Example\n");
  writeFileSync(join(directory, "LICENSE"), "Apache-2.0\n");
  writeFileSync(
    join(directory, "plugin.json"),
    JSON.stringify(
      {
        format: "ngp",
        formatVersion: 1,
        id: "dev.nextgram.packtest",
        name: "Pack test",
        version: "1.0.0",
        versionCode: 1,
        kind: "ts",
        api: 1,
        platforms: ["android"],
        description: "Pack round-trip fixture",
        author: { name: "NextGram" },
        license: "Apache-2.0",
        icon: "assets/icon.png",
        permissions: ["ui.screens"],
        script: "script/main.js",
        minHost: "^1.0.0",
      },
      null,
      2,
    ),
  );
  writeFileSync(
    join(directory, "src", "index.ts"),
    `import { definePlugin, column, text } from ${JSON.stringify(pluginIndex)};
export default definePlugin({
  onLoad(ctx) {
    ctx.screens.replace("chat_list", {
      create: () => column({ children: [text("pack test")] }),
    });
  },
});
`,
  );
  return directory;
}

function packOptions(directory, out) {
  const esbuild = esbuildPath();
  return {
    root: directory,
    skipTypecheck: true,
    unsigned: true,
    out,
    ...(esbuild === undefined ? {} : { esbuildPath: esbuild }),
  };
}

test("unsigned deterministic pack round-trip", (context) => {
  if (esbuildPath() === undefined) {
    context.skip("NEXTGRAM_ESBUILD is not set");
    return;
  }
  const directory = createPlugin();
  try {
    const first = pack(packOptions(directory, "build/first.ngp"));
    assert.equal(first.signed, false);
    assert.ok(first.entries.includes("plugin.json"));
    assert.ok(first.entries.includes("script/main.js"));
    assert.ok(first.entries.includes("assets/icon.png"));

    const second = pack(packOptions(directory, "build/second.ngp"));
    assert.equal(first.sha256, second.sha256);
    assert.deepEqual(readFileSync(first.path), readFileSync(second.path));

    const result = verify(first.path);
    assert.equal(result.manifest.id, "dev.nextgram.packtest");
    assert.equal(result.signed, false);
    assert.equal(result.icon.width, 1);
    assert.equal(result.icon.height, 1);
    assert.equal(result.warnings.length, 1);
    assert.match(result.warnings[0], /unsigned/);
  } finally {
    rmSync(directory, { recursive: true, force: true });
  }
});

test("signed pack contains a verifiable PKCS#7 block", (context) => {
  if (esbuildPath() === undefined) {
    context.skip("NEXTGRAM_ESBUILD is not set");
    return;
  }
  if (spawnSync("openssl", ["version"], { stdio: "ignore" }).status !== 0) {
    context.skip("OpenSSL is not installed");
    return;
  }
  const directory = createPlugin();
  const keys = mkdtempSync(join(tmpdir(), "ngp-keys-"));
  const key = join(keys, "key.pem");
  const cert = join(keys, "cert.pem");
  try {
    const generated = spawnSync(
      "openssl",
      [
        "req",
        "-x509",
        "-newkey",
        "rsa:2048",
        "-keyout",
        key,
        "-out",
        cert,
        "-days",
        "2",
        "-nodes",
        "-subj",
        "/CN=NextGram Test",
      ],
      { stdio: "ignore" },
    );
    assert.equal(generated.status, 0);
    const result = pack({
      ...packOptions(directory, "build/signed.ngp"),
      unsigned: false,
      key,
      cert,
    });
    assert.equal(result.signed, true);
    assert.ok(result.entries.includes("META-INF/NGP.SF"));
    assert.ok(result.entries.includes("META-INF/NGP.RSA"));
    const verified = verify(result.path);
    assert.equal(verified.signed, true);
    assert.equal(verified.warnings.length, 0);
  } finally {
    rmSync(directory, { recursive: true, force: true });
    rmSync(keys, { recursive: true, force: true });
  }
});

test("pack rejects prohibited package entries", (context) => {
  if (esbuildPath() === undefined) {
    context.skip("NEXTGRAM_ESBUILD is not set");
    return;
  }
  const directory = createPlugin();
  try {
    pack(packOptions(directory, "build/valid.ngp"));
    writeFileSync(join(directory, "assets", "run.sh"), "echo no\n");
    try {
      pack(packOptions(directory, "build/bad.ngp"));
      assert.fail("expected pack to fail");
    } catch (error) {
      assert.ok(error instanceof PackError);
      assert.equal(error.code, "E_PAYLOAD");
    }
  } finally {
    rmSync(directory, { recursive: true, force: true });
  }
});
