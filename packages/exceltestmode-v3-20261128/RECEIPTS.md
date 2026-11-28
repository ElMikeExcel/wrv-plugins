# RECEIPTS — ExcelTestMode v3 packet (G1 live-premise pulls)

Pulled Nov 28, 2026, ~5:52 AM CT via the bridge router
(read-only copies; the live server was not modified).
Copies live in this packet's pull-g1/ folder.

## Live jar (the premise being replaced)

- Path: D:\muse-servers\wrv\plugins\ExcelTestMode-v2.jar
- Local copy: pull-g1/ExcelTestMode-v2.jar
- Size: 24,792 B
- SHA-256: 6c692808e301beee1409305b2c0bd650c9e93fc4e98b92b3ed37b970cc170d41
- Verdict: byte-identical to the v2 candidate as installed
  Nov 28, 2026, 05:14 (failsafe window 20261128-0504).

## Live config

- Path: D:\muse-servers\wrv\plugins\ExcelTestMode\config.yml
- Local copy: pull-g1/config.yml
- Size: 7,748 B
- SHA-256: 161eca79c82531f9dbb81339702974ffa6506d946ad1057dc0b0db6c1392bd72
- Key values: enabled: false (line 55), players: [] (line 64),
  floor-hp: 2.0, suppress-gains section present, all toggles on.
- Verdict: byte-identical to the v2 deploy config — Lane 26's
  close-out restore confirmed independently by this pull.

## Census (same session, dir of the live plugins folder)

- Exactly one ACTIVE ExcelTestMode jar: ExcelTestMode-v2.jar.
- One ExcelTestMode data folder.
- Also present, inert: ExcelTestMode-v1.jar.bak-20261128-prev2
  (a backup file, not a loadable jar name in place; the v3
  scope leaves it untouched).

## Live boot-log evidence (read in place, not copied)

D:\muse-servers\wrv\logs\latest.log, the Nov 28, 05:12 boot
(PID 40832, the post-install boot Lane 26 ran on):

- [05:12:11] "[ExcelTestMode] ExcelTestMode present but
  DISABLED (enabled: false in config.yml)" — the only
  enable-path line; no "Test Mode ready", no "Gain
  suppression ON - hooks attached", no attach warning.
- [05:36:29] TEST-MODE ON (MikeExcel, by Rcon); [05:37:55]
  and [05:38:01] the staged Phase 2a damage commands;
  [05:38:25] TEST-MODE OFF.
- Three CommandExceptions from /testmode status at
  ExcelTestMode.sendStatus (ExcelTestMode.java:519).
