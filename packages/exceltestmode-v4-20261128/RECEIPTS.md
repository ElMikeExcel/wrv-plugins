# RECEIPTS — ExcelTestMode v4 packet (G1 live-premise pulls)

Pulled Nov 28, 2026, ~4:52 PM CT via the bridge router
(read-only copies; the live server was not modified).
Copies live in this packet's pull-g1/ folder.

## Live jar (the premise being replaced)

- Path: D:\muse-servers\wrv\plugins\ExcelTestMode-v3.jar
- Local copy: pull-g1/ExcelTestMode-v3.jar
- Size: 25,436 B
- SHA-256: aa21352cd50acca12eb85dc5a9c4e6245e10915733fb7efa9d42ae6016b6187d
- Verdict: byte-identical to the v3 candidate as installed
  Nov 28, 2026, 06:48 (failsafe window 20261128-0641).

## Live config

- Path: D:\muse-servers\wrv\plugins\ExcelTestMode\config.yml
- Local copy: pull-g1/config.yml
- Size: 8,363 B
- SHA-256: 8d436d0297942309c759b60c42ee5eee8b3c4d96b2e23042476224995c928f51
- Key values: enabled: true (line 68), floor-hp: 2.0
  (line 73), players: [] (line 77); no block-downed key
  (the v3 config predates it — the v4 deploy config adds
  it; nothing else in the live config has drifted from
  the v3 deploy config, byte-for-byte).
- Verdict: byte-identical to the v3 deploy config.

## Census (same session, positive listing of the live plugins folder)

- Receipt: pull-g1/census-plugins-dir.txt — a full dir
  listing of D:\muse-servers\wrv\plugins (634 entries),
  written PC-side and copied back via the bridge.
- Exactly one ACTIVE ExcelTestMode jar: ExcelTestMode-v3.jar.
  Also present, inert: ExcelTestMode-v1.jar.bak-20261128-prev2
  and ExcelTestMode-v2.jar.bak-20261128-prev3 (backup names,
  not loadable in place; the v4 scope leaves them untouched).
- Exactly one ExcelTestMode data folder.
- ExcelDowned: exactly one ACTIVE jar, ExcelDowned-1.0.5.jar
  (older versions present only as .bak files) — the version
  whose lethal test the v4 block is built against (trigger
  condition verified from this jar's bytecode by the build
  lane; see the build RECORD.md diagnosis).

## Candidate receipts

- ExcelTestMode-v4.jar: 26,940 B / SHA-256
  859f6f3884ead7243b91f7da5cfb3db9e67fc26bee411862f9b7cc77df091774
  (two builds byte-identical, cmp-verified).
- deploy-config.yml: 9,269 B / SHA-256
  3acd656fec442796416b840075055951b47fb7b51515f331f7faf34d81225cf9
  = the jar's bundled config (extraction-verified,
  cmp-equal to the build config).
