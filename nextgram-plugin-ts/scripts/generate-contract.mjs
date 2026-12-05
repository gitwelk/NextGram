import { existsSync, readdirSync, mkdirSync, readFileSync, writeFileSync } from "node:fs";
import { basename, join } from "node:path";
import ts from "typescript";

function compareNames(left, right) {
  return left < right ? -1 : left > right ? 1 : 0;
}

const root = process.cwd();
const declarationDirectory = join(root, "packages", "plugin", "dist");
const files = readdirSync(declarationDirectory)
  .filter((name) => name.endsWith(".d.ts") && name !== "index.d.ts")
  .sort()
  .map((name) => join(declarationDirectory, name));
const program = ts.createProgram(files, {
  target: ts.ScriptTarget.ES2022,
  skipLibCheck: true,
  noEmit: true,
});
function membersOf(node, source) {
  if (!node.members) {
    return [];
  }
  return node.members.map((member) => {
    const name = member.name === undefined
      ? ""
      : typeof member.name.text === "string"
        ? member.name.text
        : member.name.getText(source);
    if (ts.isPropertySignature(member)) {
      return {
        name,
        kind: "property",
        type: member.type?.getText(source) ?? "unknown",
        optional: member.questionToken !== undefined,
      };
    }
    if (ts.isMethodSignature(member)) {
      return {
        name,
        kind: "method",
        signature: member.getText(source).replace(/\s+/g, " "),
        optional: member.questionToken !== undefined,
      };
    }
    return { name, kind: "member", signature: member.getText(source).replace(/\s+/g, " ") };
  });
}

const namespaces = {};
for (const file of files) {
  const source = program.getSourceFile(file);
  if (source === undefined) {
    continue;
  }
  const moduleName = basename(file).replace(/\.d\.ts$/, "");
  const exports = [];
  for (const statement of source.statements) {
    const exported = statement.modifiers?.some((modifier) => modifier.kind === ts.SyntaxKind.ExportKeyword) ?? false;
    if (!exported) {
      continue;
    }
    if (ts.isInterfaceDeclaration(statement)) {
      exports.push({
        name: statement.name.text,
        kind: "interface",
        members: membersOf(statement, source),
      });
    } else if (ts.isTypeAliasDeclaration(statement)) {
      exports.push({
        name: statement.name.text,
        kind: "type",
        type: statement.type.getText(source).replace(/\s+/g, " "),
      });
    } else if (ts.isFunctionDeclaration(statement) && statement.name !== undefined) {
      exports.push({
        name: statement.name.text,
        kind: "function",
        signature: statement.getText(source).replace(/\s+/g, " "),
      });
    } else if (ts.isClassDeclaration(statement) && statement.name !== undefined) {
      exports.push({
        name: statement.name.text,
        kind: "class",
        members: membersOf(statement, source),
      });
    } else if (ts.isVariableStatement(statement)) {
      for (const declaration of statement.declarationList.declarations) {
        if (ts.isIdentifier(declaration.name)) {
          exports.push({ name: declaration.name.text, kind: "const" });
        }
      }
    } else if (ts.isEnumDeclaration(statement)) {
      exports.push({ name: statement.name.text, kind: "enum" });
    }
  }
  namespaces[moduleName] = exports.sort((left, right) => compareNames(left.name, right.name));
}

const contract = {
  api: 1,
  generatedFrom: "packages/plugin/dist/*.d.ts",
  namespaces,
  limits: {
    uiNodes: 10000,
    uiDepth: 64,
    stringLength: 10000,
    canvasOps: 10000,
    bundleBytes: 8388608,
  },
};

mkdirSync(join(root, "contracts"), { recursive: true });
const target = join(root, "contracts", "sdk-contract.json");
const output = `${JSON.stringify(contract, null, 2)}\n`;
if (process.argv.includes("--check")) {
  const existing = existsSync(target) ? readFileSync(target, "utf8") : "";
  if (existing === output) {
    process.stdout.write(`contract is up to date (${Object.keys(namespaces).length} modules)\n`);
  } else {
    process.stderr.write("contract drift: contracts/sdk-contract.json is stale; run pnpm contract\n");
    process.exitCode = 1;
  }
} else {
  writeFileSync(target, output);
  process.stdout.write(`wrote contracts/sdk-contract.json (${Object.keys(namespaces).length} modules)\n`);
}
