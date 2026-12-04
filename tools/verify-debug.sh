#!/usr/bin/env bash
set -euo pipefail

root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
lock=/tmp/nextgram-android-build.lock
mode=full
abi=arm64-v8a
gradle_args=()

while (($#)); do
    case "$1" in
        --quick) mode=quick; shift ;;
        --abi=*) abi="${1#*=}"; shift ;;
        --abi) abi="$2"; shift 2 ;;
        --all-abis) abi=""; shift ;;
        *) gradle_args+=("$1"); shift ;;
    esac
done

abi_args=()
if [[ -n $abi ]]; then
    abi_args+=("-Pandroid.injected.build.abi=$abi")
fi

cd "$root"

if [[ $mode == quick ]]; then
    exec ./gradlew :TMessagesProj_App:compileAfatDebugJavaWithJavac --offline "${gradle_args[@]}"
fi

exec 9>"$lock"
if ! flock -n 9; then
    echo "another full debug build is running, waiting for it to finish..." >&2
    flock 9
fi

exec ./gradlew :TMessagesProj_App:assembleAfatDebug --offline "${abi_args[@]}" "${gradle_args[@]}"
