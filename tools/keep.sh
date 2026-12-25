#!/usr/bin/env bash
# keep.sh <app> <family|vault> <checked.json> <out dir>: stores the file as a GitHub release and writes the version down in main.
set -euo pipefail
app=$1 key=$2 checked=$3 out=$4 repo=repos/$GITHUB_REPOSITORY
signed=$out/$app.apk; waiting=()
if [ "$key" != family ]; then signed=-; waiting=(--waiting "$out/$app-unsigned.apk"); fi
code=$(jq -r .versionCode "$checked"); version=$(jq -r .versionName "$checked")
have=$(jq -r '.versionCode // 0' "apps/$app/released.json" 2>/dev/null || echo 0)
if [ "$have" -ge "$code" ]; then echo "$app $have is already released, $code is not newer"; exit 1; fi
# a release that main does not know about is the rest of a run that broke halfway
if left=$(gh api "$repo/releases/tags/$app-$code" --jq .id 2>/dev/null); then
  gh api -X DELETE "$repo/releases/$left"; gh api -X DELETE "$repo/git/refs/tags/$app-$code"
fi
python3 tools/record.py "$app" "$checked" "$signed" "${waiting[@]}" --tag "${TAG:-}" --commit "${COMMIT:-}"
upload=$(gh api -X POST "$repo/releases" -f tag_name="$app-$code" -f name="$(jq -r .name "apps/$app/app.json") $version" -f target_commitish=main -f make_latest=false --jq .upload_url)
for f in "$out"/*.apk; do
  curl -sSf -H "Authorization: Bearer $GH_TOKEN" -H "Content-Type: application/vnd.android.package-archive" --data-binary @"$f" "${upload%%\{*}?name=$(basename "$f")" >/dev/null
done
git config user.name "next-apps machine"; git config user.email "41898282+github-actions[bot]@users.noreply.github.com"
git add apps; git commit -qm "$app $version"
for i in 1 2 3 4 5; do git pull -q --rebase && git push -q && break; [ "$i" = 5 ] && exit 1; sleep 5; done
python3 tools/tell.py close "$app"
