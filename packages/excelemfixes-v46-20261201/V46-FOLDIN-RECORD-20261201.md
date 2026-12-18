# V46 FOLD-IN RECORD - sweep-reply fix folded into the v46
# auto-register build (Dec 1, 2026)

Item: P-GEAR-SETS-MILESTONE-GRANTS-REWORK-20261201 (follow-on)
Lane: board-supervisor desk worker (fold-in), workflow
gearsets-sweep-reply-foldin. Desk work only - no install,
no panel action, nothing sent.
Evidence spec: SWEEP-REPLY-FIX-SPEC-20261201.md (this folder).

## The carrier build as found (auto-register rework)

Tree: emfixes-v46-gearsets-autoregister/. Changes vs the
v45 tree, verified by diff Dec 1, 2026 by this lane:
- gearsets/GearSetDefaults.java: Trickster's ships enabled
  (false -> true) + AUTO-REGISTER javadoc (Mike's direction,
  Dec 1, 2026, 1:07 PM CT): every set ships enabled; active
  state is to be decided at runtime by pack live state.
- gearsets/PackBinding.java, PackBindings.java,
  PackState.java: NEW pure types (pack bindings for all 9
  designed sets; pack-state verdict logic - ExcelExpansions
  released OR descriptor isEnabled).
- gearsets/grant/GearSetGrantDefaults.java: javadoc only.
- Everything else byte-identical to v45, including
  GearSetsModule.java and grant/GearSetGrantService.java
  (the spec section 5 precondition - re-verified by diff
  before editing: both files identical, so the spec's
  line-level changes applied verbatim, no adaptation).

## Folded in alongside it (this lane): the sweep-reply fix

Per SWEEP-REPLY-FIX-SPEC-20261201.md sections 3-4:
- NEW grant/SweepOutcome.java: pure record (routed +
  pendingInitiated) carrying the /gearsets sweep reply
  wording. With nothing pending the reply is byte-identical
  to the pre-fix wording; with a deferred piece it names
  the dispatched count as claim-verification pending
  instead of reporting a bare, wrong total.
- grant/GearSetGrantService.java: sweepPlayer and
  grantLineIfComplete now return SweepOutcome (pending
  count threaded through the deferred-verify branch);
  processPendingGrants companion fix - deferred landings
  now send the player the "You earned" notification
  (extracted notifyEarned helper, one per player + set)
  and the chained re-sweep's outcome is logged
  ("GEAR-SETS sweep (deferred chain) ... routed=...
  pending=...") instead of discarded.
- gearsets/GearSetsModule.java: the sweep reply is
  outcome.replyText(playerName); import added.
- Counts/wording/notification only. NO change to dispatch,
  verification, ledgering, reconcile, exactly-once, or
  milestone logic; no config or verify-window changes
  (spec section 3.5).

## What's New line (for the carrier build's surfaces pass)

"Gear Sets: the /gearsets sweep reply now reports pieces
that are still being verified accurately, instead of
leaving them out of the count."

## Tests + build (this lane, Dec 1, 2026)

- run-tests.sh: SweepOutcome.java added to the gear-sets
  javac group; GearSetGrantTest gained 5 SweepOutcome
  checks (pre-fix wording pin, leg-2 regression case,
  plus() aggregation, per-line max-pending invariant).
  GearSetGrantTest: 79 passed, 0 failed (was 74 in v45).
- Full harness: TestMain 2,847 passed (one known-flaky
  check, see result record); GearSetsTest 17 passed,
  2 failed - BOTH failures pre-date this fold-in and pin
  the OLD disabled-Trickster's behaviour the auto-register
  change deliberately replaced (carrier build's own test
  debt - see SWEEP-REPLY-FOLDIN-RESULT-20261201.md).
- build.sh: PASS (exit 0). Jar as produced by the tree's
  current build.sh: ExcelEMFixes-v45.jar, 905,733 B,
  SHA-256 aa37385bf7f3070e208fef2035383d9678d12f01b11e4556a58c10a53466c2fc
  (contains SweepOutcome.class + updated service/module).
  The v46 version bump (plugin.yml still reads v45;
  build.sh OUT still ExcelEMFixes-v45.jar) is part of the
  carrier build's outstanding completion, not this fold-in.

## Filing state: NOT FILED - blocked on carrier completion

No packet and no MANIFEST entry were created by this lane.
The carrier build is not yet in a fileable state (its own
suite fails on its own changed behaviour; the PackState
unit test its javadoc names does not exist; PackState /
PackBindings are not yet referenced by any runtime code;
no version bump, no carrier build record). Filing a
PENDING install entry now would misdescribe the build.
Full evidence: SWEEP-REPLY-FOLDIN-RESULT-20261201.md.
When the carrier build completes, ONE packet + MANIFEST
entry covers BOTH changes (auto-register + this fix);
this fix gets no separate version, packet, or window.
