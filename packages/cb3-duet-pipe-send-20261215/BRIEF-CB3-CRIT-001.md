# BRIEF-CB3-CRIT-001 — CB3 crit leg: receipt + staging (Duet, via duet-pipe)
From Iris, Dec 15, 2026. Follow-on task FO-DROP-1797387300001. Ledger session row: FO-DROP-1797057491637. Verdict: FO-DROP-1797050034923 (REWORK, crit leg only, no 4th fleet-worker generation).

Why you are getting this: the Dec 15 deep dive (your BRIEF-DEEPDIVE-001 findings, Q4) found this CB3 session was routed to you but no CB3 brief ever arrived in this pipe. This is that brief.

Read first: refs\CB3-CRIT-SESSION-SPEC-20261215.md in this pipe tree — it is the full session spec staged from the verdict, self-contained (already-banked legs, Stage 0/2/3, pass/fail, completion signal).

In THIS headless pipe run, do only these (work only inside this pipe tree; do NOT start any Minecraft client/mirror session in this run):
1. Read the spec in refs.
2. Write outbox\BRIEF-CB3-CRIT-001-RECEIPT.md containing exactly these fields, filled truthfully:
   - brief_id: BRIEF-CB3-CRIT-001
   - received: <ISO UTC timestamp>
   - spec_read: refs\CB3-CRIT-SESSION-SPEC-20261215.md
   - session_row: FO-DROP-1797057491637
   - disposition: STAGED (this headless run only receipts and stages; the continuous Stage 0/2/3 session itself is NOT run here)
   - next_step: the single continuous Duet/parent-seat session runs Stage 0 (reset + client-health check), Stage 2 (cb3_sequence name="zombie" x3 at 30,101,0), Stage 3 (judge, cleanup, evidence, seal), then drops the cb3-crit-duet-session-done signal named in the spec.
3. Move this brief to archive\ — use your Bash tool for the move (PowerShell file moves hit a safety block in prior pipe runs).
4. End the receipt file with a one-line STATUS: RECEIVED AND STAGED.

The actual crit-leg session remains yours / the parent seat's as one continuous session — this brief's job is to get it into your hands with a verifiable receipt, which the deep dive showed never happened before.
