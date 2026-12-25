#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
OUT="${1:-$ROOT/build/nextgram-sdk}"

cd "$ROOT"
./gradlew \
    :nextgram-plugin-sdk:jar \
    :nextgram-plugin-sdk:sourcesJar \
    :nextgram-plugin-sdk-android:assembleDebug \
    :nextgram-plugin-sdk-internal:assembleDebug \
    :nextgram-plugin-sdk-test:jar \
    --offline

rm -rf "$OUT"
mkdir -p "$OUT/libs" "$OUT/tools" "$OUT/contracts" "$OUT/schema"

cp "$ROOT/nextgram-plugin-sdk/build/libs/nextgram-plugin-sdk.jar" "$OUT/libs/"
cp "$ROOT/nextgram-plugin-sdk/build/libs/nextgram-plugin-sdk-sources.jar" "$OUT/libs/"
cp "$ROOT/nextgram-plugin-sdk-test/build/libs/nextgram-plugin-sdk-test.jar" "$OUT/libs/"

AAR="$ROOT/nextgram-plugin-sdk-android/build/outputs/aar/nextgram-plugin-sdk-android-debug.aar"
INTERNAL_AAR="$ROOT/nextgram-plugin-sdk-internal/build/outputs/aar/nextgram-plugin-sdk-internal-debug.aar"
python3 - "$AAR" "$OUT/libs/nextgram-plugin-sdk-android.jar" <<'PY'
import sys
from zipfile import ZipFile

with ZipFile(sys.argv[1]) as archive:
    data = archive.read("classes.jar")
with open(sys.argv[2], "wb") as output:
    output.write(data)
PY
python3 - "$INTERNAL_AAR" "$OUT/libs/nextgram-plugin-sdk-internal.jar" <<'PY'
import sys
from zipfile import ZipFile

with ZipFile(sys.argv[1]) as archive:
    data = archive.read("classes.jar")
with open(sys.argv[2], "wb") as output:
    output.write(data)
PY

cp "$ROOT/docs/plugins/tools/build-ngp.sh" "$OUT/tools/build-ngp.sh"
chmod +x "$OUT/tools/build-ngp.sh"
cp "$ROOT/nextgram-plugin-ts/contracts/sdk-contract.json" "$OUT/contracts/"
cp "$ROOT/nextgram-plugin-ts/contracts/sdk-catalog.json" "$OUT/contracts/"
cp "$ROOT/docs/plugins/schema/plugin.schema.json" "$OUT/schema/"
cp "$ROOT/docs/plugins/llms.txt" "$OUT/LLMS.md"

cat >"$OUT/README.md" <<'EOF'
# NextGram Standalone Plugin SDK

Build Java and hybrid NextGram plugins without the `NextGram-android` source tree.

## Contents

- `libs/nextgram-plugin-sdk.jar` — core public API (`dev.nextgram.plugin.v1.*`)
- `libs/nextgram-plugin-sdk-sources.jar` — Java sources for IDE navigation
- `libs/nextgram-plugin-sdk-android.jar` — Android screen, slot and overlay API
- `libs/nextgram-plugin-sdk-internal.jar` — unstable internal facade (optional, trusted java/hybrid only)
- `libs/nextgram-plugin-sdk-test.jar` — pure JVM test fakes (`dev.nextgram.plugin.v1.testing.*`)
- `tools/build-ngp.sh` — standalone `.ngp` packager and signer
- `contracts/sdk-catalog.json` — machine-readable catalog of permissions, events, icons, tokens, screens, slots, limits and errors
- `contracts/sdk-contract.json` — generated TypeScript API contract
- `schema/plugin.schema.json` — JSON Schema for `plugin.json`
- `LLMS.md` — concise self-contained reference for humans and AI agents

## Build a Java Plugin

```bash
NGP_SDK_DIR=/path/to/nextgram-sdk/libs \
  /path/to/nextgram-sdk/tools/build-ngp.sh /path/to/my-plugin out/my-plugin-1.0.0.ngp --unsigned
```

For signed builds set `NGP_KEYSTORE`, `NGP_KEY_ALIAS`, `NGP_STORE_PASS` and `NGP_KEY_PASS`.
EOF

echo "exported standalone SDK to $OUT"
