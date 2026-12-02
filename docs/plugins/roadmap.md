# Roadmap and Acceptance Criteria

The plugin system is a platform change, not a feature. It lands in vertical slices so
that each slice is testable without a working plugin marketplace.

## 1. Current state

- Android client: Telegram for Android 13.4.0, package `app.nextgram.dev`, Java 17,
  `minSdk 23`.
- Implemented: `nextgram-plugin-sdk` core contracts, `.ngp` manifest and signature
  verification, atomic installer and registry, DEX loading, built-in plugin loading,
  safe mode, plugin manager and install consent UI, settings and chat contributions,
  a sample Java plugin and JVM verifier/installer tests. Plugin Manager and Community
  are compiled-in plugins loaded through the same context and contribution APIs;
  Plugin Manager is core and locked, Community can be disabled and re-enabled live.
- Deferred: `nextgram-plugin-sdk-android`, `nextgram-plugin-sdk-test`, Gradle plugin
  and TypeScript CLI, script/theme runtimes, catalog, `ACTION_SEND` share flow and the
  remaining host APIs listed in the later phases.

## 2. Milestones

### Phase 0 — Foundations

Deliverables:

- Plugin SDK modules:
  - `nextgram-plugin-sdk` — platform-neutral core contracts (`java-library`);
  - `nextgram-plugin-sdk-android` — Android UI contracts;
  - `nextgram-plugin-sdk-test` — fake host and fixtures.
- `plugin.schema.json` and a manifest validator.
- `.ngp` reader/writer test fixtures: valid code, script and theme packages; invalid
  signature, traversal, duplicate entry, zip bomb, wrong API and wrong platform.
- `nextgram-plugin-tools` Gradle plugin skeleton and a TypeScript CLI skeleton.
- A sample code plugin repository layout and CI job that builds it against the SDK.

Acceptance:

- SDK modules build without depending on `TMessagesProj` or `org.telegram.*`.
- A sample plugin compiles against the SDK and produces a DEX + `.ngp`.
- The manifest schema validates all examples and rejects malformed manifests.
- Verifier unit tests pass on JVM.

### Phase 1 — Kernel and installer

Deliverables:

- `dev.nextgram.plugin.host` kernel inside `TMessagesProj`.
- Installed-plugin registry and atomic package store.
- Signature verification, manifest validation and key pinning.
- `DexClassLoader` loading with read-only extraction.
- Safe mode and crash attribution.
- Plugin manager UI: installed list, details, enable/disable, uninstall, restart prompt.
- Installer UI: source, signature fingerprint, permissions, update consent.
- Install from file picker in the plugin manager for content with an unknown MIME type.
- `.ngp` detection in `AndroidUtilities.openDocument` and `openForView`.
- `ACTION_VIEW` and `ACTION_SEND` intent filters.
- System plugin registration for the plugin manager itself.

Acceptance:

- A signed sample `.ngp` sent in a chat installs from the chat document.
- The same package installs from a file manager and the share sheet.
- Invalid signatures, key mismatch, downgrade, unknown permission, unsafe path, native
  library, oversized package and unsupported API are rejected with specific errors.
- Install is atomic; a failed update leaves the previous version working.
- Enable/disable/uninstall works; code changes require a restart.
- A plugin that crashes during `onLoad` does not prevent the app from starting.
- Two consecutive boot crashes trigger safe mode with all external plugins disabled.
- Android 14+ loads the extracted DEX after it is marked read-only.
- The no-plugin path is unchanged.

### Phase 2 — API v1 and first extension points

Deliverables:

- Lifecycle, context, permissions, storage, scheduler, logger.
- Snapshot mappers for accounts, dialogs, messages and users.
- Declarative settings (`SettingsSpec`) rendered through `UniversalFragment`/`UItem`.
- Message actions and chat toolbar actions in existing "More" menus.
- Events: app lifecycle, account, chat opened/closed, message received/sent/edited/
  deleted, theme changed.
- Outgoing message interceptor.
- Theme plugin kind and theme preview/apply/revert.
- Built-in plugins:
  - `app.nextgram.builtin.settings` — NextGram settings entry;
  - `app.nextgram.builtin.themes` — theme manager and `.attheme` import;
  - `app.nextgram.builtin.pluginmanager` — plugin manager (core, locked).
- Sample plugin exercising settings, message action, toolbar action, permission denial
  and storage.

Acceptance:

- The sample plugin adds a settings screen, a message action and a chat toolbar action.
- Settings are stored per plugin and survive restart.
- Permission revocation makes API calls fail with a clear error; the app does not crash.
- A theme plugin applies without a restart and can be reverted.
- Events arrive with correct account and snapshot data; secret chats never appear.
- Outgoing interceptor can modify and cancel a message; secret chats are excluded.
- Built-in plugins appear in the manager and can be disabled where allowed.
- No plugin registered: menus and settings are identical to upstream.
- UI is theme-aware, RTL-safe, and accessible.

### Phase 3 — Script runtime

Deliverables:

- QuickJS integration behind a `ScriptRuntime` interface.
- `@nextgram/plugin` TypeScript SDK and `@nextgram/cli`.
- Script lifecycle, declarative settings, message actions, toolbar actions, events,
  storage, HTTP bridge, logging.
- Sandbox limits: 32 MB heap, 2 s background callback, 50 ms UI callback, bounded queue.
- Install-time script compilation check.
- A TypeScript sample plugin.

Acceptance:

- A TypeScript plugin can add settings and a translate message action.
- The script has no Android, Java, filesystem or socket access.
- A script infinite loop is interrupted and the plugin is disabled without an ANR.
- A script that exceeds memory is terminated.
- The TypeScript types match the v1 bridge; the CLI produces a signed `.ngp`.

Phase 3 is scheduled after the core code/installer/theme release. The manifest and
package format already reserve `kind: "script"`, so the runtime can land without a
format break.

### Phase 4 — Distribution

Deliverables:

- Signed catalog index and catalog UI.
- Plugin details: source, key fingerprint, permissions, changelog, screenshots.
- Manual update check and opt-in daily check.
- Update consent with permission diff.
- Share plugin from the plugin manager into a Telegram chat.
- Revocation list handling.
- Community index trust-on-first-use.

Acceptance:

- A catalog install and an update pass the same verifier as a chat install.
- A catalog entry cannot make a package signed by another key trusted.
- A new permission on update requires consent; declining keeps the old version.
- Revoked critical plugins are disabled at the next start with a clear notice.
- Update checks are off by default and send no account identifier.
- Sharing a plugin sends a document with the correct MIME and file name.

### Phase 5 — Services and deeper UI

Deliverables:

- Translation service and provider selection.
- Notification interceptor.
- Chat list actions/decorators, profile actions, drawer items, composer actions.
- Experimental message decorators (badge/footer/accent).
- Extract more existing features into built-in plugins.
- Plugin-to-plugin dependencies for load order only; typed cross-plugin services remain
  out of scope until a shared-class strategy exists.

Acceptance:

- A plugin can replace the translation provider and the user can switch back.
- A failing service provider falls back to the default without breaking the app.
- Chat list and profile contributions appear only where relevant and do not affect
  scroll performance.
- Built-in feature flags can disable migrated features without a rebuild.

### Phase 6 — Platform and hardening

Deliverables:

- Desktop SDK and loader using the same container and manifest.
- Key rotation with an old-key-signed statement.
- Whole-file signature scheme in addition to JAR signing.
- Research spike: separate-process non-UI plugins with a Binder API.
- Security audit, fuzzing, reproducible builds and catalog attestations.
- Public plugin documentation and template repositories.

Acceptance:

- The same `.ngp` can carry an Android and a desktop payload; each client picks its
  own.
- A desktop plugin cannot break the Android verifier.
- Key rotation preserves plugin identity and data.
- The security audit has no open critical findings.

## 3. Work packages by area

### 3.1 SDK

```
nextgram-plugin-sdk/
  src/main/java/dev/nextgram/plugin/v1/
    NextGramPlugin.java
    PluginContext.java
    PluginInfo.java
    HostInfo.java
    PluginStorage.java
    PluginPreferences.java
    PluginScheduler.java
    PluginLogger.java
    PluginPermissions.java
    Permissions.java
    Contributions.java
    Registration.java
    Events.java
    Interceptors.java
    Services.java
    ServiceKey.java
    PlatformHost.java
    ...
    events/
    services/
    ui/
      SettingsSpec.java
      SettingsRow.java
      SettingsEntry.java
      SettingsScreen.java
      MessageAction.java
      ChatToolbarAction.java
      LocalizedText.java
      IconRef.java
      DialogSpec.java
```

```
nextgram-plugin-sdk-android/
  src/main/java/dev/nextgram/plugin/v1/android/
    AndroidHost.java
    AndroidPluginScreen.java
    AndroidScreenContext.java
    AndroidViewFactory.java
```

The SDK modules must not depend on `TMessagesProj`.

### 3.2 Kernel

```
TMessagesProj/src/main/java/dev/nextgram/plugin/host/
  PluginRuntime.java
  PluginRegistry.java
  InstalledPlugin.java
  PluginManifest.java
  PluginVerifier.java
  PluginInstaller.java
  PluginClassLoader.java
  PluginLifecycle.java
  PluginGuard.java
  PluginPermissions.java
  PluginStorage.java
  PluginScheduler.java
  PluginLogger.java
  ContributionRegistry.java
  EventBus.java
  InterceptorChain.java
  ServiceRegistry.java
  SafeMode.java
  CrashAttribution.java
  ScriptRuntime.java
  ScriptBridge.java
  ThemeRuntime.java
```

### 3.3 Seams

```
TMessagesProj/src/main/java/dev/nextgram/seams/
  PluginBootSeam.java
  UiHostSeam.java
  ChatSeam.java
  MessageMenuSeam.java
  SettingsSeam.java
  DocumentSeam.java
  SendSeam.java
  EventSeam.java
  ThemeSeam.java
  NotificationSeam.java
```

Upstream files changed in Phase 1–2:

- `ApplicationLoader.java` — boot, lifecycle, crash handler.
- `LaunchActivity.java` — attach/detach UI host, install intents.
- `SettingsActivity.java` — NextGram settings entry.
- `ChatActivity.java` — message menu, toolbar overflow.
- `AndroidUtilities.java` — `.ngp` document detection.
- `SendMessagesHelper.java` — outgoing interceptor.
- `MessagesController.java` / `NotificationCenter.java` — event bridge.
- `Theme.java` — theme provider.
- `TMessagesProj/src/main/AndroidManifest.xml` — installer intent filters.

### 3.4 Built-in plugins

```
TMessagesProj/src/main/java/dev/nextgram/builtin/
  community/CommunityPlugin.java
  pluginmanager/PluginManagerPlugin.java
  settings/NextGramSettingsPlugin.java
  themes/ThemeManagerPlugin.java
  ...
```

Built-in plugins use `dev.nextgram.plugin.host.internal` for privileged access and the
public SDK for contributions. They are registered once in `BuiltInPlugins.java`.

### 3.5 Tooling

```
nextgram-plugin-tools/            Gradle plugin: package, DEX, sign, verify
nextgram-plugin-cli/              TypeScript CLI: esbuild, package, sign
nextgram-plugin-template/         Kotlin/Java template repository
nextgram-script-template/         TypeScript template repository
```

The Gradle plugin must:

- collect the plugin's compiled classes and dependencies;
- run D8 with `--min-api 23` and produce one `classes.dex`;
- copy assets and the manifest;
- sign with the author's keystore;
- verify the result with the same verifier logic;
- fail if the SDK classes are bundled.

The TypeScript CLI must:

- bundle `script/main.js` with esbuild;
- reject Node built-ins and unsupported imports;
- generate or validate `plugin.json`;
- sign the package;
- optionally emit catalog metadata.

## 4. Test plan

### Unit tests (JVM)

- Manifest schema and semantic validation.
- Semver ranges and dependency resolution.
- ZIP path safety, duplicate entries, size limits, compression ratios.
- JAR signature verification and key pinning.
- Key mismatch and downgrade.
- Permission checks and default grants.
- Registry atomic writes and rollback.
- Settings spec mapping.
- Snapshot mappers with fake data.
- Event ordering and interceptor chain.
- Safe-mode state machine.

### Instrumentation tests

- Install from `content://`, `file://` and a chat document.
- DEX loading on API 23 and API 34+.
- Read-only extraction.
- Plugin manager enable/disable/uninstall.
- Settings screen rendering with `UniversalFragment`.
- Message menu and toolbar contributions.
- Theme apply/revert.
- Crash during `onLoad` and safe mode.
- Permission revocation.
- Secret chat filtering.
- Configuration change on a plugin screen.
- Multi-account events.

### Security tests

- Fuzz manifest JSON and ZIP parser.
- Malformed DEX headers.
- Signature stripping and duplicate entries.
- Zip bomb and nested archive.
- Script infinite loop, memory bomb and bridge type confusion.
- Theme path traversal and oversized images/fonts.
- Key mismatch update.
- Catalog signature forgery.
- Permission bypass attempts through the host API.
- QuickJS escape regression suite.

### Performance tests

- Startup with 0, 10, 25 and 50 plugins.
- Memory per idle plugin.
- Message menu build with no actions and with 20 actions.
- Chat list scroll with decorators off and on.
- Theme switch time.
- Script callback latency.
- Install time for a 20 MB package.

## 5. Release gates for the first public plugin release

- [ ] Package format v1 is frozen.
- [ ] SDK API v1 is frozen; binary compatibility checks are in CI.
- [ ] Verifier and signature code have a security review.
- [ ] Safe mode works on a real device and after a forced crash loop.
- [ ] Install from a chat, a file manager and the catalog works.
- [ ] Code, script and theme samples work.
- [ ] No secret chat content reaches the public API.
- [ ] Permissions, audit log and revocation are visible in the UI.
- [ ] No-plugin behavior is unchanged from upstream.
- [ ] Startup and scroll performance budgets are met.
- [ ] Plugin documentation and templates are published.
- [ ] A debug build and a release build pass.
- [ ] A sample plugin loads against the release APK with R8 enabled; the public SDK is
      kept from obfuscation.
- [ ] The security policy and plugin policy are published.

## 6. Risks and mitigations

| Risk | Impact | Mitigation |
| --- | --- | --- |
| DEX plugins are trusted code | High | Clear UX, signatures, catalog review, script/theme tiers, future process isolation |
| Upstream merges break seams | Medium | Small seams, adapter tests, merge checklist |
| Android 14 dynamic code restrictions | Medium | Read-only extraction, API 34 tests, no native libs |
| DEX method limit | Medium | R8, single-dex limit, dependency guidance |
| Kotlin stdlib duplication | Low | Java API, per-plugin class loader |
| QuickJS binding maintenance | Medium | Abstract behind `ScriptRuntime`, pin and patch engine |
| Parser vulnerabilities | High | Limits, fuzzing, security review, fast updates |
| Catalog governance | Medium | Signed index, review checklist, revocation, community indexes |
| Account bans from automation | High | No raw MTProto, rate limits, confirmations, policy |
| Plugin UI clutter | Medium | Actions in "More", host-owned layout, review |
| Scope creep to full screen replacement | High | Explicit non-goal for v1; service/screen plan for later |
| GPL licensing ambiguity | Medium | Decide SDK linking exception before public SDK release |
| User confusion about permissions | Medium | Plain-language explanations and the trusted-code warning |
| Plugin abandonment | Low | Compatibility policy, source links, uninstall |

## 7. Open decisions

Decided:

- DEX code plugins are trusted code and are allowed by default with an explicit
  warning. Script and theme plugins are the safer tiers.
- The TypeScript runtime ships in Phase 3, after the core code/installer/themes work.
- The SDK is published under GPL-3.0 with a plugin-linking exception, subject to legal
  review of the wording.

Still open:

1. The exact legal wording of the plugin-linking exception.
2. Catalog governance and who can mark plugins verified.
3. Whether unsigned developer packages are allowed in release builds behind a hidden
   setting.
4. Final catalog domain and MIME type.
5. Whether plugin-to-plugin typed services are worth the shared-class complexity.
6. Theme token set and whether themes can override Telegram's base light/dark palettes
   or only add variants.
7. Minimum Android version for the script runtime; QuickJS ABI coverage must be checked
   against the app's supported ABIs.

## 8. Suggested pull request sequence

1. **Docs and schema** — this document set, JSON Schema, examples.
2. **SDK skeleton** — core and Android modules, no runtime.
3. **Verifier** — ZIP, manifest, signature, key pinning, tests and fixtures.
4. **Registry and installer** — staging, atomic install, package store, errors.
5. **Class loader and lifecycle** — DEX load, `onLoad`, guard, safe mode.
6. **Installer UI and plugin manager** — consent, list, details, restart.
7. **Chat/file integration** — document seam, intent filters, share.
8. **First contributions** — settings, message action, toolbar action.
9. **Theme runtime** — theme kind, preview, apply, revert.
10. **Built-in migration** — NextGram settings and theme manager as system plugins.
11. **Tooling** — Gradle plugin, sample plugin, CI.
12. **Script runtime** — QuickJS, TypeScript SDK/CLI, sample.
13. **Catalog and updates** — index, signatures, update checks, revocation.
14. **Hardening** — fuzzing, performance, security review, release gates.

Each PR must keep the no-plugin path working and must not add plugin logic to upstream
files beyond a seam call.
