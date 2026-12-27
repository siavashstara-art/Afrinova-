# AFRINOVA | Offline vs. Online Engine Architectural Audit

**Repository:** `https://github.com/siavashstara-art/Afrinova-Mission`  
**Audit Date:** 2026-12-27  
**Scope:** Deep inspection of computational engines, mathematical transforms, data flow, and network dependencies.  

---

## 1. Engine Architecture Overview

AFRINOVA enforces a strict **Zero-Downtime Hybrid Architecture** governed by `EngineSelector.kt` and `FeatureRegistry.kt`. Features are divided into three operational categories:
1. **`OFFLINE_ONLY`**: Zero network calls. Pure on-device computation using Android Canvas, Bitmaps, AudioTrack/AudioRecord, MediaCodec, and local SharedPreferences.
2. **`HYBRID`**: Tries cloud AI when online and consented; gracefully falls back to local procedural engines when offline.
3. **`ONLINE_ONLY`**: Cloud generative synthesis and authentication (Firebase AI Logic / Google Sign-In).

```
                      ┌───────────────────────────────────────┐
                      │            User Action (UI)           │
                      └──────────────────┬────────────────────┘
                                         │
                                         ▼
                             ┌───────────────────────┐
                             │    EngineSelector     │
                             │ (Checks Consent & Net)│
                             └───────────┬───────────┘
                                         │
                 ┌───────────────────────┴───────────────────────┐
                 ▼                                               ▼
     ┌────────────────────────┐                     ┌────────────────────────┐
     │  LOCAL OFFLINE ENGINE  │                     │   CLOUD ONLINE ENGINE  │
     │  - Canvas / Mesh Warp  │                     │   - Firebase AI Logic  │
     │  - Fast Box-Blur / Pix │                     │   - Gemini Multimodal  │
     │  - Story / Reel Render │                     │   - Google Auth        │
     │  - Audio Mixer / FX    │                     └────────────────────────┘
     └────────────────────────┘
```

---

## 2. In-Depth Offline Engine Inspection

### 2.1. Image Processing & Masking (`ImageProcessor.kt`, `MaskProcessor.kt`)
- **Computational Mechanism:** Software bitmap manipulation and direct pixel buffer manipulations.
- **Privacy Covers:**
  - *Pixelate:* Computes uniform block downsampling and nearest-neighbor upscaling over the bounding mask (`stride = blockSize`).
  - *Blur:* Fast separable two-pass horizontal/vertical box blur running in native JVM memory without external JNI dependencies.
  - *Rose Sticker & Solid Color:* Canvas overlay composited using PorterDuff mode `SRC_OVER`.
- **Mesh Reshape (Liquify):** Touch coordinate displacement array mapped onto interactive grid vertices via `drawBitmapMesh()`.
- **Network Dependency:** **NONE (0%)**. Operates completely offline in airplane mode.

### 2.2. Audio Mixing & Voice FX (`AudioMixerEngine.kt`)
- **Audio Processing:** Linear PCM 16-bit 44.1kHz stereo multi-track audio mixer.
- **Voice Timbre Modulation:** Pitch and formant shift DSP algorithms (Robotic, Chipmunk, Low Pitch, Mute).
- **Auto-Ducking:** Analyzes microphone energy envelopes to dynamically attenuate background music tracks by -14dB during voiceover narration.
- **Network Dependency:** **NONE (0%)**. Tested and verified by 8 passing unit tests in `AudioMixerEngineTest.kt`.

### 2.3. Story & Poster Renderer (`StoryRenderer.kt`, `MediaExporter.kt`)
- **Resolution:** 1080x1920 (9:16 vertical standard) and 1:1 square poster export.
- **Compositing:** Multi-layer rendering pipeline drawing background blur fill, product photography, golden decorative frames, sales badges, store contact typography, and anti-copy watermarks.
- **Anti-Copy Repeating Watermark:** Procedural repeating diagonal text drawn with rotation matrix across the entire canvas at 45 degrees.
- **Network Dependency:** **NONE (0%)**. Operates completely in-memory and outputs to Android `MediaStore`.

### 2.4. Video Privacy Studio (`VideoProcessor.kt`)
- **Frame Extraction & Encoding:** Decodes video keyframes, applies selected face privacy masks, adjusts audio tracks, and re-encodes to MP4 container.
- **Lite Mode:** Downscales processing buffer for older devices with constrained RAM.
- **Network Dependency:** **NONE (0%)**. Entire processing loop is local.

### 2.5. Local Persistence & State (`BrandPrefs.kt`, `UsageQuotaManager.kt`)
- **Storefront Profile Persistence:** Android `SharedPreferences` storing store name, address, reception hours, emails, and social links.
- **Quota Management:** Thread-safe in-memory `MutableStateFlow` tracking usage count per feature, enforcing free tier vs paywall states.
- **Network Dependency:** **NONE (0%)**.

---

## 3. Online AI Engine Inspection

### 3.1. Firebase AI Logic (`Firebase.ai`, `AfarineshGenerativeService.kt`)
- **Endpoints:** Google Gemini Flash (`gemini-2.0-flash` / server-side provisioned via Firebase AI Logic).
- **Ad Director Scriptwriting:** Sends JSON prompt with product attributes; receives structured Persian headline, voiceover script, and hashtag recommendations.
- **Error Handling:** Wrapped in `try/catch` with explicit timeouts. If network fails, `EngineSelector` falls back to `OfflineAdDirector` rule-based templates.
- **Actual Dependency:** **100% Online** for generative text and photo montage. Requires active network and valid `google-services.json`.

### 3.2. Authentication (`AuthHelper.kt`)
- **Google Sign-In:** Jetpack `CredentialManager` with `GetSignInWithGoogleOption`.
- **Iran Phone Authentication:** Firebase Phone Auth `PhoneAuthProvider.verifyPhoneNumber` targeting `+98` mobile numbers.
- **Actual Dependency:** **100% Online**. Disabled gracefully in offline mode.

---

## 4. Architectural Summary

| Engine / Component | Offline Capability | Online Capability | Fallback Quality |
|---|---|---|---|
| Image Privacy Editor | **100% Local** | Optional Cloud AI BG | High (Seamless) |
| Story Maker (9:16) | **100% Local** | Direct Share Intent | Production Ready |
| Video Studio & Voice FX | **100% Local** | None needed | Production Ready |
| Ad Director | Rule-based templates | Cloud AI Generative | Transparent Notice |
| Fashion Avatar | Multi-layer catalog | Cloud Try-on | High (Catalog Mode) |
| Bridal Atelier | Digital Contract | Cloud Dual Montage | Instant Local Booking |
