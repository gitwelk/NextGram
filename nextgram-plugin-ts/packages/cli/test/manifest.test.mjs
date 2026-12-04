import test from "node:test";
import assert from "node:assert/strict";
import { validateManifest, matchesRange, parseRange } from "../dist/manifest.js";

function base(overrides = {}) {
  return {
    format: "ngp",
    formatVersion: 1,
    id: "dev.nextgram.example",
    name: "Example",
    version: "1.0.0",
    versionCode: 1,
    kind: "ts",
    api: 1,
    platforms: ["android"],
    description: "Example plugin",
    author: { name: "NextGram" },
    license: "Apache-2.0",
    icon: "assets/icon.png",
    permissions: ["ui.screens", "chats.read"],
    script: "script/main.js",
    minHost: "^1.0.0",
    ...overrides,
  };
}

test("accepts a valid TypeScript manifest", () => {
  const result = validateManifest(base());
  assert.equal(result.ok, true);
  assert.equal(result.manifest?.kind, "ts");
  assert.equal(result.manifest?.script, "script/main.js");
});

test("requires minHost for TypeScript and hybrid packages", () => {
  const result = validateManifest(base({ minHost: undefined }));
  assert.equal(result.ok, false);
  assert.ok(result.errors.some((error) => error.path === "minHost"));
});

test("accepts a legacy Java package without minHost", () => {
  const result = validateManifest(
    base({
      kind: "java",
      script: undefined,
      minHost: undefined,
      permissions: ["ui.settings"],
      entrypoints: { android: "dev.example.Plugin" },
    }),
  );
  assert.equal(result.ok, true);
});

test("rejects hybrid packages without a payload pair", () => {
  const result = validateManifest(
    base({
      kind: "hybrid",
      script: undefined,
      entrypoints: undefined,
    }),
  );
  assert.equal(result.ok, false);
  assert.ok(result.errors.some((error) => error.path === "script"));
  assert.ok(result.errors.some((error) => error.path === "entrypoints.android"));
});

test("validates nativeMethods names and duplicates", () => {
  const result = validateManifest(
    base({
      kind: "hybrid",
      permissions: ["ui.settings"],
      entrypoints: { android: "dev.example.NativeModule" },
      nativeMethods: ["doWork", "1bad", "doWork"],
    }),
  );
  assert.equal(result.ok, false);
  const messages = result.errors.map((error) => error.message).join("\n");
  assert.match(messages, /Invalid native method/);
  assert.match(messages, /Duplicate native method/);
});

test("validates the resources enum", () => {
  const result = validateManifest(base({ resources: ["font", "sound", "bogus"] }));
  assert.equal(result.ok, false);
  assert.ok(result.errors.some((error) => error.message.includes("bogus")));
});

test("rejects script plugins that request internal.access", () => {
  const result = validateManifest(base({ permissions: ["ui.screens", "internal.access"] }));
  assert.equal(result.ok, false);
  assert.ok(result.errors.some((error) => error.message.includes("internal.access")));
});

test("requires minHost for newly added capabilities", () => {
  const result = validateManifest(
    base({
      kind: "code",
      script: undefined,
      minHost: undefined,
      permissions: ["chats.admin"],
      entrypoints: { android: "dev.example.Plugin" },
    }),
  );
  assert.equal(result.ok, false);
  assert.ok(result.errors.some((error) => error.path === "minHost"));
});

test("checks host version ranges", () => {
  const result = validateManifest(base({ minHost: ">=2.0.0" }), { hostVersion: "1.9.0" });
  assert.equal(result.ok, false);
  assert.ok(result.errors.some((error) => error.code === "E_UNSUPPORTED_API"));
});

test("supports the documented semver range grammar", () => {
  assert.equal(matchesRange("1.4.0", "^1.2.3"), true);
  assert.equal(matchesRange("2.0.0", "^1.2.3"), false);
  assert.equal(matchesRange("1.2.9", "~1.2.3"), true);
  assert.equal(matchesRange("1.3.0", "~1.2.3"), false);
  assert.equal(matchesRange("1.5.0", ">=1.2.3 <2.0.0"), true);
  assert.equal(parseRange("*"), null);
  assert.equal(parseRange("^1.2.3 || ^2.0.0"), null);
  assert.ok(parseRange("1.2.3"));
});
