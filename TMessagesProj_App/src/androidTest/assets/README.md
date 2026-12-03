# Instrumentation package fixtures

`hello.ngp`, `appearance-demo.ngp` and `screen-demo.ngp` are signed sample
packages used by the instrumentation tests. They are built from
`docs/plugins/examples/hello-plugin`, `docs/plugins/examples/appearance-plugin`
and `docs/plugins/examples/screen-plugin` with
`docs/plugins/tools/build-ngp.sh` and a temporary development key.

Rebuild and replace a fixture when its example manifest, payload or package
format changes:

```bash
./gradlew :nextgram-plugin-sdk:compileJava
docs/plugins/tools/build-ngp.sh docs/plugins/examples/hello-plugin hello.ngp
cp hello.ngp TMessagesProj_App/src/androidTest/assets/
```

The key is not part of the app trust model. The tests only require a valid signature.
