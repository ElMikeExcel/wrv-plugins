# RECEIPTS - ExcelEMFixes v35 (ability hotbar swap)

This lane made NO live contact (desk build + local rig only,
per its brief: no live installs, no staging on Mike's account
while the probe session's inventory-swap flag is investigated).
The premises below are carried from the fleet's verified
records; the install window MUST re-pull fresh and STOP on
any mismatch, per standing gate discipline.

## Live jar premise (the outgoing jar at the swap)

- plugins/ExcelEMFixes-v34.jar - 724,568 B / SHA-256
  193792779ed6fd0568ce089c5e8ae54662c3bd75347d8c1355609b2277df1c06
  Source: the v34 install record (installed Nov 28, 2026,
  9:54 PM CT; byte-identical to the v34 packet's staged
  candidate, whose build this lane reproduced
  byte-identically from the copied v34 tree before
  modifying it - the v35 baseline check).

## Live config premise

- plugins/ExcelEMFixes/config.yml - 112,181 B / SHA-256
  e230ccdf0b27d4de7672e1168c444a86b09c0cbdb6393d8c38acebd6578918c5
  Source: the v34 packet's deploy-config.yml, placed at
  the v34 install (Nov 28, 2026, 9:54 PM CT) as live
  bytes + the gesture-input block. This lane's
  deploy-config was composed on those exact bytes
  (hash-verified at composition) plus the hotbar-swap
  block, diff-verified as +24 lines / 0 changed.
  NOTE: this config still carries the inert test-mode
  remnant section (dead text; no test-mode module
  exists in v32+). The v35 deploy-config preserves it
  untouched.

## EliteMobs premise (for the swap's read path)

- Live runs the EliteMobs 10.9.17 test build (jar file
  still named EliteMobs-10.9.10.jar, sha 594c74bb...,
  installed Nov 28, 2026 for issue #248). The swap
  reads EliteMobs only through the bedrock-abilities
  module's existing gateway (the same reflective seam
  v25-v34 ship), and every EM-facing assumption was
  re-verified against the 10.9.14 compile jar and the
  10.9.16 rig jar (BUILD-LOG.md, RESEARCH-VERIFICATION).
  The window does not gate on the EM jar; if the
  gateway's boot probe ever failed, the module stands
  down exactly as in prior versions and the swap leg
  is inert with it.
