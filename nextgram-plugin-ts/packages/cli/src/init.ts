import { existsSync, mkdirSync, writeFileSync } from "node:fs";
import { dirname, join, resolve } from "node:path";

export type InitKind = "ts" | "java" | "hybrid";
export type InitTemplate =
  | "basic"
  | "settings"
  | "commands"
  | "appearance"
  | "screen"
  | "overlay"
  | "hybrid";

export interface InitOptions {
  readonly dir: string;
  readonly id?: string;
  readonly name?: string;
  readonly kind?: InitKind;
  readonly template?: InitTemplate;
  readonly author?: string;
  readonly description?: string;
  readonly force?: boolean;
}

export interface InitResult {
  readonly dir: string;
  readonly id: string;
  readonly kind: InitKind;
  readonly template: InitTemplate;
  readonly files: readonly string[];
}

const VALID_ID = /^[a-z][a-z0-9]*(\.[a-z0-9][a-z0-9_-]*)+$/;
const DEFAULT_ICON_PNG_BASE64 =
  "iVBORw0KGgoAAAANSUhEUgAAAEAAAABACAYAAACqaXHeAAAAbUlEQVR4nO3QsQ0AEAwDwL3/0B2gQBEgI/u3zM4DAAAAAAAAAAAAAAAAAAAAAAAAAAAAAIAv7wAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAwJt7BAAAAAAAAAAAAAAAAAAAAAAAAAAAAAD4dAM57wAE913T/wAAAABJRU5ErkJggg==";

function defaultNameFromId(id: string): string {
  const last = id.split(".").pop() ?? "plugin";
  return last.charAt(0).toUpperCase() + last.slice(1);
}

function classNameFromId(id: string): string {
  const last = (id.split(".").pop() ?? "Example").replace(/[^a-zA-Z0-9]/g, "");
  return `${last.charAt(0).toUpperCase() + last.slice(1)}Plugin`;
}

function permissionsForTemplate(template: InitTemplate, kind: InitKind): readonly string[] {
  if (kind === "java" && template === "basic") {
    return ["ui.settings"];
  }
  switch (template) {
    case "settings":
      return ["ui.settings"];
    case "commands":
      return ["ui.settings", "messages.read", "messages.send", "chats.read", "chats.members.read", "chats.admin"];
    case "appearance":
      return ["ui.settings", "ui.appearance"];
    case "screen":
      return ["ui.settings", "ui.screens", "chats.read"];
    case "overlay":
      return ["ui.settings", "ui.overlay"];
    case "hybrid":
      return ["ui.settings"];
    default:
      return ["ui.settings"];
  }
}

function tsTemplateSource(template: InitTemplate, id: string, name: string): string {
  switch (template) {
    case "settings":
      return `import {
  button,
  column,
  createSettingsStore,
  definePlugin,
  divider,
  icons,
  settingsSection,
  textField,
  toggle,
} from "@nextgram/plugin";

const defaults = {
  enabled: true,
  greeting: "Hello from ${name}",
};

export default definePlugin({
  async onLoad(ctx) {
    const store = createSettingsStore(ctx.storage, defaults);
    ctx.contributions.addSettingsEntry({
      id: "main",
      title: "${name}",
      icon: icons.asset("assets/icon.png"),
      screen: () =>
        column({
          children: [
            settingsSection("General"),
            toggle(defaults.enabled, { key: "enabled", text: "Enabled" }),
            textField(defaults.greeting, { key: "greeting", placeholder: "Greeting" }),
            divider(),
            button("Test toast", { onPress: "toast" }),
          ],
        }),
      async onAction(action, value) {
        if (action === "enabled" && typeof value === "boolean") {
          await store.set("enabled", value);
        } else if (action === "greeting" && typeof value === "string") {
          await store.set("greeting", value);
        } else if (action === "toast") {
          const settings = await store.loadAll();
          await ctx.ui.showToast(settings.greeting);
        }
      },
    });
  },
});
`;
    case "commands":
      return `import {
  definePlugin,
  parseCommand,
  text,
  column,
  icons,
} from "@nextgram/plugin";

export default definePlugin({
  async onLoad(ctx) {
    const messages = await ctx.messages();
    ctx.contributions.addSettingsEntry({
      id: "main",
      title: "${name}",
      icon: icons.asset("assets/icon.png"),
      screen: () => column({ children: [text("Send .ping in any chat.")] }),
    });
    ctx.events.on("message_sent", async (event) => {
      const parsed = parseCommand(event.message.text ?? "");
      if (parsed && parsed.name === "ping") {
        await messages.sendText({
          account: event.account,
          dialogId: event.message.dialogId,
          text: "pong",
          replyToMessageId: event.message.messageId,
          origin: "EVENT",
        });
      }
    });
  },
});
`;
    case "appearance":
      return `import {
  AvatarShape,
  AppearanceToken,
  button,
  column,
  definePlugin,
  icons,
  settingsSection,
} from "@nextgram/plugin";

export default definePlugin({
  async onLoad(ctx) {
    ctx.contributions.addSettingsEntry({
      id: "main",
      title: "${name}",
      icon: icons.asset("assets/icon.png"),
      screen: () =>
        column({
          children: [
            settingsSection("Appearance"),
            button("Apply squircle avatars", { onPress: "shape" }),
            button("Apply dark accent theme", { onPress: "theme" }),
            button("Reset appearance", { onPress: "reset" }),
          ],
        }),
      async onAction(action) {
        if (action === "shape") {
          await ctx.appearance.setAvatarShape(AvatarShape.Squircle);
        } else if (action === "theme") {
          await ctx.appearance.applyTheme({
            base: "dark",
            colors: {
              [AppearanceToken.ACCENT]: "#6D8BFF",
            },
          });
        } else if (action === "reset") {
          await ctx.appearance.resetTheme();
          await ctx.appearance.resetAvatarShape();
        }
      },
    });
  },
});
`;
    case "screen":
      return `import { button, column, definePlugin, text } from "@nextgram/plugin";

export default definePlugin({
  async onLoad(ctx) {
    let refreshes = 0;
    ctx.screens.replace("chat_list", {
      create: () =>
        column({
          style: { padding: 16, gap: 8 },
          children: [
            text("${name} (${id})"),
            text(\`Refreshes: \${refreshes}\`),
            button("Refresh", { onPress: "refresh" }),
            button("Open settings", { onPress: "settings" }),
          ],
        }),
      onAction(action) {
        if (action === "refresh") {
          refreshes += 1;
          ctx.ui.invalidate();
        } else if (action === "settings") {
          ctx.navigation.openSettings();
        }
      },
    });
  },
});
`;
    case "overlay":
      return `import { column, definePlugin, text } from "@nextgram/plugin";

export default definePlugin({
  async onLoad(ctx) {
    let taps = 0;
    ctx.overlays.show({
      id: "badge",
      width: 64,
      height: 64,
      margin: 16,
      anchor: "bottom_end",
      draggable: true,
      create: () =>
        column({
          style: { padding: 8, radius: 32, background: "#6D8BFF" },
          children: [text(\`\${taps}\`, { style: { color: "#FFFFFF" } })],
        }),
      onGesture(gesture) {
        if (gesture === "tap") {
          taps += 1;
          ctx.ui.invalidate();
        }
      },
    });
  },
});
`;
    case "hybrid":
      return `import { button, column, definePlugin, icons, text } from "@nextgram/plugin";

export default definePlugin({
  async onLoad(ctx) {
    let result = "tap to call native";
    ctx.contributions.addSettingsEntry({
      id: "main",
      title: "${name}",
      icon: icons.asset("assets/icon.png"),
      screen: () =>
        column({
          children: [
            text(result),
            button("Call native", { onPress: "call" }),
          ],
        }),
      async onAction(action) {
        if (action === "call") {
          const response = await ctx.native.call("ping", { plugin: "${id}" });
          result = JSON.stringify(response);
          ctx.ui.invalidate();
        }
      },
    });
  },
});
`;
    default:
      return `import { column, definePlugin, icons, text } from "@nextgram/plugin";

export default definePlugin({
  async onLoad(ctx) {
    ctx.logger.info("Loaded ${id}");
    ctx.contributions.addSettingsEntry({
      id: "main",
      title: "${name}",
      icon: icons.asset("assets/icon.png"),
      screen: () =>
        column({
          style: { padding: 16, gap: 8 },
          children: [text("Hello from ${name}!")],
        }),
    });
  },
});
`;
  }
}

function javaPluginSource(id: string, name: string): string {
  const className = classNameFromId(id);
  return `package ${id};

import dev.nextgram.plugin.v1.AbstractNextGramPlugin;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.ui.AbstractSettingsScreen;
import dev.nextgram.plugin.v1.ui.IconRef;
import dev.nextgram.plugin.v1.ui.LocalizedText;
import dev.nextgram.plugin.v1.ui.SettingsContext;
import dev.nextgram.plugin.v1.ui.SettingsEntry;
import dev.nextgram.plugin.v1.ui.SettingsSpec;

public final class ${className} extends AbstractNextGramPlugin {

    @Override
    public void onLoad(PluginContext context) {
        context.contributions().addSettingsEntry(
                SettingsEntry.builder("main")
                        .title(LocalizedText.of("${name}"))
                        .icon(IconRef.asset("assets/icon.png"))
                        .screen(Settings::new)
                        .build()
        );
    }

    private static final class Settings extends AbstractSettingsScreen {
        @Override
        public CharSequence title() {
            return "${name}";
        }

        @Override
        public SettingsSpec build(SettingsContext context) {
            return SettingsSpec.builder()
                    .section("general", "General")
                    .switchRow("enabled", "Enabled", true)
                    .buttonRow("ping", "Show toast", ctx -> ctx.ui().showToast("Hello from ${name}!"))
                    .build();
        }
    }
}
`;
}

function javaNativeModuleSource(id: string): string {
  const className = `${classNameFromId(id).replace(/Plugin$/, "")}NativeModule`;
  return `package ${id};

import java.util.Collections;
import java.util.Map;

import dev.nextgram.plugin.v1.NativeMethod;
import dev.nextgram.plugin.v1.NativeModuleContext;
import dev.nextgram.plugin.v1.NextGramNativeModule;

public final class ${className} implements NextGramNativeModule {

    @Override
    public void onLoad(NativeModuleContext context) {
    }

    @Override
    public void onUnload() {
    }

    @Override
    public Map<String, NativeMethod> methods() {
        return Collections.singletonMap("ping", arguments -> "pong");
    }
}
`;
}

export function initPlugin(options: InitOptions): InitResult {
  const dir = resolve(options.dir);
  const template: InitTemplate = options.template ?? (options.kind === "hybrid" ? "hybrid" : "basic");
  const kind: InitKind = options.kind ?? (template === "hybrid" ? "hybrid" : "ts");
  const id = options.id ?? "com.example.myplugin";
  if (!VALID_ID.test(id)) {
    throw new Error(`Invalid plugin id: ${id}`);
  }
  const name = options.name ?? defaultNameFromId(id);
  const author = options.author ?? "Plugin Author";
  const description = options.description ?? `${name} plugin for NextGram.`;
  const permissions = permissionsForTemplate(template, kind);

  const created: string[] = [];
  function write(relativePath: string, content: string | Buffer): void {
    const target = join(dir, relativePath);
    if (existsSync(target) && !options.force) {
      throw new Error(`File already exists: ${target} (use --force to overwrite)`);
    }
    mkdirSync(dirname(target), { recursive: true });
    writeFileSync(target, content);
    created.push(relativePath);
  }

  const className = classNameFromId(id);
  const nativeClassName = `${className.replace(/Plugin$/, "")}NativeModule`;
  const manifest: Record<string, unknown> = {
    format: "ngp",
    formatVersion: 1,
    id,
    name,
    version: "1.0.0",
    versionCode: 1,
    kind,
    api: 1,
    minHost: ">=13.4.6",
    platforms: ["android"],
    description,
    author: { name: author },
    license: "MIT",
    icon: "assets/icon.png",
    permissions,
  };
  if (kind === "ts") {
    manifest.script = "script/main.js";
  } else if (kind === "java") {
    manifest.entrypoints = { android: `${id}.${className}` };
  } else if (kind === "hybrid") {
    manifest.script = "script/main.js";
    manifest.entrypoints = { android: `${id}.${nativeClassName}` };
    manifest.nativeMethods = ["ping"];
  }

  write("plugin.json", `${JSON.stringify(manifest, null, 2)}\n`);
  write("assets/icon.png", Buffer.from(DEFAULT_ICON_PNG_BASE64, "base64"));

  if (kind === "ts" || kind === "hybrid") {
    write(
      "package.json",
      `${JSON.stringify(
        {
          name: id,
          version: "1.0.0",
          private: true,
          type: "module",
          scripts: {
            build: "nextgram-plugin build .",
            doctor: "nextgram-plugin doctor .",
            test: "node --test test/*.test.mjs",
          },
          dependencies: {
            "@nextgram/plugin": "^1.0.0",
          },
          devDependencies: {
            "@nextgram/cli": "^1.0.0",
            typescript: "^6.0.3",
          },
        },
        null,
        2,
      )}\n`,
    );
    write(
      "tsconfig.json",
      `${JSON.stringify(
        {
          compilerOptions: {
            target: "ES2022",
            module: "ES2022",
            moduleResolution: "Bundler",
            strict: true,
            noEmit: true,
            skipLibCheck: true,
          },
          include: ["src/**/*.ts"],
        },
        null,
        2,
      )}\n`,
    );
    write("src/index.ts", tsTemplateSource(template, id, name));
    write(
      "test/plugin.test.mjs",
      `import test from "node:test";
import assert from "node:assert/strict";

test("plugin manifest id is configured", () => {
  assert.equal("${id}".includes("."), true);
});
`,
    );
  }

  if (kind === "java") {
    const packagePath = id.replaceAll(".", "/");
    write(`src/${packagePath}/${className}.java`, javaPluginSource(id, name));
  } else if (kind === "hybrid") {
    const packagePath = id.replaceAll(".", "/");
    write(`src/${packagePath}/${nativeClassName}.java`, javaNativeModuleSource(id));
  }

  write(
    "README.md",
    `# ${name}

${description}

## Commands

- \`nextgram-plugin doctor .\` — validate manifest, assets and permissions
- \`nextgram-plugin build .\` — compile plugin bundle
- \`nextgram-plugin keygen --out keys\` — generate signing key and certificate
- \`nextgram-plugin pack . --out dist/${id}-1.0.0.ngp --key keys/author.key.pem --cert keys/author.cert.pem\`
- \`nextgram-plugin verify dist/${id}-1.0.0.ngp\`
`,
  );

  return { dir, id, kind, template, files: created };
}
