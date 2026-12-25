#!/usr/bin/env bash
# collect.sh <out dir>: gathers the released files of every app and checks each one again.
set -euo pipefail
out=$1; dir=$(mktemp -d); mkdir -p "$out"
tools=$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -1)
fetch() { # <release> <file name> <where>
  local id; id=$(gh api "repos/$GITHUB_REPOSITORY/releases/tags/$1" --jq "[.assets[] | select(.name == \"$2\") | .id][0] // \"none\"") || { echo "$1: GitHub did not answer"; exit 1; }
  [ "$id" != none ] || return 1
  gh api -H "Accept: application/octet-stream" "repos/$GITHUB_REPOSITORY/releases/assets/$id" > "$3"
}
for file in apps/*/released.json; do
  [ -e "$file" ] || continue
  app=$(basename "$(dirname "$file")"); key=$(jq -r '.key // "family"' "apps/$app/app.json")
  want=$(tr -d '[:space:]' < "trust/$key-certificate.txt")
  for i in $(jq -r '.files | keys[]' "$file"); do
    tag=$(jq -r ".files[$i].tag" "$file")
    fetch "$tag" "$app.apk" "$dir/one.apk" || {
      # only a file that waits for the owner's PC may be missing
      [ "$key" != family ] || { echo "$tag: the file is gone"; exit 1; }
      echo "$tag: no signed file yet, left out"; continue
    }
    if [ "$key" = family ]; then
      echo "$(jq -r ".files[$i].signed" "$file")  $dir/one.apk" | sha256sum -c - >/dev/null || { echo "$tag: changed after it was released"; exit 1; }
    else
      fetch "$tag" "$app-unsigned.apk" "$dir/unsigned.apk" || { echo "$tag: the file is gone"; exit 1; }
      echo "$(jq -r ".files[$i].waiting" "$file")  $dir/unsigned.apk" | sha256sum -c - >/dev/null || { echo "$tag: not the file that was approved"; exit 1; }
      python3 tools/same_content_check.py "$dir/unsigned.apk" "$dir/one.apk"
    fi
    got=$("$tools/apksigner" verify --min-sdk-version 24 --print-certs "$dir/one.apk" | sed -n 's/.*certificate SHA-256 digest: //p' | head -1 | tr a-f A-F)
    [ "$got" = "$want" ] || { echo "$tag: signed with an unexpected key"; exit 1; }
    package=$("$tools/aapt2" dump packagename "$dir/one.apk")
    [ "$package" = "$(jq -r .package "apps/$app/app.json")" ] || { echo "$tag: wrong package $package"; exit 1; }
    mv "$dir/one.apk" "$out/$tag.apk"; echo "$tag: ok"
  done
done
