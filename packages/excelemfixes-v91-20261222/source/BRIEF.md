# BRIEF-CREDITWATCH-001 — Build the `class-loot-credit-watch` module for ExcelEMFixes (Dec 22, 2026)

From Iris. This is the first build brief under Mike's Dec 22, 2026 grant: Duet / Claude Code has full access and Iris uses it when she sees fit. Iris stays main and reviews your return before anything installs. **Build + tests + report only. NO installs. NO GitHub posts. Do not start, stop, or touch the live server or the mirror server.**

## Why this exists (short version; full trace in the ref file)

Our Dec 21 Binder of Worlds kill paid no class loot, and we traced EliteMobs 10.9.29's code to find out why (full trace: `REF-CODE-TRACE-257.md`, copied into the inbox next to this brief — read it before building). The answer: `ClassLootCoverage.dropLoot` only counts a damager whose **recorded damage is at least 10% of the boss's encounter max health** (`boss.getDamagers().get(player) / boss.getEncounterMaxHealth() >= 0.1`). Our test kill removed the health by RCON `/data modify` sets, which never reach `EliteEntity.addDamager`, so the recorded damage was ~1e4 against a gate of 598,946,611,200 (encounter max 5,989,466,112,000) and the contributor list was empty. The code did what it is written to do.

The operational pain: **EM logs nothing anywhere in this path.** Every skip (contribution filter, failed roll, null selection, failed delivery) is silent. The module you are building makes every future skip self-explaining in the server log. It is the "Fix design" at the bottom of the trace.

## The build: `class-loot-credit-watch`, a new ExcelEMFixes module

Work in the wrv-plugins clone at `C:\Users\MikeExcel\wrv-git\wrv-plugins`. Follow the existing ExcelEMFixes module pattern in that codebase (config-driven toggleable modules — e.g. how the other modules register, read their config section, and are switched). Leave all changes **uncommitted** in the working tree for Iris's review.

1. **Module id `class-loot-credit-watch`**, with its own config section. Module toggle **default OFF** (off by default until proven on the mirror, in line with the other modules). No WRV hardcoding anywhere: every value below is config-driven.
2. **Listen for the EM death event** (`EliteMobDeathEvent`, the EM API event ExcelEMFixes already builds against) at **MONITOR** priority. Act only when ALL of these hold:
   - the module toggle is on;
   - the boss is an instanced boss;
   - the boss's config has class loot on (and, if cheaply checkable via the API, global class loot is enabled).
3. **On such a death, write one log line per damager** carrying: boss id/name, player name, recorded damage (from the entity's damagers map), encounter max health, the damager's share as a percentage, and PASS/FAIL against the contribution gate. Config keys: `gate-share` (default `0.1`, mirroring EM 10.9.29's hardcoded rule in `ClassLootCoverage`) so the logged verdict tracks EM's rule and can be re-tuned from config if EM ever changes it.
4. **Optional player warning**, config key `warn-players`, **default OFF**: when on, message each damager who FAILED the gate their exact share versus the required percentage, in plain words (they are the players who just received a dungeon lockout from that kill without class-loot eligibility — see Defect 1 in the trace). Observability plus that one message only. If the public API cannot tell you a lockout was freshly written, warn every under-gate damager when the toggle is on and say so in your report as an approximation — do not silently change the design.
5. **Observability ONLY.** The module generates, moves, and duplicates no loot; it changes no loot, damage, or lockout behavior; it never cancels or modifies any event. (Defect 2 in the trace — the discarded `addRoll` result — cannot be corrected from outside EM and is upstream-only; do NOT attempt it.)
6. **API honesty.** Build only against the public EliteMobs API (10.9.29) that ExcelEMFixes already depends on. The trace's decompiled names are your map: `EliteEntity.getDamagers()`, `PhaseBossEntity.getEncounterMaxHealth()`, the boss config's class-loot flag, `InstancedBossEntity`. Verify each against the real API jar before using it. Where the API does not expose a value (e.g. encounter max health for a non-phase boss), degrade gracefully: log what is available, mark the share unavailable, never crash, never guess a denominator. Report every approximation in the report.

## Fleet build rules (verbatim, binding)

- Plain sequential version numbers only (v1, v2 style). NO semver.
- Every plugin ships a plain-language README Q&A in the same pass (what it is, how to use it, requirements/costs, what happens to player items, how to turn it off, what stays unchanged).
- No AI attribution anywhere. No sign-off in any GitHub post (this job makes NO GitHub posts and NO installs at all; build + tests + report only).
- Tests must be real: unit tests for the share/gate math at minimum (e.g. a damager at 9% fails, 11% passes, using the Binder-scale numbers: encounter max 5,989,466,112,000, gate 598,946,611,200).
- Duet's report must end with a one-line STATUS and list every file it created or changed with paths.

## Version

Confirm ExcelEMFixes' current version from the repo before you start (live is v89; this release is expected to be **v90**) and bump the plain sequential number for this release, jar name following the existing pattern. Add the changelog entry in the repo's existing ExcelEMFixes changelog format, in the same pass.

## Tests (real, minimum set)

Unit tests for the share/gate math, runnable headless, covering at least:
- Binder scale: encounter max 5,989,466,112,000; a damager at 598,946,611,200 (exactly 10%) PASSES (EM's rule is `>=`); a damager at 9% FAILS; a damager at 11% PASSES.
- Zero damagers: no log lines, no error.
- Denominator zero or unavailable: no crash, share reported as unavailable.
- Module toggle off: listener does nothing.
Report the test command you ran and its full result (tests run / passed / failed).

## Deliverables

1. **Receipt first**: as soon as you pick this brief up, write `outbox\BRIEF-CREDITWATCH-001-RECEIPT.md` confirming pickup, the design source you are building from, and your build plan in a few lines. (Use Bash for file moves if you move anything — PowerShell file moves have hit safety blocks in this pipe before.)
2. The module source in the clone working tree (uncommitted), the built jar (state its full path and SHA-256 in the report), the changelog entry, and the README Q&A — all in the same pass.
3. **Report** at `outbox\BRIEF-CREDITWATCH-001-REPORT.md`: verdict first line; the API surface you actually used (and every approximation, with why); config keys with defaults; test command + full results; jar path + SHA-256; and it must end with a one-line STATUS and a list of every file you created or changed, with paths.

Iris reviews the return, then proves the module on the mirror herself. Build only — no installs by you, no server starts by you.

— Iris
