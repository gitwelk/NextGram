#!/usr/bin/env bash
set -euo pipefail

root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
apk=""
build=0
abi=arm64-v8a

while (($#)); do
    case "$1" in
        --build) build=1; shift ;;
        --apk=*) apk="${1#*=}"; shift ;;
        --abi=*) abi="${1#*=}"; shift ;;
        *) echo "unknown argument: $1" >&2; exit 2 ;;
    esac
done

if [[ $build == 1 ]]; then
    cd "$root"
    if [[ $abi == *,* ]]; then
        abi_init="$(mktemp --suffix=.gradle)"
        cat > "$abi_init" <<'EOF'
def abis = (System.getProperty("nextgram.abis") ?: "").tokenize(",")
allprojects { p ->
    p.afterEvaluate {
        def ext = p.extensions.findByName("android")
        if (ext == null || abis.isEmpty()) {
            return
        }
        ext.defaultConfig.ndk.abiFilters.clear()
        abis.each { ext.defaultConfig.ndk.abiFilters.add(it) }
        ext.productFlavors.each { f ->
            if (f.ndk != null) {
                f.ndk.abiFilters.clear()
                abis.each { f.ndk.abiFilters.add(it) }
            }
        }
    }
}
EOF
        flock /tmp/nextgram-android-build.lock ./gradlew :TMessagesProj_App:assembleAfatRelease \
            --offline -I "$abi_init" -Dnextgram.abis="$abi" --max-workers=2
        rm -f "$abi_init"
    else
        flock /tmp/nextgram-android-build.lock ./gradlew :TMessagesProj_App:assembleAfatRelease \
            --offline -Pandroid.injected.build.abi="$abi" -Pandroid.injected.testOnly=false --max-workers=2
    fi
fi

if [[ -z $apk ]]; then
    apk="$(ls -t \
        "$root/TMessagesProj_App/build/outputs/apk/afat/release/app.apk" \
        "$root/TMessagesProj_App/build/intermediates/apk/afat/release/app.apk" \
        2>/dev/null | head -n 1 || true)"
fi

if [[ ! -f $apk ]]; then
    echo "release apk not found: $apk" >&2
    echo "build it with: $0 --build" >&2
    exit 2
fi

sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [[ -z $sdk && -f $root/local.properties ]]; then
    sdk="$(sed -n 's/^sdk\.dir=//p' "$root/local.properties")"
fi
if [[ -z $sdk || ! -d $sdk/build-tools ]]; then
    echo "Android SDK build-tools not found; set ANDROID_HOME" >&2
    exit 2
fi
dexdump="$(find "$sdk/build-tools" -maxdepth 2 -type f -name dexdump | sort -V | tail -n 1)"
if [[ -z $dexdump ]]; then
    echo "dexdump not found under $sdk/build-tools" >&2
    exit 2
fi

tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
unzip -q "$apk" 'classes*.dex' -d "$tmp"

symbols="$tmp/symbols.txt"
: > "$symbols"
for dex in "$tmp"/classes*.dex; do
    "$dexdump" "$dex" 2>/dev/null | awk '
        /^  Class descriptor/ {
            line = $0
            sub(/^.*: '\''L/, "", line)
            sub(/;'\''.*$/, "", line)
            class = line
            section = ""
            print "C\t" class
            next
        }
        /^  Direct methods/ { section = "method"; next }
        /^  Virtual methods/ { section = "method"; next }
        /^  (Static|Instance) fields/ { section = ""; next }
        /^  Interfaces/ { section = ""; next }
        section == "method" && /^      name          : / {
            name = $3
            gsub(/'\''/, "", name)
            print "M\t" class "\t" name
        }
    ' >> "$symbols"
done

failures=0

check_class() {
    if grep -Fqx "C	$1" "$symbols"; then
        echo "ok   class $1"
    else
        echo "FAIL class $1" >&2
        failures=$((failures + 1))
    fi
}

check_member() {
    if grep -Fqx "M	$1	$2" "$symbols"; then
        echo "ok   $1.$2"
    else
        echo "FAIL $1.$2" >&2
        failures=$((failures + 1))
    fi
}

facade="dev/nextgram/plugin/internal"
for cls in \
    "$facade/InternalHost" \
    "$facade/InternalMessages" \
    "$facade/InternalSendHelper" \
    "$facade/ThemeFacade" \
    "$facade/ChatRightsFacade" \
    "$facade/NavigationFacade" \
    "$facade/ViewFactoryFacade" \
    dev/nextgram/plugin/v1/NextGramPlugin \
    dev/nextgram/plugin/v1/NextGramNativeModule \
    dev/nextgram/plugin/v1/NativeMethod \
    dev/nextgram/plugin/v1/NativeModuleContext \
    dev/nextgram/plugin/v1/PluginContext \
    dev/nextgram/plugin/v1/HostInfo \
    dev/nextgram/builtin/pluginmanager/PluginManagerPlugin \
    dev/nextgram/builtin/community/CommunityPlugin \
    dev/nextgram/builtin/messageinfo/MessageInfoPlugin \
    org/telegram/widgetsandbox/QuickJSContext \
    org/telegram/widgetsandbox/HostReturn\$ArrayBuffer \
    org/telegram/widgetsandbox/HostReturn\$Null; do
    check_class "$cls"
done

for entry in \
    "$facade/InternalHost:navigation" \
    "$facade/InternalHost:runOnUiThread" \
    "$facade/NavigationFacade:openSettings" \
    "$facade/ViewFactoryFacade:textView" \
    dev/nextgram/plugin/v1/NextGramNativeModule:methods \
    dev/nextgram/plugin/v1/NativeMethod:invoke \
    dev/nextgram/plugin/v1/NativeModuleContext:declaredMethods \
    dev/nextgram/plugin/v1/NativeModuleContext:plugin \
    dev/nextgram/plugin/v1/PluginContext:require \
    dev/nextgram/plugin/v1/HostInfo:versionName \
    org/telegram/widgetsandbox/QuickJSContext:nativeCreate \
    org/telegram/widgetsandbox/QuickJSContext:dispatch \
    org/telegram/widgetsandbox/QuickJSContext:raise; do
    check_member "${entry%%:*}" "${entry#*:}"
done

plugin_dex="$root/nextgram-plugin-ts/examples/hybrid-internal/android/dex/classes.dex"
if [[ -f $plugin_dex ]]; then
    plugin_dump="$tmp/hybrid-plugin.txt"
    "$dexdump" -d "$plugin_dex" > "$plugin_dump" 2>/dev/null
    for reference in \
        'Ldev/nextgram/plugin/internal/InternalHost;' \
        'Ldev/nextgram/plugin/internal/NavigationFacade;' \
        'Ldev/nextgram/plugin/v1/NextGramNativeModule;' \
        'NavigationFacade;.openSettings:()V' \
        '"getVersion"' \
        '"openInternalScreen"'; do
        if grep -Fq "$reference" "$plugin_dump"; then
            echo "ok   hybrid dex $reference"
        else
            echo "FAIL hybrid dex $reference" >&2
            failures=$((failures + 1))
        fi
    done
else
    echo "skip hybrid dex check: $plugin_dex not found"
fi

aapt2="$(find "$sdk/build-tools" -maxdepth 2 -type f -name aapt2 | sort -V | tail -n 1)"
if [[ -n $aapt2 ]]; then
    manifest_dump="$tmp/release-manifest.txt"
    "$aapt2" dump xmltree "$apk" --file AndroidManifest.xml > "$manifest_dump" 2>/dev/null || true
    if grep -Fq "PluginDevInboxReceiver" "$manifest_dump"; then
        echo "FAIL release manifest contains the developer inbox receiver" >&2
        failures=$((failures + 1))
    else
        echo "ok   release manifest excludes the developer inbox receiver"
    fi
else
    echo "skip release manifest check: aapt2 not found"
fi

if ((failures > 0)); then
    echo "$failures R8 keep check(s) failed" >&2
    exit 1
fi
echo "R8 keep checks passed for $apk"
