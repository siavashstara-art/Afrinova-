#!/usr/bin/env bash
set -euo pipefail

# Safely uploads release signing & environment secrets to GitHub Actions via GitHub CLI (`gh`).
# Secrets are piped directly over stdin — never echoed to terminal output or written to Git.

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "${ROOT_DIR}"

if ! command -v gh >/dev/null 2>&1; then
  echo "Error: GitHub CLI ('gh') is required. Install from https://cli.github.com/" >&2
  exit 1
fi

if ! gh auth status >/dev/null 2>&1; then
  echo "Error: Not logged in to GitHub CLI. Run 'gh auth login' first." >&2
  exit 1
fi

REPO_FLAG=()
if [ -n "${1:-}" ]; then
  REPO_FLAG=(-R "$1")
fi

KEYSTORE_PATH="${KEYSTORE_PATH:-${ROOT_DIR}/my-upload-key.jks}"
if [ ! -f "${KEYSTORE_PATH}" ]; then
  echo "Error: Upload keystore not found at '${KEYSTORE_PATH}'." >&2
  echo "Run ./scripts/generate-upload-key.sh first." >&2
  exit 1
fi

read -rsp "Enter STORE_PASSWORD (input hidden): " STORE_PASSWORD
echo
if [ -z "${STORE_PASSWORD}" ]; then
  echo "Error: STORE_PASSWORD cannot be empty." >&2
  exit 1
fi

read -rsp "Enter KEY_PASSWORD (press Enter to reuse STORE_PASSWORD): " KEY_PASSWORD
echo
KEY_PASSWORD="${KEY_PASSWORD:-${STORE_PASSWORD}}"

if command -v keytool >/dev/null 2>&1; then
  keytool -list -keystore "${KEYSTORE_PATH}" -storepass "${STORE_PASSWORD}" -alias upload >/dev/null
  echo "[OK] Verified keystore alias 'upload'."
fi

encode_b64() {
  if base64 -w 0 "$1" >/dev/null 2>&1; then
    base64 -w 0 "$1"
  else
    base64 "$1" | tr -d '\n'
  fi
}

echo "Uploading required release signing secrets..."
encode_b64 "${KEYSTORE_PATH}" | gh secret set UPLOAD_KEYSTORE_BASE64 "${REPO_FLAG[@]}"
printf '%s' "${STORE_PASSWORD}" | gh secret set STORE_PASSWORD "${REPO_FLAG[@]}"
printf '%s' "${KEY_PASSWORD}" | gh secret set KEY_PASSWORD "${REPO_FLAG[@]}"
echo "[OK] Uploaded UPLOAD_KEYSTORE_BASE64, STORE_PASSWORD, and KEY_PASSWORD."

if [ -f "${ROOT_DIR}/.env" ]; then
  read -rp "Local .env found. Upload as encrypted ENV_FILE_BASE64 secret for future custom keys? [y/N]: " UPLOAD_ENV
  if [[ "${UPLOAD_ENV}" =~ ^[Yy]$ ]]; then
    encode_b64 "${ROOT_DIR}/.env" | gh secret set ENV_FILE_BASE64 "${REPO_FLAG[@]}"
    echo "[OK] Uploaded ENV_FILE_BASE64."
  fi
fi

if [ -f "${ROOT_DIR}/app/google-services.json" ]; then
  read -rp "Upload app/google-services.json as GOOGLE_SERVICES_JSON_BASE64 secret? [y/N]: " UPLOAD_GS
  if [[ "${UPLOAD_GS}" =~ ^[Yy]$ ]]; then
    encode_b64 "${ROOT_DIR}/app/google-services.json" | gh secret set GOOGLE_SERVICES_JSON_BASE64 "${REPO_FLAG[@]}"
    echo "[OK] Uploaded GOOGLE_SERVICES_JSON_BASE64."
  fi
fi

if [ -f "${ROOT_DIR}/app/src/main/res/values/firebase_applet_config.xml" ]; then
  read -rp "Upload recaptcha_site_key as RECAPTCHA_SITE_KEY secret? [y/N]: " UPLOAD_RC
  if [[ "${UPLOAD_RC}" =~ ^[Yy]$ ]]; then
    SITE_KEY="$(sed -n 's/.*name="recaptcha_site_key"[^>]*>\([^<]*\)<.*/\1/p' "${ROOT_DIR}/app/src/main/res/values/firebase_applet_config.xml" | head -n1)"
    if [ -n "${SITE_KEY}" ]; then
      printf '%s' "${SITE_KEY}" | gh secret set RECAPTCHA_SITE_KEY "${REPO_FLAG[@]}"
      echo "[OK] Uploaded RECAPTCHA_SITE_KEY."
    fi
  fi
fi

echo
echo "=== Secret automation complete ==="
echo "You can now push a tag (e.g. 'git tag v1.0.0 && git push origin v1.0.0') or run the GitHub Actions workflow manually."
