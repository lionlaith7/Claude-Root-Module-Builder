# App starter — privilege tiers (Root / Shizuku / Normal)

Skeleton notes for an app built with build-tools v4.0. Read
`references/apps.md` (tiers, gateway pattern, checklists) and
`references/design.md` (2026-12-02 design spec) first.

Developer/author is always **lionlaith7**.

## Files here
- `AndroidManifest.snippet.xml` — Shizuku provider + permission, normal
  runtime permissions pattern.
- `PrivilegeGateway.kt` — gateway interface + probing skeleton (Kotlin side;
  Flutter apps expose this to Dart via MethodChannel).
- `design-checklist.md` — the design-spec compliance list to walk before delivery.

## Build order
1. Capability matrix: list every feature × minimum tier (Normal/Shizuku/Root).
2. Gateway implementations for the tiers the matrix actually needs.
3. UI per design spec: English name, faceless chibi icon, AR/EN/ZH,
   Material 3 + Dynamic Color (app + icon), floating pill nav with active
   page name, swipe pages, Settings with appearance customization.
4. Test fallback: root denied + Shizuku stopped → app opens in Normal tier.
5. Deliver APK + per-feature tier table. PASS_SIMULATED until on-device proof.
