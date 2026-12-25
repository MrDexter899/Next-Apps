#!/usr/bin/env bash
# build.sh <prepared dir>   ->   <prepared dir>/app-unsigned.apk
# Runs other people's code, so it must never be started with a key in reach.
set -euo pipefail; shopt -s extglob
work=$(realpath "$1"); here=$(cd "$(dirname "$0")" && pwd)
export NEXT_CONFIG="$work/config.json"
export GRADLE_USER_HOME="${GRADLE_USER_HOME:-$HOME/.gradle}"
mkdir -p "$GRADLE_USER_HOME/init.d"
cp "$here/next.init.gradle" "$GRADLE_USER_HOME/init.d/next.init.gradle"
cd "$(cat "$work/src-path")"
get() { python3 -c 'import json,sys; v=json.load(open(sys.argv[1])).get(sys.argv[2]) or ""; print(v)' "$work/app.json" "$1"; }
touch "$work/started"
if [ -n "$(get before)" ]; then bash -euo pipefail -c "$(get before)"; fi
if [ -n "$(get command)" ]; then
  bash -euo pipefail -c "$(get command)"
else
  chmod +x gradlew
  # a download that failed is tried once more; a real mistake fails twice
  ./gradlew --no-daemon --stacktrace $(get task) 2>&1 | tee "$work/build.log" || {
    grep -qE "Could not (GET|HEAD|resolve|download)|Read timed out|Connection reset" "$work/build.log"
    sleep 30; ./gradlew --no-daemon --stacktrace $(get task)
  }
fi
libs="$(get module):nextLibraries"; libs=":${libs##+(:)}"
gradle_dir=$(get gradleDir)
(cd "${gradle_dir:-.}" && ./gradlew --no-daemon --no-configuration-cache -q "$libs")
test -s "$work/libraries.txt"
mapfile -t found < <(find . -path '*/outputs/*' -name '*.apk' -newer "$work/started" | grep -E "$(get apk)")
if [ "${#found[@]}" -ne 1 ]; then echo "expected one APK, found: ${found[*]:-none}"; exit 1; fi
cp "${found[0]}" "$work/app-unsigned.apk"
ls -l "$work/app-unsigned.apk"
