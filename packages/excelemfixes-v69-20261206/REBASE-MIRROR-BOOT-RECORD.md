# REBASED MIRROR-BOOT RECORD - ExcelEMFixes v66/v67/v68/v69 (cumulative chain)

- Lane: WRV worker, Board Supervisor run 1541 (mirror-boot proof lane)
- Claim handle: drop-1796419538469.json / claimer board-supervisor /
  run 1541 - verified CLAIMED via dispatch_claim.py check at lane
  start AND re-checked immediately before the mirror chain run
  (claimed_at 2026-12-04T21:26:48Z)
- Date: Fri Dec 4, 2026, 3:47-3:55 PM CT
- Venue: MIRROR only (PC test-server mirror,
  C:\Users\MikeExcel\wrv-testserver\server, Paper 26.3-273,
  port 25566 / RCON 25511). Live server untouched throughout
  (live java pid 8740 running before and after; no live RCON/files).
- Evidence: ~/workspace/board-r1541-wave/evidence/rebased-chain/
  (probe.txt, stage-list.txt, chain-log.txt, latest-v66.log,
  latest-v67.log, latest-v68.log, latest-v69.log, restore-log.txt,
  cfgprobe.txt)
- Scripts: ~/workspace/board-r1541-wave/pc-chain/
  (chain.ps1, restore.ps1, rcon_cmd.py)

## Verdict: 4 of 4 PASS-BOOT (chain fail-at: none)

Every version booted in order on the previous version's lineage,
placed-jar hash verified before each boot, Done line seen, named
boot evidence present, SEVERE 0, mirror stopped via RCON after
each boot.

## PC quiet + snapshot + refresh

- PC quiet check (probe 15:47 CT): Minecraft client processes 0,
  windowed processes 0, mirror ports 25566/25511 free. Proof ran
  headless (WMI boot + RCON), hidden, no PC client used.
- Snapshot used: snapshot-12042026.1530 (Dec 4, 2026 3:30 PM CT -
  newest genuine snapshot; the 12062026.* set is the known
  misdated/stale set and was not used).
- Refresh: robocopy snapshot -> mirror /MIR exit 3 (success band).
  Refreshed jar: ExcelEMFixes-v65.jar 1,321,972 B /
  16B21C68101D9FB1942D06495A5657D4A46CD22400621C3FD6BAB6A7E313386D
  (== live v65 base named in the brief).
- Config bytes the snapshot carried: config.yml 162,867 B /
  2100537C5F36C9EA56DA5029DA1BEC9F83F499CED697F8D4789ABB2C34A7C4EE
  - this is the REPAIRED config (the old broken bytes were
  166,468 B / 717FCBE6...). Proof: "Cannot load plugins" count = 0
  in all four boots' logs (was 3 per boot on the old snapshot).
  The config-encoding confound from the run-1540 proofs is GONE
  on this snapshot; no boot line below is discounted for it.
- Holds: ExcelRestartCountdown-1.2.0.jar held; DungeonRig.jar
  absent in this snapshot (hold-skip logged). Ports re-pointed
  25566/25511.

## Per-version evidence

### v66 (on v65 mirror) - PASS
- Placed: ExcelEMFixes-v66.jar 1,329,135 B /
  6648230CEB74DA694299070580AFD100FDD760B691F5B2D1A9900285356866E6
  (== candidate of record)
- "Farmable grant registry ready - 7 grant defs, 18 fully-wired
  sets, 25 of 25 farmable sets covered." (exact packet line)
- "Farmable unwired-slot grants ready - 7 grant defs live
  (registry + config), 0 pieces granted so far." (rebased packet
  expectation: 7)
- "ExcelEMFixes v66 ready"; RCON emfixes status = v66, 39 modules
  incl. gear-sets; "has NO registry entry" warnings = 0;
  Gear Sets auto-register lines present (v65-lineage retention);
  expansions line "57 manifest rows loaded"; SEVERE 0.

### v67 (on v66) - PASS
- Placed: ExcelEMFixes-v67.jar 1,349,652 B /
  CA3F60032EB10883896BB6D2D9FE2EE512222254C89DC3B13A3E4CCD49430105
- "Drop Guide auto-regenerate: 542 mob(s) generated, 60 place(s)
  created, 406 already in index, 14 disabled skipped, 725
  no-drop skipped."
- "Progress Tracker auto-regenerate: 129 quest(s) generated,
  0 chain file(s) added, 1521 boss(es) generated, 59 place(s)
  created, 14 disabled skipped, 2 dev artifacts skipped."
- v66 farmable registry line present verbatim; "ExcelEMFixes v67
  ready"; RCON status v67; SEVERE 0.

### v68 (on v67) - PASS with one named sub-leg note (below)
- Placed: ExcelEMFixes-v68.jar 1,362,010 B /
  78C25CCDA8A7571F1FD79AA9C002F830125232BDC45E59D53828E85D716BCEC3
- "ExcelEMFixes v68 ready"; expansions "57 manifest rows loaded";
  v66 + v67 lines present verbatim.
- RECONCILE summary line, twice (scheduled +100 ticks 15:52:38 CT
  and on-demand RCON excelexpansions reconcile 15:53:04 CT):
  "RECONCILE rows 57, files 92, drift 0, unknown packs 15,
  known-unregistered 0, findings 15 - register holds 15 unknown
  pack(s)" - rows 57 / files 92 / drift 0 / findings 15 all match
  the packet; 15 RECONCILE UNKNOWN-PACK warnings, each
  "registered, never auto-released".
- SEVERE 0.
- SUB-LEG NOTE (not a candidate defect): the packet hoped the
  split would read "unknown packs 0 / known-unregistered 15"
  after the config-encoding repair. The config DID parse this
  time (Cannot-load = 0), but the split still reads 15/0 -
  because the repaired live config (pre-v68 lineage) contains
  ZERO occurrences of "known-unregistered" (cfgprobe.txt): the
  v68 reconcile.known-unregistered block exists only in the
  v68 jar's bundled config.yml, not in the live data-folder
  config the module reads. The 15 names are therefore not
  recognised as known on any pre-v68 config, mirror or live.
  Follow-on filed (below) so the v68 install filing confirms
  the config merge for that block.

### v69 (on v68) - PASS
- Placed: ExcelEMFixes-v69.jar 1,369,040 B /
  FCA028819CD55D1D601E8E71D21E62B00D82BF9E60229FA2FFCC9C7EADFACB7C
- "Progress Tracker auto-regenerate: 129 quest(s) generated,
  0 chain file(s) added, 1521 boss(es) generated, 34 dungeon(s)
  generated, 59 place(s) created, 38 disabled skipped, 2 dev
  artifacts skipped."
- 34 "Progress Tracker auto-registered dungeon: <id>" lines
  (count == 34 generated; ids enchantment_challenge_1..20_sanctum
  et al., each "generated from EliteMobs data").
- v66 farmable + v67 drop-guide lines and v68 RECONCILE behaviour
  retained in lineage; "ExcelEMFixes v69 ready"; RCON status v69;
  SEVERE 0.

## Cleanup / restore verification

- Restore (restore-log.txt): all candidates removed; held jars
  un-held (ExcelEMFixes-v65.jar, ExcelRestartCountdown-1.2.0.jar);
  ExcelEMFixes data folder restored from the stage backup.
- Final jar: ExcelEMFixes-v65.jar 1,321,972 B /
  16B21C68101D9FB1942D06495A5657D4A46CD22400621C3FD6BAB6A7E313386D
  (== snapshot state). Final config hash == refreshed snapshot
  hash (2100537C...). Held remaining: 0.
- Mirror ports 25566/25511 not listening at close; live java
  pid 8740 still running, untouched. Everything opened was closed.

## What remains

- All four rebased candidates are mirror-boot proven; the chain
  is ready for the Supervisor to file the four MANIFEST pointer
  stubs in gate order v66 -> v67 -> v68 -> v69.
- One follow-on (D228 drop filed by this lane): at the v68
  filing/install, confirm the packet merges
  modules.expansions.reconcile.known-unregistered (15 names)
  into the live data-folder config - without that merge the
  live RECONCILE split will also read unknown 15 /
  known-unregistered 0 (cosmetic classification only; rows,
  files, drift, findings and the register are proven correct).
- Bridge note: the chain.ps1 bridge `run` call hit the 120 s
  SSH timeout mid-chain; per the bridge rule it was NOT
  re-fired - the detached chain completed on the PC and was
  verified by read-back of chain-log.txt (all four PASS-BOOT
  lines present).
