import { existsSync, mkdirSync, readFileSync, writeFileSync } from "node:fs";
import { dirname, relative, resolve } from "node:path";

export const CONTRACT_PATH = "contracts/sdk-contract.json";
export const SCHEMA_PATH = "packages/plugin/src/generated/sdk-schema.ts";

export interface ContractMember {
  readonly name: string;
  readonly kind: string;
  readonly type?: string;
  readonly signature?: string;
  readonly optional?: boolean;
}

export interface ContractExport {
  readonly name: string;
  readonly kind: string;
  readonly type?: string;
  readonly signature?: string;
  readonly members?: readonly ContractMember[];
}

export interface SdkContract {
  readonly api: number;
  readonly namespaces: Readonly<Record<string, readonly ContractExport[]>>;
  readonly limits?: Readonly<Record<string, number>>;
}

export interface SchemaStats {
  readonly path: string;
  readonly modules: number;
  readonly exports: number;
}

export interface SchemaCheckResult extends SchemaStats {
  readonly ok: boolean;
  readonly message: string;
}

export function parseContract(text: string): SdkContract {
  let value: unknown;
  try {
    value = JSON.parse(text);
  } catch (error) {
    throw new Error(`E_CONTRACT: contract is not valid JSON: ${messageOf(error)}`);
  }
  if (!isRecord(value)) {
    throw new Error("E_CONTRACT: contract must be a JSON object");
  }
  if (typeof value["api"] !== "number") {
    throw new Error("E_CONTRACT: api must be a number");
  }
  const namespaces = value["namespaces"];
  if (!isRecord(namespaces)) {
    throw new Error("E_CONTRACT: namespaces must be an object");
  }
  const parsed: Record<string, readonly ContractExport[]> = {};
  for (const [module, entries] of Object.entries(namespaces)) {
    if (!Array.isArray(entries)) {
      throw new Error(`E_CONTRACT: namespaces.${module} must be an array`);
    }
    parsed[module] = entries.map((entry, index) => parseExport(module, entry, index));
  }
  return {
    api: value["api"],
    namespaces: parsed,
    ...(isRecord(value["limits"]) ? { limits: parseLimits(value["limits"]) } : {}),
  };
}

export function normalizeContract(contract: SdkContract): SdkContract {
  const namespaces: Record<string, readonly ContractExport[]> = {};
  for (const module of Object.keys(contract.namespaces).sort()) {
    namespaces[module] = [...contract.namespaces[module]!]
      .sort((left, right) => compareNames(left.name, right.name))
      .map(normalizeExport);
  }
  const limits = contract.limits === undefined
    ? undefined
    : Object.fromEntries(Object.entries(contract.limits).sort(([left], [right]) => compareNames(left, right)));
  return {
    api: contract.api,
    namespaces,
    ...(limits === undefined ? {} : { limits }),
  };
}

export function renderSchema(contract: SdkContract): string {
  const normalized = normalizeContract(contract);
  return [
    "// Generated schema map; source of truth: contracts/sdk-contract.json",
    "",
    `export const SDK_SCHEMA = ${JSON.stringify(normalized, null, 2)};`,
    "",
  ].join("\n");
}

export function writeSchema(root: string): SchemaStats {
  const contract = parseContract(readFileSync(resolve(root, CONTRACT_PATH), "utf8"));
  const target = resolve(root, SCHEMA_PATH);
  mkdirSync(dirname(target), { recursive: true });
  writeFileSync(target, renderSchema(contract));
  return stats(target, contract);
}

export function checkSchema(root: string): SchemaCheckResult {
  const contract = parseContract(readFileSync(resolve(root, CONTRACT_PATH), "utf8"));
  const target = resolve(root, SCHEMA_PATH);
  const expected = renderSchema(contract);
  const base = stats(target, contract);
  if (!existsSync(target)) {
    return {
      ...base,
      ok: false,
      message: `schema is missing: ${relative(root, target)}; run pnpm schema`,
    };
  }
  const actual = readFileSync(target, "utf8");
  if (actual === expected) {
    return {
      ...base,
      ok: true,
      message: `schema is up to date: ${base.modules} modules, ${base.exports} exports`,
    };
  }
  return {
    ...base,
    ok: false,
    message: `schema drift at ${relative(root, target)}:${firstDifferenceLine(expected, actual)}; run pnpm schema`,
  };
}

function parseExport(module: string, value: unknown, index: number): ContractExport {
  if (!isRecord(value)) {
    throw new Error(`E_CONTRACT: namespaces.${module}[${index}] must be an object`);
  }
  if (typeof value["name"] !== "string" || value["name"].length === 0) {
    throw new Error(`E_CONTRACT: namespaces.${module}[${index}].name must be a non-empty string`);
  }
  if (typeof value["kind"] !== "string" || value["kind"].length === 0) {
    throw new Error(`E_CONTRACT: namespaces.${module}[${index}].kind must be a non-empty string`);
  }
  const members = value["members"];
  if (members !== undefined && !Array.isArray(members)) {
    throw new Error(`E_CONTRACT: namespaces.${module}[${index}].members must be an array`);
  }
  return {
    name: value["name"],
    kind: value["kind"],
    ...optionalString(value, "type"),
    ...optionalString(value, "signature"),
    ...(members === undefined
      ? {}
      : {
          members: members.map((member, memberIndex) =>
            parseMember(module, value["name"] as string, member, memberIndex)),
        }),
  };
}

function parseMember(module: string, exportName: string, value: unknown, index: number): ContractMember {
  if (!isRecord(value)) {
    throw new Error(`E_CONTRACT: ${module}.${exportName}.members[${index}] must be an object`);
  }
  if (typeof value["name"] !== "string") {
    throw new Error(`E_CONTRACT: ${module}.${exportName}.members[${index}].name must be a string`);
  }
  if (typeof value["kind"] !== "string") {
    throw new Error(`E_CONTRACT: ${module}.${exportName}.members[${index}].kind must be a string`);
  }
  return {
    name: value["name"],
    kind: value["kind"],
    ...optionalString(value, "type"),
    ...optionalString(value, "signature"),
    ...(typeof value["optional"] === "boolean" ? { optional: value["optional"] } : {}),
  };
}

function parseLimits(value: Readonly<Record<string, unknown>>): Readonly<Record<string, number>> {
  const limits: Record<string, number> = {};
  for (const [key, limit] of Object.entries(value)) {
    if (typeof limit !== "number" || !Number.isFinite(limit)) {
      throw new Error(`E_CONTRACT: limits.${key} must be a finite number`);
    }
    limits[key] = limit;
  }
  return limits;
}

function normalizeExport(value: ContractExport): ContractExport {
  return {
    name: value.name,
    kind: value.kind,
    ...(value.type === undefined ? {} : { type: value.type }),
    ...(value.signature === undefined ? {} : { signature: value.signature }),
    ...(value.members === undefined
      ? {}
      : {
          members: [...value.members]
            .sort((left, right) => compareNames(left.name, right.name))
            .map((member) => ({
              name: member.name,
              kind: member.kind,
              ...(member.type === undefined ? {} : { type: member.type }),
              ...(member.signature === undefined ? {} : { signature: member.signature }),
              ...(member.optional === undefined ? {} : { optional: member.optional }),
            })),
        }),
  };
}

function optionalString(record: Readonly<Record<string, unknown>>, key: string): Record<string, string> {
  const value = record[key];
  return typeof value === "string" ? { [key]: value } : {};
}

function stats(path: string, contract: SdkContract): SchemaStats {
  return {
    path,
    modules: Object.keys(contract.namespaces).length,
    exports: Object.values(contract.namespaces).reduce((total, entries) => total + entries.length, 0),
  };
}

function firstDifferenceLine(expected: string, actual: string): number {
  const expectedLines = expected.split("\n");
  const actualLines = actual.split("\n");
  const length = Math.max(expectedLines.length, actualLines.length);
  for (let index = 0; index < length; index++) {
    if (expectedLines[index] !== actualLines[index]) {
      return index + 1;
    }
  }
  return 1;
}

function messageOf(error: unknown): string {
  return error instanceof Error ? error.message : String(error);
}

function compareNames(left: string, right: string): number {
  return left < right ? -1 : left > right ? 1 : 0;
}

function isRecord(value: unknown): value is Readonly<Record<string, unknown>> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}
