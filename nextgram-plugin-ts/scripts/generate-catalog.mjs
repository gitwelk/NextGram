import { existsSync, mkdirSync, readFileSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import {
  AppearanceToken,
  AvatarShape,
  BLOCKED_PERMISSIONS,
  COMMON_THEME_KEYS,
  DENIED_STRING_PREFIXES,
  ERROR_DESCRIPTIONS,
  EVENT_CATALOG,
  ErrorCode,
  HostIcon,
  MAX_CANVAS_OPS,
  MAX_STRING_LENGTH,
  MAX_UI_DEPTH,
  MAX_UI_NODES,
  MAX_UI_SERIALIZED_BYTES,
  PERMISSION_CATALOG,
  PhoneDisplayMode,
  PhoneDisplayScope,
  PresenceMode,
  RESOURCE_STRING_PLUGIN_PREFIX,
  ResourceIconTarget,
  ResourceStringKey,
  SCREEN_CATALOG,
  SLOT_CATALOG,
} from "../packages/plugin/dist/index.js";

const root = process.cwd();
const check = process.argv.includes("--check");

const catalog = {
  api: 1,
  targetHost: "NextGram Android 13.4.6 (minSdk 23, compileSdk 36)",
  manifest: {
    format: "ngp",
    formatVersion: 1,
    api: 1,
    kinds: ["ts", "java", "hybrid"],
    legacyKindAliases: { script: "ts", code: "java" },
    blockedPermissions: [...BLOCKED_PERMISSIONS],
    idPattern: "^[a-z][a-z0-9]*(\\.[a-z0-9][a-z0-9_-]*)+$",
    limits: {
      packageBytes: 64 * 1024 * 1024,
      uncompressedBytes: 192 * 1024 * 1024,
      entries: 4096,
      dexBytes: 32 * 1024 * 1024,
      scriptBytes: 8 * 1024 * 1024,
      manifestBytes: 256 * 1024,
      iconBytes: 2 * 1024 * 1024,
      iconMaxDimension: 1024,
      screenshotMaxCount: 6,
      screenshotBytes: 4 * 1024 * 1024,
      maxCompressionRatio: 200,
    },
  },
  uiLimits: {
    maxNodes: MAX_UI_NODES,
    maxDepth: MAX_UI_DEPTH,
    maxStringLength: MAX_STRING_LENGTH,
    maxCanvasOps: MAX_CANVAS_OPS,
    maxSerializedBytes: MAX_UI_SERIALIZED_BYTES,
  },
  uiNodes: [
    "column", "row", "stack", "scroll", "list", "grid",
    "text", "richText", "image", "icon", "button", "iconButton",
    "settingsPage", "section", "textField", "numberField", "switch",
    "slider", "select", "checkbox", "spacer", "divider",
    "card", "avatar", "badge", "progress", "canvas",
  ],
  canvasOps: [
    "save", "restore", "translate", "rotate", "scale", "alpha",
    "rect", "circle", "line", "path", "text", "image", "clip",
  ],
  messageMenuActions: [
    "REPLY", "COPY", "EDIT", "DELETE", "FORWARD",
    "PIN", "UNPIN", "SELECT", "SHARE", "SAVE_TO_GALLERY", "SAVE_TO_DOWNLOADS",
  ],
  permissions: PERMISSION_CATALOG,
  events: EVENT_CATALOG,
  screens: SCREEN_CATALOG,
  slots: SLOT_CATALOG,
  hostIcons: Object.values(HostIcon),
  appearance: {
    bases: ["light", "dark", "amoled"],
    tokens: Object.values(AppearanceToken),
    commonRawKeys: COMMON_THEME_KEYS,
    avatarShapes: AvatarShape,
    phoneDisplayModes: PhoneDisplayMode,
    phoneDisplayScopes: PhoneDisplayScope,
    mainNavigationPlacements: ["floating", "docked"],
    mainNavigationVisualStyles: ["liquidGlass", "material3"],
  },
  privacy: {
    presenceModes: PresenceMode,
    maxSendDelaySeconds: 120,
  },
  deletedMessages: {
    icons: ["CROSS", "EYE", "TRASH"],
    minOpacity: 5,
    maxOpacity: 100,
    maxRetentionDays: 3650,
  },
  resources: {
    icons: Object.values(ResourceIconTarget),
    strings: Object.values(ResourceStringKey),
    pluginStringPrefix: RESOURCE_STRING_PLUGIN_PREFIX,
    deniedStringPrefixes: [...DENIED_STRING_PREFIXES],
  },
  errors: Object.values(ErrorCode).map((code) => ({
    code,
    description: ERROR_DESCRIPTIONS[code],
  })),
};

function renderLlms() {
  const permRows = PERMISSION_CATALOG.map(
    (p) => `| \`${p.name}\` | ${p.risk} | ${p.requiresMinHost ? "yes" : "no"} | ${p.description} |`,
  ).join("\n");
  const eventRows = EVENT_CATALOG.map(
    (e) => `| \`${e.name}\` | \`${e.requiredPermission ?? "none"}\` | ${e.description} |`,
  ).join("\n");
  const screenRows = SCREEN_CATALOG.map(
    (s) => `| \`${s.key}\` | ${s.wired ? "wired" : "catalogued"} | ${s.requiredPermissions.join(", ")} | ${s.description} |`,
  ).join("\n");
  const slotRows = SLOT_CATALOG.map(
    (s) => `| \`${s.key}\` | ${s.wired ? "wired" : "catalogued"} | ${s.requiredPermissions.join(", ")} | ${s.description} |`,
  ).join("\n");
  const errorRows = catalog.errors.map((e) => `| \`${e.code}\` | ${e.description} |`).join("\n");

  return `# NextGram Plugin SDK — Self-Contained Reference (API v1)

This file lets humans and AI agents create, test, validate, build and sign NextGram plugins without access to the app source code.

Target host: ${catalog.targetHost}

## Quick CLI Workflow

\`\`\`bash
npx nextgram-plugin init my-plugin --id com.example.hello --name "Hello" --template settings
cd my-plugin
npx nextgram-plugin doctor .
npx nextgram-plugin build .
npx nextgram-plugin keygen --out keys
npx nextgram-plugin pack . --out dist/hello-1.0.0.ngp --key keys/author.key.pem --cert keys/author.cert.pem
npx nextgram-plugin verify dist/hello-1.0.0.ngp
\`\`\`

Query SDK catalogs directly:

\`\`\`bash
npx nextgram-plugin inspect permissions --json
npx nextgram-plugin inspect events
npx nextgram-plugin inspect icons
npx nextgram-plugin inspect theme-tokens
npx nextgram-plugin inspect theme-keys
npx nextgram-plugin inspect screens
npx nextgram-plugin inspect slots
npx nextgram-plugin inspect ui-nodes
npx nextgram-plugin inspect errors
npx nextgram-plugin inspect api messages
\`\`\`

Templates for \`init\`: \`basic\`, \`settings\`, \`commands\`, \`appearance\`, \`screen\`, \`overlay\`, \`hybrid\`.
Java plugins build standalone with \`NGP_SDK_DIR=/path/to/nextgram-sdk/libs docs/plugins/tools/build-ngp.sh\`.

## Package Format & Rules

- Package is a signed ZIP with extension \`.ngp\`.
- \`format\`: \`"ngp"\`, \`formatVersion\`: \`1\`, \`api\`: \`1\`.
- \`kind\`: \`"ts"\` (QuickJS sandbox, primary), \`"java"\` (trusted DEX), or \`"hybrid"\` (both). Legacy aliases: \`"script"\`, \`"code"\`.
- Removed kind: \`"theme"\` (\`E_UNSUPPORTED_KIND\`). Use \`ts\` or \`java\` with \`ui.appearance\`.
- \`id\`: lowercase reverse-DNS matching \`${catalog.manifest.idPattern}\`. \`app.nextgram.*\` is reserved.
- \`version\`: semver; \`versionCode\`: positive integer strictly increasing on every update.
- \`minHost\`: required for \`ts\`/\`hybrid\` and gated permissions (e.g. \`">=13.4.6"\`).
- \`icon\`: PNG or WebP under \`assets/\`, <= 2 MB, <= 1024x1024.
- Blocked permissions (always rejected): ${catalog.manifest.blockedPermissions.map((p) => `\`${p}\``).join(", ")}.
- Limits: package 64 MB, unpacked 192 MB, 4096 entries, \`classes.dex\` 32 MB, \`script/main.js\` 8 MB, \`plugin.json\` 256 KB, ratio 200:1.
- Never bundle \`dev.nextgram.plugin.v1.*\` or Android \`R.*\` resources in Java plugins.
- Protected surfaces (never exposed): login, passcode, payments, secret chats, installer, consent, safe mode, plugin manager, calls.

## \`ctx\` API Surface (TypeScript \`@nextgram/plugin\`)

- \`ctx.api\`, \`ctx.plugin\`, \`ctx.host\` (\`versionName\`, \`versionCode\`, \`apiVersion\`, \`androidSdk\`)
- \`ctx.storage\` (\`get\`, \`set\`, \`remove\`, \`has\`, \`keys\`, \`clear\`, \`account(id)\`)
- \`ctx.scheduler\` (\`after(ms, fn|event, payload?)\`, \`at(epochMs, fn|event, payload?)\`, \`every(ms, fn|event, payload?)\`, \`cancel(id)\`, \`cancelAll()\`, \`runOnMain?\`, \`runOnBackground?\`)
- \`ctx.logger\` (\`debug\`, \`info\`, \`warn\`, \`error\`)
- \`ctx.permissions\` (\`isGranted\`, \`require\`, \`granted\`)
- \`ctx.accounts\` (\`list()\`, \`current()\`)
- \`ctx.users\` (\`getUser\`, \`getCurrentUser\`, \`getUsers\`, \`searchUsers\`, \`getUserBio\`)
- \`await ctx.chats()\` (\`getDialog\`, \`getDialogs\`, \`searchDialogs\`, \`getDialogByUsername\`, \`getMembers\`, \`permissions\`, \`pinDialog\`, \`muteDialog\`, \`archiveDialog\`, \`join\`, \`leave\`, \`createGroup\`, \`createChannel\`)
- \`await ctx.messages()\` (\`getMessage\`, \`getMessages\`, \`searchMessages\`, \`sendText\`, \`sendMedia\`, \`editText\`, \`deleteMessages\`, \`forwardMessages\`, \`sendReaction\`, \`markAsRead\`, \`sendTyping\`, \`saveDraft\`)
- \`await ctx.chatAdmin()\` (\`deleteMessagesForAll\`, \`banMember\`, \`unbanMember\`, \`kickMember\`, \`muteMember\`, \`unmuteMember\`, \`promoteMember\`, \`demoteMember\`, \`restrictMember\`, \`pinMessage\`, \`setTitle\`, \`setDescription\`, \`setPhoto\`, \`setSlowMode\`, \`createInviteLink\`, \`revokeInviteLink\`, \`getInviteLinks\`, \`clearHistory\`, \`deleteChat\`)
- \`await ctx.automation()\` (\`addRule\`, \`rules\`, \`setRuleEnabled\`, \`removeRule\`, \`runRule\`)
- \`ctx.ui\` (\`invalidate\`, \`showToast\`, \`showBulletin\`, \`showDialog\`, \`showConfirm\`, \`showInput\`, \`showChoice\`, \`pickChat\`, \`copyToClipboard\`)
- \`ctx.navigation\` (\`openChat\`, \`openProfile\`, \`openChatList\`, \`openSettings\`, \`openPluginSettings\`, \`openMainNavigation\`, \`openLink\`, \`openScreen\`, \`back\`) — works from any plugin callback, not only replacement screens
- \`ctx.contributions\` (\`addSettingsEntry\`, \`addMessageAction\`, \`addChatToolbarAction\`, \`addMessageMenuProvider\`) — all return cancellable \`Registration\`
- \`ctx.screens\` (\`replace\`, \`addSlot\`, \`openCustom\`)
- \`ctx.overlays\` (\`show\`)
- \`ctx.appearance\` (\`blurStrength\`, \`setBlurStrength\`, \`resetBlurStrength\`, \`avatarShape\`, \`setAvatarShape\`, \`resetAvatarShape\`, \`mainNavigation\`, \`setMainNavigation\`, \`resetMainNavigation\`, \`phoneDisplay\`, \`setPhoneDisplay\`, \`resetPhoneDisplay\`, \`apply\`, \`applyTheme\`, \`reset\`, \`resetTheme\`, \`hasTheme\`, \`themeColor\`, \`customColor\`, \`state\`, \`theme\`, \`subscribe\`)
- \`ctx.privacy\` (\`presenceMode\`, \`setPresenceMode\`, \`hideTyping\`, \`setHideTyping\`, \`hideReadReceipts\`, \`setHideReadReceipts\`, \`hideStoryViews\`, \`setHideStoryViews\`, \`sendDelaySeconds\`, \`setSendDelaySeconds\`, \`goOfflineNow\`, \`goOnlineNow\`)
- \`ctx.deletedMessages\` (\`config\`, \`configure\`, \`stats\`, \`list\`, \`search\`, \`delete\`, \`clear\`)
- \`ctx.protectedContent\` (\`isProtected\`, \`isProtectedMessage\`, \`saveMedia\`, \`copyMessages\`)
- \`ctx.fonts\` (\`applyFromUri\`, \`restore\`, \`clear\`, \`hasStoredFont\`)
- \`ctx.wallpapers\` (\`applyFromUri\`, \`restore\`, \`setBlur\`, \`clear\`, \`hasStoredWallpaper\`, \`blur\`)
- \`ctx.resources\` (\`apply\`, \`reset\`, \`isActive\`, \`state\`)
- \`ctx.http\`, \`ctx.webSockets\`, \`ctx.files\`, \`ctx.clipboard\`, \`ctx.location\`, \`ctx.contacts\`, \`ctx.media\`, \`ctx.notifications\`, \`ctx.events\`, \`ctx.interceptors\`, \`ctx.native\`

Helpers exported from \`@nextgram/plugin\`:
- \`definePlugin\`, \`defineScreen\`, \`defineSlot\`
- \`createSettingsStore(storage, defaults)\`
- \`parseCommand\`, \`parseDuration\`, \`formatDuration\`, \`resolveCommandTarget\`, \`CommandRateLimiter\`
- \`actionLinkUrl\`, \`actionRow\`, \`sendTextWithActions\`, \`onMessageAction\`
- \`resourceSet\`, \`wallpaper\`, \`chrome\`, \`motion\`
- \`ErrorCode\`, \`HostIcon\`, \`AppearanceToken\`, \`COMMON_THEME_KEYS\`, \`ResourceIconTarget\`, \`ResourceStringKey\`, \`AvatarShape\`, \`PhoneDisplayMode\`, \`PhoneDisplayScope\`, \`PresenceMode\`, \`PERMISSION_CATALOG\`, \`EVENT_CATALOG\`, \`SCREEN_CATALOG\`, \`SLOT_CATALOG\`
- Test harness: \`@nextgram/plugin/testing\` (\`loadPlugin\`, \`createTestHost\`, \`testMessage\`, \`testDialog\`, \`testUser\`, \`testAccount\`)

Java test harness: \`nextgram-plugin-sdk-test\` (\`dev.nextgram.plugin.v1.testing.FakePluginContext\`, \`TestFixtures\`, and fakes for all core and host interfaces).

## Permissions (${PERMISSION_CATALOG.length})

| Permission | Risk | \`minHost\` | Unlocks |
| --- | --- | --- | --- |
${permRows}

## Events (${EVENT_CATALOG.length})

| Event | Permission | Description |
| --- | --- | --- |
${eventRows}

## Screens & Slots

| Screen Key | Status | Permissions | Description |
| --- | --- | --- | --- |
${screenRows}

| Slot Key | Status | Permissions | Description |
| --- | --- | --- | --- |
${slotRows}

## Declarative UI Nodes & Limits

Nodes (${catalog.uiNodes.length}): ${catalog.uiNodes.map((n) => `\`${n}\``).join(", ")}.
Canvas ops (${catalog.canvasOps.length}): ${catalog.canvasOps.map((o) => `\`${o}\``).join(", ")}.
Limits: maxNodes=${MAX_UI_NODES}, maxDepth=${MAX_UI_DEPTH}, maxStringLength=${MAX_STRING_LENGTH}, maxCanvasOps=${MAX_CANVAS_OPS}, maxSerializedBytes=${MAX_UI_SERIALIZED_BYTES}.

## Guaranteed Host Icons

${catalog.hostIcons.map((i) => `\`${i}\``).join(", ")}

## Semantic Appearance Tokens

${catalog.appearance.tokens.map((t) => `\`${t}\``).join(", ")}

## Resource Allowlists

Icons: ${catalog.resources.icons.map((i) => `\`${i}\``).join(", ")}
Strings: ${catalog.resources.strings.map((s) => `\`${s}\``).join(", ")}, plus \`${RESOURCE_STRING_PLUGIN_PREFIX}*\`
Denied string prefixes: ${catalog.resources.deniedStringPrefixes.map((p) => `\`${p}\``).join(", ")}

## Rejection & Error Codes

| Code | Meaning |
| --- | --- |
${errorRows}
`;
}

const targets = [
  { path: join(root, "contracts", "sdk-catalog.json"), content: `${JSON.stringify(catalog, null, 2)}\n` },
  { path: join(root, "packages", "plugin", "llms.txt"), content: renderLlms() },
  { path: join(root, "..", "docs", "plugins", "llms.txt"), content: renderLlms() },
];

let drifted = false;
for (const target of targets) {
  if (check) {
    const existing = existsSync(target.path) ? readFileSync(target.path, "utf8") : "";
    if (existing !== target.content) {
      process.stderr.write(`catalog drift: ${target.path} is stale; run pnpm catalog\n`);
      drifted = true;
    }
  } else {
    mkdirSync(dirname(target.path), { recursive: true });
    writeFileSync(target.path, target.content);
  }
}

if (check) {
  if (drifted) {
    process.exitCode = 1;
  } else {
    process.stdout.write(`catalog is up to date (${PERMISSION_CATALOG.length} permissions, ${EVENT_CATALOG.length} events)\n`);
  }
} else {
  process.stdout.write(`wrote sdk-catalog.json and llms.txt (${PERMISSION_CATALOG.length} permissions, ${EVENT_CATALOG.length} events)\n`);
}
