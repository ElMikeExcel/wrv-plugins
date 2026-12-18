# ExcelLoginGrace 1.0.0 — RECEIPTS (G1 live premises + build evidence)

## G1 — Live-premise fresh pull (PASS, Nov 19, 2026, 6:33 PM CST)

Lane: Homebase SSH (`ssh -F ~/.ssh/config mike-pc`, probe PASS
attempt 1, 6:32 PM) + rclone remote `shockbyte:` on the PC.
Script: `rig/g1-pull-grace10s.ps1`. Raw output:
`live-pull/g1-pull-output.txt` (timestamped 2026-11-19T18:33:29
-06:00). Note: rclone writes a host-key NOTICE to stderr; the
script runs with `$ErrorActionPreference='Continue'` so the
notice does not kill the pull (first attempt died on it under
`Stop`; fixed in-run, second attempt clean).

| Live claim | Receipt | Verdict |
|---|---|---|
| Live Paper version | Server root lists `paper-26.3-245.jar` | Live server is Paper 26.3 (build 245) |
| No ExcelLoginGrace live | Live `plugins/` listing (91 jars) contains no LoginGrace entry | No name clash; install ADDS a jar, swaps nothing |
| No live config/data to preserve | Follows from the above — plugin never installed | Nothing to back up for this plugin |

## Build evidence

- Candidate jar: `ExcelLoginGrace-1.0.0.jar` — 8,245 B /
  SHA-256 `8123f21ff7cbdffe181309d88e1770b2eeae0ac19b5662c61bbfca1d31be1396`
  (double-build byte-identical; first build kept at
  `work/ExcelLoginGrace-1.0.0-build1.jar`).
- Source zip: `work/ExcelLoginGrace-1.0.0-source.zip` — 18,868 B /
  SHA-256 `130165267ccc33006bc73c5b5eb4f0db599f15ecdeabdf1030e85ff82eb6ae50`
  (contents verified: SPEC.md, CHANGELOG.md, PLAYER-GUIDE.md,
  plugin.yml, config.yml, build.sh, run-tests.sh, src/ 4 files,
  tests/ 6 files; no build/ dir).
- `SHA256SUMS` in this folder carries both hashes.
- Tests: 80/80 PASS — `work/TEST-RESULTS-1.0.0.txt`
  (GraceState 30, GraceSettings 12, PluginYmlGuard 10,
  ListenerWiring 18, TOTAL line). Re-run after the plugin.yml
  fix; the file on disk is the post-fix run.
- Superseded failed build: first candidate `69b2d04b…`
  (8,244 B) failed the mirror load on an unquoted `: ` in
  plugin.yml's description (see RIG-RESULTS.md); it was never
  installed anywhere and is not kept as a jar.
