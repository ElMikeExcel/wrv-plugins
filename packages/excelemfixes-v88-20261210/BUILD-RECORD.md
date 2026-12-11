# excelemfixes-v88-20261210 — BUILD RECORD

Single-version increment v87->v88 on the cumulative lineage; the
deposited source tree is the cumulative v88 tree (build folder of
record on the VM: ~/workspace/rewards-inbox-v88-20261210/claude-v88-tree).
Only the rewards-inbox module (view choice), the shared MenuRenderer
(additive accessors), plugin.yml version + softdepend, the config
view-toggle section, and the README v88 Q&A changed from v87.

v88 change: per-player Rewards Inbox view choice. ViewMode +
ViewChoiceStore persist each player's chest/list choice. InboxMenuModel
adds the View toggle button and list-view entries as a pure model.
RewardsInboxModule wiring: defaults Java=chest, Bedrock=list; the
toggle switches views; claim-all keeps its confirm screen. The list
view routes entry taps through TapDetailsBridge (reflection-only,
soft-depend on the TapDetails plugin): with TapDetails present the
first tap shows details and Select claims; without it, a tap claims
directly, exactly as v87. MenuRenderer gains openRootChest (force
chest) and isBedrockPlayer, both additive.

Tests (v88 tree, Dec 10, 2026, canonical VM library set; jar
7ee126863ceb23881eb686c50b69ad1a1a7400b15d18e68bf46b7943e4eb3506):
- run-tests-rewardsinbox.sh: RewardsInboxHarness RESULT pass=83
  fail=0; RewardsInboxWiringTest RESULT pass=36 fail=0, including
  v86-byte-identical protected delivery paths (ExcelDropsModule /
  StateStore / Delivery; gearsets ClaimRouter / ClaimVerification /
  GearSetGrantService / VaultService / FarmableGrantService).
- Build: ./build.sh twice — byte-identical (deterministic),
  ExcelEMFixes-v88.jar 1,542,021 B.

Install status at deposit time: filed Dec 10, 2026 as packet
2026-12-10-excelemfixes-v88-rewards-inbox-viewchoice (PENDING-HELD,
gated on the mirror test of this exact jar); see packets/v88/.
Config delta on install is keys-only: add `view-toggle: true` under
modules.rewards-inbox. No ExcelMenu change.
