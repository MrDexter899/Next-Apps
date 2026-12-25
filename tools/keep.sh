#!/usr/bin/env bash
# keep.sh <app> <family|vault> <checked.json> <out dir>: stores the file as a GitHub release and writes the version down in main.
set -euo pipefail
app=$1 key=$2 checked=$3 out=$4 repo=repos/$GITHUB_REPOSITORY
signed=$out/$app.apk; [ "$key" = family ] || signed=-
code=$(jq -r .versionCode "$checked"); version=$(jq -r .versionName "$checked")
python3 tools/record.py "$app" "$checked" "$signed" --tag "${TAG:-}" --commit "${COMMIT:-}"
upload=$(gh api -X POST "$repo/releases" -f tag_name="$app-$code" -f name="$(jq -r .name "apps/$app/app.json") $version" -f target_commitish=main -f make_latest=false --jq .upload_url)
for f in "$out"/*.apk; do
  curl -sSf -H "Authorization: Bearer $GH_TOKEN" -H "Content-Type: application/vnd.android.package-archive" --data-binary @"$f" "${upload%%\{*}?name=$(basename "$f")" >/dev/null
done
git config user.name "next-apps machine"; git config user.email "41898282+github-actions[bot]@users.noreply.github.com"
git add apps; git commit -qm "$app $version"
for i in 1 2 3 4 5; do git pull -q --rebase && git push -q && break; [ "$i" = 5 ] && exit 1; sleep 5; done
python3 tools/tell.py close "$app"
