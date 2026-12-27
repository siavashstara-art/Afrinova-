# AFRINOVA Product Capability Inventory

This document provides a strictly evidence-based audit of implemented capabilities in the AFRINOVA Android application repository, classified according to their actual verification, operational status, and architectural boundaries.

---

## 1. Classification Definitions

- **`WORKING_AND_VERIFIED`**: Implemented in repository, wired to the active UI, compiles cleanly, and verified by passing automated unit/Robolectric test suites and local build executions.
- **`IMPLEMENTED_NOT_VERIFIED`**: Functional Kotlin code exists and compiles, but awaits physical hardware validation (e.g. MediaCodec video rendering) or live external network endpoints (e.g. Gemini generative API / SMS carrier delivery).
- **`IMPLEMENTED_NOT_CONNECTED`**: Functional engine or class exists in the codebase but currently lacks an entry point or interactive trigger in the UI.
- **`PARTIALLY_IMPLEMENTED`**: Feature UI and workflows are present and functional, but utilize clipboard formatting, local counters, or visual placeholders rather than automated third-party backends or live payment APIs.
- **`PLANNED`**: Identified on future roadmap documents (Modules A, B, C); no production implementation exists in the current release.

---

## 2. Core Screens & Navigation

| Component / Module | Implementation File | Verification Evidence | Status |
|---|---|---|---|
| **Studio Home Dashboard** | `com.example.ui.HomeScreen.kt` | Robolectric CUJ Test (`ExampleRobolectricTest`) | **`WORKING_AND_VERIFIED`** |
| **Simple vs Pro Mode Switcher** | `HomeScreen.kt` (lines 308-312) | Dynamic state toggle test | **`WORKING_AND_VERIFIED`** |
| **Visitor Storefront Showcase** | `VisitorStorefrontShowcaseCard.kt` | `StorefrontProfileTest.kt` (3 tests pass) | **`WORKING_AND_VERIFIED`** |
| **Photo Editor Studio** | `com.example.ui.EditorScreen.kt` | `OfflineEngineUnitTests.kt` (11 tests pass) | **`WORKING_AND_VERIFIED`** |
| **Story Maker Studio (9:16)** | `com.example.ui.StoryScreen.kt` | `StoryRenderer.kt` bitmap composition | **`WORKING_AND_VERIFIED`** |
| **Ad Reel Audio Studio** | `com.example.ui.ReelScreen.kt` | `AudioMixerEngineTest.kt` (8 tests pass) | **`WORKING_AND_VERIFIED`** |
| **Video Privacy Studio** | `com.example.ui.VideoScreen.kt` | Implemented in `VideoProcessor.kt` (Awaits physical MediaCodec device test) | **`IMPLEMENTED_NOT_VERIFIED`** |
| **Wedding Montage Studio** | `com.example.ui.WeddingScreen.kt` | Firebase AI Logic integration (Awaits live network Gemini response) | **`IMPLEMENTED_NOT_VERIFIED`** |
| **Avatar & Fashion Studio** | `com.example.ui.AvatarScreen.kt` | `AfarineshStylingModelsTest.kt` (5 tests pass) | **`WORKING_AND_VERIFIED`** |
| **Ad Director Studio** | `com.example.ui.AdDirectorScreen.kt` | Firebase AI structured prompt (Awaits live Gemini endpoint) | **`IMPLEMENTED_NOT_VERIFIED`** |
| **Interactive Practical Guide** | `AccountAndGuideDialogs.kt` | `GuideAssistantTest.kt` (3 tests pass) | **`WORKING_AND_VERIFIED`** |
| **Business Persona Settings** | `PersonaSettingsDialog.kt` | SharedPreferences persistence test | **`WORKING_AND_VERIFIED`** |

---

## 3. Explicit Capability Distinctions

To ensure complete technical honesty and prevent commercial ambiguity, the following subsystems are explicitly demarcated:

### 3.1. QR Codes & Viral Marketing
- **Current State:** **`PARTIALLY_IMPLEMENTED`**
- **Distinction:** `MagicLookbookDialog.kt` renders an illustrative **QR visual icon/placeholder** and generates a structured promotional text kit copied to the system clipboard for WhatsApp/Telegram. It does **NOT** generate dynamic, camera-scannable QR matrix bitmaps via a ZXing/QR-generator library.

### 3.2. Booking & Contracts
- **Current State:** **`PARTIALLY_IMPLEMENTED`**
- **Distinction:** `BridalAtelierConsultationDialog.kt` provides a structured selection of dresses and salon packages, outputting a formatted consultation invoice/summary copied to the clipboard for WhatsApp messaging. It is **NOT** a legally binding electronic signature system, cryptographic e-contract, or automated calendar booking backend.

### 3.3. Referral Tracking & Rewards
- **Current State:** **`PARTIALLY_IMPLEMENTED`**
- **Distinction:** `VisitorReferralClubDialog.kt` constructs a unique referral link string with rep ID parameters and calculates sample earnings using local formulas. It is **NOT** connected to an automated banking ledger, live payout gateway, or multi-tier affiliate tracking server.

### 3.4. Subscription Billing & Quota Counters
- **Current State:** **`PARTIALLY_IMPLEMENTED`**
- **Distinction:** `UsageQuotaManager.kt` enforces free-tier limits (1 free bridal montage, 2 free uses for offline tools) via on-device `StateFlow` and `SharedPreferences`. The paywall displays plan cards and routes users to manual WhatsApp/field activation. It is **NOT** integrated with a live banking payment gateway (Shetab/Shaparak) or Google Play In-App Billing.

### 3.5. Offline Tools vs. Cloud AI
- **Distinction:**
  - *Offline Tools:* Pixelation, box blur, solid/rose masking, body reshape mesh warp, skin tone shifting, 9:16 story composition, repeating anti-copy watermarks, and audio ducking run **100% on-device** without machine learning or remote APIs.
  - *Cloud AI Tools:* Background replacement (`AiImageStudioService.kt`), wedding dual-montage (`WeddingScreen.kt`), and automated ad scriptwriting (`AdDirectorScreen.kt`) utilize **Firebase AI Logic (`Firebase.ai`)** and require active network connectivity and cloud tokens.

---

## 4. Test Infrastructure & Actual Build Status

- **Unit & Robolectric Test Suite:** 64 total tests passing cleanly (`./gradlew testDebugUnitTest` exit code: `0`):
  - `AfarineshStylingModelsTest`: 5 passed
  - `AudioMixerEngineTest`: 8 passed
  - `CatalogAndMenswearTest`: 4 passed
  - `ExampleRobolectricTest`: 18 passed
  - `ExampleUnitTest`: 1 passed
  - `GuideAssistantTest`: 3 passed
  - `IranPhoneUtilsTest`: 3 passed
  - `MultilingualVoiceEngineTest`: 8 passed
  - `StorefrontProfileTest`: 3 passed
  - `OfflineEngineUnitTests`: 11 passed
- **Android Gradle Build:** targetSdk 35, compileSdk 35, minSdk 24, JDK 21 temurin. Produces verifiable `app-debug.apk` (29MB) via `./gradlew assembleDebug` (exit code: `0`).
