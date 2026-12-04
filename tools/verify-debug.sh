#!/usr/bin/env bash
set -euo pipefail

root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
lock=/tmp/nextgram-android-build.lock
mode=full

if [[ ${1:-} == --quick ]]; then
    mode=quick
    shift
fi

cd "$root"

if [[ $mode == quick ]]; then
    exec ./gradlew :TMessagesProj_App:compileAfatDebugJavaWithJavac --offline "$@"
fi

exec 9>"$lock"
if ! flock -n 9; then
    echo "another full debug build is running, waiting for it to finish..." >&2
    flock 9
fi

exec ./gradlew :TMessagesProj_App:assembleAfatDebug --offline "$@"
