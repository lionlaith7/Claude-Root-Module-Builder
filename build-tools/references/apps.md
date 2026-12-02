# Apps with privilege tiers — Root / Shizuku / Normal (v4.0, 2026-12-02)

Since v4.0 this skill builds **apps** as well as root modules. An app built
with this skill must work at the **lowest privilege tier that can do the job**,
and degrade honestly when a higher tier is unavailable. Never require root
when Shizuku suffices; never require Shizuku when a normal permission suffices.

**Developer/author is always `lionlaith7`** — in `module.prop`, app metadata,
About screens, store listings and code headers. No other author name, ever.

## The three tiers

| Tier | Identity | How the user enables it | What it can do (examples) | Hard limits |
|---|---|---|---|---|
| **Normal** (default) | app UID (10000+) | install + runtime permissions | own sandbox files, public APIs, MediaStore/SAF, notifications, accessibility *only if the user enables the service*, device-admin *only if enrolled* | no other apps' data, no package freeze/uninstall of others, no secure settings, no shell |
| **Shizuku** | shell UID 2000 (ADB backend) or UID 0 (root backend) | install Shizuku, start it via wireless ADB (Android 11+, no PC) / USB ADB / root, grant this app in Shizuku | most `adb shell` primitives via Binder: package management (install/uninstall/disable/suspend), `appops`, `settings`, permission grants (`pm grant` development permissions), log/screenshot/input via shell-allowed services | still bound by SELinux, AppOps, Android version and OEM policy; **not** root on the ADB backend; signature/privileged permissions are NOT auto-granted; dies on reboot until restarted |
| **Root** | UID 0 via Magisk / KernelSU / KernelSU-Next / FinaSU / APatch | root manager grant prompt | everything Shizuku-root can, plus direct file access under `/data`, mounts, props, sepolicy-adjacent work through modules, daemons | highest risk; manager may hide `su` from ungranted apps (KernelSU-Next) — probe by running a real command, never by checking `/system/bin/su` exists |

Research basis (2026-12-02): Shizuku-API README (RikkaApps/Shizuku-API) —
`dev.rikka.shizuku:api` + `:provider`, `ShizukuProvider` in the manifest,
binder-received/dead listeners, runtime-style authorization, `ShizukuBinderWrapper`
around system-service binders; Thor's privilege-engine pattern — one
`SystemGateway` interface, three interchangeable implementations, fixed
resolution order, honest failure. What the research changed: the gateway
pattern below and the "probe by execution, not by file existence" rule.

## The gateway pattern (mandatory for multi-tier apps)

Every privileged action goes through ONE interface with one implementation
per tier. Features never call `su`, Shizuku or `pm` directly.

```
PrivilegeGateway (interface)
├── RootGateway      — libsu-style root shell / module CLI bridge
├── ShizukuGateway   — Shizuku binder + wrapped system services / user service
└── NormalGateway    — public APIs only; privileged calls return Unavailable(reason)
```

Rules:
1. **Probe, don't assume.** At startup (and when Shizuku's binder arrives):
   try root by executing `id` and checking `uid=0`; try Shizuku with
   `Shizuku.pingBinder()` + permission check. Cache the result; re-probe on
   binder-received and after any grant prompt.
2. **Resolution order:** user's pinned preference (if available) →
   Root → Shizuku → Normal. The mode selector UI appears only when more
   than one tier is actually available.
3. **Capability matrix per feature.** Every feature declares the minimum
   tier it needs. UI disables (with a one-line reason) what the current
   tier cannot do. A feature either works in the chosen tier or fails
   honestly — it never silently does something different.
4. **Least privilege.** Prefer the lowest tier that completes the action.
   In Normal mode, block child-process escalation (`su` gate): the app must
   not spawn root shells behind the user's back.
5. **No silent escalation.** Every tier upgrade is a user-visible grant:
   root manager prompt, Shizuku authorization dialog, or Android runtime
   permission. Explain in one sentence what the grant unlocks before asking.
6. **Companion module bridge (root tier, optional):** when the app pairs
   with a module built by this skill, the module is the engine and the app
   is the UI. Bridge via an allowlisted module CLI (`cli.sh` / `api.sh`)
   called through the root shell, JSON in/out, synchronous, no secrets in
   arguments. The module must also work without the app.

## Shizuku integration checklist

- Dependencies: `dev.rikka.shizuku:api` + `dev.rikka.shizuku:provider`
  (use the current version from the Shizuku-API repo — never copy an old
  version from a tutorial).
- Manifest: `moe.shizuku.manager.permission.API` permission +
  `rikka.shizuku.ShizukuProvider` provider with
  `android:permission="android.permission.INTERACT_ACROSS_USERS_FULL"`,
  `android:exported="true"`, `android:multiprocess="false"`,
  authorities `${applicationId}.shizuku`.
- Lifecycle: register binder-received / binder-dead listeners; call Shizuku
  APIs only while the binder is alive (else `IllegalStateException`).
  Multi-process apps: `ShizukuProvider.enableMultiProcessSupport()` per process.
- Permission: request like a runtime permission; handle denial gracefully
  (fall back to Normal tier, show how to grant later in Settings).
- Calls: wrap the target system-service binder with `ShizukuBinderWrapper`,
  or run a Shizuku user service for shell commands. Distinguish ADB vs root
  backend (`Shizuku.getUid()`): label the tier honestly in the UI
  ("Shizuku (ADB)" vs "Shizuku (root)").
- Onboarding: guide the user to install/start Shizuku (wireless debugging
  pairing on Android 11+ needs no PC). Never bundle or auto-start Shizuku
  without the user's action.
- Flutter apps: Shizuku lives on the Android/Kotlin side — expose it to Dart
  through a MethodChannel that mirrors the gateway interface; Dart never
  talks to binders directly.

## Normal-tier (no root, no Shizuku) checklist

- Use only public APIs + runtime permissions; request each permission at
  the moment of use with a one-line rationale, never in a bulk wall at launch.
- Storage via MediaStore / Storage Access Framework; no `MANAGE_EXTERNAL_STORAGE`
  unless the core feature truly needs it (say why in the UI).
- Background work via WorkManager/foreground service with a visible
  notification; respect battery-optimization exemptions honestly (ask, don't trick).
- Accessibility service / device admin only when the feature cannot exist
  without them, with a clear in-app explanation screen before the system prompt.
- The app must be fully usable in this tier for its core purpose, or say
  plainly on first run which features need Shizuku/root and why.

## Root-tier checklist

- Probe by execution (`id` → `uid=0`), not by `su` file existence.
- One root shell session reused (libsu pattern); commands allowlisted in
  code — never build shell strings from unescaped user input.
- Root actions are logged like module actions (what ran, exit code) in the
  app's own log; no secrets in logs.
- If a companion module exists, prefer its CLI bridge over raw shell in the app.

## Design (all tiers)

Apps follow the 2026-12-02 design spec merged into `references/design.md`:
English app name, faceless chibi icon, AR/EN/ZH in-app language switch,
Material 3 + per-device Dynamic Color (app **and** launcher icon), floating
pill navigation with the active page name shown, swipe navigation, full
Settings with appearance/color customization, notch/WindowInsets awareness,
≥48dp targets, ≥4.5:1 contrast. The privilege tier is shown honestly in
Settings (current tier + how to upgrade), never hidden.

## Testing & statuses for apps

- Build must compile clean; report `PASS_SIMULATED` at best until the APK
  runs on the user's phone and a log/screenshot proves it (`PASS_REAL`).
- Test the fallback: with root denied and Shizuku stopped, the app must
  open in Normal tier without crashing and explain its limits.
- Deliver APK + one-line install steps + which tier each feature needs.
