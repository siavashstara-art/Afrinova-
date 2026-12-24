#!/usr/bin/env bash
set -euo pipefail

# Automated secret and environment safety check for PixelPoosh.
# Runs both locally (inside scripts/build-release.sh) and in GitHub Actions CI/CD.

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "${ROOT_DIR}"

ERRORS=0
WARNINGS=0

fail() {
  echo "[ERROR] $1" >&2
  ERRORS=$((ERRORS + 1))
}

warn() {
  echo "[WARN]  $1" >&2
  WARNINGS=$((WARNINGS + 1))
}

pass() {
  echo "[OK]    $1"
}

echo "=== Running PixelPoosh Secret & Environment Safety Check ==="

# 1. Verify critical .gitignore entries
for pattern in '.env' '*.jks' 'my-upload-key.jks' 'dist/'; do
  if [ -f .gitignore ] && grep -Fxq "${pattern}" .gitignore; then
    pass ".gitignore protects '${pattern}'"
  else
    fail ".gitignore is missing required entry '${pattern}'"
  fi
done

# 2. Ensure no sensitive files are tracked by Git (when inside a Git repo)
if command -v git >/dev/null 2>&1 && git rev-parse --is-inside-work-tree >/dev/null 2>&1; then
  TRACKED_SENSITIVE="$(git ls-files | grep -E '(^|/)(\.env(\..+)?|my-upload-key\.jks|.*\.jks|.*\.p12|.*\.pem|.*\.keystore)$' | grep -vE '(^|/)\.env\.example$' | grep -vE '^debug\.keystore\.base64$' || true)"
  if [ -n "${TRACKED_SENSITIVE}" ]; then
    fail "Sensitive files are tracked in Git:\n${TRACKED_SENSITIVE}"
  else
    pass "No sensitive keystore/env/certificate files are tracked in Git"
  fi
else
  warn "Not inside a Git working tree; skipped tracked-file check"
fi

# 3. Scan source, scripts, and workflow files for hardcoded secret patterns
PATTERN='(AIzaSy[0-9A-Za-z_-]{33}|-----BEGIN (RSA |EC |OPENSSH )?PRIVATE KEY-----|sk-[A-Za-z0-9]{20,}|ghp_[A-Za-z0-9]{36})'
if grep -rnIE "${PATTERN}" app/src scripts .github 2>/dev/null; then
  fail "Possible hardcoded API key or private key detected above"
else
  pass "No hardcoded API key or private key patterns found in app/src, scripts, or .github"
fi

# 4. Ensure GEMINI_API_KEY is NOT uncommented in .env.example or referenced in app/src
if [ -f .env.example ] && grep -nE '^[[:space:]]*GEMINI_API_KEY=' .env.example >/dev/null 2>&1; then
  fail ".env.example contains uncommented GEMINI_API_KEY. This app uses Firebase AI Logic with App Check (no Gemini API key needed)."
else
  pass ".env.example does not request an unnecessary GEMINI_API_KEY"
fi

if grep -rnIE 'BuildConfig\.GEMINI_API_KEY' app/src 2>/dev/null; then
  fail "Unexpected BuildConfig.GEMINI_API_KEY reference found in app/src"
else
  pass "No client-side BuildConfig.GEMINI_API_KEY usage in app/src"
fi

# 5. Ensure release signing config reads passwords from environment variables
if grep -q 'System.getenv("STORE_PASSWORD")' app/build.gradle.kts && grep -q 'System.getenv("KEY_PASSWORD")' app/build.gradle.kts; then
  pass "Release signing reads STORE_PASSWORD and KEY_PASSWORD from environment variables"
else
  fail "app/build.gradle.kts release signing must read STORE_PASSWORD and KEY_PASSWORD from System.getenv()"
fi

# 6. Validate Firebase AI Logic runtime config files
if [ -f app/google-services.json ]; then
  if grep -q 'com.aistudio.pixelpoosh.krmwqz' app/google-services.json; then
    pass "app/google-services.json matches applicationId"
  else
    warn "app/google-services.json does not reference com.aistudio.pixelpoosh.krmwqz"
  fi
else
  warn "app/google-services.json is missing (can be supplied via GOOGLE_SERVICES_JSON_BASE64 in CI)"
fi

if [ -f app/src/main/res/values/firebase_applet_config.xml ] && grep -q 'recaptcha_site_key' app/src/main/res/values/firebase_applet_config.xml; then
  pass "Release App Check config (recaptcha_site_key) is present"
else
  warn "firebase_applet_config.xml or recaptcha_site_key missing (can be supplied via RECAPTCHA_SITE_KEY in CI)"
fi

echo "=== Summary: ${ERRORS} error(s), ${WARNINGS} warning(s) ==="
if [ "${ERRORS}" -gt 0 ]; then
  exit 1
fi
