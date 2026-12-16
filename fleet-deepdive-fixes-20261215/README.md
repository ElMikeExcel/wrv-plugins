# Fleet Deep-Dive Fixes — README / Write-Up

**What this is:** the records package for the three structural fleet fixes built under task **FO-DROP-1797387300000** (Dec 15, 2026, from BRIEF-DEEPDIVE-001 / FINDINGS-FROM-DUET.md), plus the full write-up of what each fix does and why. This paperwork package was filed by follow-on task **FO-DROP-1797390952537**.

**Source evidence:** `SOURCE-EVIDENCE-FO-DROP-1797387300000.md` in this folder is the substance evidence from the build task (legs banked, live-ledger effects, test results).

## Files in this package

| File | Role |
|---|---|
| `deepdive_fixes.py` | New module (240 lines). Pure helpers for all three fixes. |
| `ledger_lib.py` | Wiring: relay-only `next` refusal, circular-blocker rejection, `Ledger.advance_step()`. |
| `drop_ingest.py` | Wiring: deliverable-key dedup at follow-on drop ingest. |
| `picker.py` | Wiring: seat queue + waiting-age alarm run every picker cycle. |
| `test_deepdive_fixes.py` | Test suite for the fixes (11 checks, isolated temp ledger). |

SHA-256 of the deposited builds (verified again at paperwork time, Dec 15, 2026 — all match the build evidence, and `test_deepdive_fixes.py` was re-run at paperwork time: **ALL PASS, 11/11**):

- `deepdive_fixes.py` — `d81a255157b915b3932d1e8d7fc65606770fd2411d2dbc607c584a4cbe19f658`
- `ledger_lib.py` — `a56484ab24593e23a16841e63d9150f182c3f3456b6862172346bb84118572d5`
- `drop_ingest.py` — `0abc0fa86f4514e2acc059a68b75f59e79b6971edaf5092eec8cea716b254eb1`
- `picker.py` — `2a5086b163c46d774bd090540675bd33c194e9a64adfda27f772ad9dc27f6ae4`
- `test_deepdive_fixes.py` — `2c4c1960240c21fe2d45e95c456251369cabfc804806cfd49bd46d1b6dd8d26e`

## Q&A

### What problem did this fix?

Three ways work was silently stalling or duplicating in the fleet ledger:

1. **Relay work minted fake successor rows.** Steps like "send the Duet brief", "hand off", "escalate", or "re-file" were being declared as a closing task's `next` successor. That minted a brand-new row for what is really just a step on the parent row, and let the parent close as if a deliverable existed when all that had happened was a hand-off.
2. **Seat-session rows starved invisibly.** Rows whose real work is an attended parent-seat or Duet session sat in Waiting with no queue of their own. The existing escalation alarm keyed on cutoff deaths, and these rows never die at a cutoff — they just wait — so the alarm never saw them (live specimens were aged 142.6h and 92.6h when found). Some of them also carried **circular blockers**: a recheck trigger that could only fire as a result of the row's own completion, so the blocker could never clear by construction.
3. **Duplicate rows for the same deliverable.** Drop-ingest dedup keyed on title/kind. Two rows for the same G4 driver deliverable (artifact hash `ea47944c`) had different titles — one mentioned "PR #381" — so both were minted and the same deposit work existed twice. Separately, Duet outbox reports were not being read back into the ledger row they reported on, so a finished Duet leg left no trace on its row.

### Fix 1 — Relay as a step on the parent row (`deepdive_fixes.is_relay_transition`, `ledger_lib`)

- `is_relay_transition(kind, title)` recognizes relay work by kind (`relay`, `handoff`, `hand-off`, `escalation`, `escalate`, `send-brief`, `re-file`, `refile`, `triage-relay`) or by title prefix (`send brief`, `hand off`, `escalate`, `re-file`, `parent seat: send`, `relay`, "duet handoff" in the first 40 chars, and similar).
- `ledger_lib.validate_next_decl` now **refuses a relay-only `next` declaration** at Done time: "relay-only next refused: 'send brief'/'hand off'/'escalate'/'re-file' are state transitions on the parent row, not successor rows (deepdive fix 1) — advance the parent with advance_step instead of closing it".
- The replacement is `Ledger.advance_step(task, step_title)`: it appends `{at, step}` to the row's `step_history`, sets `current_step`, logs a `step-advance` event, and **does not change the row's state and does not mint any row**. An empty step title is refused.
- Terminal close is unchanged in one important way: a row still closes only with deliverable evidence (the pre-existing evidence gate) plus a terminal, non-relay `next` declaration. A relay can no longer substitute for either.

### Fix 2 — Seat queue, waiting-age alarm, circular blockers, install-window model (`deepdive_fixes`, wired in `picker.py` and `ledger_lib.py`)

- **Seat queue** — `is_seat_session_row(task)` classifies a Waiting/Doing row as `parent-seat` or `duet` when its blocker/title shows the real work is an attended session (parent-seat / attended wording, Duet session wording, or a session-class row carrying a blocker). `seat_queue(tasks)` returns `[{id, seat, age_hours}]`. `run_waiting_age()` stamps `seat_queue` on each such row and logs a `seat-queue` event. Live effect at build time: the ExcelDrops retest row was stamped parent-seat (age 142.6h) and CB3 row FO-DROP-1797057491637 was stamped duet (age 92.6h).
- **Waiting-age alarm** — `waiting_age_alarms(tasks)` returns every Waiting row older than **24h** (`WAITING_AGE_ALARM_H = 24.0`), computed from `created_at` (falling back to `state_changed_at`), **regardless of `cutoff_deaths`** — including `0` and `None`, which is exactly the blind spot that starved the seat rows. `run_waiting_age()` stamps `waiting_age_escalated_at` / `waiting_age_hours` and logs a `WAITING-AGE ALARM` event, at most once per 24h per row.
- **Picker wiring** — `picker.py` calls `run_waiting_age(led, now=now)` every cycle inside its own try/except (a failure logs `DEEPDIVE-AGE-ERROR` and never kills picking), and feeds each action line.
- **Circular blocker rejection** — `circular_blocker_reason(blocker, task_id, title)` returns a reason when a blocker's recheck can only fire after the row itself completes: the trigger/unblock file names the row's own id; the unblock file is the row's own attended-run output (`ATTENDED-DONE.txt` / `attended_done.txt`); or an `event:<...-session>` / `event:<...-duet-session>` trigger **is** the attended session the row itself requests. `ledger_lib.validate_blocker` enforces it and raises `BLOCKED REFUSED for <id>: circular blocker — <reason> (deepdive fix 2, FO-DROP-1797387300000)`. Both live specimens (the `ATTENDED-DONE.txt` blocker and the CB3 `event:cb3-crit-duet-session` blocker) are refused by the tests.
- **Install-window blocker model** — `install_window_blocker()` returns a real, evaluable blocker for "verified-empty install window": `{type: "event", name: "verified-empty install window (0 players)", recheck_trigger: "event:server-empty"}`. Waiting for an empty server is now a script-testable event blocker instead of `blocker=None` dying at a cutoff. At build time this was live-stamped on the Primis rollout install-window row.

### Fix 3 — Deliverable-key dedup + Duet outbox read-back (`deepdive_fixes`, wired in `drop_ingest.py`)

- `deliverable_key(title, note, source, explicit)` keys a row/drop on its **actual deliverable**, in priority order: an explicit key; an artifact hash (7–40 hex chars containing both letters and digits, with a known context token — `irisbody`, `g4`, `bodyguard`, `exceldrops` — appended when present, e.g. `artifact:ea47944c:irisbody`); a diff/jar/zip filename (`file:<name>`); otherwise a normalized core title with relay prefixes and PR phrasing stripped (`title:<core>`).
- `drop_ingest` computes the key for every incoming drop (`_deliverable_key_for`), stamps it on the minted row as `deliverable_key`, and `_is_duplicate` treats a Waiting/Doing row with the same strong key (`artifact:` / `file:` / `explicit:`) as a duplicate. The G4 pair — "Deposit the adopted canonical G4 driver (ea47944c) plus g4_proof-yawsync.diff…" vs "Deposit adopted canonical G4 driver ea47944c + yawsync diff into IrisBody records PR #381 via Homebase git" — maps to **one** key, and the second drop ingests as a DUPLICATE.
- **Live merge at build time:** the duplicate G4 row (NX-FO-DROP-1797375225279-FOLLOW-ON-*) was set Done with `merged_into=FO-DROP-1797376958568`, and the canonical row was stamped with its `deliverable_key`.
- **Outbox read-back** — `apply_outbox_report(task, report_text, report_path)` reflects a Duet outbox report into its ledger row: stamps `duet_report_seen_at` and `duet_report_path`, extracts `duet_report_summary` (first PASS/sha-bearing line, else first line, capped 300 chars), records `duet_report_remaining` when the report names a remaining/live/attended leg, and appends a `[duet outbox read-back <timestamp>: <summary>]` marker to the row note (once). It **does not close the row** — closure still needs the deliverable. Honest limit from the build evidence: the mechanism is implemented and unit-tested (test case 7), but the BodyGuard v2 report file itself lives on the Homebase pipe tree and was not present on the build VM, so no live read-back stamp was applied at build time.

### How do I run the tests?

```
cd <fleet dir>
python3 test_deepdive_fixes.py
```

The suite runs against an isolated temp copy of the fleet code and its own temp ledger — it never touches the live ledger. It prints one PASS/FAIL line per check and `ALL PASS` at the end (exit 1 on any failure). The 11 checks cover: relay-only next refused; non-relay successor validates; `advance_step` keeps the row Doing with no new row; both circular specimens refused; install-window blocker accepted and evaluable; seat-queue classification of both specimens; waiting-age alarm firing at `cutoff_deaths` 0/None and not on a fresh row; the G4 pair mapping to one deliverable key; drop-ingest deduping the G4 pair to one row; and outbox read-back updating the row without closing it.

At build time the affected existing suites also passed: `test_no_done_without_next`, `test_drop_ingest`, `test_mint_dedupe`, `test_blocker_recheck_evaluability`, `test_cutoff_escalation`, `test_successor_class_dedupe`, `test_seal_after_substance`.

### What does it cost / require?

Nothing new to run: pure Python 3 standard library, no dependencies, no config, no install. The fixes live in the fleet code that the picker and ledger already run; the picker picks up the seat-queue/alarm pass on its next cycle.

### What happens to existing rows / data?

- No rows are deleted. The one live data change at build time was the G4 merge: the duplicate row was closed Done with `merged_into` pointing at the canonical row, which keeps the full history.
- Existing Waiting rows get `seat_queue` / waiting-age stamps added by the picker as it cycles; stamps are additive fields and events, not state changes.
- Blockers already on rows are not rewritten; circular rejection applies when a blocker is (re)validated through `validate_blocker`.

### How do I turn it off?

There is no config toggle — the fixes are code. To disable one leg, revert that leg's wiring: remove the `run_waiting_age` block in `picker.py` (seat queue + age alarm), the `is_relay_transition` check in `validate_next_decl` or the `circular_blocker_reason` check in `validate_blocker` in `ledger_lib.py`, or the deliverable-key branch of `_is_duplicate` in `drop_ingest.py` (title-based dedup remains as the fallback). `deepdive_fixes.py` itself is inert if nothing imports it. A full revert is restoring the pre-fix copies of the four wired files from Git history.

### What stays unchanged?

- The evidence gate for terminal Done, the D210 blocker types, generation/lease/heartbeat rules, and the seal-after-substance close-out order — none of these changed.
- Title/kind dedup in drop-ingest still runs as the fallback after the deliverable-key check.
- Outbox read-back never closes a row; seat-queue stamping never changes a row's state; `advance_step` never mints a row.

— Mike (WRV)
