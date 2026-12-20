#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
sdk=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}
tools="$sdk/build-tools/35.0.0"
android="$sdk/platforms/android-35/android.jar"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
mkdir -p "$work/classes" "$work/dex" dist

"$tools/aapt2" compile --dir res -o "$work/resources.zip"
"$tools/aapt2" link -I "$android" --manifest AndroidManifest.xml \
    -o "$work/base.apk" "$work/resources.zip"
javac -encoding UTF-8 --release 8 -Xlint:-options -classpath "$android" \
    -d "$work/classes" src/*.java
jar cf "$work/classes.jar" -C "$work/classes" .
"$tools/d8" --release --lib "$android" --min-api 26 --output "$work/dex" "$work/classes.jar"
zip -qj "$work/base.apk" "$work/dex/classes.dex"
"$tools/zipalign" -f 4 "$work/base.apk" "$work/aligned.apk"

# Keep the private signing identity separate from the project and distributed APK.
keys="${XDG_DATA_HOME:-$HOME/.local/share}/schafkopf-wrapper"
if [[ ! -e "$keys/release.p12" && ! -e "$keys/password" ]]; then
    (
        umask 077
        mkdir -p "$keys"
        openssl rand -hex 32 > "$keys/password"
        keytool -genkeypair -keystore "$keys/release.p12" -storetype PKCS12 \
            -storepass:file "$keys/password" -keyalg RSA -keysize 3072 -validity 10950 \
            -alias wrapper -dname 'CN=Personal Schafkopf Web Wrapper'
    )
fi
"$tools/apksigner" sign --ks "$keys/release.p12" --ks-pass "file:$keys/password" \
    --v4-signing-enabled false --out "$work/Sauspiel.apk" "$work/aligned.apk"
"$tools/zipalign" -c 4 "$work/Sauspiel.apk"
"$tools/apksigner" verify --verbose "$work/Sauspiel.apk"
install -m 644 "$work/Sauspiel.apk" dist/Sauspiel.apk
sha256sum dist/Sauspiel.apk
