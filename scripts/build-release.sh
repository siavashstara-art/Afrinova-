#!/usr/bin/env bash
set -euo pipefail

# Builds signed Release APK and Release AAB locally using the signingConfig in app/build.gradle.kts.
# Required environment variables:
#   STORE_PASSWORD  - password for the upload keystore
#   KEY_PASSWORD    - password for alias 'upload'
# Optional:
#   KEYSTORE_PATH   - path to keystore file (default: ./my-upload-key.jks)

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "${ROOT_DIR}"

chmod +x "${ROOT_DIR}/scripts/check-secrets.sh"
"${ROOT_DIR}/scripts/check-secrets.sh"

export KEYSTORE_PATH="${KEYSTORE_PATH:-${ROOT_DIR}/my-upload-key.jks}"

if [ ! -f "${KEYSTORE_PATH}" ]; then
  echo "Error: Keystore not found at '${KEYSTORE_PATH}'." >&2
  echo "Run ./scripts/generate-upload-key.sh first or set KEYSTORE_PATH." >&2
  exit 1
fi

if [ -z "${STORE_PASSWORD:-}" ]; then
  read -rsp "Enter STORE_PASSWORD: " STORE_PASSWORD
  echo
  export STORE_PASSWORD
fi

if [ -z "${KEY_PASSWORD:-}" ]; then
  read -rsp "Enter KEY_PASSWORD (press Enter to reuse STORE_PASSWORD): " KEY_PASSWORD
  echo
  export KEY_PASSWORD="${KEY_PASSWORD:-${STORE_PASSWORD}}"
fi

if ! command -v keytool >/dev/null 2>&1; then
  echo "Error: 'keytool' not found. Install JDK 17+." >&2
  exit 1
fi

echo "Verifying keystore alias 'upload'..."
keytool -list -keystore "${KEYSTORE_PATH}" -storepass "${STORE_PASSWORD}" -alias upload >/dev/null

chmod +x ./gradlew
echo "Building signed Release APK and AAB..."
./gradlew :app:assembleRelease :app:bundleRelease --stacktrace

VERSION_NAME="$(grep -E 'versionName\s*=' app/build.gradle.kts | head -n1 | sed -E 's/.*"([^"]+)".*/\1/' || true)"
VERSION_CODE="$(grep -E 'versionCode\s*=' app/build.gradle.kts | head -n1 | sed -E 's/[^0-9]//g' || true)"
BASE_NAME="PixelPoosh-v${VERSION_NAME:-1.0}-c${VERSION_CODE:-1}"

DIST_DIR="${ROOT_DIR}/dist"
rm -rf "${DIST_DIR}"
mkdir -p "${DIST_DIR}"

APK_SRC="app/build/outputs/apk/release/app-release.apk"
AAB_SRC="app/build/outputs/bundle/release/app-release.aab"
MAP_SRC="app/build/outputs/mapping/release/mapping.txt"

cp "${APK_SRC}" "${DIST_DIR}/${BASE_NAME}-release.apk"
cp "${AAB_SRC}" "${DIST_DIR}/${BASE_NAME}-release.aab"
[ -f "${MAP_SRC}" ] && cp "${MAP_SRC}" "${DIST_DIR}/${BASE_NAME}-mapping.txt"

echo "Verifying signatures..."
APKSIGNER=""
if [ -n "${ANDROID_HOME:-}" ] && [ -d "${ANDROID_HOME}/build-tools" ]; then
  APKSIGNER="$(find "${ANDROID_HOME}/build-tools" -name apksigner 2>/dev/null | sort -V | tail -n1 || true)"
elif [ -n "${ANDROID_SDK_ROOT:-}" ] && [ -d "${ANDROID_SDK_ROOT}/build-tools" ]; then
  APKSIGNER="$(find "${ANDROID_SDK_ROOT}/build-tools" -name apksigner 2>/dev/null | sort -V | tail -n1 || true)"
fi

if [ -n "${APKSIGNER}" ]; then
  "${APKSIGNER}" verify --print-certs "${DIST_DIR}/${BASE_NAME}-release.apk"
else
  jarsigner -verify "${DIST_DIR}/${BASE_NAME}-release.apk"
fi
jarsigner -verify "${DIST_DIR}/${BASE_NAME}-release.aab"

echo "Generating SHA-256 checksums..."
if command -v sha256sum >/dev/null 2>&1; then
  (cd "${DIST_DIR}" && sha256sum * > SHA256SUMS.txt)
else
  (cd "${DIST_DIR}" && shasum -a 256 * > SHA256SUMS.txt)
fi

echo
echo "=== Signed release artifacts ready in ${DIST_DIR} ==="
ls -lh "${DIST_DIR}"
echo
cat "${DIST_DIR}/SHA256SUMS.txt"
