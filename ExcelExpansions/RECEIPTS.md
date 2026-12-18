# RECEIPTS — ExcelExpansions 0.1.2 (G1 live-premise receipts, Dec 1, 2026)
Route: Homebase bridge router `bridge copy` (chisel), Dec 1, 2026
~4:12 PM CT. No fallback used for the live premises. (Later mirror
file transfers used the bridge's own ssh-config route directly after
`bridge run` flapped twice with an ssh-setup error — same chisel
transport, noted here for honesty.)
Local pull folder: ~/workspace/excelexpansions-012-build-20261201/live-pull/

- Live jar claim: plugins/ExcelExpansions-0.1.1.jar is live, version
  0.1.1 — receipt: live-pull/live-ExcelExpansions-0.1.1.jar, 61,736 B,
  SHA-256 b9d26233fbef56520b4d9bd8d200093d85fa103e7ae51d17b50b729f9749ba91
  (= the 0.1.1 candidate of record in the 0.1.1 build folder).
  Positive folder listing (bridge run, same pull): the plugins folder
  holds exactly one ExcelExpansions jar (0.1.1) plus the data folder.
- Live config claim: watcher.dynamic-floor = "25" and
  watcher.active-floor = 3 are live — receipt: live-pull/config.yml,
  3,062 B, SHA-256 023a0f7b1e175850bbbce55e4ad6b9f1401df76679951d51a06f16a08eafc739
  (= the floor-25 packet's placed candidate, Dec 1, 2026 04:08 CT).
- Live release-state claim: released rows are M-02, M-30, M-06, M-08,
  M-11, M-25, M-26 (7 rows) — receipt: live-pull/release-state.txt,
  2,017 B, SHA-256 9a1e03a2a9b5570c7369d4580cde89a6716889f5383685f86d08a43aa6119fc3.
- Live level-store claim: v1 format, 12 entries; Jester_Turtle UUID
  e739fb4d… HLK 25, GumGumJetPistol UUID 8399c623… HLK 25 — receipt:
  live-pull/level-store.txt, 1,583 B,
  SHA-256 ef24c3fb0a2d1492789e56f33ee21b196d211524bf557b620f8cd2e4c195e4ca.
