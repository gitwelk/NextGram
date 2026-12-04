# Hybrid plugin template

A hybrid package has one id and one signature. Its TypeScript part runs in the
QuickJS sandbox; its Java part is trusted in-process code.

1. Build the Java module with `build.gradle` and place the DEX at
   `android/dex/classes.dex`.
2. Build the TypeScript bundle:
   ```sh
   pnpm build
   ```
3. Pack:
   ```sh
   pnpm pack --unsigned
   ```

`nativeMethods` in `plugin.json` must match `TemplateNativeModule.methods()`.
Calls to names outside that intersection fail closed.
