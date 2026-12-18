# excelemfixes-v89-20261211 — BUILD RECORD

Single-version increment v88->v89 on the cumulative lineage; the
deposited source tree is the cumulative v89 tree (build folder of
record on the VM: ~/workspace/rewards-inbox-v89-20261211/claude-v89-tree).
v89 = the full v88 Rewards Inbox view choice PLUS the v89 async
hand-off fix. v88 was never installed; the install line goes
v87 -> v89 directly. Only 3 files differ v88<->v89: plugin.yml
(version), the ExcelEMFixes VERSION line, and RewardsInboxModule
(the fix).

v89 change: Bedrock form callbacks arrive off the Bukkit main
thread on BOTH form hosts (TapDetails + the shared Floodgate/Cumulus
form). v88's handleListSelect, and the shared-form handleAction /
handOff paths, opened/closed inventories inline, throwing
IllegalStateException (InventoryOpen/CloseEvent may only be
triggered synchronously) — Bedrock list taps that open a screen
failed. v89 re-dispatches those hand-offs onto the main thread
(isPrimaryThread check + Bukkit scheduler runTask) at the
handleListSelect / handleAction / handOff sites.

Tests (v89 tree, Dec 11, 2026, canonical VM library set; jar
02173417561df42ddd072cc6d5672a4e32b8655ceb833fe87792687b20d9af6e):
- RewardsInbox suites: RewardsInboxHarness 83/83 PASS;
  RewardsInboxWiringTest 40/40 PASS, including 4 new v89
  re-dispatch checks and v86-byte-identical protected delivery
  paths.
- Full run-tests.sh: 2703 passed, 9 failed — all 9 pre-existing
  harness artifacts unrelated to v89 (8x deploy/*.yml cwd
  expectations + 1 stale v79 plugin.yml version expectation).
- Build: ./build.sh twice — byte-identical (deterministic),
  ExcelEMFixes-v89.jar 1,542,426 B.

Install status at deposit time: filed Dec 11, 2026 as packet
2026-12-11-excelemfixes-v89-rewards-inbox-asyncfix (PENDING-HELD,
gated on the mirror retest of this exact jar); see packets/v89/.
Config delta on install is keys-only: add `view-toggle: true` under
modules.rewards-inbox (carried from v88, the only new key vs v87).
No ExcelMenu change (rewards_inbox.yml byte-identical to the
v87-installed drop-in, SHA-256
cb4597e3e4894321e9d0cf471a1a9c683221455ee90223475797b54d96c63d28).
Desk review PASS: ~/workspace/rewards-inbox-v89-20261211/REVIEW.md.
