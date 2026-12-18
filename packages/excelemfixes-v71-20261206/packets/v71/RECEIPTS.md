# RECEIPTS — ExcelEMFixes v71 (P-GOBLIN-BAND-ASSERT-20261206)

## G1 fresh-pull receipt (gate passed, no mismatch)

- Bridge router copy 2026-12-06T19:31Z (America/Chicago 1:31 PM):
  live `D:\muse-servers\wrv\plugins\ExcelEMFixes-v70.jar` pulled to
  ~/workspace/goblin-band-assert-20261206/live-pull/ExcelEMFixes-v70-live.jar
  = 1,369,951 B / SHA-256
  14b1a61dc179aa1dcae786ac49aa367db76d054129b3535a51764ea6f5d04c12
  — EXACT match to the installed v70 candidate record.
- Bundled entry extracted from that pull:
  expansions-releases.yml = 59,793 B /
  3c3f869b68e6c0f5f9f88025696e746b57e063f9621082f009c9eb33d88decf3
  — EXACT match to the v70 build record. The live bundled entry
  (not any staged file) is the base the v71 tree carries; the v71
  tree's src/expansions-releases.yml diffed against this extract
  = ONLY the M-11 lines listed below.

## Candidate stamps

- ExcelEMFixes-v71.jar = 1,369,989 B / SHA-256
  586941d3342e2ba39707ed1eb6741b0c3a41569e2c3fd0ec6bab94a011c424a8
  (build x2 byte-identical).
- Bundled expansions-releases.yml in candidate = source file,
  verified by extraction: 60,008 B / SHA-256
  c5943741cb4bbfb7c048f4d5fd72ba66ba935522cc559065635453d1aa842c55.
- plugin.yml in candidate: version v71 (verified by extraction).
- INSTALL-PACKET.md version-scheme check:
  packet_version_check.py = PASS (v71 plain v-number).

## Data diff vs the live entry (complete)

5 lines, all inside the M-11 block or its header comment:
1. Header comment: "M-11 contents check recorded, band
   UNASSERTED" -> "M-11 band 1-10 ASSERTED Dec 6, 2026 (Mike
   ruling - Roadmap authored quest levels 1-10 adopted as
   the band)".
2. band_min: null -> 1; band_max: null -> 10.
3. band_source -> "asserted band 1-10: Mike ruling Dec 6, 2026
   - the Roadmap's authored quest levels 1-10 adopted as the
   pack's band (prior state: contents check Nov 30, 2026 - ...)".
4. band_text -> leads "Levels 1-10 - asserted band 1-10: Mike
   ruling Dec 6, 2026 ...", contents-check facts preserved.
5. trigger_text -> "Majority-in-band (band 1-10 supplied by
   Mike ruling Dec 6, 2026) -> proposal -> Mike tap; ...".
YAML parse verified after edit (M-11 reads band_min 1,
band_max 10, band_kind fixed).
