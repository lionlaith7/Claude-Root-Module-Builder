# AI.md - build-tools

## Identity
- Name: build-tools (Claude skill), version 4.3.0
- Purpose: build, lint, package and debug Android root modules (Magisk, KernelSU, KernelSU-Next, FinaSU) for any idea, and since v4.0 build Android apps at three privilege tiers (Root / Shizuku / normal permissions) under the 2026-12-02 design spec. Every module writes a debug log to Documents.
- Developer/author is always `lionlaith7` (module.prop, app metadata, About screens, listings).
- Folder name must equal the skill name: `build-tools`.

## File map
- `SKILL.md`: short instructions (workflow, rules, statuses).
- `references/`: evidence, anatomy, logging, selinux-mounting, patterns, device-testing, compat, safety, bootloop, webui, design, apps, companion-api.
- `scripts/`: `new_module.py`, `lint_module.py`, `build_zip.py`, `parse_report.py` (Python 3 stdlib only; run with `python3 -I`).
- `assets/templates/`: `_common` (dbg.sh, guard.sh, customize.sh, uninstall.sh, module.prop, official update-binary) plus kinds basic, service, props, canary, plus `webroot-starter/` and `app-starter/` (privilege-tier app skeletons).
- `evals/evals.json`: test prompts with expectations.
- `DESIGN-SPEC-TRANSFER-2026-12-02.md`: the owner's full app design spec with reference-image analysis, for handing to any agent.

## Data flow
Modules: request -> scaffold -> edit YOUR WORK block -> lint -> build zip + manifest -> user installs -> log in Documents/<id>/ -> parse_report -> fix.
Apps: request -> research -> privilege-tier plan (capability matrix) -> build (gateway + design spec) -> APK + per-feature tier table -> user installs -> log/screenshot -> fix.

## Invariants
- Status words are printed by tools; never typed by the model.
- Offline tests give PASS_SIMULATED at most; PASS_REAL needs a device log whose hashes match the manifest.
- update-binary is the unmodified Magisk module_installer.sh.
- Logs never contain secrets. No malware/spyware modules or apps.
- Never overwrite user files; back up first.
- Apps: lowest sufficient privilege tier, no silent escalation, honest fallback (references/apps.md).
- Developer/author is always `lionlaith7`.

## How to test
`python3 -I tests/test_all.py` (needs dash or sh): scaffolds every kind plus a `--webui` variant, lints, simulates canary/service stages, builds, and runs parse_report. A real-device log analysed by `parse_report.py` against the built manifest is the only path to PASS_REAL (first achieved 2026-11-25, SysDiag Lab v1.0.0 on the test device). Apps additionally need an on-device run per tier before any PASS_REAL claim.

## Versioning
Each published update adds 0.1 (3.1 -> 3.2 -> 3.3) and gets a CHANGELOG.md entry at the repo root.

## Signatures
- Skill: build-tools 4.3.0. Developer: lionlaith7 (GitHub lionlaith7), Jordan.
- Models used in development: claude-sonnet-5-5, claude-haiku-5-5.
