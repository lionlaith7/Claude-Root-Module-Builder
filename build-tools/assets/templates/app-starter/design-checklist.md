# Design compliance checklist (2026-12-02 spec) — walk before delivery

Developer: lionlaith7. Full spec: references/design.md +
DESIGN-SPEC-TRANSFER-2026-12-02.md in the repo root.

- [ ] App name in English (launcher + UI); developer shown as lionlaith7
- [ ] Faceless chibi icon, flat colors, solid background, readable at 48dp
- [ ] AR / EN / ZH in-app switch works, RTL/LTR correct
- [ ] Material 3 + per-device Dynamic Color (app AND launcher icon), seed fallback
- [ ] No hard-coded hex in components — M3 roles only; light + dark
- [ ] Floating pill nav, 3–5 destinations, active page name shown as text
- [ ] Swipe page navigation synced with the pill
- [ ] Settings complete: appearance/color customization + language + About
- [ ] Edge-to-edge + WindowInsets; nothing behind notch/system bars
- [ ] Touch targets ≥48dp, 8dp grid, contrast ≥4.5:1, body text ≥14sp
- [ ] Spring motion, instant touch feedback; empty/loading/error states designed
- [ ] Privilege tier shown honestly in Settings; per-feature tier table delivered
- [ ] Fallback tested: no root + no Shizuku → Normal tier opens without crash
- [ ] No unverified capture/result can regress the UI (null/blank rejected, last good kept)
- [ ] Health/status is heartbeat-based (fresh timestamp + live pid), never cached state
- [ ] Arabic text input tested via IME/accessibility setText (not clipboard-paste only)
- [ ] Status stated plainly: PASS_SIMULATED until on-device proof
