---
name: MedAtlas OS
colors:
  surface: '#12121d'
  surface-dim: '#12121d'
  surface-bright: '#393844'
  surface-container-lowest: '#0d0d17'
  surface-container-low: '#1b1b25'
  surface-container: '#1f1f29'
  surface-container-high: '#292934'
  surface-container-highest: '#34343f'
  on-surface: '#e4e1f0'
  on-surface-variant: '#bacac5'
  inverse-surface: '#e4e1f0'
  inverse-on-surface: '#302f3b'
  outline: '#859490'
  outline-variant: '#3c4a46'
  surface-tint: '#3cddc7'
  primary: '#57f1db'
  on-primary: '#003731'
  primary-container: '#2dd4bf'
  on-primary-container: '#00574d'
  inverse-primary: '#006b5f'
  secondary: '#4ae183'
  on-secondary: '#003919'
  secondary-container: '#06bb63'
  on-secondary-container: '#00431f'
  tertiary: '#ffd651'
  on-tertiary: '#3c2f00'
  tertiary-container: '#e3ba23'
  on-tertiary-container: '#5e4b00'
  error: '#ffb4ab'
  on-error: '#690005'
  error-container: '#93000a'
  on-error-container: '#ffdad6'
  primary-fixed: '#62fae3'
  primary-fixed-dim: '#3cddc7'
  on-primary-fixed: '#00201c'
  on-primary-fixed-variant: '#005047'
  secondary-fixed: '#6bfe9c'
  secondary-fixed-dim: '#4ae183'
  on-secondary-fixed: '#00210c'
  on-secondary-fixed-variant: '#005228'
  tertiary-fixed: '#ffe085'
  tertiary-fixed-dim: '#ecc22c'
  on-tertiary-fixed: '#231b00'
  on-tertiary-fixed-variant: '#574500'
  background: '#12121d'
  on-background: '#e4e1f0'
  surface-variant: '#34343f'
typography:
  headline-xl:
    fontFamily: Newsreader
    fontSize: 3rem
    fontWeight: '400'
    lineHeight: 3.5rem
    letterSpacing: -0.015em
  headline-xl-mobile:
    fontFamily: Newsreader
    fontSize: 2rem
    fontWeight: '400'
    lineHeight: 2.5rem
    letterSpacing: -0.01em
  headline-lg:
    fontFamily: Newsreader
    fontSize: 2.25rem
    fontWeight: '400'
    lineHeight: 2.75rem
    letterSpacing: -0.01em
  headline-lg-mobile:
    fontFamily: Newsreader
    fontSize: 1.625rem
    fontWeight: '400'
    lineHeight: 2rem
    letterSpacing: -0.005em
  headline-md:
    fontFamily: Newsreader
    fontSize: 1.5rem
    fontWeight: '500'
    lineHeight: 2rem
  headline-sm:
    fontFamily: Newsreader
    fontSize: 1.25rem
    fontWeight: '500'
    lineHeight: 1.75rem
  body-lg:
    fontFamily: Roboto Flex
    fontSize: 1.125rem
    fontWeight: '400'
    lineHeight: 1.75rem
  body-md:
    fontFamily: Roboto Flex
    fontSize: 1rem
    fontWeight: '400'
    lineHeight: 1.5rem
  body-sm:
    fontFamily: Roboto Flex
    fontSize: 0.875rem
    fontWeight: '400'
    lineHeight: 1.25rem
  label-md:
    fontFamily: JetBrains Mono
    fontSize: 0.8125rem
    fontWeight: '500'
    lineHeight: 1rem
    letterSpacing: 0.08em
  label-sm:
    fontFamily: JetBrains Mono
    fontSize: 0.6875rem
    fontWeight: '600'
    lineHeight: 0.875rem
    letterSpacing: 0.12em
  label-xs:
    fontFamily: JetBrains Mono
    fontSize: 0.5625rem
    fontWeight: '700'
    lineHeight: 0.75rem
    letterSpacing: 0.15em
rounded:
  sm: 0.25rem
  DEFAULT: 0.5rem
  md: 0.75rem
  lg: 1rem
  xl: 1.5rem
  full: 9999px
spacing:
  gutter: 1rem
  gutter-tablet: 1.5rem
  gutter-desktop: 2rem
  margin: 1rem
  margin-tablet: 1.5rem
  margin-desktop: 2.5rem
  space-xs: 0.25rem
  space-sm: 0.5rem
  space-md: 1rem
  space-lg: 1.5rem
  space-xl: 2.5rem
---

## Brand & Style

This design system delivers a calm, high-focus "clinical mission control" environment tailored for intensive, offline medical study on tablet and phone form factors. It balances high-density information architecture with visual serenity to reduce cognitive fatigue during prolonged study sessions. 

The aesthetic synthesizes **Tactile Glassmorphism** with **Technical Precision**: deep obsidian layers, atmospheric frosted surfaces, crisp 1px structural framing, and utilitarian telemetry accents. High-contrast, deliberate typography pairs classical clinical authority with modern technical instrumentation.

### Target Audience & Persona
- **Users**: Medical students, residents, and clinical specialists preparing for high-stakes licensure exams (USMLE, NEET-PG, PLAB, specialty boards).
- **Context**: 8-to-14 hour daily study blocks, split-screen multi-tasking (atlas dissection alongside question banks), and offline hospital rotations under low or sterile lighting conditions.

### Emotional Response
- **Sovereignty**: Complete confidence in zero-latency offline operation and reliable state persistence.
- **Clarity & Composure**: A calming dark envelope that dispels visual noise, panic, and sensory overwhelm.
- **Academic Rigor**: The gravitas of an authoritative archival reference library converged with an advanced surgical HUD.

## Colors

The core color system is rooted in deep spatial navy-blacks, accented by crisp clinical indicators and dedicated diagnostic feedback tones. 

### Canvas & Structural Surfaces
- **Deep Navy-Black Canvas**: `#0a0a14` — Base background minimizing OLED power consumption and eye strain.
- **Glass Base Surface**: `#14141f` — First-level container surface for cards and modules.
- **Glass Raised Surface**: `#191928` — Elevated surface for active tools, floating sheets, and inspectors.
- **Hairline Border**: `#26263a` — Structural definition for panels, cells, and dividers.

### Clinical Typography
- **Primary Text**: `#e6eaf0` — High legibility against dark surfaces; crisp and cool.
- **Secondary / Telemetry Text**: `#9aa5b4` — De-emphasized metadata, tags, and timestamps.
- **Muted / Inactive**: `#5a6578` — Form element outlines and disabled values.

### Accents & Clinical Feedback
- **Clinical Mint / Primary**: `#2dd4bf` (alternate tone `#76d7c4`) — Interactive focus, focal buttons, anatomical callouts.
- **Vital Emerald / Progress**: `#2ecc71` — Correct options, mastery retention, study streak completions.
- **Diagnostic Gold / Warning**: `#d4ac0d` — Review flags, active streaks, cautionary contraindications.
- **Surgical Rose / Critical**: `#f1948a` — Incorrect diagnostics, high-yield differential pitfalls, resets.

### Inverted Reading Shell (MCQ Study Surface)
For reading-intensive question blocks (vignettes and rationales), an intentional high-contrast parchment surface is used:
- **Surface**: `#F8F9FA`
- **Text Ink**: `#1a1a2e`
- **Muted Ink**: `#515568`
- **Border**: `#e2e5eb`

## Typography

The type system brings three distinct voices together to serve editorial clarity, long-form readability, and telemetry scanning:

1. **Editorial Serifs (Newsreader)**: Evokes the academic authority of classic medical journals and anatomical atlases. Used exclusively for case study titles, diagnostic vignettes, subject banners, and major milestone achievements.
2. **Clinical Sans (Roboto Flex)**: Neutral, hyper-legible mechanical sans employed for patient profiles, systemic descriptions, symptoms, differential lists, and long-form study rationales.
3. **Telemetry Monospace (JetBrains Mono)**: Fixed-width, uppercase micro-labels with open tracking (`0.08em` to `0.15em`). Used for vital signs, lab values, ICD-10 codes, flashcard status indicators, and keyboard shortcuts.

## Layout & Spacing

The layout is built around a multi-tier fluid grid system optimized for standard tablet aspect ratios (4:3, 16:10) and handheld mobile orientations.

### Responsive Breakpoints
- **Mobile (`< 640px`)**: Single-column vertical stream. Global navigation rests in a persistent bottom thumb bar. Margins: `1rem`, Gutters: `1rem`.
- **Tablet Portrait (`640px - 1024px`)**: Dual-pane modular grid (8 columns). Question stems snap above options or fold into sliding sheets. Margins: `1.5rem`, Gutters: `1.5rem`.
- **Tablet Landscape / Desktop (`> 1024px`)**: 12-column high-density split canvas. Supports synchronized tri-pane layouts (3D Anatomical Atlas | Case Vignette | MCQ Diagnostic Deck). Margins: `2.5rem`, Gutters: `2rem`.

### Density & Rhythms
- Base spatial grid is 4px. Structural boundaries follow strict increments of `space-sm` (8px), `space-md` (16px), and `space-lg` (24px).
- Internal element clustering (e.g., vital telemetry pairs, drug dosage tags) uses tight `space-xs` (4px) gaps to preserve visual association.

## Elevation & Depth

Visual hierarchy is maintained via translucent, dark tonal planes, backdrops, and hairline borders rather than heavy drop shadows:

- **Level 0 (Canvas)**: Solid `#0a0a14` base. Ground plane for navigation rails and background viewports.
- **Level 1 (Substrate Card)**: `#14141f` with 85% opacity, `backdrop-filter: blur(16px)`, bound by a 1px solid border of `#26263a`. Used for persistent content panels, subject grids, and flashcard containers.
- **Level 2 (Active / Raised)**: `#191928` with 95% opacity, `backdrop-filter: blur(24px)`, with a subtle top edge highlight of `rgba(255, 255, 255, 0.08)` and border `#26263a`. Used for active drawers, modal inspectors, and diagnostic drawers.
- **Level 3 (Diagnostic Focus / Overlay)**: Tinted glass backdrop (`rgba(10, 10, 20, 0.8)`) with `backdrop-filter: blur(8px)`. Floating overlays receive a precise ambient glow tinted by system context:
  - Default: `0 8px 32px rgba(0, 0, 0, 0.6)`
  - Correct Feedback: `0 0 24px rgba(46, 204, 113, 0.15)`
  - Critical/Incorrect Feedback: `0 0 24px rgba(241, 148, 138, 0.15)`

## Shapes

The design system employs **Rounded (Level 2)** geometry:
- Base components (buttons, input fields, flashcards, diagnostic pills) feature `0.5rem` (8px) corners.
- Large panels, modal sheets, and reading containers scale to `rounded-lg` (`1rem` / 16px).
- Viewport canvas modals and persistent side-drawers scale to `rounded-xl` (`1.5rem` / 24px).
- Diagnostic pills, interactive micro-chips, and anatomical layer badges retain fully pill-shaped (`9999px`) bounds to reinforce tactile affordance.

## Components

### 1. Buttons
- **Primary Action (Mint Core)**: Solid `#2dd4bf` fill, `#0a0a14` bold text, rounded-md (`0.5rem`), zero shadow. On press: scales to `0.98` with a brightness shift to `#76d7c4`.
- **Secondary Telemetry Action**: Deep surface `#191928`, 1px border of `#26263a`, `#e6eaf0` text. Hover/Active: Border shifts to `#2dd4bf`.
- **Destructive / Reset**: Transparent fill with 1px border `#f1948a` and `#f1948a` text.

### 2. MCQ Reading Surface & Study Option Cards
- **Vignette Box**: Optional light reading mode toggles container to `#F8F9FA` with `#1a1a2e` body text for clinical case passages.
- **Multiple Choice Option Card**:
  - *Default*: Surface `#14141f`, border 1px `#26263a`, letter badge (`A`, `B`, `C`) in monospace `label-md`.
  - *Selected / Unsubmitted*: Border shifts to `#2dd4bf`, subtle mint tint overlay `rgba(45, 212, 191, 0.05)`.
  - *Validated Correct*: Surface `#14141f`, border 1px `#2ecc71`, badge fill `#2ecc71`, text `#e6eaf0`.
  - *Validated Incorrect*: Surface `#14141f`, border 1px `#f1948a`, badge fill `#f1948a`, strike-through option title.

### 3. Subject Pill Badges (19 Curricular Disciplines)
- Elliptical pill shapes (`padding: 0.25rem 0.75rem`) featuring uppercase `label-xs` monospace text.
- Transparent base with a 10% alpha fill of the assigned subject color, accompanied by a 1px border and a leading 4px circular status pip:
  - *Cardiology*: Crimson `#e74c3c`
  - *Neurology*: Royal Violet `#8e44ad`
  - *Pulmonology*: Sky `#3498db`
  - *Pharmacology*: Amber `#e67e22`
  - *Pathology*: Plum `#9b59b6`
  - *Anatomy*: Teal `#1abc9c`

### 4. Telemetry Flashcard Cells
- Layered `#14141f` glass with rounded-lg (`1rem`) outer radius.
- Top status header displaying retention interval (`24H`, `4D`, `3M`) via `label-sm` monospace.
- Central question area styled in Newsreader serif for prompt immersion.
- Hidden rationale revealed via tap-to-expand slide motion with a 1px divider `#26263a`.

### 5. Inputs & Filter Bars
- Dark input fields `#0d0d18` set inside `#191928` containers.
- Inactive state: 1px border `#26263a`.
- Focus state: 1px border `#2dd4bf` with a faint `0 0 8px rgba(45, 212, 191, 0.2)` aura. Monospaced placeholder text in `#5a6578`.

### 6. Clinical Radios & Checkboxes
- **Radio Buttons**: Dual concentric circles. Outer 18px circle (`#26263a`), interior active 8px dot (`#2dd4bf`).
- **Checkboxes**: 18x18px square with `0.25rem` radius. Active state fills with `#2dd4bf`, displaying an obsidian geometric check icon.