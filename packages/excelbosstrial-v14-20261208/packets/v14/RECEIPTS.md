# RECEIPTS — ExcelBossTrial v14 packet

## Live premise (from the v13 install record, failsafe run 20261207-1022)
- Live jar: plugins/ExcelBossTrial-v13.jar, 518,824 B,
  sha256 a37a2f2627a210a766f0fba815913de2bc0af7ca8e73db34af06b8fe0fb18fc9
  (VM, PC-staged, landed, recheck and pull-back hashes all packet-exact
  in that run). This is the packet's live-jar gate.

## Build receipts (parent seat, Dec 8, 2026)
- Tree: ~/workspace/bosstrial-binder-fix-20261207/src-v14 at git 8e2c6be.
- Acceptance: compile-tree.sh — 111 src files compile rc=0; 112 test
  files; 112/112 harnesses PASS (incl. PhaseCarrySwapTest 19/19,
  GoneCloseSuppressionTest 25/25, CapExemptGateTest 11/11,
  PoolClampOverflowTest on the observed overflow value).
- Deterministic build: two independent jar builds byte-identical,
  sha256 6ecb890f6283f9f49569f2597b4e01a8fb5288db478a4826c3f5ce2c2072effd,
  522,265 B, jar date pinned 2026-10-28T00:00:00Z per package.sh.
