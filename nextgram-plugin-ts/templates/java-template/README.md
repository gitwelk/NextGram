# Java plugin template

Java plugins are trusted in-process code. Keep the pre-existing permission set or
declare `minHost` when using capabilities added by the TypeScript SDK release.

Build steps:

```sh
./gradlew -PnextgramSdkJar=/path/to/nextgram-plugin-sdk.jar -Pd8=/path/to/d8 dex
mkdir -p android/dex
cp build/dex/classes.dex android/dex/classes.dex
nextgram-plugin pack --unsigned
```

The DEX must target `--min-api 23`. Java plugins require a process restart after an
update because the DEX changes.
