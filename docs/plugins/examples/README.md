# Examples

These directories contain example plugins. `hello-plugin` and `theme-plugin` are
complete buildable packages; `script-plugin` is a manifest-only example because the
script runtime is not part of this release.

Build them from the repository root:

```bash
./gradlew :nextgram-plugin-sdk:compileJava
docs/plugins/tools/build-ngp.sh docs/plugins/examples/hello-plugin hello.ngp
docs/plugins/tools/build-ngp.sh docs/plugins/examples/theme-plugin midnight.ngp
```

The script compiles Java 17 sources for code plugins, produces DEX with D8 at
`--min-api 23`, writes a ZIP without directory entries and signs it with JAR signing.
Theme packages are copied without compilation and still require the same signature.
The package contains `plugin.json`, `assets/`, the kind payload and the optional root
`LICENSE`, `CHANGELOG.md`, `README.md`; `i18n/` is copied when present, but the current
host does not resolve those strings yet.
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
| `script-plugin` | script | platform-neutral script package (not installable in this release) |
| `theme-plugin` | theme | complete data-only color theme package |
