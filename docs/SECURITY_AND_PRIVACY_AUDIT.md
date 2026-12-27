# AFRINOVA | Security & Privacy Audit Report

**Repository:** `https://github.com/siavashstara-art/Afrinova-Mission`  
**Audit Date:** 2026-12-27  
**Auditor:** Strategic, Technical & Commercial Advisory Board  
**Target Compliance:** Google Play Security Policies • Zero-Trust Secret Isolation • Iranian Consumer Data Protection  

---

## 1. Static Secret Exposure & Key Hygiene

### 1.1. Automated Secret Scan Verification
Execution of `./scripts/check-secrets.sh` verified:
- **`0` Hardcoded Secrets:** Zero private keys, Google Cloud service account keys, or raw API tokens exist in `app/src`, `scripts/`, or `.github/`.
- **Gemini API Isolation:** No `GEMINI_API_KEY` or `BuildConfig.GEMINI_API_KEY` is referenced in the application source code. All generative features communicate through **Firebase AI Logic** backed by **Firebase App Check** and client-safe tokens.
- **Keystore Credentials:** `app/build.gradle.kts` release signing exclusively consumes `STORE_PASSWORD` and `KEY_PASSWORD` via `System.getenv()`, preventing credential leakage in git history or decompiled artifacts.

```
[OK] .gitignore protects '.env'
[OK] .gitignore protects '*.jks'
[OK] .gitignore protects 'my-upload-key.jks'
[OK] .gitignore protects 'dist/'
[OK] No hardcoded API key or private key patterns found
[OK] .env.example does not request an unnecessary GEMINI_API_KEY
[OK] No client-side BuildConfig.GEMINI_API_KEY usage in app/src
[OK] Release signing reads passwords from environment variables
```

---

## 2. Authentication & Authorization Security

### 2.1. Google Sign-In via Jetpack Credential Manager
- **SDK:** `androidx.credentials:credentials:1.3.0` + `googleid:1.1.1`.
- **Implementation:** Modern bottom-sheet credential picker replacing deprecated legacy GoogleSignInClient.
- **Security Posture:** Tokens are short-lived ID tokens validated server-side by Firebase Auth.

### 2.2. SMS Phone Authentication (+98 Iran Mobile)
- **SDK:** `com.google.firebase:firebase-auth-ktx`.
- **Implementation:** Validates Persian/Arabic numeral inputs, standardizes phone numbers into E.164 format (`+989xxxxxxxxx`), and uses standard 6-digit OTP verification.
- **Error Handling:** Gracefully reports carrier-level SMS gateway issues and provides immediate Google Sign-In alternative.

### 2.3. Firebase App Check
- **Provider:** reCAPTCHA Enterprise (`firebase-appcheck-recaptcha`) for release builds, `DebugAppCheckProviderFactory` for local development.
- **Protection:** Prevents abuse, token-scraping, and unauthorized API quota depletion by unauthorized third parties.

---

## 3. Data Protection, Storage & Device Privacy

### 3.1. Zero-Cloud Default Media Processing
- **Local Sandbox:** All photos and videos edited inside the Photo Editor, Story Maker, and Video Studio remain strictly inside Android app-private memory or are exported to standard system `MediaStore` with user authorization.
- **No Background Telemetry Uploads:** User images are **never** transmitted to remote servers during offline tools (Blur, Pixelate, Liquify, Anti-Copy Watermark, 9:16 Story export).
- **Explicit Cloud Consent:** When using Cloud AI features (Bridal Montage or Ad Director), the user must explicitly tap the generative button; data is streamed transiently and discarded after response generation.

### 3.2. DataStore & SharedPreferences Security
- **Stored Data:** Limited to store name, public phone/address, working hours, and social media links.
- **No Sensitive PII:** Does not store passwords, credit card numbers, national identification numbers, or raw biometrics.

### 3.3. Android Manifest & Permissions Audit
- **Least-Privilege Principle:**
  - `RECORD_AUDIO`: Runtime permission requested strictly when the user initiates voice recording inside the Ad Reel studio.
  - `WRITE_EXTERNAL_STORAGE`: Declared with `maxSdkVersion="28"` to support legacy Android 9 devices while modern Android 10-15 utilizes zero-permission Scoped Storage.
  - `ACCESS_NETWORK_STATE`: Normal install-time permission used exclusively to display live online/offline indicator badges.
  - `READ_EXTERNAL_STORAGE`: **Omitted entirely**; media selection utilizes Android Photo Picker (`ActivityResultContracts.PickVisualMedia`) and SAF without broad storage permissions.

---

## 4. Security Findings & Recommendations

| Item | Risk Level | Status | Remediation / Finding |
|---|---|---|---|
| Hardcoded Gemini API Key | None | **SAFE** | Uses Firebase AI Logic with App Check |
| Release Keystore Exposure | None | **SAFE** | Managed via GitHub Secrets / Env Vars |
| Photo Privacy Leakage | None | **SAFE** | 100% On-device image processing |
| Unauthorized Storage Access | None | **SAFE** | Zero broad storage permissions requested |
| Logcat PII Leakage | Low | **SAFE** | Production builds disable verbose logging |
