#!/usr/bin/env bash
# sign_test.sh <in.apk> <out.apk>: signs with a key made now and thrown away with this machine.
set -euo pipefail
tools=$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -1)
key=${NEXT_TEST_KEY:-$(mktemp -d)/test.p12}
[ -f "$key" ] || keytool -genkeypair -keystore "$key" -storetype PKCS12 -storepass testtest -alias test -keyalg RSA -keysize 2048 -validity 30 -dname "CN=THROWAWAY TEST KEY" 2>/dev/null
"$tools/zipalign" -f -P 16 4 "$1" "$2.aligned"
"$tools/apksigner" sign --ks "$key" --ks-pass pass:testtest --out "$2" "$2.aligned"
rm -f "$2.aligned"
"$tools/apksigner" verify --print-certs "$2" | head -2
