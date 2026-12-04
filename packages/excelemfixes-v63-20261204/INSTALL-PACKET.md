# PACKET - COMPLETED DRAFT, NOT FILED IN MANIFEST
# (Build lane complete Dec 4, 2026; the Supervisor files the
# MANIFEST pointer stub, the failsafe installs.)

## PENDING - ExcelEMFixes v63 - Class Sigil ExcelItems
## registration fix (P-CENSUS-SIGIL-ID8-20261202)

- **Packet:** ~/workspace/board-r1526-wave/packet-v63/INSTALL-PACKET.md
- **Live-premise receipts:** see RECEIPTS.md in this folder -
  G1 same-day (Dec 4, 2026) bridge pulls: live jar
  ExcelEMFixes-v62.jar 1,311,954 B / 7f7b4eaa89934028b3...;
  live config 166,468 B / 717fcbe624d37aee2272798c6b6f...,
  class-sigil sections: 0. Verdict evidence: board-r1525-wave
  item4-sigil-id8/RECEIPTS.md (registry side stale; the
  ExcelShops class_sigil excelitems_id: 8 reference is
  correct and must NOT be edited).
- **Candidate:** ~/workspace/board-r1526-wave/packet-v63/ExcelEMFixes-v63.jar
  - 1,315,501 B / SHA-256 7ce8e33f4286f767c219e1c8fd4d8a8a1aead4a55c75d9cedefcd3553ccb61b3;
    deterministic (two builds byte-identical).
  - Change: NEW default-on module class-sigil
    (excelemfixes.sigilregistry.SigilRegistryModule +
    SigilRegistryBridge) registers the Class Sigil with
    ExcelItems as id 8 at enable, unconditionally - the
    Field Medic ids 6/7 pattern (presence check, fail-closed
    clash, explicit log line). It reuses the existing
    SigilItem/SigilItems definition (id 8, key class_sigil)
    owned by bedrock-abilities; that module's gesture-leg
    registration now resolves ALREADY_OURS and also logs.
    Config: new modules.class-sigil section (enabled: true)
    in the shipped config; a live config with NO such
    section still gets the module (core default-on) - no
    live config edit is required or included.
  - Tests: pack main suite 2868/2868 PASS (incl. new
    SigilRegistryTest 5/5 pinning id 8 / key class_sigil);
    expansions / elite-ladder / shared-dungeon-loot /
    reward-guard / seal-log / guild-gate suites PASS;
    seal-alerts 24/28 - the 4 failures are the pre-existing
    local-HTTP environment failures, identical on the
    pristine v62 tree in this seat (baseline-verified).
    One pre-existing flake documented in the build record
    (SkillNudgeMath tie test, Map.of salted iteration -
    fails ~50% on the unmodified v62 tree too).
  - Mirror proof (MIRROR venue, closes the test): mirror
    refreshed from snapshot-12042026.0613 (Dec 4, 2026
    06:13 CST panel snapshot); candidate booted under the
    snapshot config (class-sigil sections: 0): boot log
    "Class Sigil registered with ExcelItems as id 8
    (class_sigil)." x1, "module enabled: Class Sigil
    Registry (class-sigil)" x1, /emfixes status = v63,
    39 modules incl. class-sigil, ExcelShops mobile
    descriptions loaded (64 products) with ZERO
    "unknown ExcelItems registry id 8" WARNs, SEVERE 0.
    Mirror restored to its pre-proof state (v61 jar
    6f71f8c6..., held jars 0).
- **Live-jar gate (STOP on mismatch):** plugins/
  ExcelEMFixes-v62.jar = 1,311,954 B / SHA-256
  7f7b4eaa89934028b3412239f8913c505533007a4172ede1ded95b72c6e5f04e
  (G1 pull Dec 4, 2026, this lane; re-pull fresh at the
  window if the live jar has moved since).
- **Scope:** ONLY the missing registration. No change to
  the ExcelShops config (its id 8 reference is correct),
  no change to the sigil claim flow, prices, or any other
  module's behavior. ExcelItems itself is untouched.
- **Gates:** normal gated install - BACKUP FIRST +
  cap-at-6, emptiness gate, marker discipline with
  re-checks before Shut Down and before Start; the
  failsafe installs, never this lane. Jar swap only; the
  candidate's shipped config is NOT placed (the live
  config needs no class-sigil section - default-on is
  proven; placing the shipped config would clobber live
  tuning).
- **Verification by script output:** first boot after
  install must log "Class Sigil registered with
  ExcelItems as id 8" (grep count >= 1) and "module
  enabled: Class Sigil Registry (class-sigil)"; a
  full-day log sweep shows ZERO "unknown ExcelItems
  registry id 8" WARNs from ExcelShops.
- **Same-pass surfaces:** ExcelEMFixes v63 surfaces set
  (Guide knowledge, website pair, What's New BOTH
  surfaces, tips + menus check, README Q&A) - owed by
  the surfaces lane, fired as a D228 follow-on drop by
  the build lane (see SIGIL-BUILD-RECORD.md).
- **Proof owed after install:** the boot-log grep above
  (fleet-side); no player proof owed - the sigil claim
  flow itself is unchanged.
- **Marker on install:** packet-v63/INSTALLED.txt per
  house shape, written by the failsafe window.
