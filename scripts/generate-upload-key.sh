#!/usr/bin/env bash
set -euo pipefail

# Generates a Google Play upload keystore matching app/build.gradle.kts (alias: "upload").
# Run this ONCE on your local computer and keep the generated .jks file and passwords safe.

KEYSTORE_FILE="${1:-my-upload-key.jks}"
KEY_ALIAS="upload"
VALIDITY_DAYS=10000

if ! command -v keytool >/dev/null 2>&1; then
  echo "Error: 'keytool' not found. Please install JDK 17+." >&2
  exit 1
fi

if [ -f "${KEYSTORE_FILE}" ]; then
  echo "Error: '${KEYSTORE_FILE}' already exists. Refusing to overwrite an existing upload key." >&2
  exit 1
fi

read -rsp "Enter STORE_PASSWORD (min 6 chars): " STORE_PASSWORD
echo
if [ "${#STORE_PASSWORD}" -lt 6 ]; then
  echo "Error: STORE_PASSWORD must be at least 6 characters." >&2
  exit 1
fi

read -rsp "Confirm STORE_PASSWORD: " STORE_PASSWORD_CONFIRM
echo
if [ "${STORE_PASSWORD}" != "${STORE_PASSWORD_CONFIRM}" ]; then
  echo "Error: STORE_PASSWORD values do not match." >&2
  exit 1
fi

read -rsp "Enter KEY_PASSWORD (press Enter to reuse STORE_PASSWORD): " KEY_PASSWORD
echo
if [ -z "${KEY_PASSWORD}" ]; then
  KEY_PASSWORD="${STORE_PASSWORD}"
fi

read -rp "Certificate Common Name (CN) [PixelPoosh]: " CERT_CN
CERT_CN="${CERT_CN:-PixelPoosh}"
read -rp "Organization (O) [PixelPoosh Studio]: " CERT_O
CERT_O="${CERT_O:-PixelPoosh Studio}"
read -rp "Country Code (C) [IR]: " CERT_C
CERT_C="${CERT_C:-IR}"

keytool -genkeypair -v \
  -keystore "${KEYSTORE_FILE}" \
  -storetype JKS \
  -keyalg RSA \
  -keysize 2048 \
  -validity "${VALIDITY_DAYS}" \
  -alias "${KEY_ALIAS}" \
  -storepass "${STORE_PASSWORD}" \
  -keypass "${KEY_PASSWORD}" \
  -dname "CN=${CERT_CN}, O=${CERT_O}, C=${CERT_C}"

echo
echo "=== Upload keystore created: ${KEYSTORE_FILE} (alias: ${KEY_ALIAS}) ==="
echo "IMPORTANT: NEVER commit '${KEYSTORE_FILE}' to Git or share your passwords."
echo
echo "--- Certificate Fingerprints (add SHA-1 / SHA-256 to Firebase Console for release builds) ---"
keytool -list -v -keystore "${KEYSTORE_FILE}" -storepass "${STORE_PASSWORD}" -alias "${KEY_ALIAS}" | grep -E "SHA1:|SHA256:" || true
echo
echo "--- Base64 value for GitHub Secret: UPLOAD_KEYSTORE_BASE64 ---"
if base64 -w 0 "${KEYSTORE_FILE}" >/dev/null 2>&1; then
  base64 -w 0 "${KEYSTORE_FILE}"
else
  base64 "${KEYSTORE_FILE}" | tr -d '\n'
fi
echo
echo
echo "Add these 3 secrets in GitHub -> Settings -> Secrets and variables -> Actions:"
echo "  1. UPLOAD_KEYSTORE_BASE64  (the single-line string printed above)"
echo "  2. STORE_PASSWORD"
echo "  3. KEY_PASSWORD"
