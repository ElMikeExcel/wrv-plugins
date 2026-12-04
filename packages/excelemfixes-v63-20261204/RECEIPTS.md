# RECEIPTS - ExcelEMFixes v63 (Class Sigil id 8 registration)

## G1 live-premise receipts (same-day, Dec 4, 2026, this lane)

- Pull route: Homebase bridge router
  (~/workspace/cloud-bridge-build-20261126/router/bridge copy),
  read-only copies only. Bridge status at pull time: all 5
  transports up (chisel / tailscale-ssh / panel-http /
  panel-cf / store-forward).
- Live jar: D:\muse-servers\wrv\plugins\ExcelEMFixes-v62.jar
  -> ~/workspace/board-r1526-wave/live-pull/ExcelEMFixes-v62.jar
  - 1,311,954 B / SHA-256
    7f7b4eaa89934028b3412239f8913c505533007a4172ede1ded95b72c6e5f04e
  - Byte-identical to the v62 candidate in packet-v62 AND to
    the v63 build base (build-emfixes-v62 tree jar): the v63
    build is based on exactly the live jar's source line.
- Live config: D:\muse-servers\wrv\plugins\ExcelEMFixes\config.yml
  -> ~/workspace/board-r1526-wave/live-pull/excelemfixes-config-live.yml
  - 166,468 B / SHA-256
    717fcbe624d37aee2272798c6b6f212271e45eb2eaa81153b4f2524d670c3198
  - bedrock-abilities enabled: true TODAY (the Dec 1, 2026
    enabled:false flip is no longer in the live config);
    gesture-input sigil-enabled: true; class-sigil sections: 0
    (the v63 module defaults on under a config that predates
    it - proven on the mirror, see the build record).
- Verdict evidence (prior lane, unchanged): 
  ~/workspace/board-r1525-wave/item4-sigil-id8/RECEIPTS.md
  SHA-256 176be6c207a5740c987231c9f6d37e1f7030da58c1960eaf5f43060a6541c59e
  - ExcelShops class_sigil excelitems_id: 8 is correct and
    must NOT be edited; 40-boot census: id 8 registration
    lines ZERO (the pre-v63 registration was conditional on
    the bedrock-abilities gesture leg and logged nothing on
    success - see the build record's root-cause section).

## Candidate

- ~/workspace/board-r1526-wave/packet-v63/ExcelEMFixes-v63.jar
  - 1,315,501 B / SHA-256
    7ce8e33f4286f767c219e1c8fd4d8a8a1aead4a55c75d9cedefcd3553ccb61b3
  - Deterministic: two builds byte-identical (cmp clean).
