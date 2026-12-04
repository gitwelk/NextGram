# Hybrid internal access

Combines a sandboxed TypeScript entry with a trusted Java module. The manifest
declares `nativeMethods`, and `InternalModule.methods()` must return the same set;
the host exposes the intersection and fails closed on unknown names.

`InternalModule` uses `InternalHost` from `nextgram-plugin-sdk-internal` (internal
artifact, `compileOnly`). The Java part is trusted in-process code and can be
disabled independently in the plugin manager; disabling it disables the hybrid
plugin.

Build the Java module and place its output at `android/dex/classes.dex` before
`nextgram-plugin pack`. The TypeScript bundle alone is not a valid hybrid package.
