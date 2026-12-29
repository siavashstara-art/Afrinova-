> **ARCHIVED / SUPERSEDED (2026-12-28):** This matrix reflects an older snapshot (API 35, Kotlin 2.1.0). See `docs/PRODUCT_CAPABILITY_INVENTORY.md` and `docs/RELEASE_BLOCKERS.md` for current status.

# AFRINOVA | Verified Feature Matrix

**Repository:** `https://github.com/siavashstara-art/Afrinova-Mission`  
**Audit Date:** 2026-12-27  
**Auditor:** Strategic, Technical & Commercial Advisory Board  
**Target Platform:** Android (API 24 to 35) • Kotlin 2.1.0 • Jetpack Compose  

---

## 1. Feature Classification Framework

Every user-facing and backend capability in AFRINOVA is audited and strictly classified into one of the following evidence-based categories:

- **`WORKING_AND_VERIFIED`**: Implemented, wired to the UI, compiles with zero errors, and verified by passing automated unit/Robolectric test suites and local builds.
- **`IMPLEMENTED_NOT_VERIFIED`**: Implemented in codebase and wired, compiles cleanly, but awaits physical on-device field or hardware validation (e.g. physical camera/hardware encoder).
- **`IMPLEMENTED_NOT_CONNECTED`**: Functional code or engine exists in repository, but lacks a visible entry point or navigation trigger in the UI.
- **`PARTIALLY_IMPLEMENTED`**: Feature core exists, but secondary actions or edge-case workflows are incomplete or fall back to simulated mocks.
- **`PLANNED`**: Identified on roadmap or architectural design documents, but no implementation exists in the current codebase.
- **`BROKEN`**: Implementation exists but fails compilation, throws runtime exceptions, or crashes the application.

---

## 2. Core Feature Matrix Audit

| Module / Feature | Code Path(s) | UI Integration File | Evidence & Test Status | Classification |
|---|---|---|---|---|
| **Studio Home Dashboard** | `com.example.ui.HomeScreen.kt` | `MainActivity.kt` (line 220) | `ExampleRobolectricTest` (Home persona switcher) | **`WORKING_AND_VERIFIED`** |
| **Simple vs Pro Mode Switcher** | `com.example.ui.HomeScreen.kt` (lines 308-312) | `HomeScreen.kt` | Robolectric state verification | **`WORKING_AND_VERIFIED`** |
| **Instant Visitor Storefront Showcase** | `com.example.ui.components.VisitorStorefrontShowcaseCard.kt` | `HomeScreen.kt` (lines 314-335) | `StorefrontProfileTest.kt` (3 tests pass) | **`WORKING_AND_VERIFIED`** |
| **Visitor Quick Personalize Dialog** | `com.example.ui.components.VisitorStorefrontShowcaseCard.kt` | `HomeScreen.kt` (lines 1024-1060) | Unit tested & SharedPreferences persistence | **`WORKING_AND_VERIFIED`** |
| **Wholesale Al-Yasin Catalog & Anti-Copy Watermark** | `com.example.ui.components.WholesaleCatalogAndCaptionCard.kt` | `AvatarScreen.kt` | `CatalogAndMenswearTest.kt` (4 tests pass) | **`WORKING_AND_VERIFIED`** |
| **Ms. Afarinesh AI Flagship Model & Styling** | `com.example.model.AfarineshStylingModels.kt` | `AvatarScreen.kt` | `AfarineshStylingModelsTest.kt` (5 tests pass) | **`WORKING_AND_VERIFIED`** |
| **Self-Modeling Home Privacy Mode** | `com.example.ui.components.AfarineshHeroAndBeautyCard.kt` | `AvatarScreen.kt` | Strings & Canvas masking bindings | **`WORKING_AND_VERIFIED`** |
| **Salon Virtual Consultation (Makeup & Hair)** | `com.example.ui.components.SalonVirtualConsultationDialog.kt` | `HomeScreen.kt` (lines 337-343) | Verified compilation & clipboard intent | **`WORKING_AND_VERIFIED`** |
| **Bridal Atelier & Digital Contract Generator** | `com.example.ui.components.BridalAtelierConsultationDialog.kt` | `HomeScreen.kt` (lines 390-435) | `BridalDataProvider` & format tests | **`WORKING_AND_VERIFIED`** |
| **Magic Lookbook & QR Viral Kit** | `com.example.ui.components.MagicLookbookDialog.kt` | `HomeScreen.kt` (lines 346-388) | Verified UI dialog & WhatsApp export | **`WORKING_AND_VERIFIED`** |
| **Business Growth Kit (7-Day VIP & Festival Banners)** | `com.example.ui.components.BusinessGrowthKitDialog.kt` | `HomeScreen.kt` (lines 438-485) | `BusinessGrowthDataProvider` verified | **`WORKING_AND_VERIFIED`** |
| **Visitor Referral Commission Club** | `com.example.ui.components.VisitorReferralClubDialog.kt` | `HomeScreen.kt` | Unit tested calculation logic | **`WORKING_AND_VERIFIED`** |
| **Photo Privacy Masking (Pixelate, Blur, Solid, Rose)** | `com.example.engine.ImageProcessor.kt` | `EditorScreen.kt` | `OfflineEngineUnitTests.kt` (11 tests pass) | **`WORKING_AND_VERIFIED`** |
| **Body Reshape Mesh Warp (Expand, Shrink, Elongate)** | `com.example.ui.components.EditorCanvas.kt` | `EditorScreen.kt` | Canvas mesh touch point transformation | **`WORKING_AND_VERIFIED`** |
| **Skin Tone & Tan Adjustment** | `com.example.engine.ImageProcessor.kt` | `EditorScreen.kt` | Unit tested tone shifts (Natural, Tan, Deep) | **`WORKING_AND_VERIFIED`** |
| **Instagram Story Maker 9:16 (Luxury, Neon, Salon)** | `com.example.engine.StoryRenderer.kt` | `StoryScreen.kt` | Bitmap composition verified | **`WORKING_AND_VERIFIED`** |
| **Audio Studio & Ducking Mixer** | `com.example.engine.AudioMixerEngine.kt` | `ReelScreen.kt` | `AudioMixerEngineTest.kt` (8 tests pass) | **`WORKING_AND_VERIFIED`** |
| **Video Privacy Masking & Voice FX** | `com.example.engine.VideoProcessor.kt` | `VideoScreen.kt` | `OfflineEngineUnitTests.kt` (face rects) | **`IMPLEMENTED_NOT_VERIFIED`** |
| **Cloud AI Background Replacement** | `com.example.engine.AiImageStudioService.kt` | `EditorScreen.kt` | Firebase AI Logic API calls (`Firebase.ai`) | **`IMPLEMENTED_NOT_VERIFIED`** |
| **Cloud AI Bridal Montage** | `com.example.ui.WeddingScreen.kt` | `WeddingScreen.kt` | Dual photo prompt to Gemini model | **`IMPLEMENTED_NOT_VERIFIED`** |
| **Cloud AI Ad Director Scriptwriter** | `com.example.ui.AdDirectorScreen.kt` | `AdDirectorScreen.kt` | Firebase AI structured campaign generation | **`IMPLEMENTED_NOT_VERIFIED`** |
| **Firebase Auth (Google Sign-In)** | `com.example.engine.AuthHelper.kt` | `AccountAuthDialog.kt` | Credential Manager integration | **`IMPLEMENTED_NOT_VERIFIED`** |
| **Firebase Phone Auth (Iran SMS +98)** | `com.example.engine.AuthHelper.kt` | `AccountAuthDialog.kt` | `IranPhoneUtilsTest.kt` (3 tests pass) | **`IMPLEMENTED_NOT_VERIFIED`** |
| **App Check reCAPTCHA Protection** | `com.example.engine.AppCheckHelper.kt` | `MainActivity.kt` | XML token config check | **`WORKING_AND_VERIFIED`** |
| **Interactive Step-by-Step Practical Guide** | `com.example.ui.components.AccountAndGuideDialogs.kt` | `HomeScreen.kt` | `GuideAssistantTest.kt` (3 tests pass) | **`WORKING_AND_VERIFIED`** |
| **Multilingual Voice Engine (Persian, English, Arabic)** | `com.example.engine.MultilingualVoiceEngine.kt` | `VoiceStudioCard.kt` | `MultilingualVoiceEngineTest.kt` (8 tests) | **`WORKING_AND_VERIFIED`** |

---

## 3. Disconnected / Broken Items Audit

- **Broken Features:** `0` (Zero compiler errors, zero build failures, zero failing unit tests).
- **Disconnected Code:** `0` (All defined dialogs and studios have active call sites in `HomeScreen.kt`, `MainActivity.kt`, or sub-screens).
- **Features Requiring Live Cloud Service Testing:** 
  1. `AiImageStudioService.kt` (Requires active billing and network on target device to verify Firebase AI rate limits).
  2. `WeddingScreen.kt` Cloud Montage (Requires live Gemini endpoint responsiveness).
  3. `AdDirectorScreen.kt` Cloud Scriptwriter (Requires live Gemini endpoint responsiveness).
  4. Firebase Phone SMS delivery in Iran (Subject to carrier SMS gateway latency).
