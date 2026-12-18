# ExcelEMFixes v89 — CHANGELOG

Single-version increment v88 -> v89 on the cumulative ExcelEMFixes
lineage. v89 carries the full v88 Rewards Inbox view choice plus a
Bedrock async hand-off fix. Filed for install Dec 11, 2026 (packet
PENDING-HELD at deposit time, gated on the mirror retest of this
exact jar); v88 was never installed — the live line goes v87 -> v89.

## Fixed
- Bedrock Rewards Inbox list taps that open a screen now work in
  both list styles (TapDetails details-first and direct-claim).
  Root cause: Bedrock form callbacks arrive off the Bukkit main
  thread on both form hosts; v88's list-select, shared-form action,
  and hand-off paths opened/closed inventories inline and threw
  IllegalStateException. v89 re-dispatches those hand-offs onto the
  main thread (handleListSelect / handleAction / handOff sites in
  RewardsInboxModule).

## Added (carried from v88, first shipped in v89)
- Rewards Inbox view choice: a View button inside /rewards switches
  between the chest view (real items in real slots, hover lore) and
  the list view (form list). The choice is persisted per player
  (ViewMode + ViewChoiceStore).
- Defaults: Java players start in chest view, Bedrock players start
  in list view. One shared menu definition drives both views.
- List view uses the TapDetails plugin when installed (soft-depend,
  reflection-only bridge): first tap shows details, Select claims.
  Without TapDetails the list view claims directly on tap, exactly
  as v87 did.
- Config: new key `view-toggle: true` under modules.rewards-inbox
  (the only config delta vs v87).

## Unchanged / safety
- Claim everything keeps its confirm screen in both views.
- Protected delivery paths are byte-identical to v86/v87 (verified
  by RewardsInboxWiringTest): ExcelDropsModule / StateStore /
  Delivery, gearsets ClaimRouter / ClaimVerification /
  GearSetGrantService / VaultService / FarmableGrantService.
  Exactly-once claims unchanged.
- No ExcelMenu change: the rewards_inbox.yml drop-in is
  byte-identical to the v87-installed file. No TapDetails change.
- Rollback = restore the v87 jar and remove the view-toggle key.

## Tests (canonical VM library set, Dec 11, 2026)
- RewardsInboxHarness: 83/83 PASS.
- RewardsInboxWiringTest: 40/40 PASS (includes 4 new v89
  re-dispatch checks + the v86 protected-path byte-identity checks).
- Full suite: 2703 passed / 9 pre-existing harness fails (unrelated).
- Build deterministic: two consecutive builds byte-identical.
