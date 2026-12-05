# Examples

These directories contain example plugins. `hello-plugin`, `appearance-plugin` and
`screen-plugin` are complete buildable code packages. `script-plugin` is a manifest-only
sample that shows the script package shape; the script runtime itself ships, and complete
TypeScript projects live in `nextgram-plugin-ts/examples/`.

Build the code examples from the repository root:

```bash
./gradlew :nextgram-plugin-sdk:compileJava :nextgram-plugin-sdk-android:assembleDebug
docs/plugins/tools/build-ngp.sh docs/plugins/examples/hello-plugin hello.ngp
docs/plugins/tools/build-ngp.sh docs/plugins/examples/appearance-plugin appearance-demo.ngp
docs/plugins/tools/build-ngp.sh docs/plugins/examples/screen-plugin screen-demo.ngp
```

The script compiles Java 17 sources for code plugins against the core SDK, the Android SDK
contracts and `android.jar`, produces DEX with D8 at `--min-api 23`, writes a ZIP without
directory entries and signs it with JAR signing. Appearance and screen replacement are
permissions of code plugins; theme packages are no longer supported. The package contains
`plugin.json`, `assets/`, the kind payload and the optional root `LICENSE`, `CHANGELOG.md`,
`README.md`; `i18n/` is copied when present and is resolved by the host for declarative
strings.
Pass `--unsigned` only for developer-mode testing. Set `NGP_KEYSTORE`, `NGP_KEY_ALIAS`,
`NGP_STORE_PASS` and `NGP_KEY_PASS` to sign with a real key; otherwise a temporary
development key is created under the example's `build/` directory.

For repository submission, the `hello-plugin` layout maps to
`nextgram-plugins/plugins/<id>/`; see
[../distribution.md](../distribution.md). Do not commit signing keys or private
keystores to the repository.

| Example | Kind | Shows |
| --- | --- | --- |
| `hello-plugin` | code | complete source, entrypoint, permissions, settings screen, message action |
| `appearance-plugin` | code | semantic, raw and custom colors through `AppearanceHost` |
| `screen-plugin` | code | chat list and main navigation replacement with content descriptions |
| `script-plugin` | script | manifest shape for a platform-neutral script package; build a full project with the TypeScript CLI |
