# Examples

These directories contain example `plugin.json` manifests for the three plugin kinds.

`hello-plugin` is a complete buildable Java code plugin with sources, an icon and a
screenshot. Build it from the repository root:

```bash
./gradlew :nextgram-plugin-sdk:compileJava
docs/plugins/tools/build-ngp.sh docs/plugins/examples/hello-plugin hello.ngp
```

The script compiles Java 17 sources, produces DEX with D8 at `--min-api 23`, writes a
ZIP without directory entries and signs it with JAR signing. Pass `--unsigned` only for
developer-mode testing. Set `NGP_KEYSTORE`, `NGP_KEY_ALIAS`, `NGP_STORE_PASS` and
`NGP_KEY_PASS` to sign with a real key; otherwise a temporary development key is
created under the example's `build/` directory.

`script-plugin` and `theme-plugin` remain manifest-only examples until their runtimes
land.

| Example | Kind | Shows |
| --- | --- | --- |
| `hello-plugin` | code | complete source, entrypoint, permissions, settings screen, message action |
| `script-plugin` | script | platform-neutral script package |
| `theme-plugin` | theme | data-only theme package |
