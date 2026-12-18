# GEAR SETS — GRANT-SERVICE EXACTLY-ONCE FIX RECORD

Wink Reyes Valley · Dec 1, 2026, ~3:04–3:23 AM CT · Worker lane for
Board Supervisor run 1288 addendum · Item P-GEAR-SETS-20261130
D228 drop-1796115761333 · Defect record: RIG-PROOF-058.md (same folder)
No live-server work, no install, no MANIFEST filing, no sends,
no GitHub push (PUSH-NOTES.md updated for the Homebase lane).

## HEADLINE VERDICT: FIXED AND RE-PROVEN — exactly-once holds end to end

Cold-start sequence on the rig-058 composition (BossTrial
0.5.9): **4 Pontis claims, 4 ledger entries, no duplicates
after restart** — claims file frozen at 32 uuid-hits (8 claims:
4 Pontis + 4 Goblin Kingdom direct-dispatch) through the
restart, the join sweep, a manual sweep, and a 20 s settle.

## Design

Defect (RIG-PROOF-058 A2): the hardened service ledgered only
when the claim count rose on the IMMEDIATE post-dispatch read.
On a cold claims file BossTrial's emloot persist lags that
read, so landed grants read as FAILED, stayed unledgered, and
were re-granted next boot (12 claims vs a 4-entry ledger).

First approach (built, unit-proven, RIG-FAILED — recorded so
it is not retried): poll the file with Thread.sleep(250 ms)
on the dispatch thread up to the window. Rig result: 5 Pontis
claims vs a 3-entry ledger. The log showed why — BossTrial's
grant/persist completes on a LATER main-thread pass after
dispatchCommand returns, so sleeping on the main thread
starves the very work being waited for: the window expired
while the granted claim sat queued behind it, and the claim
landed unledgered the moment the sweep returned. The lag in
the original 058 proof has the same shape.

Shipped approach (the one switch): SCHEDULER-DRIVEN deferred
verification, no sleeping anywhere.
- Dispatch + immediate read-back unchanged (warm fast path —
  pieces 1–3 of the re-proof granted and ledgered on it).
- On an immediate miss with dispatch success, the piece
  enters a PENDING queue instead of failing: baseline count
  recorded, PollTracker armed for grant.verify-poll-ms
  (default 4000 ms).
- A Bukkit scheduler task (every 10 ticks ≈ 500 ms) re-reads
  team-rewards.dat once per pending piece: count rose →
  ledger + grant log line, and the verifier chains the
  player's next sweep so the rest of the line follows in the
  same session; window expired with no rise → the plain
  GEAR-SETS grant FAILED line, nothing ledgered, retryable.
- While a piece is pending, the rest of its line waits and
  sweeps never re-dispatch it — count attribution stays
  unambiguous and the pending piece cannot be duplicated.
- Sweep stall: zero. Verification costs one file read per
  pending piece per half second, off the sweep path entirely
  (this replaces the earlier per-piece/shared-window sleep
  designs; neither ships).
- Fail-closed preserved: unreadable/absent claims file reads
  as zero; verify-poll-ms 0 restores immediate-read-only
  behaviour; reconcile behaviour unchanged.

## Files changed (all under emfixes-v40-gearsets/)

- src/src/excelemfixes/gearsets/grant/ClaimVerification.java —
  PollTracker/PollState (the window as a tick-driven state
  machine) + awaitLanded/maxPolls bounded-poll primitives
  (sleeping form retained for plain-JVM callers/tests only,
  with the main-thread warning in its javadoc); stale
  "persists synchronously / no polling needed" premise
  corrected in the class header.
- src/src/excelemfixes/gearsets/grant/GearSetGrantService.java —
  pending queue + scheduler verifier (processPendingGrants),
  pending registration on immediate miss, hasPending guard in
  the grant loop, ledgerPiece helper (immediate + deferred
  paths share it), verifyPollMs constructor arg (clamped
  0–30 s).
- src/src/excelemfixes/gearsets/GearSetsModule.java — reads
  grant.verify-poll-ms and passes it to the service.
- src/config.yml — grant.verify-poll-ms: 4000 with the
  plain-language explanation block.
- src/tests/com/winkreyes/excelemfixes/GearSetGrantTest.java —
  +16 checks (38 → 54): count rises mid-window → landed +
  ledgers exactly once; count never rises → FAILED after the
  full window, nothing ledgered; window arithmetic; zero
  budget = pre-fix behaviour; shared-budget accounting;
  PollTracker WAITING → LANDED and WAITING → FAILED paths.

## Tests

- Full run-tests.sh: exit 0. GearSetGrantTest 54/54 (was
  38/38), GearSetsTest 19/19, main suite 2723/0, bedrock
  suites green (log: /tmp/run-tests-eo2.log at run time).

## Jar

- ExcelEMFixes-v40.jar — 857,615 B
- SHA-256 ff881cfc6ab5db62890b0d3e0d79e9c6946a2e571c46dda2e5817f277ae3add5
- Supersedes 851,210 B / df4a353acbf48d4533b394afa12874f0477e082f949e7f8349496ac956003643
  (the hardened jar RIG-PROOF-058 tested) and the intermediate
  sleep-poll build 854,127 B / 63abae601449c6c99591449ca68abfa6e2990bc137617d65ea9172e59255615b
  (rig-failed, never a filing candidate).

## Cold-start re-proof (rig-eo/, copy of rig-058; BossTrial 0.5.9,
Paper 26.2, EM 10.9.8; claims file ABSENT at start, ledger
`players: {}`; staged Primis completion via carried ops.json,
same staging as the 058 proof). Claim counts are stored claims
for RigPlayer (uuid-hits ÷ 4, cross-checked vs BossTrial's own
grant log lines).

### Run A (rigeo.log, SEVERE 0)
- Join sweep (~3 s after join, EM registry cold): piece 0
  dispatched, immediate read missed → PENDING; window expired
  → plain FAILED line, ledger stayed empty, claims file still
  ABSENT at the driver's post-join check. (The dispatch was a
  genuine cold-registry refusal — fail-closed held.)
- Manual sweep 1: piece 0 PENDING again → count rose after
  1 poll (~500 ms) → ledgered ("appeared after 1 poll(s)"),
  verifier-chained sweep granted pieces 1–3 on the immediate
  fast path. Claims: 4 Pontis (16 hits). Ledger: 4 entries.
- Manual sweep 2: 0 routed; claims unchanged (16 hits).
- GK CLASS_LOOT direct dispatch ×4: +4 claims (32 hits) —
  construction still PASS, unchanged from 058.
- Run A final: team-rewards.dat 15,608 B, 8 claims
  (4 Pontis + 4 GK); ledger exactly the 4 Pontis entries.

### Run B — restart on Run A's persisted state (rigeob.log, SEVERE 0)
- Boot: "ledger holds 4 granted pieces"; claims carried over
  (15,608 B, 32 hits).
- Join sweep + 30 s: claims 32 hits, unchanged. Manual sweep:
  "0 piece(s) routed". +20 s settle: 32 hits, unchanged.
  /gearsets status: 4 pieces granted total.
- Final claims file SHA-256
  6c26c4cb87ee475159c53d404a8d30c7dba6cdeb04127365be23735271e520fa
  (identical size/count to Run A's final — no duplicate of
  any piece across the restart).

### Per-step claim + ledger counts
| Step | Pontis claims | GK claims | Ledger entries |
|---|---|---|---|
| Cold start | 0 | 0 | 0 |
| Join sweep (cold EM) | 0 | 0 | 0 (1 FAILED, retryable) |
| Manual sweep 1 | 4 | 0 | 4 (piece 0 via deferred poll) |
| Manual sweep 2 | 4 | 0 | 4 |
| GK direct ×4 | 4 | 4 | 4 |
| Restart + join sweep | 4 | 4 | 4 |
| Manual sweep B1 + settle | 4 | 4 | 4 |

## Evidence files (this folder)

- rig-eo/rigeo.log / rigeob.log — Run A / Run B server logs
- rig-eo/drivereo.out — driver step + claims counts (final
  combined output; Run A output in EXACTLY-ONCE run notes
  above is from drivereo.out at Run A completion)
- rig-proof-eo-ledger.yml — final gear-set-grants.yml
  (4 Pontis entries, source manual-sweep)
- rig-eo/plugins/ExcelBossTrial/team-rewards.dat — final
  claims file, 15,608 B, SHA-256 6c26c4cb… (above)

## Gate state

The RIG-PROOF-058 gate ("install stays gated on the poll fix
+ its re-proof") is now satisfied on the evidence above.
Filing/install remains the Supervisor's/failsafe's step —
follow-on drops written for the records update (PR #339 must
carry THIS jar) and the MANIFEST filing.
