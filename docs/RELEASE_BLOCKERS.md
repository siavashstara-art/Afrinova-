# AFRINOVA | Release Blockers & Risk Assessment

**Updated:** 2026-12-28 (Evidence-Based Correction)  
**Verdict:** `NOT_READY_FOR_PUBLIC_PAID_RELEASE` (`RELEASE_CANDIDATE_FOR_OFFLINE_BETA_ONLY`)

---

## 1. Fixed in Code (2026-12-28)

1. **Cloud Consent & Offline Privacy Gate + Service Defense-in-Depth (P0):** `EditorViewModel.applyAiBackgroundReplacement()` and `VideoViewModel.replaceFrameBackground()` enforce `EngineSelector.select(FeatureId.AI_BACKGROUND_REPLACE, ...)`, blocking calls in `FULL_OFFLINE` mode, without explicit `allowCloudImageUpload` consent, or without network connectivity. `AiImageStudioService` also accepts and enforces a dynamic `privacyGuard` right before every model call in the fallback chain (protecting against mid-flight consent revocation). Covered by `PrivacyConsentGateTest` (6 tests).
2. **Dedicated AI Background Quota (Bug Fix):** Added `QuotaFeature.AI_BACKGROUND` (`quota_used_ai_bg`, 2 free uses, not Pro-only) so background replacements no longer exhaust `PHOTO` save quota or stay permanently locked behind Pro-only `VIDEO`.
3. **Google Play Target SDK (P1):** Upgraded `compileSdk` and `targetSdk` from `35` to `36` in `app/build.gradle.kts` and updated `.github/workflows/android-release.yml` to `platforms;android-36`.
4. **CI Automated Test Gate (P1):** Added `./gradlew :app:testDebugUnitTest --stacktrace` to `.github/workflows/android-release.yml` prior to APK/AAB packaging.
5. **MediaCodec Drain Timeout & Safe Resource Cleanup (P2):** Added overall wall-clock deadlines (`30s` EOS / `5s` active frame) and aligned retry limits (`3000` / `500` polls) in **all three** paths: `VideoProcessor.drainEncoder`, `ReelExporter.drainVideo`, and `ReelExporter.exportBeforeAfterMp4`. Independent `runCatching` cleanup now releases `inputSurface`, `encoder.stop()`, `encoder.release()`, and `muxer.release()`.
6. **Real Offline QR Generation + Android 7–9 Save Fix (Feature/Bug):** Implemented `QrCodeGenerator.kt` (`com.google.zxing:core:3.5.3`) in `MagicLookbookDialog.kt` and `BusinessGrowthKitDialog.kt` with `SecurityException`-safe gallery saving and API 24–28 app-specific fallback. Covered by `QrCodeGeneratorTest` (5 round-trip decoding tests).
7. **Archived Stale Docs:** Added explicit superseded notices to `FINAL_RELEASE_READINESS_AUDIT.md`, `VERIFIED_FEATURE_MATRIX.md`, and `NODE24_MIGRATION_REPORT.md`.

---

## 2. Open Blockers Before Public / Paid Release

### P0 — External / Commercial Blockers
1. **No Production Payment / Entitlement Verification:** `BrandPrefs.isProActive()` reads local `SharedPreferences` and `validateAndActivateAgentCode()` returns `false`. `UsageQuotaManager` is local-only (clearing app data resets free quotas). Paid subscriptions cannot launch safely without Google Play Billing / Iranian gateway + server-side entitlement verification (or a verified signed offline license system).
2. **No Production Signing Keystore in Workspace:** `my-upload-key.jks` is not present locally; production-signed `app-release.apk` / `app-release.aab` must be built in CI using real GitHub Secrets (`UPLOAD_KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_PASSWORD`).
3. **Missing Live Firebase Verification:** `app/google-services.json` is not committed in public source archives; Firebase AI Logic, App Check enforcement, Google Sign-In, and `+98` SMS OTP must be tested live without VPN on real Iranian networks.

### P1 — Quality & Pre-Launch Hardware Validation
1. **No Physical Device Tests Yet:** Video/Reel MP4 export (`MediaCodec`), camera QR scanning, memory usage on 2GB/4GB RAM devices, and API 36 behavioral changes must be tested on real Android devices.
2. **Referral Sample Data:** `VisitorReferralClubDialog.kt` displays clearly labeled preview/sample stats (`VisitorReferralState`); remove or gate behind a real backend before public commercial launch.
3. **`applicationId` Finalization:** `com.aistudio.pixelpoosh.krmwqz` should be finalized before first Google Play upload.

### P2 — Post-Launch / Maintainability
1. Enable R8/ProGuard (`isMinifyEnabled = true`) after release smoke testing.
2. Modularize large files (`HomeScreen.kt`, `AccountAndGuideDialogs.kt`, `ImageProcessor.kt`).
3. Move remaining inline Persian strings to `strings.xml` for complete Arabic/English localization.
4. Implement real booking/e-contract backend instead of clipboard drafts.

---

## 3. Actual Toolchain Versions
- Gradle: `9.3.1`
- AGP: `9.1.1`
- Kotlin: `2.4.21`
- `compileSdk`: `36` | `targetSdk`: `36` | `minSdk`: `24`
- `versionCode`: `1` | `versionName`: `1.0`
- `isMinifyEnabled`: `false` (release)
