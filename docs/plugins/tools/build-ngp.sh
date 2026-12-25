#!/usr/bin/env bash
set -euo pipefail

usage() {
    echo "usage: $0 <example-dir> <output.ngp> [--unsigned]" >&2
    echo "signed builds use NGP_KEYSTORE, NGP_KEY_ALIAS, NGP_STORE_PASS and NGP_KEY_PASS" >&2
    exit 2
}

if [ "$#" -lt 2 ]; then
    usage
fi

SOURCE_DIR="$(cd "$1" && pwd)"
OUTPUT="$2"
UNSIGNED=0
if [ "${3:-}" = "--unsigned" ]; then
    UNSIGNED=1
fi

ROOT="$(cd "$(dirname "$0")/../../.." && pwd)"
SDK_DIR="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}"
BUILD_TOOLS="$(find "$SDK_DIR/build-tools" -mindepth 1 -maxdepth 1 -type d | sort -V | tail -1)"
D8="$BUILD_TOOLS/d8"
if [ -n "${NGP_SDK_DIR:-}" ]; then
    SDK_JAR="$NGP_SDK_DIR/nextgram-plugin-sdk.jar"
    ANDROID_SDK_JAR="$NGP_SDK_DIR/nextgram-plugin-sdk-android.jar"
    INTERNAL_SDK_JAR="$NGP_SDK_DIR/nextgram-plugin-sdk-internal.jar"
    SDK_CLASSES=""
    ANDROID_SDK_CLASSES=""
    INTERNAL_SDK_CLASSES=""
else
    SDK_JAR=""
    ANDROID_SDK_JAR=""
    INTERNAL_SDK_JAR=""
    SDK_CLASSES="$ROOT/nextgram-plugin-sdk/build/classes/java/main"
    ANDROID_SDK_CLASSES="$ROOT/nextgram-plugin-sdk-android/build/intermediates/javac/debug/compileDebugJavaWithJavac/classes"
    INTERNAL_SDK_CLASSES="$ROOT/nextgram-plugin-sdk-internal/build/classes/java/main"
fi

WORK="$SOURCE_DIR/build/ngp"
rm -rf "$WORK"
mkdir -p "$WORK/classes" "$WORK/dex" "$WORK/package"
cp "$SOURCE_DIR/plugin.json" "$WORK/package/"
if [ -d "$SOURCE_DIR/assets" ]; then
    cp -R "$SOURCE_DIR/assets" "$WORK/package/"
fi
if [ -d "$SOURCE_DIR/i18n" ]; then
    cp -R "$SOURCE_DIR/i18n" "$WORK/package/"
fi
for extra in LICENSE CHANGELOG.md README.md; do
    if [ -f "$SOURCE_DIR/$extra" ]; then
        cp "$SOURCE_DIR/$extra" "$WORK/package/"
    fi
done

KIND="$(
    python3 - "$SOURCE_DIR/plugin.json" <<'PY'
import json
import sys
from pathlib import Path

manifest = json.loads(Path(sys.argv[1]).read_text(encoding="utf-8"))
print(manifest.get("kind", ""))
PY
)"

case "$KIND" in
    code|java|hybrid)
        if [ ! -x "$D8" ]; then
            echo "d8 was not found under $SDK_DIR/build-tools" >&2
            exit 1
        fi
        if [ -n "${NGP_SDK_DIR:-}" ]; then
            if [ ! -f "$SDK_JAR" ] || [ ! -f "$ANDROID_SDK_JAR" ]; then
                echo "standalone SDK jars are missing under $NGP_SDK_DIR" >&2
                exit 1
            fi
        else
            if [ ! -d "$SDK_CLASSES" ]; then
                echo "plugin SDK classes are missing; run ./gradlew :nextgram-plugin-sdk:compileJava" >&2
                exit 1
            fi
            if [ ! -d "$ANDROID_SDK_CLASSES" ]; then
                echo "Android plugin SDK classes are missing; run ./gradlew :nextgram-plugin-sdk-android:assembleDebug" >&2
                exit 1
            fi
            jar --create --file "$WORK/sdk.jar" -C "$SDK_CLASSES" .
            jar --create --file "$WORK/sdk-android.jar" -C "$ANDROID_SDK_CLASSES" .
            SDK_JAR="$WORK/sdk.jar"
            ANDROID_SDK_JAR="$WORK/sdk-android.jar"
            if [ -d "$INTERNAL_SDK_CLASSES" ]; then
                jar --create --file "$WORK/sdk-internal.jar" -C "$INTERNAL_SDK_CLASSES" .
                INTERNAL_SDK_JAR="$WORK/sdk-internal.jar"
            fi
        fi
        mapfile -t JAVA_FILES < <(find "$SOURCE_DIR/src" -name '*.java' -type f | sort)
        if [ "${#JAVA_FILES[@]}" -eq 0 ]; then
            echo "no Java sources found under $SOURCE_DIR/src" >&2
            exit 1
        fi

        ANDROID_JAR="$SDK_DIR/platforms/android-36/android.jar"
        if [ ! -f "$ANDROID_JAR" ]; then
            echo "android.jar was not found under $SDK_DIR/platforms/android-36" >&2
            exit 1
        fi

        JAVAC_CP="$SDK_JAR:$ANDROID_SDK_JAR:$ANDROID_JAR"
        if [ -f "$INTERNAL_SDK_JAR" ]; then
            JAVAC_CP="$JAVAC_CP:$INTERNAL_SDK_JAR"
        fi
        javac --release 17 \
            -cp "$JAVAC_CP" \
            -d "$WORK/classes" "${JAVA_FILES[@]}"
        jar --create --file "$WORK/classes.jar" -C "$WORK/classes" .

        D8_ARGS=(--min-api 23 --output "$WORK/dex" --classpath "$WORK/classes.jar"
            --lib "$SDK_JAR" --lib "$ANDROID_SDK_JAR" --lib "$ANDROID_JAR")
        if [ -f "$INTERNAL_SDK_JAR" ]; then
            D8_ARGS+=(--lib "$INTERNAL_SDK_JAR")
        fi
        "$D8" "${D8_ARGS[@]}" "$WORK/classes.jar"
        mkdir -p "$WORK/package/android/dex"
        cp "$WORK/dex/classes.dex" "$WORK/package/android/dex/classes.dex"
        if [ "$KIND" = "hybrid" ]; then
            if [ ! -f "$SOURCE_DIR/script/main.js" ]; then
                echo "script/main.js is missing" >&2
                exit 1
            fi
            mkdir -p "$WORK/package/script"
            cp "$SOURCE_DIR/script/main.js" "$WORK/package/script/main.js"
        fi
        ;;
    script|ts)
        if [ ! -f "$SOURCE_DIR/script/main.js" ]; then
            echo "script/main.js is missing" >&2
            exit 1
        fi
        mkdir -p "$WORK/package/script"
        cp "$SOURCE_DIR/script/main.js" "$WORK/package/script/main.js"
        ;;
    *)
        echo "unsupported plugin kind: $KIND" >&2
        exit 1
        ;;
esac

python3 - "$WORK/package" "$WORK/unsigned.ngp" <<'PY'
import sys
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED

root = Path(sys.argv[1])
out = Path(sys.argv[2])
with ZipFile(out, "w", ZIP_DEFLATED) as archive:
    for path in sorted(root.rglob("*")):
        if path.is_file():
            archive.write(path, path.relative_to(root).as_posix())
PY

mkdir -p "$(dirname "$OUTPUT")"
if [ "$UNSIGNED" -eq 1 ]; then
    cp "$WORK/unsigned.ngp" "$OUTPUT"
    echo "built unsigned package: $OUTPUT"
    exit 0
fi

KEYSTORE="${NGP_KEYSTORE:-}"
ALIAS="${NGP_KEY_ALIAS:-ngp-dev}"
STORE_PASS="${NGP_STORE_PASS:-android}"
KEY_PASS="${NGP_KEY_PASS:-$STORE_PASS}"
if [ -z "$KEYSTORE" ]; then
    KEYSTORE="$SOURCE_DIR/build/ngp-dev.keystore"
    if [ ! -f "$KEYSTORE" ]; then
        keytool -genkeypair -keystore "$KEYSTORE" -storetype PKCS12 -storepass "$STORE_PASS" \
            -keypass "$KEY_PASS" -alias "$ALIAS" -keyalg RSA -keysize 2048 -validity 10000 \
            -dname "CN=NextGram Plugin Development" >/dev/null 2>&1
    fi
    echo "using a temporary development key: $KEYSTORE" >&2
fi

cp "$WORK/unsigned.ngp" "$OUTPUT"
jarsigner -keystore "$KEYSTORE" -storepass "$STORE_PASS" -keypass "$KEY_PASS" \
    -sigfile NGP -digestalg SHA-256 -sigalg SHA256withRSA "$OUTPUT" "$ALIAS" >/dev/null
jarsigner -verify -keystore "$KEYSTORE" -storepass "$STORE_PASS" "$OUTPUT" >/dev/null
echo "built signed package: $OUTPUT"
