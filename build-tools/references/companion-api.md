# Companion module API contract — `api.sh` (v4.2, 2026-12-03)

When a companion app (or another module) needs live data from a module built
with this skill, the module exposes ONE synchronous, allowlisted CLI:
`api.sh`. Learned coordinating SysDiag Lab (data provider) with HotMod Lab
(consumer, virtual-phone profile) on 2026-12-02: a file-only contract
(`report.json` written hourly) is too stale for a consumer that needs the
phone's current state, and an ad-hoc shell free-for-all is unsafe. `api.sh`
is the middle path.

**Status honesty (2026-12-03):** this contract was *designed* on 2026-12-02
(SysDiag Lab v2.1.0 plan). The provider build itself did not complete that
day — SysDiag Lab stayed at v2.0.1 with no `api.sh` shipped — so treat the
contract as **planned, not device-proven**, until a provider module ships
it and a real-device log shows it answering. Never present a planned
contract as shipped, and never claim `PASS_REAL` for it without that log.
The HotMod-side embedding of diagnostics (HotMod v2.1.0, simulated) does
not prove this contract either; each side proves itself separately.

**Developer/author is always `lionlaith7`.**

## The contract

```sh
sh /data/adb/modules/<id>/api.sh live|report|profile|full|status
```

- Synchronous: the caller runs it and reads stdout. No daemon, no socket,
  no polling loop inside `api.sh`.
- Output is ONE JSON object on stdout, nothing else (diagnostics go to the
  module debug log, never to stdout).
- Every object carries `"schema": 1`, `"id": "<module id>"`,
  `"source": "<module id>"` and `"generated_at": "YYYY-MM-DD HH:MM:SS"`
  (when the values were read, not when the file was copied). Bump
  `schema` only on a breaking change; consumers must tolerate unknown keys.
- Exit code 0 = answer produced (even if a field is `null`); non-zero =
  could not answer, with a JSON error object if possible:
  `{"schema":1,"id":"<id>","error":"<short reason>"}`.
- No secrets, no serials, no accounts in any payload. Same scope as the
  debug log (see logging.md).

## Immediate means generated now (owner rule, 2026-12-02)

"Updated data whenever requested" + "make the update immediate" means the
answer is **generated inside the call**, not served from the service's last
cycle. Concretely:

- A service light cycle (e.g. every 30 s) and an Action button that only
  sets a `force_full` flag checked on the *next* cycle (up to one full
  interval late) are **not** immediate. Do not describe them as instant.
- `live`, `report` and `profile` read current `/proc`/`/sys`/props at call
  time. If a field can only come from a heavy scan, either run that scan
  in the call (`full` only) or serve the cached value **with its own
  timestamp and `"stale": true`** — never present stale data as fresh.
- Every file `api.sh` or the service writes for consumers is written
  **atomically** (write `*.tmp`, then `mv`): a consumer must never read a
  half-written JSON. This applies to `report.json`, `profile.json`,
  `full.json` in both Documents and `webroot/`.
- Fallback for callers that cannot exec as root: the service also checks
  request-flag files (`$DBG_INT_DIR/request_profile`,
  `request_full`) each light cycle, deletes the flag, and regenerates.
  Flags are the backup path; the synchronous call is the immediate path.
  Document both in the module's `API.md`.
- `profile.json` lifecycle: written on every light cycle (cheap subset:
  props + memory totals, **no** `pm`/`dumpsys` in the light tier) and
  regenerated in full on every `profile` call. Seed a schema-valid
  `profile.json` in `webroot/` so a WebUI `fetch` never 404s before the
  first service cycle.

## Verbs

| Verb | Meaning | Cost |
|---|---|---|
| `status` | cheap liveness: version/versionCode, service running?, last light/full/profile timestamps, file paths, guard state | instant, file reads only |
| `live` | current light readings generated now (load, mem, battery, thermal filtered, freq, uptime) | small `/proc`+`/sys` reads only, like a WebUI poll; target < 1 s |
| `report` | light report **regenerated now** (same fields as the service light cycle), written atomically to Documents + `webroot/`, then printed | small reads only; < 1 s |
| `profile` | device profile for mirroring, **generated now** (model/brand/device/board/SoC/ABI, Android/API/patch, kernel/SELinux, CPU cores/model, RAM total, display density+size via `dumpsys display` — never `wm` from a service — storage mounts, sensor/package/module counts) — feeds a virtual/sandbox phone so it matches the real device; written atomically to `profile.json`, then printed | props + one `dumpsys display`; seconds at most |
| `full` | full snapshot **run now** (snapshot text + `full.json` + package names), written atomically; prints timestamps, counts and file paths. The only verb allowed `pm`/`dumpsys` scans | heaviest; seconds; never from a poll loop |

Unknown verbs exit non-zero with the error object. Never accept a verb that
writes, installs, or changes state through `api.sh` — writes go through the
allowlisted `cli.sh set` pattern (patterns.md), with its own validation.

## Consumer rules

- Call through the root shell (app root tier) or from another module's
  service; parse JSON, never scrape human text.
- Treat a missing module, a disabled module, or non-zero exit as
  "unavailable" and fall back honestly (cached `profile.json` if the
  provider also writes one, else an empty state with a reason). Never
  invent device facts.
- `profile` consumers (sandbox/virtual phone): mirror specs, not identity.
  No serials, no accounts, no tokens cross into the sandbox.
- Cache with a timestamp and show freshness, exactly like a WebUI.

## Provider rules

- `api.sh` sources `dbg.sh` (or at least logs failures there) but stays
  read-only: it never starts the service loop, never writes config.
  `api.sh` runs **on demand only** — never wire it into `post-fs-data.sh`
  or service startup, so it can never affect boot.
- Thermal values pass the plausible-range filter (patterns.md) before
  they enter `live`.
- Keep `live` under ~1 s on the test device class; if a reading is slow,
  serve the cached value with its timestamp instead of blocking.
- Sanitize every value before it enters JSON (strip quotes/backslashes/
  newlines; numbers through a digits-only filter). Never `eval` caller
  input; unknown verbs exit non-zero with the error object.
- Ship `api.sh` in the zip root next to `cli.sh`; lint it like any `.sh`
  (LF, POSIX, no bashisms). Ship an `API.md` in the module root with the
  full contract (verbs, example JSON shapes, paths, atomicity, flag
  fallback, safe scope) so the consumer app implements against a written
  contract, not against scraped files.
- Coordinate cross-module contracts explicitly: when provider and consumer
  are built in different chats/projects, send the contract to the consumer
  side and record which side shipped what. A consumer must fall back to
  `report.json` until the provider's `api.sh` actually exists on device.

## Why not just files?

Files (`report.json`, `profile.json`) remain the fallback and the hourly
snapshot. `api.sh` adds the *instant* tier: the consumer asks, the module
answers now. HotMod Lab's virtual phone needs `profile` at creation time
and `live` while running — waiting for the next hourly file would mirror
a phone that no longer exists.
