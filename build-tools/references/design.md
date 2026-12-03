# Unified design system for module WebUIs and apps

> **v4.0 (2026-12-02):** merged with the owner's general app design spec
> (`DESIGN-SPEC.md`, 2026-12-02). For **apps**, the app spec at the end of
> this file wins (per-device Dynamic Color, floating pill nav, AR/EN/ZH,
> chibi icon). For **module WebUIs**, the FinaSU token system below stays
> the default palette, upgraded with the same pill nav, language switch
> and appearance settings. Developer/author is always `lionlaith7`.

One design language, three sources, merged deliberately (2026-11-25):

- **FinaSU manager theme** — the look the skill's test device uses and the
  user approved on real modules: deep navy gradient, pink accent, rounded
  cards, bottom tab bar with badges, banner-backed module cards, pill
  buttons, pink switches. This is the **default dark theme**.
- **Apple HIG** (via dickwu/apple-design-skill) — principles and craft:
  purpose, agency, responsibility, familiarity, flexibility, simplicity,
  craft, delight; grouped cards, materials rules, type discipline,
  accessibility, RTL, writing.
- **Material Design 3** (via wshobson/agents mobile-android-design) —
  the Android-native system: color roles, type scale, shape scale,
  tonal elevation, navigation bar, segmented buttons, switches, motion.

Rule of the merge: **M3 supplies the role names and component anatomy,
Apple supplies the principles and restraint, FinaSU supplies the default
palette and personality.** When they conflict, Android wins on anatomy
(the WebUI runs on Android), Apple wins on restraint (one accent, no
decoration without meaning), FinaSU wins on color.

## Color tokens

Name every color by its M3 role; assign values per theme. CSS variables
in the starter template use exactly these names.

| Role | FinaSU dark (default) | Light | Meaning |
|---|---|---|---|
| `primary` | `#ff4d7e` | `#d81b60` | the one accent: primary actions, selected states |
| `on-primary` | `#ffffff` | `#ffffff` | text/icons on primary |
| `primary-container` | `#3d1f3a` | `#ffd9e4` | tonal fills: selected tab pill, chips |
| `on-primary-container` | `#ffb3c9` | `#5c0a2e` | text on primary-container |
| `background` | gradient `#0a0f24 → #121a3d → #1a1030` | `#f2f2f7` | page background (fixed, never repaints) |
| `surface` | `#171f45` | `#ffffff` | cards |
| `surface-variant` | `#1e2856` | `#e9e9f2` | inner tiles, inputs, ghost buttons |
| `on-surface` | `#f5f0f4` | `#1c1c1e` | primary text |
| `on-surface-variant` | `#b9a8c9` | `#6e6e73` | secondary text, labels |
| `outline` | `rgba(255,255,255,.08)` | `rgba(60,60,67,.18)` | hairlines, card borders |
| `error` | `#ff453a` | `#d70015` | destructive only |
| `success` (extended) | `#30d158` | `#248a3d` | ok states, enabled dots |
| `warning` (extended) | `#ff9f0a` | `#b25f00` | caution states |

Rules:
- **One accent.** `primary` is the only decorative color. Semantic
  colors (success/warning/error) carry meaning only — never decoration,
  never as the sole signal (pair with text or icon).
- Dark is the default theme (the manager is dark); light follows
  `prefers-color-scheme: light`. Never pure black backgrounds; layered
  navy/grays instead (Apple dark-mode rule, M3 tonal elevation).
- Contrast ≥ 4.5:1 for body text in both themes.
- No dynamic color inside a WebView (a WebUI cannot read the wallpaper
  scheme) — the WebUI scheme is fixed by these tokens, with a user-facing
  theme/appearance picker. **Apps** are different: they use real per-device
  Dynamic Color (see the app spec at the end of this file).

## Typography

Unified scale (px ≈ pt ≈ sp). Apple names left, M3 names right — use
either, the sizes are the same system.

| Size/weight | Apple | M3 | Use |
|---|---|---|---|
| 34/700 | Large Title | headlineLarge+ | screen title |
| 22/700 | Title | titleLarge | section titles |
| 17/600 | Headline | titleMedium (16) | card titles |
| 17/400 | Body | bodyLarge (16) | main text |
| 15/400 | Subheadline | bodyMedium (14) | secondary text |
| 13/400 | Footnote | bodySmall (12) | notes, freshness |
| 12/500 | Caption | labelMedium | tab labels, badges |

- Never below 11 px. Weights 400/500/600/700 only (no light weights).
- Numbers always `font-variant-numeric: tabular-nums` — live values must
  not jitter as digits change.
- System fonts only: `-apple-system, "Segoe UI", Roboto, "Noto Sans Arabic", sans-serif`.
- Sentence case labels; labels say what happens ("Sort now", not "OK").

## Shape and elevation

M3 shape scale, Apple card radius:

- extraSmall 4 px — chips, badges
- small 8 px — inputs, small tiles
- medium 12 px — buttons' inner radius, list rows
- large 16–20 px — cards (the FinaSU look uses 18 px)
- extraLarge 28 px — sheets, hero cards
- full (999 px) — pill buttons, switches, segmented control

Elevation is **tonal**, not shadowy: higher surfaces get lighter
(`surface` → `surface-variant`), shadows stay near-invisible. Cards get a
hairline `outline` border instead of a drop shadow.

## Components

- **Floating pill navigation** (v4.0, supersedes the plain bottom bar):
  a fully-rounded pill bar floating above the content with side/bottom
  margins, 3–5 destinations. The **active destination expands** inside
  the pill showing filled icon + page name as text; inactive ones are
  icon-only. Count badges on destinations that have a count. Liquid
  Glass translucency (`backdrop-filter: blur`) allowed here and on the
  header only — never on content cards, never stacked (Apple materials
  rule). Respect `env(safe-area-inset-bottom)`. In apps **and module
  WebUIs**, page navigation also works by **swipe**, synced with the pill
  in both directions (RTL-mirrored; ignore swipes starting on inputs,
  canvases or scrollable blocks — see webui.md).
- **Cards**: grouped content in `surface` cards, 16 px side margins,
  14–16 px padding, hairline separators between rows inside a card.
- **Banner cards** (FinaSU): a module with a `banner=` image gets a card
  whose top area is the banner (aspect ≈ 3:1, `object-fit: cover`), name
  and actions overlaid on a scrim. Banner artwork: 1280×426 px, no text
  baked into the image, ≤ 3 MB.
- **Buttons**: one filled `primary` button per view (the main action);
  `surface-variant` tonal buttons for secondary actions; text buttons for
  tertiary. Pill shape, min-height 44 px (48 px preferred, M3 target).
- **Segmented control** (Apple) = **segmented buttons** (M3): 2–4 mutually
  exclusive choices (poll speed, mode), selected segment filled.
- **Switches**: M3 switch anatomy, `primary` track when on. Always pair
  with a text label; state must not rely on color alone.
- **Stat tiles**: big tabular number + caption label, in
  `surface-variant` tiles inside a card (battery %, counts).
- **Search field**: `surface-variant`, pill or 12 px radius, filters the
  list below it live.
- **List rows**: title + subtitle + trailing control (switch/chevron),
  48 px min height, hairline between rows.
- **Charts** (canvas): label values or axes, faint gridlines
  (`rgba(128,128,128,.3)`), series colors from semantic palette
  (blue `#0a84ff`, green `#30d158`, orange `#ff9f0a` in dark), never
  color alone. Cap stored points (e.g. 60 s rolling window).
- **Status/freshness**: always next to the data it describes — last
  update time + live/file mode. Empty states say what to do next.

## Motion and smoothness (performance is a design rule)

The user feels jank as brokenness. Budgets:

- Animate only `transform` and `opacity`. Never animate layout
  (width/height/top/margin) in a live view.
- Durations: 150–250 ms for state changes, M3 standard easing
  `cubic-bezier(.2,0,0,1)`. Respect `prefers-reduced-motion`.
- **Render in place**: update text nodes and attributes of existing DOM;
  rebuild a list only when its data actually changed (compare a cheap
  signature first). Rebuilding the whole list every poll is the classic
  WebUI jank source.
- **Canvas**: redraw at most once per poll tick, cap points, no
  gradients/shadows inside the draw loop.
- **backdrop-filter** only on the two bars, never on scrolling cards.
- Background gradient is `position: fixed` (or on body) so scrolling
  never repaints it.
- Poll tiers: bridge live reads 100–1000 ms (default 250–500 ms, one
  small exec per poll); file fallback 1–2 s; pause all polling while
  `document.hidden`. Service cadence tiers: settle after boot, light
  reads often, heavy snapshot hourly — the UI must never make the
  service work harder.
- index.html stays under ~200 KB (lint LM037); banner images ≤ 3 MB;
  JSON files the service writes stay small (cap arrays, rotate logs).

## Layout, RTL, accessibility

- 16 px side margins; content max-width ~640 px centered on wide screens.
- RTL: use logical properties everywhere (`margin-inline`,
  `inset-inline-start`, `text-align: start/end`); mirror the tab bar and
  switches; keep numbers and paths LTR with `dir="ltr"` on those fields.
- Touch targets ≥ 44×44 px (48 preferred). Focus visible. Every control
  has a text label or `aria-label`.
- Never rely on color alone for state (enabled = dot + word, or switch
  position + label).

## Writing (Apple)

- Purpose first: the screen title says what this page does.
- Labels name the action and its object ("Install from repo", "Sort now").
- Errors direct the user to the fix, never blame ("No list yet — tap
  Refresh list").
- Honest limits in plain words, next to the feature they limit.

## Where this is implemented

- `assets/templates/webroot-starter/` ships these tokens (FinaSU dark
  default + light scheme) — start every WebUI from it.
- Proven on device: HotMod v2 (6-tab FinaSU-style manager UI),
  SysDiag Lab v2 (live dashboard), Sortify v9 (settings + actions),
  all on the FinaSU test device, 2026-11-25.

## App design spec (2026-12-02 — mandatory for every app)

Merged from the owner's `DESIGN-SPEC.md`. Applies to every app built with
this skill, at every privilege tier (see references/apps.md). The transfer
file with full reference-image analysis ships with the skill repo as
`DESIGN-SPEC-TRANSFER-2026-12-02.md`.

1. **Identity & language:** app name always in **English** (launcher and
   UI). In-app language switch: **Arabic / English / Chinese**, instant,
   persisted, RTL for Arabic (logical start/end everywhere).
2. **Material 3 / Material You + Dynamic Color:** colors come from the
   user's phone Material Color (Android 12+ wallpaper scheme) — the app
   **and the launcher icon** follow it; no fixed brand palette. Static
   seed fallback below Android 12 and when the user turns Material Color
   off. M3 semantic roles only, no hard-coded hex in components. Light +
   dark, following the system by default. Flutter: `dynamic_color`
   package `DynamicColorBuilder` + `ColorScheme.fromSeed` fallback,
   `useMaterial3` (Flutter 3.50+: `package:material_ui/material_ui.dart`).
3. **Apple restraint + Liquid Glass:** generous whitespace, calm motion;
   Liquid Glass (translucency + blur) as a layer on floating elements
   only — M3 stays the foundation.
4. **Floating pill nav + swipe:** as in Components above; active page
   name visible as text inside the expanded pill; swipe between main
   pages synced with the bar; spring motion, 60–120 fps.
5. **Layout:** edge-to-edge with WindowInsets (status/nav bars, cutout,
   keyboard); nothing hidden behind the notch; 8 dp grid; touch targets
   ≥48 dp; body text ≥14 sp; contrast ≥4.5:1.
6. **Settings (mandatory):** organized Settings section in every app,
   including **appearance/color customization** (theme light/dark/system,
   Material Color on/off, seed color, launcher-icon variants, character
   themes when present), language, the app's own settings, and About
   (name, version, developer `lionlaith7`).
7. **App icon:** faceless chibi anime silhouette, flat colors, solid
   background, centered bust, readable at 48 dp; the owner usually
   assigns a famous anime character per app. Adaptive icon; color
   variants follow Dynamic Color where the launcher allows.
8. **Character themes (on request):** FinaSU-style full-screen character
   themes (background art, chibi avatar, derived palette, display font
   for headings) selectable in Settings; content stays readable
   (scrim/blur, contrast preserved).
9. **First-run tutorial (on request):** the app's chosen character guides
   the user in an RPG dialogue-box style (rounded dialogue pill +
   character bust overlapping it), skippable, re-openable from Settings.
10. **Module WebUIs** follow the same spec as far as a WebView allows:
    FinaSU tokens as default palette, floating pill nav with active page
    name, AR/EN/ZH switch, appearance picker, banner cards with
    `banner=`, chips, `ksu.exec` callback-name bridge + state.json
    fallback (see references/webui.md).

Compliance: before delivering any app or WebUI, walk this list item by
item and state plainly what passed, what did not, and what was not tested
on a real phone (`PASS_SIMULATED` at best without a device log).
