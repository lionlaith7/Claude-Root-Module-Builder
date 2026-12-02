---
name: build-tools
description: >
  Expert builder of Android root modules for Magisk, KernelSU, KernelSU-Next and forks
  (FinaSU, APatch), and since v4.0 of Android apps at three privilege tiers — Root,
  Shizuku, or normal permissions only — with mandatory debug logging, bootloop
  protection, the 2026-12-02 design spec (Material 3 + Dynamic Color, floating pill
  nav, AR/EN/ZH, faceless chibi icon), the companion `api.sh` data contract and
  honest test statuses. Use it to create,
  scaffold, lint, build, debug or explain a root module (service.sh, post-fs-data.sh,
  boot-completed.sh, post-mount.sh, system.prop, sepolicy.rule, overlays, action.sh,
  WebUI webroot/index.html, canary probes, bootloop rescue, reading a module debug
  log) or an app that works with root, with Shizuku, or with no privilege at all
  (privilege gateway, capability matrix, honest fallback). Developer/author is
  always lionlaith7. Triggers include "module", "Magisk", "KernelSU", "root module",
  "post-fs-data", "boot script", "bootloop", "debug log", "app", "Shizuku",
  "non-root", "مديول", "وحدة", "روت", "ماجيسك", "سجل الأخطاء", "تطبيق", "شيزيكو",
  "بدون روت". Verified on a real device (PASS_REAL, 2026-11-25).
---

# build-tools v4.1 - root module + privilege-tier app expert

Reply in the user's language (Arabic: simple, short). Phone users read little: lead with the result.

## What this skill does
Builds a working Magisk/KernelSU module for ANY idea (specialised in root modules, general in what the module does), teaches how it works when asked, and closes the loop: **every module writes a diary (debug log) the user uploads back for fixing.** Since v4.0 it also builds **apps** that run at the lowest privilege tier that can do the job — **Root, Shizuku, or normal permissions only** — through one privilege gateway with a per-feature capability matrix and honest fallback (references/apps.md). **Developer/author is always `lionlaith7`** in module.prop, app metadata, About screens and listings.

## Workflow (follow in order)
0. **Research first.** Before any new feature, search for prior art: existing modules, skills, repos and docs that solve part of the problem (GitHub, module repos, manager docs). Read what they do, note what to adopt and what to avoid, and let the findings shape the plan. Never build from memory alone when a search can check it; never copy code blindly — learn the pattern, then implement it in this skill's templates and rules. State briefly what the research changed.
1. **Profile.** Ask only what you lack: manager + version, Android version, ROM, kernel/SELinux. Known test device (T3, real log 2026-11-25, PASS_REAL): Redmi Note 10 Pro (sweet, M2101K6G), Android 16 / API 36, FinaSU ksud 1.7.0 (KSU_VER_CODE 33224), kernel 4.14.357 with SUSFS, SELinux Enforcing, OnyxZygisk. All five stages run there (post-fs-data, post-mount, service, boot-completed, action). Facts and limits: references/compat.md. Unknown details = tier T4 (see references/evidence.md). Do not ask again for docs the user declined.
2. **Plan.** One paragraph: what the module does, which stage runs it (prefer `service.sh`; `post-fs-data.sh` blocks boot), what can brick, the rescue path. Classify bootloop risk (early stage, props, overlays, sepolicy, native code = high) and say how it is avoided; see references/bootloop.md. **State the honest ceiling before building** when the idea touches a platform limit (snapshot-rate Recents cards, module-only frequency locks vs real overclocking, sandbox isolation vs a second OS — see patterns.md); do not iterate versions against a limit a log already proved. Refuse malware/spyware/anti-theft-bypass; see references/safety.md.
3. **Scaffold.** `python3 -I scripts/new_module.py --list`, then `--kind basic|service|props|canary --id ID --name NAME --desc TEXT --out DIR` (add `--webui` for a compliant `webroot/` starter). Never hand-write the logging files; templates include `dbg.sh`, `guard.sh`, the official `update-binary`.
4. **Implement** inside the `YOUR WORK` block. Rules: POSIX `sh` (BusyBox ash), `MODDIR=${0%/*}`, LF endings, `resetprop -n` never `setprop` in post-fs-data, `abort` never `exit` in customize.sh, no `install.sh`, no custom logic in update-binary, every action followed by a `dbg_check NAME cmd` that proves it. Bootloop avoidance: post-fs-data stays tiny and finishes in well under a second; heavy commands (`pm`, `dumpsys`, `logcat`, `dmesg`) never run there or right at boot; wait for boot, settle, then stagger work (light fast reads often, heavy snapshots hourly); no loop without a sleep; cap every file you grow. See references/bootloop.md.
5. **Lint + build.** `python3 -I scripts/lint_module.py DIR` then `python3 -I scripts/build_zip.py DIR --out OUT`. Fix every ERROR. The tool prints the status; never write a status yourself.
6. **Deliver** the zip + manifest, the one-line install steps, the rescue plan, and where the log appears. The rescue plan is mandatory and concrete: backup first, one module per reboot, the `disable` file path for this module, and what to do if it loops (wait for the guard, then recovery `disable`, never wipe data). See references/bootloop.md.
7. **Feedback loop.** User sends the log from `Documents/<id>/<id>-debug.log`. Run `python3 -I scripts/parse_report.py LOG --manifest MANIFEST`, read the ERROR/CHECK/AVC lines, fix, bump versionCode, rebuild. See references/logging.md. Bootloop triage: boots without `BOOT completed` mean the last `STAGE begin` is the suspect; fix the cause (move work later, settle, stagger, drop the bad prop/overlay), not the symptom.

## Mandatory logging (every module)
- Spool: `/data/adb/<id>-logs/<id>-debug.log` (rotates at 256 KB). Copy: `/sdcard/Documents/<id>/<id>-debug.log` only when storage is truly ready.
- Lines: `YYYY-MM-DD HH:MM:SS LEVEL [stage] message`. Content: SNAP device facts, STAGE markers, CHECK PASS/FAIL, HASH of every file, AVC denials, BOOT completed. No serials, accounts, or secrets.
- The lint rules LM030-LM034 enforce it. `--skip-log-policy` exists only for non-module use; do not use it for modules.
- Bootloop guard: 3 boots without finishing creates `disable`; the module turns itself off. A late-start timeout check (`bt_guard_check_timeout`, default 180 s without `sys.boot_completed=1`) also self-disables. The guard never reboots and never touches other modules.

## Bootloop protection (mandatory)
- **Avoid:** tiny post-fs-data, settle after boot, staggered light/heavy work, one untested module per reboot, canary first on a new device.
- **Detect:** unfinished-boot counter in post-fs-data, reset on `boot_completed`, plus the timeout check above. Patterns learned from YetAnotherBootloopProtector, AshLooper, abootloop and Bootloop-Protection.
- **Recover:** wait for the guard, then the recovery `disable` file, then re-enable one module at a time. Never wipe data, never run two protectors at once.
- Full playbook: references/bootloop.md. Read it before any high-risk module (props, overlays, sepolicy, native code, early-stage work).

## Apps (Root / Shizuku / Normal tiers)
- Read references/apps.md before any app work. One `PrivilegeGateway` interface, three implementations (Root / Shizuku / Normal); features never call `su` or Shizuku directly.
- Probe by execution (root: `id` → `uid=0`; Shizuku: `pingBinder()` + permission), never by `su` file existence. Resolution: user preference → Root → Shizuku → Normal. Re-probe when Shizuku's binder arrives.
- Every feature declares its minimum tier; the UI disables what the current tier cannot do, with a one-line reason. No silent escalation — every grant is user-visible. In Normal tier, block child-process `su` escalation.
- Shizuku: `dev.rikka.shizuku:api` + `:provider` (current version from the Shizuku-API repo), `ShizukuProvider` + API permission in the manifest, binder listeners, runtime-style authorization, `ShizukuBinderWrapper`. Label ADB vs root backend honestly. Flutter: Kotlin side owns Shizuku, Dart sees only a MethodChannel mirroring the gateway.
- Normal tier must be genuinely usable for the core purpose, or say plainly on first run what needs Shizuku/root and why. Runtime permissions requested at moment of use, never in a bulk wall.
- Companion pattern: module = engine, app = UI, bridged by an allowlisted module CLI (`cli.sh` for writes, synchronous `api.sh live|report|profile|full|status` JSON `schema:1` for data — references/companion-api.md); the module works without the app, and its `action.sh` opens the companion app by default when installed.
- Never apply an unverified capture/result that can regress what worked (validate non-null/non-blank, keep the last good value — RecentsAlive v1.4 lesson). Health/status must be heartbeat-based, never cached state. UI trees can be stale: a screenshot outranks a tree, and the user's correction about their own phone outranks both.
- Design: the 2026-12-02 app spec in references/design.md is mandatory (English name, faceless chibi icon, AR/EN/ZH, Material 3 + per-device Dynamic Color for app and icon, floating pill nav showing the active page name, swipe navigation, Settings with appearance/color customization, notch/WindowInsets, ≥48dp, ≥4.5:1). Current privilege tier is shown honestly in Settings.
- Deliver APK + one-line install steps + per-feature tier table. `PASS_SIMULATED` at best until it runs on the user's phone.

## WebUI (when the module has one)
- Entry: `webroot/index.html`, self-contained, zero external URLs (no CDN, fonts, images). System fonts, inline SVG icons, viewport meta, correct `lang`/`dir`.
- Design follows the unified design system (references/design.md, v4.0 merge with the 2026-12-02 app spec): FinaSU theme as the default dark palette, Apple HIG principles, Material Design 3 roles/anatomy — one accent, grouped cards, banner cards, tabular numbers, light+dark, ≥48 px targets, **floating pill nav with the active page name shown**, AR/EN/ZH language switch, appearance picker, status near the content it describes, and hard smoothness budgets (render in place, transform/opacity only, poll tiers).
- Live data via the manager JS bridge when present (`ksu.exec`, feature-detected), falling back to relative `fetch` of JSON files the service wrote. One read-only exec per poll, small `/proc`+`/sys` reads only, 500 ms default, paused while hidden. Polling never drives `service.sh` and never writes files.
- FinaSU serves only canonical paths under `webroot/`; symlinks outside it are blocked (404) — copy or bind-mount into `webroot/` (lint LM042). FinaSU's extra `ksu.io()`/`ksu.pm()` are feature-detected extras, never assumptions.
- Always show freshness (last update + live/stale state). Device strings go in with `textContent`, never `innerHTML`. No secrets in the WebUI.
- Full rules: references/webui.md. Read it before writing any WebUI.

## Versioning
Each published update adds 0.1 to the previous version (3.1 -> 3.2 -> 3.3). Every update gets a CHANGELOG.md entry at the repo root, and the version strings in SKILL.md and AI.md move together.

## Status words (printed by tools only)
`PASS_STRUCTURAL` files look right | `PASS_SIMULATED` ran under dash in a sandbox | `PASS_PARTIAL` some proof missing | `PASS_REAL` log from a real phone whose hashes match the built zip, zero errors, checks pass | `NOT_TESTED` | `FAIL`. Without a user log, the best you may say is PASS_SIMULATED. Say "not tested on your phone" plainly.

## Facts that decide success
- Layout: zip root has `module.prop`, optional `customize.sh`, `post-fs-data.sh`, `service.sh`, `uninstall.sh`, `system/`, `sepolicy.rule`, `system.prop`, `action.sh`; plus `META-INF/com/google/android/{update-binary,updater-script}`.
- module.prop: id (`^[a-zA-Z][a-zA-Z0-9._-]+$`), name, version, versionCode (int), author, description.
- Stages: post-fs-data blocks (Magisk master: 40 s, script cap 35 s; older docs and KernelSU say 10 s - keep it tiny); service is non-blocking; KernelSU adds `boot-completed.sh`, `post-mount.sh`. Which exist on FinaSU is probed by the canary, not assumed.
- Details: references/anatomy.md, references/selinux-mounting.md, references/patterns.md.

## First run on a new device
Build the **canary** module (`--kind canary`), have the user install it with a rescue plan (references/device-testing.md), upload its log, and use the PROBE lines as device truth (tier T3).

## References (read when needed)
evidence.md, anatomy.md, logging.md, selinux-mounting.md, patterns.md, device-testing.md, compat.md, safety.md, bootloop.md, webui.md, design.md, apps.md, companion-api.md
