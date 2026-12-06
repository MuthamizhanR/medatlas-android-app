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
8. **Photorealistic 3D Rendering & Real Optical Glass Physics (Zero 2D Cartoon Policy):**
   - **Zero 2D Cartoon Vector Art or Glossy Plastic Finishes:** Never use hand-drawn 2D `Canvas` rectangles, flat cartoon clipart, or high-opacity white "glossy sticker" gradients for hero visuals, buildings, mascots, or focus timers.
   - **Bundled Cinema-Grade 3D Renders (`res/drawable-nodpi/render_*_3d.webp`):** Every primary page, subpage hero, mascot (**Dr. Atlas**), Manhattan/USMLE skyline, diagnostic chamber, neural memory prism, cinema theater, S-Pen folio, vault monolith, and Focus Forest terrarium MUST use real 3D rendered imagery.
   - **Real GPU Frosted / Liquid Glass Physics (`SpatialLiquidGlass3D.kt`):** Use live GPU backdrop blur (`dev.chrisbanes.haze:haze` + Android 12+ `RenderEffect`) with subtle `0.75dp` hairline frosted rims and live hardware Gyroscope (`SensorManager.TYPE_ROTATION_VECTOR`) + touch spring 3D tilt (`rotationX`, `rotationY`, depth parallax).
   - **Strict Swiss Spatial Alignment Grid:** Snap all outer margins, gutters, and catalogue card paddings strictly to `16dp` (mobile) / `20dp`–`24dp` (tablet), enforce uniform card heights in Bento/catalogue rows, and maintain consistent vertical rhythm so elements never appear "shouldered" or misaligned.

