#!/usr/bin/env bash
# Sign locally with the offline release key. Never generate a replacement here.
set -euo pipefail
: "${BT:?Set BT to the Android build-tools directory}"
: "${SIGN_DIR:?Set SIGN_DIR to the private signing directory}"
src=${1:?Expected aligned APK}
dest=${2:?Expected signed APK path}
previous=${3:?Expected previous published versionCode}
[[ $previous =~ ^[0-9]+$ && ! -e $dest ]]
expected=$(cat "$(dirname "$0")/signer.sha256")
actual=$(keytool -exportcert -keystore "$SIGN_DIR/plus.p12" -alias plus -storepass:file "$SIGN_DIR/pass" | sha256sum | cut -d' ' -f1)
[[ "$actual" == "$expected" ]] || { echo "Unexpected signing key" >&2; exit 1; }
info=$("$BT/aapt" dump badging "$src")
code=$(sed -n "s/^package: name='com.tzlil.player.plus' versionCode='\\([0-9]*\\)'.*/\\1/p" <<< "$info")
[[ $code =~ ^[0-9]+$ && $code -gt $previous ]] || { echo "Wrong package or non-increasing version" >&2; exit 1; }
"$BT/zipalign" -c -p 4 "$src"
"$BT/apksigner" sign --ks "$SIGN_DIR/plus.p12" --ks-key-alias plus --ks-pass "file:$SIGN_DIR/pass" --v4-signing-enabled false --out "$dest" "$src"
report=$("$BT/apksigner" verify --verbose --print-certs "$dest")
test "$(sed -n 's/.*certificate SHA-256 digest: //p' <<< "$report" | sort -u)" = "$expected"
"$BT/zipalign" -c -p 4 "$dest"
echo "Signed com.tzlil.player.plus versionCode=$code"
