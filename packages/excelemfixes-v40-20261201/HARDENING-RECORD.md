# GEAR SETS — GRANT-SERVICE HARDENING RECORD

Wink Reyes Valley · Dec 1, 2026, ~2:33–2:50 AM CT · Worker lane for
Board Supervisor run 1288 addendum · Item P-GEAR-SETS-20261130
D228 drop: drop-1796113854854 · Defect record: RIG-PROOF.md (same folder)
No live-server work, no install, no MANIFEST filing, no sends, no GitHub push.

## Verdict: FIXED AND PROVEN (negative case); positive 0.5.8 case still owed

The grant service no longer ledgers on the dispatch boolean. Every
dispatch is verified by read-back of BossTrial's claims storage before
ledgering, failures log plainly and stay retryable, and poisoned
ledgers reconcile themselves at sweep time (plus on demand via
/gearsets reconcile).

## Design chosen + why

Read from the actual artifacts first:
- BossTrial claims storage is plugins/ExcelBossTrial/team-rewards.dat,
  a binary "TRW1" file owned by wrv.rewards.TeamRewardLedger (verified
  in the 0.5.7 jar + a real capture, seal-audit 2026-10-31). Claims are
  records (id, encounterId, planId, player UUID, units, state, attempt);
  every stored claim's id is "<encounterId>/<playerUuid>" exactly once,
  state OWED → DELIVERED, and delivered claims stay in the file, so the
  per-player claim-id count is a lifetime count of stored claims.
  Console grantclaim claims follow the same shape ("console-grant:…").
- There is NO BossTrial API for foreign plugins to query claims, and
  the item payload inside a claim is the built item's NBT, not the loot
  filename — per-piece identity is not recoverable from the file.
- BossTrial persists a stored claim synchronously inside its command
  handling (win() → persist()), so a file read immediately after
  dispatchCommand returns is the true post-state. No polling needed.

Chosen shape (the brief's option (a), count-based read-back):
- LANDING: snapshot the player's claim-record count (occurrences of
  "/<uuid>" in team-rewards.dat) before dispatch; ledger ONLY when the
  count is strictly higher after dispatch. A usage-line rejection
  (missing/disabled emloot form) writes nothing → count unmoved → NOT
  ledgered, plain failure line, retryable next sweep. Fail-closed: an
  absent/unreadable claims file reads as zero records.
- RECONCILE (already-poisoned ledgers): phantom excess =
  max(0, ledgerTotal(player) − claimRecords(player)). Sweeps run
  reconcile before granting; /gearsets reconcile [player] runs it on
  demand (no argument = every ledgered player). Only the excess is
  removed, newest-first (reverse registry order, highest slot first),
  each removal logged, ledger saved. Stated limitation: phantoms are
  masked when the player holds at least as many unrelated boss claims
  as phantom entries — reconcile is a floor, not a per-piece audit
  (per-piece audit is impossible from the file format, above).
- Config: grant.verify-claim-landing (default true) in config.yml,
  documented in plain language. Off restores pre-hardening behaviour.
- Pre-flight probe (brief's option (b)) was NOT adopted as the primary
  mechanism: there is no side-effect-free way to probe the emloot form
  (a probe would have to grant something), and the read-back alone
  covers every rejection shape (missing form, disabled, bad file).

## Files changed (all under emfixes-v40-gearsets/)

- NEW src/src/excelemfixes/gearsets/grant/ClaimVerification.java —
  pure, testable count/landed/phantomExcess logic over raw file bytes.
- src/src/excelemfixes/gearsets/grant/GearSetGrantService.java —
  claims-file resolution (sibling ExcelBossTrial folder, load-order
  independent), before/after read-back bracket around every dispatch,
  plain "GEAR-SETS grant FAILED … NOT ledgered; the next sweep retries
  it." line, reconcilePlayer/reconcileAll, sweep-time reconcile.
- src/src/excelemfixes/gearsets/grant/GrantLedger.java —
  removeGranted, grantCountForPlayer, playerUuids.
- src/src/excelemfixes/gearsets/GearSetsModule.java — passes
  verify-claim-landing from config; /gearsets reconcile [player]
  subcommand (console/op); usage string updated.
- src/config.yml — grant.verify-claim-landing: true with the
  plain-language explanation block.
- src/tests/com/winkreyes/excelemfixes/GearSetGrantTest.java — +17
  checks (synthetic TRW1-shaped bytes: counting, no-double-count of
  unit ids, landed true/false incl. the 0.5.7 usage-line shape,
  phantom excess incl. rig case 4/0, ledger removal + persistence).
- run-tests.sh — ClaimVerification.java added to the compile list.
- PUSH-NOTES.md — updated: hardened jar supersedes 4d74e36a… in the
  PR #339 records plan.

## Tests

- Full run-tests.sh: exit 0. GearSetGrantTest 38/38 (was 21/21),
  GearSetsTest 19/19, main suite + bedrock suites green
  (log: /tmp/run-tests-hardened.log at run time).

## Jar

- ExcelEMFixes-v40.jar — 851,210 B
- SHA-256 df4a353acbf48d4533b394afa12874f0477e082f949e7f8349496ac956003643
- Supersedes 847,573 B / 4d74e36a53bdebf730c1f8dd7f458ddba21fba86541c925c7844f32213d0ca8b
  (the jar named in PR #339's pending records update — NOT pushed
  from this seat; PUSH-NOTES.md carries the updated plan).

## Proof

- Mirror boot (plain v40 mirror, hardened jar): Done (109.198s),
  SEVERE 0, "Gear Sets grant service ready - ledger holds 0 granted
  pieces", /gearsets status answered from console.
- BossTrial 0.5.7 NEGATIVE rig re-run (rig-hardened/ in this folder;
  log hardened-rig.log; BossTrial = the Nov 16 live pull 0.5.7, which
  has no emloot form; the rig-proof's own poisoned ledger with 4
  phantom Pontis entries staged in):
  - Boot: Done (78.594s), SEVERE 0, "ledger holds 4 granted pieces".
  - Join sweep: reconcile removed ALL 4 phantom entries (one WARN
    line each, newest-first 3→0); the 4 re-attempted dispatches each
    logged the plain GEAR-SETS grant FAILED line and ledgered NOTHING.
  - /gearsets status: "0 piece(s) granted total". Ledger file on disk
    after the run: `players: {}`. No team-rewards.dat was created.
  - /gearsets reconcile RigPlayer after cleaning: 0 removed (command
    works, idempotent). Second sweep retried all 4 pieces and failed
    them plainly again — retryability proven, nothing double-anything.
- Still UNPROVEN (unchanged from RIG-PROOF.md): the positive case on
  BossTrial 0.5.8 (claim actually lands + ledgers + /bossrewards claim)
  and GK CLASS_LOOT construction — no 0.5.8 jar on this VM. Follow-on
  drop re-filed for the 0.5.8 rig re-proof; install stays behind it
  per the Supervisor's gate.
