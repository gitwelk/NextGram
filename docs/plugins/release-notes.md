# Plugin Platform Release Notes

This note describes the plugin platform as it ships in the NextGram Android build based
on Telegram 13.4.0. It is the changelog and the verification checklist for the release.

## Features

- Signed `.ngp` packages for Kotlin/Java code plugins, data-only themes and future
  scripts. The same package verifier, signature rules and limits apply to every kind.
- Atomic install, update and uninstall with rollback. Updates keep the same signing key,
  must increase `versionCode` and cannot downgrade.
- Permission consent with a permission diff on update. Declining added permissions keeps
  the installed version.
- Declarative settings, message actions and chat toolbar actions. Plugin Manager and
  Community are built-in plugins.
- Lifecycle, account, chat, theme and message events with secret-chat filtering and a
  first-frame safe mode.
- Read API v1 for accounts, chats and messages with permission checks, secret-chat
  filtering and bounded limits.
- Color themes with preview, apply and revert, one active theme, safe-mode blocking and
  automatic revert on disable or uninstall. Fonts, wallpapers and in-app icons are
  validated but not applied in this release.
- Signed GitHub repository browser: strict index parsing, ECDSA P-256 verification,
  ETag cache, search, categories, details, verified download and install.
- Update checks with permission diff, opt-in daily checks and changelog display.
- Signed revocations with critical disable, warning overrides and startup enforcement.
  A critical entry takes precedence over a warning entry for the same version.
- Install extracts only from a staged copy whose size and SHA-256 are re-checked, so a
  file swapped after preview cannot change the installed payload.

## Not in this release

- Script runtime. Script packages validate but cannot be installed, enabled or updated;
  install, enable and update return `E_UNSUPPORTED`.
- Theme wallpapers, fonts, in-app icons and per-chat themes.
- Custom repositories and share-to-chat.
- Contact, media, notification and Telegram action APIs.
- Android SDK, test SDK, Gradle plugin and TypeScript CLI. The shell packaging tool and
  the SDK source module are available.

## Build

```bash
./gradlew :TMessagesProj_App:assembleDebug --offline
./gradlew :TMessagesProj_App:assembleRelease --offline
```

The release build uses the local release keystore and R8. The current local artifact:

```text
TMessagesProj_App/build/outputs/apk/afat/release/app.apk
size:   60669643 bytes
sha256: 373bea10e5b0ad6d6d324bcba04abbe95d0e34d651e01da3a8a2caa55730df73
```

The hash is build-specific. Recompute it before publishing:

```bash
sha256sum TMessagesProj_App/build/outputs/apk/afat/release/app.apk
apksigner verify --print-certs TMessagesProj_App/build/outputs/apk/afat/release/app.apk
```

## Package a plugin

```bash
./gradlew :nextgram-plugin-sdk:compileJava
docs/plugins/tools/build-ngp.sh docs/plugins/examples/hello-plugin hello.ngp
docs/plugins/tools/build-ngp.sh docs/plugins/examples/theme-plugin midnight.ngp
jarsigner -verify hello.ngp
```

The script supports code, theme and script payloads. Use `--unsigned` only for
developer-mode testing. Production packages are signed with the author key.

Local sample builds from this tree:

```text
hello.ngp     24229 bytes  sha256 6f849cb1fa45ad1a64a5125e3a244df5b05a166f2fbc01ba8726e5cb446c5d03
midnight.ngp  13206 bytes  sha256 6be2677c53a73a382d57697ab9857c42fe5faa53f2888b58e776fbdbf6485647
```

Both are signed with a temporary development key and accepted by `NgpVerifier` in
non-developer mode. Do not publish these sample artifacts.

## Publish the catalog

The `nextgram-plugins` repository builds the catalog from entries and release assets.
Its `plugins/` directory starts empty; `templates/entry.json` is the starting point for
a submission. The generated index is published by the `publish-index` workflow:

```bash
python3 tools/build_index.py --repository gitwelk/nextgram-plugins \
  --commit <40-hex-commit> --artifacts <release-assets-dir> --verified
python3 tools/sign_index.py --key keys/index-private.pem \
  --input catalog/index.json --output catalog/index.sig
python3 tools/verify_index.py --public-key keys/index-public.pem \
  --input catalog/index.json --signature catalog/index.sig
```

`INDEX_SIGNING_KEY` in CI must contain the private key. The app pins the matching public
key in `RepositoryTrust.PINNED_PUBLIC_KEY`.

Debug builds expose a developer-only **Repository URL** override in
**Plugins → Security → Developer mode**. It accepts a loopback HTTP catalog for local
testing; release builds require HTTPS and compile the override out.

## Verification before publishing

- `:TMessagesProj_App:assembleDebug` passes.
- `:TMessagesProj_App:assembleRelease` passes with R8 and produces a signed APK.
- The plugin JVM suite passes; there are 198 tests with no failures.
- `jarsigner -verify` accepts the sample code and theme packages.
- `NgpVerifier` accepts both sample packages in non-developer mode, and the Android
  install preview shows the package identity, hash and signing key.
- Index build, sign, verify and tamper rejection pass locally.
- The signed release APK installs and launches on an Android 16 (API 36) emulator
  without a crash.
- On-device instrumentation verifies the signed code and theme packages and the theme
  token mapping: `PluginPackageDeviceTest`, 2 tests, all pass.
- On the emulator, repeated launch crashes from an earlier build put the app into safe
  mode, and the theme install screen correctly blocked preview and apply with the safe
  mode notice.
- On a physical device running Android 16 with an active account, a locally served
  signed catalog was verified end to end: browse, search, verified badge, download,
  install, update check, permission diff and consent, warning revocation with override,
  critical revocation with disable, and theme apply, revert and persistence.
- The theme now maps the main glass tab bar to the palette, so a dark theme no longer
  leaves a light navigation bar.
- The install preview and plugin details report the declared color count consistently.

Device checks that still need specific hardware or accounts:

- Android 14+ read-only DEX loading on a physical device.
- Chat document, file manager and share sheet install on a production build.
- Secret-chat filtering and plugin log output.
- Startup and scroll performance on low-end hardware.
- External security review of the verifier and signature code.
