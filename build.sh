#!/usr/bin/env bash
# Build directly with the Android SDK. No Gradle plugins or app dependencies.
set -euo pipefail
cd "$(dirname "$0")"
sdk=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}
if [[ -z "$sdk" ]]; then
    echo "Set ANDROID_HOME to the Android SDK directory. See CONTRIBUTING.md." >&2
    exit 1
fi
bt="$sdk/build-tools/35.0.1"
jar="$sdk/platforms/android-35/android.jar"
src=app/src/main
if [[ ! -x "$bt/aapt2" || ! -f "$jar" ]]; then
    echo 'Install Android SDK packages "platforms;android-35" and "build-tools;35.0.1".' >&2
    exit 1
fi
if [[ -n ${JAVA_HOME:-} ]]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
umask 077
mkdir -p build
work=$(mktemp -d build/work.XXXXXXXX)
trap 'rm -rf "$work"' EXIT
mkdir "$work/classes"
java -m jdk.compiler/com.sun.tools.javac.Main -source 8 -target 8 -Xlint:-options \
    -bootclasspath "$bt/core-lambda-stubs.jar:$jar" -d "$work/classes" \
    "$src"/java/local/fox/qremote/*.java
"$bt/d8" --min-api 26 --lib "$jar" --output "$work" "$work"/classes/local/fox/qremote/*.class
"$bt/aapt2" compile --dir "$src/res" -o "$work/res.zip"
"$bt/aapt2" link -I "$jar" --manifest "$src/AndroidManifest.xml" -o "$work/base.apk" "$work/res.zip"
(cd "$work" && zip -q base.apk classes.dex)
"$bt/zipalign" -f 4 "$work/base.apk" "$work/aligned.apk"

# Release signing is opt-in. The default never reads a maintainer key.
if [[ ${1:-} == --release && $# == 1 ]]; then
    keys=${FOX_SIGNING_DIR:?Set FOX_SIGNING_DIR to a private directory outside the checkout}
    [[ -s "$keys/remote.p12" && -s "$keys/pass" ]] || {
        echo "Missing release key or password file. No new key was generated." >&2
        exit 1
    }
    output=FoxRemote.apk
elif [[ $# == 0 ]]; then
    keys=build/dev-keys
    mkdir -p "$keys"
    if [[ ! -e "$keys/remote.p12" ]]; then
        openssl rand -hex 24 > "$keys/pass"
        keytool -genkeypair -keystore "$keys/remote.p12" -storepass:file "$keys/pass" \
            -alias remote -keyalg RSA -keysize 3072 -validity 10000 -dname 'CN=Fox Remote Development'
    fi
    output=FoxRemote-dev.apk
else
    echo "Usage: ./build.sh [--release]" >&2
    exit 2
fi
"$bt/apksigner" sign --ks "$keys/remote.p12" --ks-pass file:"$keys/pass" \
    --v4-signing-enabled false --out "$work/signed.apk" "$work/aligned.apk"
"$bt/apksigner" verify --verbose --print-certs "$work/signed.apk"
"$bt/zipalign" -c 4 "$work/signed.apk"
mv "$work/signed.apk" "$output"
echo "Built $output"
