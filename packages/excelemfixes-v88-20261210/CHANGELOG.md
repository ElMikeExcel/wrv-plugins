# ExcelEMFixes v88 — CHANGELOG

Single-version increment v87 -> v88 on the cumulative ExcelEMFixes
lineage. v88 adds the per-player Rewards Inbox view choice. Filed for
install Dec 10, 2026 (packet PENDING-HELD at deposit time, gated on
the mirror test of this exact jar); not yet installed at deposit time.

## Added
- Rewards Inbox view choice: a View button inside /rewards switches
  between the chest view (real items in real slots, hover lore) and
  the list view (form list). The choice is persisted per player
  (ViewMode + ViewChoiceStore).
- Defaults: Java players start in chest view, Bedrock players start
  in list view. One shared menu definition drives both views
  (InboxMenuModel: view toggle button + list-view entries, pure model).
- List view uses the TapDetails plugin when it is installed
  (soft-depend, reflection-only TapDetailsBridge): first tap on an
  entry shows its details, Select claims it. Without TapDetails the
  list view claims directly on tap, exactly as v87 did.
- Config: new key `view-toggle: true` under modules.rewards-inbox
  (the only config delta vs v87). plugin.yml gains softdepend
  TapDetails. MenuRenderer gains openRootChest (force chest view) and
  an isBedrockPlayer accessor (additive, shared renderer).

## Unchanged / safety
- Claim everything keeps its confirm screen in both views.
- Protected delivery paths are byte-identical to v86/v87 (verified by
  RewardsInboxWiringTest): ExcelDropsModule / StateStore / Delivery,
  gearsets ClaimRouter / ClaimVerification / GearSetGrantService /
  VaultService / FarmableGrantService. Exactly-once claims unchanged.
- No ExcelMenu change: the rewards_inbox.yml drop-in is byte-identical
  to the v87-installed file. No TapDetails change.
- Rollback = restore the v87 jar and remove the view-toggle key.

## Tests (canonical VM library set, Dec 10, 2026)
- RewardsInboxHarness: 83/83 PASS.
- RewardsInboxWiringTest: 36/36 PASS (includes the v86 protected-path
  byte-identity checks above).
- Build deterministic: two consecutive builds byte-identical.

## Jar
- ExcelEMFixes-v88.jar — 1,542,021 B — SHA-256
  7ee126863ceb23881eb686c50b69ad1a1a7400b15d18e68bf46b7943e4eb3506
