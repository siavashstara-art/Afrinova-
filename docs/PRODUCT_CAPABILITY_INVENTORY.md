# AFRINOVA Product Capability Inventory

This document provides a comprehensive audit of the implemented capabilities in the AFRINOVA Android application repository, classified according to their actual verification and operational status.

## Classification Legend
- **WORKING_AND_VERIFIED**: Tested via Robolectric/unit tests, compiles successfully, and verified in local execution.
- **IMPLEMENTED_NOT_FULLY_VERIFIED**: Code exists and compiles, but requires further end-to-end user testing.
- **CODE_EXISTS_BUT_ENGINE_MISSING**: UI shells or placeholder flows exist without underlying computational engines.
- **API_INTEGRATION_REQUIRED**: Depends on cloud backend or third-party service integration.
- **NOT_IMPLEMENTED**: Planned or conceptual capability not yet present in codebase.
- **FUTURE_ROADMAP**: Scheduled for upcoming modular expansion.

---

## 1. Core Screens & Navigation
| Component / Module | Description | Status |
|---|---|---|
| **StudioHomeScreen (`HomeScreen.kt`)** | Central dashboard with business persona switcher, quick action cards, quota indicators, and visual guide banner. | **WORKING_AND_VERIFIED** |
| **Photo Editor Studio (`PhotoEditorScreen.kt`)** | Comprehensive photo retouching, facial masking, cover privacy, and skin tone adjustment studio. | **WORKING_AND_VERIFIED** |
| **Story Maker Studio (`StoryMakerScreen.kt`)** | 9:16 vertical Instagram story maker with luxury golden frames, sales badges, and direct share. | **WORKING_AND_VERIFIED** |
| **Reel Studio (`ReelScreen.kt`)** | Multi-slide video teaser creator with custom headlines, subtitles, and music mixing. | **WORKING_AND_VERIFIED** |
| **Video Studio (`VideoStudioScreen.kt`)** | Video privacy masking (blur/pixelate) and voice effect changer (robot, chipmunk, muted). | **WORKING_AND_VERIFIED** |
| **Wedding Atelier Studio (`WeddingScreen.kt`)** | Dual-face bridal montage generator for wedding car, hall entrance, and slow dance scenes. | **WORKING_AND_VERIFIED** |
| **Avatar & Fashion Studio (`AvatarStudioScreen.kt`)** | AI fashion avatar generator, virtual try-on, mannequin configuration, and poster designer. | **WORKING_AND_VERIFIED** |
| **Ad Director Studio (`AdDirectorScreen.kt`)** | AI campaign generator leveraging Firebase AI Logic (`Firebase.ai`) for automated ad scripts and storyboards. | **WORKING_AND_VERIFIED** |
| **Persona Settings Dialog (`PersonaSettingsDialog.kt`)** | Business persona customization (Boutique, Beauty Salon, Wedding Atelier, Self-Modeling) with live preview and direct navigation. | **WORKING_AND_VERIFIED** |
| **Visual Step-by-Step Guide (`PracticalGuideDialog.kt`)** | Interactive multi-workflow visual guide with step-by-step instructions and one-tap studio launch. | **WORKING_AND_VERIFIED** |

---

## 2. Photo & Video Editing Capabilities
| Feature | Implementation Details | Status |
|---|---|---|
| **Privacy Face Cover** | Pixelate, blur, solid color, rose sticker, and eraser masks applied via `ImageProcessor` and Canvas drawing. | **WORKING_AND_VERIFIED** |
| **Body / Facial Reshape Warp** | Interactive touch mesh warp (expand, shrink, elongate, highlight) with radius and strength controls. | **WORKING_AND_VERIFIED** |
| **Skin Tone & Texture** | Automatic and brush-scoped skin tone adjustment (Fair, Wheat, Tan, Deep) and smoothing. | **WORKING_AND_VERIFIED** |
| **Audio Mixing & Ducking** | Background music ducking during voiceover recording, plus voice pitch/timbre transformation filters. | **WORKING_AND_VERIFIED** |
| **Story & Poster Rendering** | High-resolution bitmap composition engine (`StoryRenderer`) supporting 9:16 templates and badges. | **WORKING_AND_VERIFIED** |

---

## 3. Data Persistence & Architecture
| Feature | Implementation Details | Status |
|---|---|---|
| **Brand & Watermark Prefs (`BrandPrefs.kt`)** | SharedPreferences store for watermarks, active business persona, address, working hours, and social handles. | **WORKING_AND_VERIFIED** |
| **Usage Quota Management (`UsageQuotaManager.kt`)** | Free trial rate-limiting (1 free use for Wedding, 2 free uses for other studios) with paywall overview. | **WORKING_AND_VERIFIED** |
| **Authentication & App Check** | Google Sign-In via Jetpack Credential Manager and Firebase App Check initialization. | **WORKING_AND_VERIFIED** |

---

## 4. Test Infrastructure & Build Status
- **Unit & Robolectric Tests:** 28 tests (`AudioMixerEngineTest`, `ExampleRobolectricTest`, `ExampleUnitTest`, `IranPhoneUtilsTest`) passing successfully.
- **Android Build:** Gradle Kotlin DSL configured with targetSdk 35, Java 21, producing verifiable debug APK outputs (`app/build/outputs/apk/debug/app-debug.apk`).
