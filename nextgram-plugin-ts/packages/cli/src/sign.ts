import { X509Certificate } from "node:crypto";
import { existsSync, mkdtempSync, rmSync, writeFileSync, readFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { sha256, runCommand, commandExists } from "./util.js";
import type { ZipInputEntry } from "./zip.js";

export interface SigningOptions {
  readonly key?: string;
  readonly cert?: string;
  readonly opensslPath?: string;
}

export interface SignatureFiles {
  readonly manifest: Buffer;
  readonly signatureFile: Buffer;
  readonly signatureBlock: Buffer;
  readonly blockName: "META-INF/NGP.RSA" | "META-INF/NGP.EC";
}

function utf8Length(value: string): number {
  return Buffer.byteLength(value, "utf8");
}

function foldLine(line: string): string[] {
  if (utf8Length(line) <= 70) {
    return [line];
  }
  const result: string[] = [];
  let current = "";
  let currentBytes = 0;
  let continuation = false;
  for (const character of line) {
    const bytes = utf8Length(character);
    const limit = 70;
    if (currentBytes + bytes > limit && current.length > 0) {
      result.push(current);
      current = " ";
      currentBytes = 1;
      continuation = true;
    }
    current += character;
    currentBytes += bytes;
  }
  if (current.length > 0) {
    if (continuation && current.startsWith(" ") === false) {
      current = ` ${current}`;
    }
    result.push(current);
  }
  return result;
}

function writeSection(lines: readonly string[]): string {
  return lines.flatMap((line) => foldLine(line)).join("\r\n");
}

export interface ManifestParts {
  readonly manifest: Buffer;
  readonly main: Buffer;
  readonly sections: readonly { readonly name: string; readonly bytes: Buffer }[];
}

export function buildManifestParts(files: readonly ZipInputEntry[]): ManifestParts {
  const main = Buffer.from(
    `${writeSection(["Manifest-Version: 1.0", "Created-By: NextGram Plugin CLI"])}\r\n\r\n`,
    "utf8",
  );
  const sections = files
    .filter((file) => !file.name.startsWith("META-INF/"))
    .map((file) => file.name)
    .sort()
    .map((name) => {
      const data = files.find((file) => file.name === name)?.data;
      if (data === undefined) {
        throw new Error(`Missing manifest input: ${name}`);
      }
      const digest = Buffer.from(sha256(data), "hex").toString("base64");
      return {
        name,
        bytes: Buffer.from(`${writeSection([`Name: ${name}`, `SHA-256-Digest: ${digest}`])}\r\n\r\n`, "utf8"),
      };
    });
  const manifest = Buffer.concat([main, ...sections.map((section) => section.bytes)]);
  return { manifest, main, sections };
}

export function buildManifest(files: readonly ZipInputEntry[]): Buffer {
  return buildManifestParts(files).manifest;
}

export function buildSignatureFile(manifest: Buffer, parts?: ManifestParts): Buffer {
  const digest = Buffer.from(sha256(manifest), "hex").toString("base64");
  const lines = [
    "Signature-Version: 1.0",
    "Created-By: NextGram Plugin CLI",
    `SHA-256-Digest-Manifest: ${digest}`,
  ];
  if (parts !== undefined) {
    lines.push(
      `SHA-256-Digest-Manifest-Main-Attributes: ${Buffer.from(sha256(parts.main), "hex").toString("base64")}`,
    );
  }
  const main = Buffer.from(`${writeSection(lines)}\r\n\r\n`, "utf8");
  if (parts === undefined) {
    return main;
  }
  const entrySections = parts.sections.map((section) => {
    const sectionDigest = Buffer.from(sha256(section.bytes), "hex").toString("base64");
    return Buffer.from(
      `${writeSection([`Name: ${section.name}`, `SHA-256-Digest: ${sectionDigest}`])}\r\n\r\n`,
      "utf8",
    );
  });
  return Buffer.concat([main, ...entrySections]);
}

export function resolveOpenSsl(options: SigningOptions = {}): string {
  const candidate =
    options.opensslPath ??
    process.env["NEXTGRAM_OPENSSL"] ??
    (commandExists("openssl") ? "openssl" : undefined);
  if (candidate === undefined) {
    throw new Error("OpenSSL is required to sign .ngp packages");
  }
  return candidate;
}

export function signDetached(
  payload: Buffer,
  options: SigningOptions,
): Buffer {
  if (options.key === undefined || options.cert === undefined) {
    throw new Error("Signing requires both --key and --cert PEM files");
  }
  if (!existsSync(options.key)) {
    throw new Error(`Signing key not found: ${options.key}`);
  }
  if (!existsSync(options.cert)) {
    throw new Error(`Signing certificate not found: ${options.cert}`);
  }
  const openssl = resolveOpenSsl(options);
  const directory = mkdtempSync(join(tmpdir(), "ngp-sign-"));
  const input = join(directory, "payload.bin");
  const output = join(directory, "signature.der");
  try {
    writeFileSync(input, payload);
    const result = runCommand(openssl, [
      "smime",
      "-sign",
      "-binary",
      "-in",
      input,
      "-signer",
      options.cert,
      "-inkey",
      options.key,
      "-outform",
      "DER",
      "-out",
      output,
      "-md",
      "sha256",
      "-noattr",
      "-nosmimecap",
    ]);
    if (result.status !== 0) {
      throw new Error(`OpenSSL signing failed: ${result.stderr.trim()}`);
    }
    return readFileSync(output);
  } finally {
    rmSync(directory, { recursive: true, force: true });
  }
}

export function verifyDetached(
  payload: Buffer,
  signature: Buffer,
  options: SigningOptions = {},
): boolean {
  const openssl = resolveOpenSsl(options);
  const directory = mkdtempSync(join(tmpdir(), "ngp-verify-"));
  const content = join(directory, "payload.bin");
  const block = join(directory, "signature.der");
  try {
    writeFileSync(content, payload);
    writeFileSync(block, signature);
    const result = runCommand(openssl, [
      "smime",
      "-verify",
      "-binary",
      "-inform",
      "DER",
      "-in",
      block,
      "-content",
      content,
      "-noverify",
      "-out",
      join(directory, "verified.bin"),
    ]);
    return result.status === 0;
  } catch {
    return false;
  } finally {
    rmSync(directory, { recursive: true, force: true });
  }
}

export function signatureEntries(
  files: readonly ZipInputEntry[],
  options: SigningOptions,
): SignatureFiles {
  if (options.cert === undefined) {
    throw new Error("Signing requires a --cert PEM file");
  }
  if (!existsSync(options.cert)) {
    throw new Error(`Signing certificate not found: ${options.cert}`);
  }
  const certificate = new X509Certificate(readFileSync(options.cert));
  const blockName = certificate.publicKey.asymmetricKeyType === "ec"
    ? "META-INF/NGP.EC"
    : "META-INF/NGP.RSA";
  const parts = buildManifestParts(files);
  const signatureFile = buildSignatureFile(parts.manifest, parts);
  const signatureBlock = signDetached(signatureFile, options);
  return { manifest: parts.manifest, signatureFile, signatureBlock, blockName };
}

export function signedZipEntries(
  files: readonly ZipInputEntry[],
  options: SigningOptions,
): readonly ZipInputEntry[] {
  const signature = signatureEntries(files, options);
  return [
    ...files,
    { name: "META-INF/MANIFEST.MF", data: signature.manifest },
    { name: "META-INF/NGP.SF", data: signature.signatureFile },
    { name: signature.blockName, data: signature.signatureBlock },
  ];
}
