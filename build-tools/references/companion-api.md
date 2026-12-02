# Companion module API contract — `api.sh` (v4.1, 2026-12-02)

When a companion app (or another module) needs live data from a module built
with this skill, the module exposes ONE synchronous, allowlisted CLI:
`api.sh`. Learned coordinating SysDiag Lab (data provider) with HotMod Lab
(consumer, virtual-phone profile) on 2026-12-02: a file-only contract
(`report.json` written hourly) is too stale for a consumer that needs the
phone's current state, and an ad-hoc shell free-for-all is unsafe. `api.sh`
is the middle path.

**Developer/author is always `lionlaith7`.**

## The contract

```sh
sh /data/adb/modules/<id>/api.sh live|report|profile|full|status
```

- Synchronous: the caller runs it and reads stdout. No daemon, no socket,
  no polling loop inside `api.sh`.
- Output is ONE JSON object on stdout, nothing else (diagnostics go to the
  module debug log, never to stdout).
- Every object carries `"schema": 1` and `"id": "<module id>"`. Bump
  `schema` only on a breaking change; consumers must tolerate unknown keys.
- Exit code 0 = answer produced (even if a field is `null`); non-zero =
  could not answer, with a JSON error object if possible:
  `{"schema":1,"id":"<id>","error":"<short reason>"}`.
- No secrets, no serials, no accounts in any payload. Same scope as the
  debug log (see logging.md).

## Verbs

| Verb | Meaning | Cost |
|---|---|---|
| `status` | cheap liveness: version, enabled/disabled, last-run timestamps, guard state | instant, file reads only |
| `live` | current light readings (load, mem, battery, thermal filtered, freq) | small `/proc`+`/sys` reads only, like a WebUI poll |
| `report` | the last full snapshot the service wrote (hourly tier) | read one JSON file |
| `profile` | device profile for mirroring (model, SoC, Android/API, kernel, manager, display, RAM/storage totals) — feeds a virtual/sandbox phone so it matches the real device | props + cached snapshot, no heavy scans |
| `full` | `live` + `report` + `profile` merged | heaviest; still no `pm`/`dumpsys` scans unless cached |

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
- Thermal values pass the plausible-range filter (patterns.md) before
  they enter `live`.
- Keep `live` under ~1 s on the test device class; if a reading is slow,
  serve the cached value with its timestamp instead of blocking.
- Ship `api.sh` in the zip root next to `cli.sh`; lint it like any `.sh`
  (LF, POSIX, no bashisms).

## Why not just files?

Files (`report.json`, `profile.json`) remain the fallback and the hourly
snapshot. `api.sh` adds the *instant* tier: the consumer asks, the module
answers now. HotMod Lab's virtual phone needs `profile` at creation time
and `live` while running — waiting for the next hourly file would mirror
a phone that no longer exists.
