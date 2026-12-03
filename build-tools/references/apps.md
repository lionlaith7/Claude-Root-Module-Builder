# Apps with privilege tiers — Root / Shizuku / Normal (v4.2, 2026-12-03)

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

## Companion-module bridge (v4.1)

- Module = engine, app = UI. The module works without the app; the app
  adds screens, not core function.
- Data flows through the synchronous `api.sh` contract
  (`live|report|profile|full|status`, JSON `schema:1`) — see
  companion-api.md. Writes go through the allowlisted `cli.sh set`
  pattern (patterns.md), never raw shell built from UI input.
- The module's `action.sh` opens the companion app by default when it
  is installed (owner rule, 2026-12-02), with an honest fallback note
  when it is not.
- A sandbox/virtual-phone feature mirrors the real device from the
  provider's `profile` verb (specs, never identity/secrets). State the
  ceiling: mount-namespace isolation + diff report, not a second OS.

## Hard-won app lessons (2026-12-02)

- **Never apply an unverified capture/result that can regress what
  worked.** A fresh capture of a stopped task is blank; applying it
  erased the frozen frame and blanked cards white/black (RecentsAlive
  v1.4). Validate non-null/non-blank, keep the last good value, and
  state platform ceilings (snapshot-rate cards; freeform windows are
  the genuinely-live multi-app route) before building.
- **UI trees can be stale.** An accessibility/UI dump once returned a
  lockscreen tree while the phone was unlocked with the target app in
  the foreground (Phone Agent, 2026-12-01) — the screenshot was the
  truth, and the user's correction was right. Re-probe (screenshot)
  before acting on a tree that contradicts reality; never argue with
  the user's correction about their own phone.
- **Arabic/RTL text input needs a real path.** Clipboard-plus-paste
  produced `????` for Arabic in Phone Agent (bug 004). Use the IME /
  accessibility `setText` route and test Arabic input explicitly;
  paste is a fallback, not the plan.
- **Health must be heartbeat-based.** A virtual-display daemon was dead
  (last heartbeat a day old, no process) while `/health` still
  reported it running (Phone Agent, 2026-11-30). Report health from a
  fresh heartbeat timestamp + live pid check, never from cached state.
- **Teach-by-guide, not literal replay.** When the user teaches a flow
  with video/images/text (e.g. ordering a taxi), extract a semantic
  skill — goal, steps, preconditions, confirmation gates — and execute
  adaptively against the live UI. Spending/irreversible steps still
  stop for explicit user confirmation with the concrete price/action.
- **Multi-device fan-out is per-device honest.** Commands may target
  one, a group, or all linked phones in parallel; report each device's
  result separately. Partial failure is a result, not a success.
- **Build-environment traps (this VM class, 2026-12-02):** Java
  cacerts can vanish after a VM replacement — Gradle then fails SSL
  with "Trust store file .../cacerts does not exist"; fix with
  `sudo update-ca-certificates -f`, not by retrying the build. Keep
  the default `java` at the version Gradle needs (17) even when a
  newer JDK is installed for other tools (e.g. Ghidra needs JDK 25 —
  wire it per-tool via `JAVA_HOME_OVERRIDE`, never by switching the
  system default). Set `GRADLE_USER_HOME` explicitly in build scripts.

## File-moving apps (organizers, cleaners, sorters)

Research basis (2026-12-03): Voyager / XFiles / MiXplorer pattern — SAF
document trees plus optional Shizuku sessions; Shizuku-API UserService
contract. What it changed: the per-path capability model below.

- **Normal tier:** SAF persistable grants (`ACTION_OPEN_DOCUMENT_TREE`,
  `takePersistableUriPermission`, `DocumentFile` ops) for user-chosen
  folders; `MANAGE_EXTERNAL_STORAGE` only when the core job truly needs
  broad shared-storage access, with the reason stated in the UI.
- **Shizuku tier:** shell-uid file work runs in a **UserService** (AIDL;
  `UserServiceArgs.processNameSuffix` is mandatory; `destroy()` uses
  transaction code `16777114`). `Shizuku.newProcess` is private and
  deprecated in API 13.1.5 — never use it. The service process is not a
  normal app process (plain `Application`, no custom `onCreate`).
- **Honest limits, shown per path in the UI:** `MANAGE_EXTERNAL_STORAGE`
  does not grant `Android/data` or `Android/obb`; SAF cannot target
  `Android/data` trees on Android 13+; shell (uid 2000) cannot read
  `/data/user/0/<pkg>`, mode-0600 files, or files grouped to the app's
  own uid. A path the current tier cannot touch is reported as such —
  never silently skipped.
- **Safety rails for anything that moves files:** dry-run preview first,
  an undo journal of every move (never overwrite; collisions keep both
  with a deterministic suffix), free-space check before cross-volume
  moves, and a per-run report. The same rules engine should back the
  root module and the non-root app so behavior matches across tiers.

## Testing & statuses for apps

- Build must compile clean; report `PASS_SIMULATED` at best until the APK
  runs on the user's phone and a log/screenshot proves it (`PASS_REAL`).
- Test the fallback: with root denied and Shizuku stopped, the app must
  open in Normal tier without crashing and explain its limits.
- Deliver APK + one-line install steps + which tier each feature needs.
