# AFRINOVA MASTER REMEDIATION PLAN
**Target Repository:** `https://github.com/siavashstara-art/Afrinova-MissionUpgrade`  
**Date:** 2026-12-28  
**Author:** Principal Android Architect, Privacy Officer & Release Manager  
**Scope:** Architecture Audit, Comparative Analysis (Claude & Manus Reports), Risk Mitigation, and Phased Remediation Plan.  
**Constraint:** READ-ONLY AUDIT & PLANNING PHASE. NO SOURCE CODE MODIFICATIONS HAVE BEEN EXECUTED.

---

## 1. Executive Summary

Afrinova is an ambitious, dual-mode (Offline-First / Cloud-Optional) media production and AI styling studio built for Iranian boutique owners, beauty salons, and wedding ateliers using **Kotlin, Jetpack Compose, and Firebase**. 

Following independent static code analysis and comparative review of the technical audit reports provided by Claude and Manus, we conclude that **Afrinova is NOT currently ready for public release on Google Play**. While the core offline processing engines (photo privacy filters, layer compositing, story rendering) are robust and functional, critical gaps exist in cloud consent enforcement, subscription entitlement verification, Gradle/SDK target requirements, and automated CI test execution.

This Master Remediation Plan establishes a strict, surgery-level remediation roadmap divided into four independent execution batches, ensuring privacy protection, cost control, and stable commercial deployment without sacrificing core offline capabilities.

---

## 2. Independent Source Audit

Independent static verification of the source tree yields the following architectural facts:

1. **Background Replacement & Cloud Privacy Leak (`EditorViewModel.kt`, `VideoViewModel.kt`):**
   - *Finding:* `EditorViewModel.kt` (lines 424–429) and `VideoViewModel.kt` (lines 227–242) invoke cloud AI background replacement without verifying `PrivacyModeStore` or `EngineSelector` rules. Consequently, images may be transmitted to Firebase AI regardless of user consent or offline preference.
2. **Subscription Entitlement Vulnerability (`BrandPrefs.kt`, `UsageQuotaManager.kt`):**
   - *Finding:* `BrandPrefs.isProActive()` relies entirely on local `SharedPreferences` flags (`pro_subscription_verified`, `isAgentActivated`). `validateAndActivateAgentCode()` always returns `false`. There is no remote verification or secure offline signed license validation.
3. **Android SDK & Google Play Target Requirements (`build.gradle.kts`):**
   - *Finding:* `compileSdk = 35` and `targetSdk = 35`. Per Google Play requirements effective August 2026, new apps and updates must target API 36+.
4. **MediaCodec Encoding Safety (`VideoProcessor.kt`, `ReelExporter.kt`):**
   - *Finding:* Video and reel export loops await end-of-stream signals without explicit timeouts, risking infinite blocking on low-end hardware under memory pressure.
5. **Automated CI Test Coverage (`.github/workflows/`):**
   - *Finding:* The GitHub Actions release workflow builds APK/AAB artifacts but does not invoke `./gradlew :app:testDebugUnitTest`.

---

## 3. Claude / Manus / Source Comparison Matrix

| Audit Dimension | Claude Report | Manus Report | Independent Source Verification | Status / Resolution |
|---|---|---|---|---|
| **Node.js 24 Migration** | Recommended Node 24 | Ignored Node 24 | Project is pure Android/Kotlin; Node 24 is irrelevant. | **OUTDATED** (Claude assumed web stack) |
| **Privacy & Cloud Consent** | Flagged missing consent checks in ViewModels | Flagged privacy breach in background replacement | Confirmed in `EditorViewModel.kt` & `VideoViewModel.kt` | **CONFIRMED** (P0 Critical) |
| **Subscription & Pro State** | Noted lack of billing integration | Emphasized zero-real-verification for Pro status | Confirmed in `BrandPrefs.kt` & `UsageQuotaManager.kt` | **CONFIRMED** (P0 Commercial) |
| **Target SDK 35 vs 36** | Not highlighted | Not highlighted | Confirmed `targetSdk = 35` in `app/build.gradle.kts` | **CONFIRMED** (P1 Release Blocker) |
| **CI Automated Tests** | Assumed tests passed | Noted CI lacks test invocation | Confirmed `.github/workflows/android-release.yml` lacks test steps | **CONFIRMED** (P1 Quality) |
| **MediaCodec Timeout** | Not mentioned | Flagged potential infinite loop in encoder | Confirmed lack of timeout guards in `VideoProcessor.kt` | **CONFIRMED** (P2 Stability) |

---

## 4. Verified Findings

- **CONFIRMED (P0):** Background replacement triggers cloud AI without checking offline/privacy preference.
- **CONFIRMED (P0):** Pro subscription state is entirely local and bypassable; agent activation returns false.
- **CONFIRMED (P1):** `targetSdk` is 35 (Google Play mandates 36+).
- **CONFIRMED (P1):** GitHub Actions workflow skips unit and Robolectric tests.
- **STATIC RISK (P2):** MediaCodec loops lack defensive timeout mechanisms.

---

## 5. Critical Risks

1. **Privacy Violation & Uncapped Cloud Costs:** Uncontrolled cloud AI calls breach user trust and generate unexpected Firebase billing.
2. **Commercial Bypass:** Local SharedPreferences Pro status allows users to unlock locked features without payment.
3. **Google Play Rejection:** Target SDK 35 will cause automatic rejection upon submission.

---

## 6. AFRINOVA Master Remediation Plan

The remediation follows a strict **Offline-First, Privacy-First** philosophy:
- **Phase 1:** Lock down cloud consent and enforce strict offline fallbacks.
- **Phase 2:** Implement secure local/offline licensing or server entitlement validation.
- **Phase 3:** Upgrade SDK targets and integrate automated tests into CI.
- **Phase 4:** Harden media processing and perform mid-range device testing.

---

## 7. Prioritized Batch Execution Plan

### Batch 1: Privacy & Cloud Cost Protection (P0)
- **Files:** `EditorViewModel.kt`, `VideoViewModel.kt`, `AiImageStudioService.kt`.
- **Action:** Inject `PrivacyModeStore` and `EngineSelector` checks before any cloud API dispatch. If offline mode or privacy mode is active, reject cloud execution or fallback to local filters.

### Batch 2: Subscription & Offline Licensing (P0/P1)
- **Files:** `BrandPrefs.kt`, `UsageQuotaManager.kt`.
- **Action:** Document local quota limitations honestly; implement an offline ECDSA public-key signed license verification stub for secure activation.

### Batch 3: Build, SDK & CI Automation (P1)
- **Files:** `app/build.gradle.kts`, `.github/workflows/android-release.yml`.
- **Action:** Upgrade `compileSdk` and `targetSdk` to 36; add `./gradlew :app:testDebugUnitTest` to GitHub Actions.

### Batch 4: Runtime Stability & MediaCodec Hardening (P2)
- **Files:** `VideoProcessor.kt`, `ReelExporter.kt`.
- **Action:** Add robust timeout guards and exception handling to media encoding loops.

---

## 8. Acceptance Criteria & Test Matrix
- **Privacy Test:** Verify that enabling offline mode blocks all network traffic during background replacement.
- **Unit Tests:** 100% pass rate on all 69 Robolectric and unit tests, executed successfully within CI.
- **SDK Compliance:** Successful compilation with API 36.

---

## 9. External Services and Cost Dependencies
- **Firebase AI Logic / Gemini:** Requires internet connectivity and valid Firebase project setup.
- **Google Sign-In / Credential Manager:** Requires SHA-1 fingerprint configuration in Firebase Console.
- **Payment Gateway (ZarinPal / Cafe Bazaar):** Requires Iranian legal entity and Enamad certification (post-launch milestone).

---

## 10. Release Readiness Checklist
- [ ] Privacy consent enforced in all ViewModels
- [ ] Target SDK upgraded to 36
- [ ] CI workflow executes unit & Robolectric tests
- [ ] MediaCodec timeout guards implemented
- [ ] Production upload keystore configured in secure CI secrets

---

## 11. Remaining Unknowns
- Actual network latency and API error behavior of Gemini endpoints under Iranian ISP networks without VPN.
- Real-world battery and thermal impact of 1080p video encoding on 2GB RAM devices.

---

## 12. Recommended First Implementation Batch
**Batch 1 (Privacy & Cloud Cost Protection)** is the mandatory starting point. It immediately closes the privacy leak and prevents unbudgeted cloud API invocations, aligning the code perfectly with Afrinova's core privacy promise.
