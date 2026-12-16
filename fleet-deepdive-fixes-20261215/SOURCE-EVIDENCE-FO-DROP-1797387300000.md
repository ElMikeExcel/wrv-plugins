# EVIDENCE — FO-DROP-1797387300000
Task: Deep-dive fixes (successor-spawn, seat-session starvation, dedup) from BRIEF-DEEPDIVE-001.
Build hashes (fleet code, sha256):
- deepdive_fixes.py d81a255157b915b3932d1e8d7fc65606770fd2411d2dbc607c584a4cbe19f658
- ledger_lib.py a56484ab24593e23a16841e63d9150f182c3f3456b6862172346bb84118572d5
- drop_ingest.py 0abc0fa86f4514e2acc059a68b75f59e79b6971edaf5092eec8cea716b254eb1
- picker.py 2a5086b163c46d774bd090540675bd33c194e9a64adfda27f772ad9dc27f6ae4
LEG successor-relay-as-parent-step proven on build a56484ab at 2026-12-16T03:20:00+00:00
LEG seat-queue-waiting-age-circular proven on build d81a2551 at 2026-12-16T03:20:00+00:00
LEG deliverable-dedup-g4-merge proven on build 0abc0fa8 at 2026-12-16T03:20:00+00:00
LEG tests proven on build d81a2551 at 2026-12-16T03:22:00+00:00
What was applied:
1. deepdive_fixes.py (new): is_relay_transition, Ledger.advance_step (ledger_lib), relay-only next refused in validate_next_decl — relay steps advance the parent row, never mint successors; terminal close still requires deliverable evidence (existing gate).
2. seat_queue()/run_waiting_age() wired into picker.py every cycle: seat-session rows stamped seat_queue (live verified: ExcelDrops retest -> parent-seat age 142.6h, CB3 FO-DROP-1797057491637 -> duet age 92.6h); waiting-age alarm >24h fires regardless of cutoff_deaths (None/0 specimens verified). circular_blocker_reason enforced in validate_blocker (ATTENDED-DONE.txt + event:<...-session> specimens refused). install_window_blocker() = event blocker event:server-empty; live-stamped on Primis rollout row NX-FO-DROP-1797351600000-INSTALL-WINDOW-* (verified in ledger).
3. deliverable_key() dedup in drop_ingest (artifact-hash keyed): G4 pair both map to artifact:ea47944c:irisbody; live merge done — NX-FO-DROP-1797375225279-FOLLOW-ON-* set Done with merged_into=FO-DROP-1797376958568, canonical row stamped deliverable_key. apply_outbox_report() read-back implemented + unit-tested; the BodyGuard v2 report file itself lives on the Homebase pipe tree (not present on this VM), so no live read-back stamp was applied — mechanism proven in test_deepdive_fixes.py case 7.
Tests: test_deepdive_fixes.py ALL PASS (11 checks); existing suites pass: test_no_done_without_next, test_drop_ingest, test_mint_dedupe, test_blocker_recheck_evaluability, test_cutoff_escalation, test_successor_class_dedupe, test_seal_after_substance.
Paperwork still owed: full README/write-up + GitHub deposit of fleet changes — filed as follow-on drop before sealing.
