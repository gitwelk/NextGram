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

const DEVICE_PACKAGE = "app.nextgram.dev.beta";
const DEVICE_INBOX = "plugin-inbox";
const DEV_INBOX_RECEIVER = "dev.nextgram.plugin.host.PluginDevInboxReceiver";
const DEV_INBOX_ACTION = "dev.nextgram.plugin.action.DEV_INBOX_INSTALL";
const PLUGIN_ID = /^[A-Za-z0-9][A-Za-z0-9._-]*$/;
const IGNORED = new Set(["node_modules", "dist", "build", "script", ".git"]);

function ignored(path: string): boolean {
  return path.split(/[\\/]/).some((segment) => IGNORED.has(segment) || segment.endsWith(".ngp"));
}

export function deviceInboxDirectory(): string {
  return `/sdcard/Android/data/${DEVICE_PACKAGE}/files/${DEVICE_INBOX}`;
}

export function devicePackagePath(pluginId: string): string {
  if (pluginId.length === 0 || pluginId.length > 128 || !PLUGIN_ID.test(pluginId)) {
    throw new Error(`Invalid plugin id: ${pluginId}`);
  }
  return `${deviceInboxDirectory()}/${pluginId}.ngp`;
}

export function pushCommands(
  localPath: string,
  pluginId: string,
): readonly (readonly string[])[] {
  return [
    ["shell", "mkdir", "-p", deviceInboxDirectory()],
    ["push", localPath, devicePackagePath(pluginId)],
  ];
}

export function reloadCommand(pluginId: string): readonly string[] {
  return [
    "shell",
    "am",
    "broadcast",
    "-a",
    DEV_INBOX_ACTION,
    "-n",
    `${DEVICE_PACKAGE}/${DEV_INBOX_RECEIVER}`,
    "--es",
    "plugin_id",
    pluginId,
  ];
}

function pushAndReload(
  adb: string,
  packagePath: string,
  pluginId: string,
  log: (message: string) => void,
): void {
  for (const arguments_ of pushCommands(packagePath, pluginId)) {
    const result = runCommand(adb, arguments_);
    if (result.status !== 0) {
      const step = arguments_[0] === "push" ? "adb push" : "inbox creation";
      log(`${step} failed: ${result.stderr.trim()}`);
      return;
    }
  }
  log(`pushed ${devicePackagePath(pluginId)}`);
  const reload = runCommand(adb, reloadCommand(pluginId));
  if (reload.status === 0 && /result=1\b/.test(reload.stdout)) {
    log(`reloaded ${pluginId}`);
    return;
  }
  const output = `${reload.stdout}\n${reload.stderr}`.trim();
  log(`reload failed: ${output.length > 0 ? output : `exit ${reload.status}`}`);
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
          pushAndReload(adb, packagePath, result.manifest.id, log);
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
