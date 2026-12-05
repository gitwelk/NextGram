import test from "node:test";
import assert from "node:assert/strict";
import { mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { checkSchema, parseContract, renderSchema, writeSchema } from "../dist/schema.js";

const CONTRACT = {
  api: 1,
  namespaces: {
    zeta: [
      { name: "Zeta", kind: "type", type: "string" },
      { name: "Alpha", kind: "interface", members: [
        { name: "zulu", kind: "property", type: "number", optional: true },
        { name: "alpha", kind: "method", signature: "alpha(): void;" },
      ] },
    ],
    alpha: [{ name: "Only", kind: "const" }],
  },
  limits: { uiNodes: 10, uiDepth: 2 },
};

test("renderSchema sorts modules, exports and members", () => {
  const text = renderSchema(parseContract(JSON.stringify(CONTRACT)));
  const json = text.slice(text.indexOf("{"), text.lastIndexOf("}") + 1);
  const schema = JSON.parse(json);

  assert.deepEqual(Object.keys(schema.namespaces), ["alpha", "zeta"]);
  assert.deepEqual(schema.namespaces.zeta.map((entry) => entry.name), ["Alpha", "Zeta"]);
  assert.deepEqual(schema.namespaces.zeta[0].members.map((member) => member.name), ["alpha", "zulu"]);
  assert.deepEqual(Object.keys(schema.limits), ["uiDepth", "uiNodes"]);
  assert.match(text, /^\/\/ Generated schema map/m);
});

test("parseContract rejects malformed contracts", () => {
  assert.throws(() => parseContract("not json"), /E_CONTRACT/);
  assert.throws(() => parseContract(JSON.stringify({ api: 1 })), /namespaces/);
  assert.throws(
    () => parseContract(JSON.stringify({ api: 1, namespaces: { bad: [{ kind: "type" }] } })),
    /name/,
  );
  assert.throws(
    () => parseContract(JSON.stringify({ api: 1, namespaces: {}, limits: { uiNodes: "many" } })),
    /limits/,
  );
});

test("checkSchema accepts a written schema and rejects drift", () => {
  const root = mkdtempSync(join(tmpdir(), "ngp-schema-"));
  try {
    mkdirSync(join(root, "contracts"), { recursive: true });
    writeFileSync(join(root, "contracts", "sdk-contract.json"), JSON.stringify(CONTRACT));

    const missing = checkSchema(root);
    assert.equal(missing.ok, false);
    assert.match(missing.message, /missing/);

    const written = writeSchema(root);
    assert.equal(written.modules, 2);
    assert.equal(written.exports, 3);

    const clean = checkSchema(root);
    assert.equal(clean.ok, true);

    const target = join(root, "packages", "plugin", "src", "generated", "sdk-schema.ts");
    writeFileSync(target, `${readFileSync(target, "utf8")}// drift\n`);

    const drifted = checkSchema(root);
    assert.equal(drifted.ok, false);
    assert.match(drifted.message, /drift/);
  } finally {
    rmSync(root, { recursive: true, force: true });
  }
});
