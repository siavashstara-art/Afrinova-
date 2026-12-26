# AFRINOVA Feature Preservation Policy

This document establishes the mandatory non-negotiable policy for preserving existing features, data models, and user workflows during all future development and modular extensions of AFRINOVA.

---

## 1. Core Principles
1. **Zero Regression Guarantee:** No existing feature, screen, workflow, or studio (Photo, Story, Reel, Video, Wedding, Avatar, Ad Director) may be modified, removed, replaced, disabled, or rewritten in a breaking manner.
2. **Backward Compatibility:** All existing SharedPreferences keys, cached data structures, and user preferences (`pixelpoosh_brand_prefs`, watermarks, business personas, usage quotas) must be strictly preserved across updates.
3. **Test Integrity:** Existing Robolectric and unit tests (`ExampleRobolectricTest`, `AudioMixerEngineTest`, etc.) must remain passing and green at all times.
4. **Navigation Stability:** The core navigation architecture and `StudioTab` routing must remain fully functional. Future modules must integrate as additive extensions or separate navigation nodes without disrupting current user paths.
5. **No Fictional Implementations:** Features must never be mocked with dead-end UI elements or fake success messages. Any future module integrated into production code must have a fully implemented engine or remain clearly demarcated as a roadmap concept.
