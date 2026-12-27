#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_BUILD_TOOLS:?absolute path to official Android build-tools 35.0.0}"
: "${ANDROID_JAR:?path to official API 35 android.jar}"
: "${JAVA_HOME:?path to JDK 21}"
: "${MAVEN_LIBS:?directory containing verified Maven dependency jars}"

: "${SIGNING_ALIAS:=cloudmount}"

export PATH="$JAVA_HOME/bin:$PATH"
# Build from a clean generated tree; never include stale candidate DEX/classes.
rm -rf build/classes build/gen build/dex build/test
rm -f build/res.zip build/base.apk build/app.jar build/unsigned.apk build/aligned.apk
mkdir -p build/classes build/gen build/dex build/test dist
"$ANDROID_BUILD_TOOLS/aapt2" compile --dir resources/res -o build/res.zip
"$ANDROID_BUILD_TOOLS/aapt2" link -o build/base.apk -I "$ANDROID_JAR" --manifest AndroidManifest.xml --java build/gen -A assets build/res.zip
javac --release 8 -classpath "$ANDROID_JAR:$MAVEN_LIBS/*" -d build/classes $(find src build/gen -name '*.java')
javac -cp "$MAVEN_LIBS/*" -d build/test src/com/simpleai/cloudmount/android/{DavPaths,WebDavWrites,ProviderPreset,AccountPolicy,BackupTransfer,LocalTreeBackup}.java tests/{DavPathsTest,WebDavWritesTest,ProviderAccountTest}.java
java -cp "build/test:$MAVEN_LIBS/*" com.simpleai.cloudmount.android.DavPathsTest | tee dist/test-report.txt
java -cp "build/test:$MAVEN_LIBS/*" com.simpleai.cloudmount.android.ProviderAccountTest | tee -a dist/test-report.txt
rm -f build/mock-tls.p12
keytool -genkeypair -alias test -keyalg RSA -keysize 2048 -validity 1 -keystore build/mock-tls.p12 -storetype PKCS12 -storepass temporary-test-only -keypass temporary-test-only -dname 'CN=localhost' -ext 'SAN=IP:127.0.0.1' >/dev/null 2>&1
java -cp "build/test:$MAVEN_LIBS/*" com.simpleai.cloudmount.android.WebDavWritesTest build/mock-tls.p12 | tee -a dist/test-report.txt
rm -f build/mock-tls.p12
python3 tests/contrast.py | tee dist/contrast-report-v2.1.1.txt
jar cf build/app.jar -C build/classes .
"$ANDROID_BUILD_TOOLS/d8" --min-api 26 --lib "$ANDROID_JAR" --output build/dex build/app.jar "$MAVEN_LIBS"/{okhttp-4.12.0,okio-jvm-3.6.0,kotlin-stdlib-1.8.21,kotlin-stdlib-jdk8-1.8.21,kotlin-stdlib-jdk7-1.8.21,annotations-13.0}.jar
cp build/base.apk build/unsigned.apk
(cd build/dex && zip -q ../unsigned.apk classes*.dex)
"$ANDROID_BUILD_TOOLS/zipalign" -f -p 4 build/unsigned.apk build/aligned.apk
if [[ -n "${SIGNING_KEYSTORE:-}" && -n "${CM_PASS:-}" ]]; then
"$ANDROID_BUILD_TOOLS/apksigner" sign --ks "$SIGNING_KEYSTORE" --ks-key-alias "$SIGNING_ALIAS" --ks-pass env:CM_PASS --key-pass env:CM_PASS --out dist/CloudMount-Android-v2.1.1.apk build/aligned.apk
"$ANDROID_BUILD_TOOLS/apksigner" verify --verbose --print-certs dist/CloudMount-Android-v2.1.1.apk | tee dist/signature-report-v2.1.1.txt
"$ANDROID_BUILD_TOOLS/zipalign" -c -p 4 dist/CloudMount-Android-v2.1.1.apk
"$ANDROID_BUILD_TOOLS/aapt2" dump badging dist/CloudMount-Android-v2.1.1.apk | tee dist/manifest-report-v2.1.1.txt
(cd dist && sha256sum CloudMount-Android-v2.1.1.apk > SHA256SUMS-v2.1.1.txt)
else
 cp build/aligned.apk dist/CloudMount-Android-v2.1.1-unsigned.apk
 "$ANDROID_BUILD_TOOLS/aapt2" dump badging dist/CloudMount-Android-v2.1.1-unsigned.apk > dist/manifest-report-v2.1.1.txt
 (cd dist && sha256sum CloudMount-Android-v2.1.1-unsigned.apk > SHA256SUMS-v2.1.1.txt)
fi
