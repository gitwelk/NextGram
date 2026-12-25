import test from "node:test";
import assert from "node:assert/strict";
import { existsSync, mkdirSync, mkdtempSync, readFileSync, rmSync, symlinkSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join, resolve } from "node:path";
import { initPlugin } from "../dist/init.js";
import { runDoctor } from "../dist/doctor.js";
import { inspectTopic } from "../dist/inspect.js";
import { generateKeypair } from "../dist/keygen.js";
import { build } from "../dist/build.js";
import { pack } from "../dist/pack.js";
import { verify } from "../dist/verify.js";

function withTempDir(fn) {
  const dir = mkdtempSync(join(tmpdir(), "ngp-dx-"));
  try {
    fn(dir);
  } finally {
    rmSync(dir, { recursive: true, force: true });
  }
}

test("init, doctor, keygen, build, pack and verify work end to end", () => {
  withTempDir((dir) => {
    const pluginDir = join(dir, "hello");
    const init = initPlugin({
      dir: pluginDir,
      id: "com.example.hello",
      name: "Hello",
      template: "basic",
    });
    assert.equal(init.id, "com.example.hello");
    assert.ok(existsSync(join(pluginDir, "plugin.json")));
    assert.ok(existsSync(join(pluginDir, "assets/icon.png")));
    mkdirSync(join(pluginDir, "node_modules/@nextgram"), { recursive: true });
    symlinkSync(resolve("packages/plugin"), join(pluginDir, "node_modules/@nextgram/plugin"));

    const report = runDoctor(pluginDir);
    assert.equal(report.ok, true, JSON.stringify(report.issues));

    const keys = generateKeypair({ outDir: join(dir, "keys"), name: "Test Author" });
    assert.ok(existsSync(keys.keyPath));
    assert.ok(existsSync(keys.certPath));
    assert.equal(keys.fingerprintSha256.length, 64);

    const built = build({ root: pluginDir, skipTypecheck: true });
    assert.ok(built.bundle);

    const out = join(dir, "hello-1.0.0.ngp");
    const packed = pack({
      root: pluginDir,
      out,
      key: keys.keyPath,
      cert: keys.certPath,
      skipTypecheck: true,
    });
    assert.equal(packed.signed, true);

    const verified = verify(out, { hostVersion: "13.4.6" });
    assert.equal(verified.manifest.id, "com.example.hello");
    assert.equal(verified.signed, true);
  });
});

test("doctor catches missing permissions from source usage", () => {
  withTempDir((dir) => {
    initPlugin({ dir, id: "com.example.badperms", name: "BadPerms", template: "basic" });
    writeFileSync(
      join(dir, "src/index.ts"),
      `export default { onLoad(ctx) { ctx.privacy.setHideTyping(true); ctx.appearance.setAvatarShape(1); } };\n`,
    );
    const report = runDoctor(dir);
    assert.equal(report.ok, false);
    assert.ok(report.issues.some((i) => i.severity === "error" && i.message.includes("privacy.control")));
    assert.ok(report.issues.some((i) => i.severity === "error" && i.message.includes("ui.appearance")));
  });
});

test("init creates valid java and hybrid scaffolds", () => {
  withTempDir((dir) => {
    const javaDir = join(dir, "java");
    initPlugin({ dir: javaDir, id: "com.example.javapkg", kind: "java" });
    assert.ok(existsSync(join(javaDir, "src/com/example/javapkg/JavapkgPlugin.java")));
    assert.equal(runDoctor(javaDir).ok, true);

    const hybridDir = join(dir, "hybrid");
    initPlugin({ dir: hybridDir, id: "com.example.hybridpkg", kind: "hybrid" });
    const manifest = JSON.parse(readFileSync(join(hybridDir, "plugin.json"), "utf8"));
    assert.equal(manifest.kind, "hybrid");
    assert.deepEqual(manifest.nativeMethods, ["ping"]);
    assert.equal(runDoctor(hybridDir).ok, true);
  });
});

test("inspect returns catalog topics and llms.txt", () => {
  const overview = JSON.parse(inspectTopic("overview", undefined, true));
  assert.equal(overview.api, 1);
  assert.ok(overview.permissions >= 40);

  const permissions = JSON.parse(inspectTopic("permissions", undefined, true));
  assert.ok(permissions.some((p) => p.name === "ui.appearance"));

  const api = JSON.parse(inspectTopic("api", "messages", true));
  assert.equal(api.namespace, "messages");

  const llms = inspectTopic("llms");
  assert.ok(llms.includes("NextGram Plugin SDK"));
});
