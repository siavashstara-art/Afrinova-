# AFRINOVA Shared Engine Architecture

This document outlines the architectural principles governing shared engines and core utilities in AFRINOVA to support both current capabilities and future modular expansions (Modules A, B, and C).

---

## 1. Architectural Philosophy
AFRINOVA follows a strict **MVVM (Model-View-ViewModel)** and **Repository** pattern in Kotlin with Jetpack Compose. Core computational engines are designed as stateless utility objects or scoped service singletons to ensure high performance, testability, and zero duplication across studios.

---

## 2. Core Shared Engines
| Engine / Manager | Execution Layer | Responsibility | Reusability in Future Modules |
|---|---|---|---|
| **`BrandPrefs` (`BrandPrefs.kt`)** | 100% Local (SharedPreferences) | Manages business identity, custom watermarks, address, working hours, and social media handles. | Used across all marketing and clinic collateral in Module C and future medical exports. |
| **`StoryRenderer` (`StoryRenderer.kt`)** | 100% Local (Canvas / Bitmaps) | High-performance bitmap composition engine for 9:16 vertical stories, frames, and badges. | Reused for publishing promotional posters and clinic announcements in Module C. |
| **`ImageProcessor` (`ImageProcessor.kt`)** | 100% Local (Pixel manipulation) | Pixel-level manipulation engine for privacy blurring, masking, skin tone filtering, and warp mesh. | Reused for anatomical region selection masking and skin touch-up in Modules A and B. |
| **`AudioMixerEngine` (`AudioMixerEngine.kt`)** | 100% Local (PCM 16-bit DSP) | Multi-track audio mixing, background music ducking, and voice timbre modulation. | Reused for clinic promotional video ads and salon reels in Module C. |
| **`UsageQuotaManager` (`UsageQuotaManager.kt`)** | 100% Local (StateFlow / Prefs) | Tiered rate-limiting and quota counters for free vs. professional features (no external billing SDK). | Reused for gating advanced medical simulation and premium salon templates. |

---

## 3. Data Flow & Isolation Rules
1. **Unidirectional Data Flow:** UI components observe Immutable UI States via `StateFlow` and delegate actions to ViewModels.
2. **Stateless Processing:** Image and video processing operations execute on background dispatchers using coroutines (`Dispatchers.IO`).
3. **Module Isolation:** Future modules (Medical Aesthetics, Beauty Camera, Marketing Studio) will consume shared engines through public service interfaces without altering existing domain models or database schemas.
