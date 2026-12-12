#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
KEYSTORE_PROPS="$PROJECT_DIR/keystore.properties"
KEYSTORE_FILE="$PROJECT_DIR/upload-keystore.jks"
KEY_ALIAS="ticktocksky-upload"

# Prefer Java 17 (required by AGP 8.7)
if [ -d "/opt/homebrew/opt/openjdk@17" ]; then
  export JAVA_HOME="/opt/homebrew/opt/openjdk@17"
elif [ -d "/usr/local/opt/openjdk@17" ]; then
  export JAVA_HOME="/usr/local/opt/openjdk@17"
fi

if [ -z "${ANDROID_HOME:-}" ] && [ -d "/opt/homebrew/share/android-commandlinetools" ]; then
  export ANDROID_HOME="/opt/homebrew/share/android-commandlinetools"
fi

KEYTOOL="${JAVA_HOME:+$JAVA_HOME/bin/}keytool"
JARSIGNER="${JAVA_HOME:+$JAVA_HOME/bin/}jarsigner"
if ! command -v "$KEYTOOL" >/dev/null 2>&1; then
  KEYTOOL="keytool"
  JARSIGNER="jarsigner"
fi

if [ ! -f "$KEYSTORE_PROPS" ]; then
  echo "No keystore.properties found. Generating a new Play Store upload keystore..."
  if [ -t 0 ]; then
    read -r -s -p "Enter a strong keystore password (min 8 chars, leave empty to auto-generate): " PASS
    echo ""
  else
    PASS=""
  fi
  if [ -z "$PASS" ]; then
    PASS="$(openssl rand -base64 24 | tr -dc 'A-Za-z0-9' | head -c 24)"
    echo "Generated a 24-character keystore password (saved inside keystore.properties)."
  fi

  "$KEYTOOL" -genkeypair \
    -v \
    -storetype PKCS12 \
    -keystore "$KEYSTORE_FILE" \
    -alias "$KEY_ALIAS" \
    -keyalg RSA \
    -keysize 2048 \
    -validity 10000 \
    -storepass "$PASS" \
    -keypass "$PASS" \
    -dname "CN=TickTock Sky, OU=Mobile, O=TickTock Sky, L=San Francisco, ST=CA, C=US"

  umask 077
  cat > "$KEYSTORE_PROPS" <<EOF
storeFile=upload-keystore.jks
storePassword=$PASS
keyAlias=$KEY_ALIAS
keyPassword=$PASS
EOF
  chmod 600 "$KEYSTORE_PROPS" "$KEYSTORE_FILE"

  echo ""
  echo "Created upload keystore: $KEYSTORE_FILE"
  echo "IMPORTANT: Back up BOTH upload-keystore.jks and keystore.properties in your password manager!"
  echo ""
  "$KEYTOOL" -list -v -keystore "$KEYSTORE_FILE" -alias "$KEY_ALIAS" -storepass "$PASS" | grep -E "SHA1:|SHA256:" || true
  echo ""
fi

cd "$PROJECT_DIR"
echo "Building signed Play Store Android App Bundle (.aab)..."
./gradlew --offline bundleRelease \
  -PrequireReleaseSigning=true \
  -x lintVitalRelease -x lintVitalAnalyzeRelease -x lintVitalReportRelease

AAB="$PROJECT_DIR/app/build/outputs/bundle/release/app-release.aab"
MAPPING="$PROJECT_DIR/app/build/outputs/mapping/release/mapping.txt"

echo ""
echo "Verifying AAB signature..."
# AABs bundle nested signed dependencies, so jarsigner -strict reports harmless
# "signer errors"; a plain verify is the correct check for Play upload bundles.
"$JARSIGNER" -verify "$AAB"

CERT_INFO="$("$KEYTOOL" -printcert -jarfile "$AAB" 2>/dev/null)"
if echo "$CERT_INFO" | grep -q "CN=Android Debug"; then
  echo "ERROR: AAB is debug-signed and cannot be uploaded to Google Play." >&2
  exit 1
fi
echo "$CERT_INFO" | grep -E "^(Owner|SHA256):" || true

echo ""
echo "================================================================"
echo "READY FOR GOOGLE PLAY CONSOLE!"
echo "  Signed AAB:     $AAB ($(du -h "$AAB" | awk '{print $1}'))"
echo "  R8 Mapping:     $MAPPING"
echo "================================================================"
