import { watch } from "node:fs";
import { resolve } from "node:path";
import { build } from "./build.js";
import { pack, type PackOptions } from "./pack.js";
import { commandExists, runCommand } from "./util.js";

export interface DevOptions extends PackOptions {
  readonly adbPath?: string;
  readonly push?: boolean;
  readonly onEvent?: (message: string) => void;
}

export interface DevSession {
  stop(): void;
}

const IGNORED = new Set(["node_modules", "dist", "build", "script", ".git"]);

function ignored(path: string): boolean {
  return path.split(/[\\/]/).some((segment) => IGNORED.has(segment) || segment.endsWith(".ngp"));
}

export function startDev(options: DevOptions): DevSession {
  const root = resolve(options.root);
  const log = options.onEvent ?? ((message: string) => process.stdout.write(`${message}\n`));
  let timer: ReturnType<typeof setTimeout> | null = null;
  let building = false;
  let pending = false;

  const run = async (): Promise<void> => {
    if (building) {
      pending = true;
      return;
    }
    building = true;
    try {
      const result = build(options);
      log(`built ${result.manifest.id} ${result.manifest.version}`);
      if (options.push === true) {
        const adb = options.adbPath ?? process.env["NEXTGRAM_ADB"] ?? (commandExists("adb") ? "adb" : null);
        if (adb === null) {
          log("adb was not found; skipping device push");
        } else {
          const packagePath = pack(options).path;
          const pushed = runCommand(adb, ["push", packagePath, "/sdcard/Download/"]);
          if (pushed.status === 0) {
            log(`pushed ${packagePath}`);
          } else {
            log(`adb push failed: ${pushed.stderr.trim()}`);
          }
        }
      }
    } catch (error) {
      const message = error instanceof Error ? error.message : String(error);
      log(`build failed: ${message}`);
    } finally {
      building = false;
      if (pending) {
        pending = false;
        void run();
      }
    }
  };

  void run();
  const watcher = watch(root, { recursive: true }, (_event, filename) => {
    if (filename !== null && ignored(filename.toString())) {
      return;
    }
    if (timer !== null) {
      clearTimeout(timer);
    }
    timer = setTimeout(() => {
      timer = null;
      void run();
    }, 200);
  });

  return {
    stop(): void {
      if (timer !== null) {
        clearTimeout(timer);
      }
      watcher.close();
    },
  };
}
