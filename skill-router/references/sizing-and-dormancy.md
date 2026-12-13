# Request sizing, recommender mode, and skill dormancy

Details for skill-router v1.2.0 (user order, 2026-11-30, from a Facebook
video about Anthropic's "Claude Code Setup" Automatic Recommender).

## 1. Size every request first (effort tiers)

Classify before acting; execute at the cheapest tier that can succeed.
Escalate only when the cheaper tier actually fails or the stakes demand it.

| Tier | Shape | How to run it |
|---|---|---|
| **S — trivial** | One step, one answer/action, reversible | Direct answer/action. No skill search, no subagents, no team. |
| **M — standard** | A few steps, one domain, reversible | Light routing: search catalog, 1 primary skill, solo execution, verify result. |
| **L — complex** | Multi-step, multi-domain, or research-heavy | Full routing + research-first + model-team distribution with cross-review + todo tracking. |
| **XL — very complex** | Irreversible, production, or high-stakes | L + plan discussed with browser agents before execution (standing user rule) + checkpoints + explicit PASS_REAL vs PASS_SIMULATED verification. |

Rules:
- Default down, escalate on evidence. A failed cheap attempt is data,
  not a reason to have started expensive.
- Size is about the *work*, not the wording. A one-line request can be XL
  (e.g. "publish the skill"); a long message can be S (e.g. "give me the link").
- State the tier briefly when it shapes visible behavior (e.g. why no team
  was spun up for a trivial ask).

## 2. Recommender mode (Claude Code Setup pattern)

When starting a project or a non-trivial task, first *analyze context
without changing anything*, then recommend at most 1–2 items per area,
each with a one-line reason, and apply only what the task needs:

- **Hooks / automations** — crons, hooks, standing checks worth setting up.
- **Sub-agents** — specialist roles worth delegating to (reviewer, researcher...).
- **Skills / plugins** — the primary + supporting skills for this task.
- **MCP / connectors** — external services worth connecting for this task.

Never install or enable everything "just in case". The recommender's job
is to *narrow* the setup, not grow it. Recommendations the user declines
or the task doesn't need stay uninstalled.

## 3. Dormancy tiers for skills

Unused skills are noise: they slow routing, crowd search results, and
push the active catalog toward the E2BIG ceiling (~8,000 folders breaks
process spawns; ~4,740 proven safe). Skills sink deeper the less they
are used and the less useful they prove:

| Tier | Location | Rule |
|---|---|---|
| **0 — Core** | `~/workspace/custom-skills/` | Used constantly or load-bearing (build-tools, skill-router, model-team...). Always searchable. |
| **1 — Active** | `~/workspace/custom-skills/` | Used within ~30 days. Searchable; loaded only on a real match. |
| **2 — Dormant** | `~/workspace/skills-archive/dormant/` | No use in ~30–90 days, or repeatedly passed over for a better primary. Out of the active catalog; restored on demand when a task needs it. |
| **3 — Deep dormant** | `~/workspace/skills-archive/deep/` | No use in 90+ days, empty/stub body, or zero proven usefulness. Restored only by explicit need. |
| **Archive** | `~/workspace/skills-archive/awesome/` | Bulk-imported overflow never activated. Pull individually only. |

Mechanics:
- **Usage ledger:** `~/workspace/custom-skills/skill-router/usage-ledger.md`.
  Every time routing picks a skill, record date + count there. No record =
  no evidence of use.
- **Review:** opportunistic, at routing time and during catalog work —
  no scheduled job while the user is in idle mode. When reviewing, check
  the ledger, then move skills down a tier; never move a skill up without
  a recorded use.
- **Restore:** `mv ~/workspace/skills-archive/<tier>/<skill> ~/workspace/custom-skills/`,
  then verify with `muse.skill_search`. Restoring counts as a use.
- **Never delete** for dormancy. Moving is reversible; deletion is not.
- Keep the active catalog well below 8,000 folders at all times.

### First dormancy pass (2026-11-30)
177 stub skills (SKILL.md 0 bytes, total .md content <200 B — unroutable
by definition) moved from active catalog to `skills-archive/deep/`.
Manifest: `~/workspace/skills-archive/deep/MANIFEST-2026-11-30.txt`.
Active catalog: 4,718 → 4,541 folders.
