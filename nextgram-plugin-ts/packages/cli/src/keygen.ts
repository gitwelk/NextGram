import { spawnSync } from "node:child_process";
import { createHash } from "node:crypto";
import { chmodSync, existsSync, mkdirSync, readFileSync } from "node:fs";
import { join, resolve } from "node:path";

export interface KeygenOptions {
  readonly outDir: string;
  readonly name?: string;
  readonly type?: "rsa" | "ec";
  readonly opensslPath?: string;
}

export interface KeygenResult {
  readonly keyPath: string;
  readonly certPath: string;
  readonly fingerprintSha256: string;
  readonly type: "rsa" | "ec";
}

function runOpenssl(openssl: string, args: readonly string[]): void {
  const result = spawnSync(openssl, [...args], { encoding: "utf8" });
  if (result.error) {
    throw new Error(`Failed to execute ${openssl}: ${result.error.message}`);
  }
  if (result.status !== 0) {
    throw new Error(result.stderr?.trim() || `openssl exited with status ${result.status}`);
  }
}

export function generateKeypair(options: KeygenOptions): KeygenResult {
  const outDir = resolve(options.outDir);
  const type = options.type ?? "ec";
  const name = options.name ?? "NextGram Plugin Author";
  const openssl = options.opensslPath ?? "openssl";
  mkdirSync(outDir, { recursive: true });

  const keyPath = join(outDir, "author.key.pem");
  const certPath = join(outDir, "author.cert.pem");
  if (existsSync(keyPath) || existsSync(certPath)) {
    throw new Error(`Key or certificate already exists in ${outDir}`);
  }

  if (type === "rsa") {
    runOpenssl(openssl, [
      "genpkey",
      "-algorithm", "RSA",
      "-pkeyopt", "rsa_keygen_bits:2048",
      "-out", keyPath,
    ]);
  } else {
    runOpenssl(openssl, [
      "genpkey",
      "-algorithm", "EC",
      "-pkeyopt", "ec_paramgen_curve:prime256v1",
      "-out", keyPath,
    ]);
  }
  chmodSync(keyPath, 0o600);

  runOpenssl(openssl, [
    "req",
    "-new",
    "-x509",
    "-sha256",
    "-key", keyPath,
    "-out", certPath,
    "-days", "3650",
    "-subj", `/CN=${name.replace(/[\/=]/g, " ")}`,
  ]);

  const certPem = readFileSync(certPath, "utf8");
  const base64 = certPem
    .replace(/-----BEGIN CERTIFICATE-----/, "")
    .replace(/-----END CERTIFICATE-----/, "")
    .replace(/\s+/g, "");
  const fingerprintSha256 = createHash("sha256")
    .update(Buffer.from(base64, "base64"))
    .digest("hex");

  return { keyPath, certPath, fingerprintSha256, type };
}
