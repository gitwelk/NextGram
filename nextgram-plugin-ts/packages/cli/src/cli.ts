#!/usr/bin/env node
import { resolve } from "node:path";
import { build } from "./build.js";
import { startDev } from "./dev.js";
import { runDoctor } from "./doctor.js";
import { initPlugin, type InitKind, type InitTemplate } from "./init.js";
import { inspectTopic } from "./inspect.js";
import { generateKeypair } from "./keygen.js";
import { formatBytes } from "./limits.js";
import { pack } from "./pack.js";
import { verify } from "./verify.js";

const VERSION = "1.0.0";

process.stdout.on("error", (error: NodeJS.ErrnoException) => {
  if (error.code === "EPIPE") {
    process.exit(0);
  }
  throw error;
});

const HELP = `nextgram-plugin ${VERSION}

Usage:
  nextgram-plugin init    [dir] [options]
  nextgram-plugin doctor  [root] [options]
  nextgram-plugin inspect [topic] [namespace] [options]
  nextgram-plugin keygen  [options]
  nextgram-plugin build   [root] [options]
  nextgram-plugin pack    [root] [options]
  nextgram-plugin verify  <package.ngp> [options]
  nextgram-plugin dev     [root] [options]

Init options:
  --id <id>             Reverse-DNS plugin id
  --name <name>         Display name
  --kind <kind>         ts | java | hybrid
  --template <tpl>      basic | settings | commands | appearance | screen | overlay | hybrid
  --author <name>       Author name
  --description <text>  Short plugin description
  --force               Overwrite existing files

Doctor options:
  --json                Print report as JSON

Inspect options:
  --json                Print catalog output as JSON

Keygen options:
  --out <dir>           Output directory (default keys)
  --name <cn>           Certificate common name
  --type <ec|rsa>       Key algorithm (default ec)
  --openssl <path>      OpenSSL binary

Build options:
  --entry <path>        Plugin entry file (default src/index.ts)
  --out <path>          Bundle output (default script/main.js)
  --tsc <path>          TypeScript compiler binary
  --esbuild <path>      esbuild binary
  --skip-typecheck      Disable the tsc --noEmit pass
  --minify              Minify the bundle

Pack options (in addition to build options):
  --key <pem>           PKCS#8/PKCS#1 private key
  --cert <pem>          X.509 signing certificate
  --unsigned            Developer mode, do not sign
  --openssl <path>      OpenSSL binary

Verify options:
  --host-version <ver>  Check minHost/maxHost against a host version
  --json                Print the summary as JSON

Dev options:
  --push                Pack, push into the device inbox and reload with adb
  --adb <path>          adb binary
`;

interface Parsed {
  readonly command: string | undefined;
  readonly positional: readonly string[];
  readonly flags: ReadonlyMap<string, string | true>;
}

function parseArguments(arguments_: readonly string[]): Parsed {
  const positional: string[] = [];
  const flags = new Map<string, string | true>();
  const valueFlags = new Set([
    "--id",
    "--name",
    "--kind",
    "--template",
    "--author",
    "--description",
    "--type",
    "--entry",
    "--out",
    "--tsc",
    "--esbuild",
    "--key",
    "--cert",
    "--openssl",
    "--adb",
    "--host-version",
  ]);
  for (let index = 0; index < arguments_.length; index += 1) {
    const argument = arguments_[index]!;
    if (argument.startsWith("--")) {
      const [name, inline] = argument.split("=", 2);
      if (inline !== undefined) {
        flags.set(name!, inline);
      } else if (valueFlags.has(argument)) {
        const value = arguments_[index + 1];
        if (value === undefined || value.startsWith("--")) {
          throw new Error(`Missing value for ${argument}`);
        }
        flags.set(argument, value);
        index += 1;
      } else {
        flags.set(argument, true);
      }
    } else {
      positional.push(argument);
    }
  }
  return {
    command: positional[0],
    positional: positional.slice(1),
    flags,
  };
}

function value(flags: ReadonlyMap<string, string | true>, name: string): string | undefined {
  const flag = flags.get(name);
  return typeof flag === "string" ? flag : undefined;
}

function bool(flags: ReadonlyMap<string, string | true>, name: string): boolean {
  return flags.get(name) === true;
}

function commonOptions(
  flags: ReadonlyMap<string, string | true>,
  root: string,
  useBundleOut = true,
): {
  root: string;
  entry?: string;
  outfile?: string;
  tscPath?: string;
  esbuildPath?: string;
  skipTypecheck?: boolean;
  minify?: boolean;
} {
  const entry = value(flags, "--entry");
  const outfile = useBundleOut ? value(flags, "--out") : undefined;
  const tscPath = value(flags, "--tsc");
  const esbuildPath = value(flags, "--esbuild");
  return {
    root,
    ...(entry === undefined ? {} : { entry }),
    ...(outfile === undefined ? {} : { outfile }),
    ...(tscPath === undefined ? {} : { tscPath }),
    ...(esbuildPath === undefined ? {} : { esbuildPath }),
    ...(bool(flags, "--skip-typecheck") ? { skipTypecheck: true } : {}),
    ...(bool(flags, "--minify") ? { minify: true } : {}),
  };
}

function runBuild(flags: ReadonlyMap<string, string | true>, root: string): void {
  const result = build(commonOptions(flags, root));
  process.stdout.write(
    `${result.manifest.id} ${result.manifest.version} (${result.manifest.kind})\n`,
  );
  process.stdout.write(`typecheck: ${result.typecheck}\n`);
  if (result.bundle !== undefined) {
    process.stdout.write(
      `bundle: ${result.bundle.outfile} (${formatBytes(result.bundle.bytes)}, ${result.bundle.sourceFiles.length} sources)\n`,
    );
  }
  for (const warning of result.warnings) {
    process.stdout.write(`warning: ${warning}\n`);
  }
}

function runPack(flags: ReadonlyMap<string, string | true>, root: string): void {
  const key = value(flags, "--key");
  const cert = value(flags, "--cert");
  const openssl = value(flags, "--openssl");
  const out = value(flags, "--out");
  const result = pack({
    ...commonOptions(flags, root, false),
    ...(out === undefined ? {} : { out }),
    ...(key === undefined ? {} : { key }),
    ...(cert === undefined ? {} : { cert }),
    ...(openssl === undefined ? {} : { opensslPath: openssl }),
    ...(bool(flags, "--unsigned") ? { unsigned: true } : {}),
  });
  process.stdout.write(`${result.path}\n`);
  process.stdout.write(
    `  ${formatBytes(result.bytes)}  sha256 ${result.sha256}  ${result.signed ? "signed" : "unsigned"}\n`,
  );
  process.stdout.write(`  ${result.entries.length} entries\n`);
}

function runVerify(flags: ReadonlyMap<string, string | true>, file: string): void {
  const hostVersion = value(flags, "--host-version");
  const result = verify(file, {
    ...(hostVersion === undefined ? {} : { hostVersion }),
  });
  if (bool(flags, "--json")) {
    process.stdout.write(`${JSON.stringify(result, null, 2)}\n`);
    return;
  }
  process.stdout.write(`${result.manifest.id} ${result.manifest.version} (${result.manifest.kind})\n`);
  process.stdout.write(`  package     ${formatBytes(result.size)} (${result.entries} entries)\n`);
  process.stdout.write(`  unpacked    ${formatBytes(result.uncompressedSize)}\n`);
  process.stdout.write(`  sha256      ${result.sha256}\n`);
  process.stdout.write(`  signature   ${result.signed ? "verified" : "unsigned"}\n`);
  process.stdout.write(
    `  icon        ${result.icon.format} ${result.icon.width}x${result.icon.height}\n`,
  );
  process.stdout.write(`  api         ${result.manifest.api}, minHost ${result.manifest.minHost ?? "none"}\n`);
  for (const warning of result.warnings) {
    process.stdout.write(`  warning: ${warning}\n`);
  }
}

async function main(): Promise<void> {
  const arguments_ = process.argv.slice(2);
  if (arguments_.length === 0 || arguments_[0] === "--help" || arguments_[0] === "-h") {
    process.stdout.write(HELP);
    return;
  }
  if (arguments_[0] === "--version" || arguments_[0] === "-v") {
    process.stdout.write(`${VERSION}\n`);
    return;
  }
  const parsed = parseArguments(arguments_);
  if (parsed.command === undefined || parsed.command === "help") {
    process.stdout.write(HELP);
    return;
  }
  if (parsed.command === "version") {
    process.stdout.write(`${VERSION}\n`);
    return;
  }
  const root = resolve(parsed.positional[0] ?? ".");
  switch (parsed.command) {
    case "init": {
      const result = initPlugin({
        dir: root,
        ...(value(parsed.flags, "--id") === undefined ? {} : { id: value(parsed.flags, "--id")! }),
        ...(value(parsed.flags, "--name") === undefined ? {} : { name: value(parsed.flags, "--name")! }),
        ...(value(parsed.flags, "--kind") === undefined ? {} : { kind: value(parsed.flags, "--kind") as InitKind }),
        ...(value(parsed.flags, "--template") === undefined ? {} : { template: value(parsed.flags, "--template") as InitTemplate }),
        ...(value(parsed.flags, "--author") === undefined ? {} : { author: value(parsed.flags, "--author")! }),
        ...(value(parsed.flags, "--description") === undefined ? {} : { description: value(parsed.flags, "--description")! }),
        ...(bool(parsed.flags, "--force") ? { force: true } : {}),
      });
      process.stdout.write(`created ${result.id} (${result.kind}/${result.template}) in ${result.dir}\n`);
      for (const file of result.files) {
        process.stdout.write(`  ${file}\n`);
      }
      return;
    }
    case "doctor": {
      const report = runDoctor(root);
      if (bool(parsed.flags, "--json")) {
        process.stdout.write(`${JSON.stringify(report, null, 2)}\n`);
      } else {
        process.stdout.write(`${report.pluginId ?? report.root}: ${report.ok ? "ok" : "failed"}\n`);
        for (const issue of report.issues) {
          const where = issue.path ? ` (${issue.path})` : "";
          process.stdout.write(`  [${issue.severity}] ${issue.code}: ${issue.message}${where}\n`);
        }
      }
      if (!report.ok) {
        process.exitCode = 1;
      }
      return;
    }
    case "inspect": {
      const topic = parsed.positional[0] ?? "overview";
      const argument = parsed.positional[1];
      process.stdout.write(inspectTopic(topic, argument, bool(parsed.flags, "--json")));
      return;
    }
    case "keygen": {
      const outDir = value(parsed.flags, "--out") ?? "keys";
      const typeFlag = value(parsed.flags, "--type");
      const result = generateKeypair({
        outDir,
        ...(value(parsed.flags, "--name") === undefined ? {} : { name: value(parsed.flags, "--name")! }),
        ...(typeFlag === "rsa" || typeFlag === "ec" ? { type: typeFlag } : {}),
        ...(value(parsed.flags, "--openssl") === undefined ? {} : { opensslPath: value(parsed.flags, "--openssl")! }),
      });
      process.stdout.write(`key: ${result.keyPath}\n`);
      process.stdout.write(`cert: ${result.certPath}\n`);
      process.stdout.write(`sha256: ${result.fingerprintSha256}\n`);
      return;
    }
    case "build":
      runBuild(parsed.flags, root);
      return;
    case "pack":
      runPack(parsed.flags, root);
      return;
    case "verify": {
      const file = parsed.positional[0];
      if (file === undefined) {
        throw new Error("verify requires a package path");
      }
      runVerify(parsed.flags, resolve(file));
      return;
    }
    case "dev": {
      const adb = value(parsed.flags, "--adb");
      const out = value(parsed.flags, "--out");
      const session = startDev({
        ...commonOptions(parsed.flags, root, false),
        ...(out === undefined ? {} : { out }),
        ...(value(parsed.flags, "--key") === undefined ? {} : { key: value(parsed.flags, "--key")! }),
        ...(value(parsed.flags, "--cert") === undefined ? {} : { cert: value(parsed.flags, "--cert")! }),
        ...(bool(parsed.flags, "--unsigned") ? { unsigned: true } : {}),
        ...(bool(parsed.flags, "--push") ? { push: true } : {}),
        ...(adb === undefined ? {} : { adbPath: adb }),
      });
      process.once("SIGINT", () => {
        session.stop();
        process.exit(0);
      });
      process.once("SIGTERM", () => {
        session.stop();
        process.exit(0);
      });
      await new Promise<void>(() => undefined);
      return;
    }
    default:
      throw new Error(`Unknown command: ${parsed.command}`);
  }
}

main().catch((error: unknown) => {
  const code = typeof error === "object" && error !== null && "code" in error
    ? String((error as { code: unknown }).code)
    : "E_CLI";
  const message = error instanceof Error ? error.message : String(error);
  process.stderr.write(`${code}: ${message}\n`);
  process.exitCode = 1;
});
