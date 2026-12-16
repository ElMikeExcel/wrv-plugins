# CB3 Duet-Pipe Send — Full Write-Up and Records Deposit

Task: FO-DROP-1797391175517 (paperwork follow-on for FO-DROP-1797387300001)
Date: 2026-12-15 (America/Chicago) / 2026-12-16 UTC
Origin task: FO-DROP-1797387300001 — "CB3 crit leg brief never sent to Duet — prepare and send it through duet-pipe, record Duet's receipt."

## What happened

The Dec 15, 2026 deep dive (Duet's BRIEF-DEEPDIVE-001 findings, Q4) found the CB3 crit-leg session had been routed to Duet but no CB3 brief had ever arrived in the duet-pipe. Origin task FO-DROP-1797387300001 closed that gap in one pass:

1. **Session spec staged in pipe refs.** CB3-CRIT-SESSION-SPEC-20261215.md was staged into the pipe's refs folder on Homebase. The spec is self-contained: source verdict FO-DROP-1797050034923 (DUET-VERDICT, REWORK — crit leg only, no 4th fleet-worker generation), the already-banked CB3 legs (re-staged base at 30,101,0, isolation 5/5 with zero WORLD_CHANGE, sprint DAMAGE x3, the cb3_sequence name="zombie" desk fix, holdJump confirmed), the remaining Stage 0/2/3 session plan, pass/fail criteria, the client-health risk note (prior client-launch.log ended "client exit code: -9"), and the mandatory completion signal (cb3-crit-duet-session-done).
   - sha256: 3f1ab726b0aafc5e9b8acd4aab0118742f3db28302a79f2129e2ae583c2fb1b0

2. **Brief placed in pipe inbox.** BRIEF-CB3-CRIT-001.md directed Duet, in that headless run only, to read the spec in refs, write the receipt to outbox, move the brief to archive, and NOT start any Minecraft session in that run.
   - sha256: 1183c88f1ca143c82ebf5761d12d5968a5478b8c81281d1a6aa7e63af4e3d685

3. **Headless fired via bridge.** The pipe was fired headless (claude -p, per the pipe README convention) through the cloud-to-Homebase bridge route.

4. **Duet receipt read back.** outbox\BRIEF-CB3-CRIT-001-RECEIPT.md was read back via bridge copy:
   - sha256: bdfbd7ee9939e5646526c90cf67b9a604aec67ca997964c02b58c79d5eb73321
   - brief_id: BRIEF-CB3-CRIT-001
   - received: 2026-12-16T03:18:55Z
   - spec_read: refs\CB3-CRIT-SESSION-SPEC-20261215.md
   - session_row: FO-DROP-1797057491637
   - disposition: STAGED
   - STATUS: RECEIVED AND STAGED
   - Archive verify: inbox count 0; archive contains BRIEF-CB3-CRIT-001.md.

## Verification performed for this paperwork (2026-12-16, this run)

Route used: the origin evidence record plus the local read-back copies banked in the origin work dir (the copies the origin worker itself read back from Homebase via bridge copy / PC Get-FileHash). Direct PC re-verification was not re-run in this paperwork pass; the origin record documents PC Get-FileHash read-backs matching for both the spec and the brief.

sha256sum over work-FO-DROP-1797387300001/ copies, re-run this pass — all three match the cited values exactly:
- BRIEF-CB3-CRIT-001.md — 1183c88f1ca143c82ebf5761d12d5968a5478b8c81281d1a6aa7e63af4e3d685 ✔
- CB3-CRIT-SESSION-SPEC-20261215.md — 3f1ab726b0aafc5e9b8acd4aab0118742f3db28302a79f2129e2ae583c2fb1b0 ✔
- BRIEF-CB3-CRIT-001-RECEIPT-readback.md — bdfbd7ee9939e5646526c90cf67b9a604aec67ca997964c02b58c79d5eb73321 ✔

Receipt content re-read this pass and matches the origin summary field for field (brief_id, received timestamp, spec_read, session_row, disposition STAGED, STATUS line).

## What this does NOT do

- The CB3 crit session itself (Stage 0 reset + client-health check, Stage 2 cb3_sequence name="zombie" x3 at 30,101,0, Stage 3 judge/cleanup/seal) was NOT run by the pipe send and NOT run by this paperwork task. It stays on its existing ledger row FO-DROP-1797057491637 (Waiting, D210 event blocker event:cb3-crit-duet-session-done). No duplicate row or drop was created for it.

## Records deposit

- Fleet records (this deposit): this work dir holds FULL-WRITEUP.md, EVIDENCE.md, PROGRESS.md, minimal-evidence.md, and byte-identical copies of the brief, the session spec, and the receipt read-back (hashes above).
- Origin records remain in work-FO-DROP-1797387300001/ (EVIDENCE.md, minimal-evidence.md, PROGRESS.md, and the same three artifacts).
- GitHub deposit: GitHub writes are Homebase-native-git only under this task's hard limits. This worker runs on the VM and has no Homebase native-git route in this run, so no GitHub deposit is claimed here. That leg is filed as a follow-on drop for a Homebase lane (see minimal-evidence.md).
