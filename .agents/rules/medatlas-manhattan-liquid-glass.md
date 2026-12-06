---
trigger: always_on
description: MedAtlas OS v14+ Manhattan Medical City, Liquid Glass / Meta Horizon OS, USMLE Organ-System Track, Dismissible Resume Island, Clean APKG Indexing, Serious Exam Briefing, and Gamified Retention invariants.
---

# MedAtlas OS v14 — Architectural & UX Guardrails

1. **Manhattan Medical City Metaphor:**
   - The Home Atlas uses an interactive Liquid Glass Manhattan Skyline where each Subject (INI-CET 19-Subject City) or Organ System (USMLE Organ-System City) is a glowing skyscraper whose height reflects question count and lit window floors reflect mastery %.
   - Selecting a skyscraper opens its interactive Building Floor Directory (each floor = a chapter/module) with smooth spring zoom-in transitions.
2. **Dedicated USMLE Organ-System Support:**
   - USMLE Step 1 / Step 2 CK imports MUST NOT be forced into the 19-subject INI-CET taxonomy. Always preserve the 14 USMLE Organ Systems (`usmle_*`) in `CurriculumCatalog.kt`, `StreamingHtmlParser.kt`, and `ImportFilesDialog`.
3. **Dismissible Resume Island:**
   - Any floating bottom "Now Studying / Resume" bar MUST expose an explicit close/dismiss (`X`) button so it never permanently obscures content.
4. **Clean APKG Flashcard Indexing:**
   - Anki `.apkg` deck paths MUST normalize `\u001f` → `::` and strip raw APKG/AnKing code artifacts (`#AK_`, numeric prefixes, `[sound:...]`, raw HTML/CSS) both at import time and display time.
5. **Serious Exam Briefing & Snappy Module Transitions:**
   - Entering a study module shows a crisp Pre-Launch Mission Briefing Lobby (Mode, Q count, Est. time, Launch CTA) with fast spring-zoom transitions rather than abruptly dumping raw questions.
6. **Full-Readability Media & Notes Studio:**
   - Video lecture workspaces MUST offer a Full Notes Focus mode (collapsing video to a mini playback bar) plus a live Media3 scrubber so notes are never cramped or cut off.
7. **Offline-First Retention Engine + Optional Firebase REST Bridge:**
   - Streak, Combo XP, Rank, and Daily Quests MUST persist 100% locally first; Firebase Auth sync is optional via runtime Web API Key REST bridge (never add compile-time `google-services` plugin without `google-services.json`).
8. **Zero-Lag Pure-Vector Rendering & High-Contrast Surfaces (No Obscuring Blur / No Heavy 3D Bitmaps):**
   - **Ban Full-Screen GPU Blur (`Haze`) & Obscuring Glass Scrims:** Never apply `dev.chrisbanes.haze` or translucent frosted overlays that blur or obscure readable medical content. Use razor-sharp solid obsidian/light surfaces (`#0B0D14` canvas, `#141824` card, `1dp` crisp hairline borders) for instant readability and 120fps scroll performance.
   - **Ban 60Hz Root `CompositionLocal` Sensor Recomposition:** Never feed high-frequency `SensorManager` tilt values into a root `CompositionLocal`.
   - **Distinct Per-Specialty Pure Vector Graphics:** Never reuse a single raster image across subject towers/cards. Render crisp, bespoke `Canvas`/Compose vector architectural silhouettes & icons unique to every medical specialty so each building is visually distinct and decodes in 0ms.
   - **Live Multi-Agent NVIDIA NIM JARVIS Integration:** Maintain the 3-key NVIDIA NIM API pool in Settings with automatic key rotation & model fallback (`Sentinel Monitor`, `Clinical Attending`, `Live UI Remodeler`, `Auto-Populator`) driving real-time layout adaptation, study prescriptions, and in-context MCQ tutoring.
   - **Strict Swiss Spatial Alignment Grid:** Snap all outer margins, gutters, and catalogue card paddings strictly to `14dp`–`16dp` (mobile) / `20dp`–`24dp` (tablet), enforce uniform card heights in Bento/catalogue rows, and maintain consistent vertical rhythm.

