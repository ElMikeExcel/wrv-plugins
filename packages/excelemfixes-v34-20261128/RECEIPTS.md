# RECEIPTS - ExcelEMFixes v34 (Bedrock abilities v2 gesture input)

This lane made NO live contact (desk build + local rig only,
per its brief: no live installs, no staging on Mike's account
while the probe session's inventory-swap flag is investigated).
The premises below are carried from the fleet's verified
records; the install window MUST re-pull fresh and STOP on
any mismatch, per standing gate discipline.

## Live jar premise (the outgoing jar at the swap)

- plugins/ExcelEMFixes-v33.jar - 708,293 B / SHA-256
  7a96368a376bf4247a1cdd8ecc5025319d0d9d15ec8c384c2918ba679f0162fe
  Source: the v33 install record (installed Nov 28, 2026,
  1:44 PM CT, failsafe run wrv-install-failsafe-20261128-1334;
  byte-identical to the v33 packet's staged candidate, whose
  build this lane reproduced byte-identically from the v33
  tree before modifying it).

## Live config premise

- plugins/ExcelEMFixes/config.yml - 108,601 B / SHA-256
  30812b3d0daf3c591ad45f7bad21036c0a2728dec1f40598c2656da73ff95
  Source: G1 pull by the v33 lane, Nov 28, 2026 ~12:37 PM CT
  (copy in this packet's pull-g1/emfixes-config-live.yml).
  The v33 window placed a byte-identical deploy-config (a
  content no-op), and the hash was re-verified at the v25
  bedrock-abilities proof close-out (Nov 28, 2026, 6:31 PM
  CT: ExcelEMFixes config restored/matching 30812b3d...).
  NOTE: this config still carries the inert 68-line
  test-mode section (dead text; no test-mode module exists
  in v32+). The v34 deploy-config preserves it untouched.

## ExcelItems premise (for the sigil leg)

- ExcelItems is live on WRV (the field-medic and
  summon-mount modules register IDs 5, 6, 7 and 9 through it
  at every boot). Registry ID 8 is unclaimed in the current
  source tree (grep-verified this lane: IDs in use are the
  1-4 builtins, 5 mount charm, 6 field bandage, 7 strong
  healing potion, 9 ghast charm). If ID 8 were ever claimed
  by something else first, the module's sigil leg stands
  down with a console warning and the rest of the release
  is unaffected - the window does not need to gate on it.
