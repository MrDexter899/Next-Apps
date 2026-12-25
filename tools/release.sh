#!/usr/bin/env bash
# release.sh <app> <unsigned.apk> <expected sha256> <family|vault> <out dir>
# The only place that touches the family key. Nothing from an original project runs here.
set -euo pipefail
app=$1 apk=$2 sha=$3 key=$4 out=$5
echo "$sha  $apk" | sha256sum -c - >/dev/null || { echo "this is not the file that was checked"; exit 1; }
tools=$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -1)
mkdir -p "$out"
if [ "$key" != family ]; then
  # Vault and Auth: only lined up here. The owner's PC signs them.
  "$tools/zipalign" -f -P 16 4 "$apk" "$out/$app-unsigned.apk"
  exit 0
fi
[ -n "${KEYSTORE:-}" ] && [ -n "${KEY_PASSWORD:-}" ] || { echo "the family key is not set up yet, see docs/KEYS.md"; exit 1; }
want=$(tr -d '[:space:]' < trust/family-certificate.txt)
# the machine this runs on is thrown away afterwards, with this folder in it
dir=$(mktemp -d)
(umask 077; base64 -d <<< "$KEYSTORE" > "$dir/key.p12")
"$tools/zipalign" -f -P 16 4 "$apk" "$dir/aligned.apk"
"$tools/apksigner" sign --ks "$dir/key.p12" --ks-type PKCS12 --ks-key-alias family --ks-pass env:KEY_PASSWORD --v1-signing-enabled false --v4-signing-enabled false --out "$dir/signed.apk" "$dir/aligned.apk"
got=$("$tools/apksigner" verify --min-sdk-version 24 --print-certs "$dir/signed.apk" | sed -n 's/.*certificate SHA-256 digest: //p' | head -1 | tr a-f A-F)
[ "$got" = "$want" ] || { echo "signed with an unexpected key"; exit 1; }
mv "$dir/signed.apk" "$out/$app.apk"
