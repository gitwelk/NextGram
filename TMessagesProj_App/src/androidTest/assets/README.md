# Instrumentation package fixtures

`hello.ngp` and `midnight.ngp` are signed sample packages used by
`PluginPackageDeviceTest`. They are built from
`docs/plugins/examples/hello-plugin` and `docs/plugins/examples/theme-plugin` with
`docs/plugins/tools/build-ngp.sh` and a temporary development key.

Rebuild and replace both files when the example manifests, payloads or package format
change:

```bash
./gradlew :nextgram-plugin-sdk:compileJava
docs/plugins/tools/build-ngp.sh docs/plugins/examples/hello-plugin hello.ngp
docs/plugins/tools/build-ngp.sh docs/plugins/examples/theme-plugin midnight.ngp
cp hello.ngp midnight.ngp TMessagesProj_App/src/androidTest/assets/
```

The key is not part of the app trust model. The test only requires a valid signature.
