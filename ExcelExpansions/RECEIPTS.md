# RECEIPTS - ExcelExpansions 0.1.4 auto-release build (Dec 3, 2026)
Claim handle: drop-1796336262481.json, claimer board-supervisor, run 1475
(dispatch_claim.py check at lane start = CLAIMED, claimed_at 2026-12-03T22:22:50Z)
PC quiet mode: active=false (~/hooks/state/pc-quiet-mode.json, checked at start)

## Live premise pulls (bridge router, chisel, no fallback; pulled 2026-12-03T22:24:33-36Z)
| Live path | Local | Size | SHA-256 |
|---|---|---|---|
| D:/muse-servers/wrv/plugins/ExcelExpansions-0.1.3.jar | live-pull/ExcelExpansions-0.1.3-live.jar | 68624 | 33c967bff78d5d727acf8a746e6cd377d127f8a3eb37cc4a7c61dd7ee652ebed |
| D:/muse-servers/wrv/plugins/ExcelExpansions/config.yml | live-pull/config.yml | 4886 | 5dfc40f816f412cb47ea6f7b1f00e2e20a41441baf93fd2f1df7ef7e0c6fc698 |
| D:/muse-servers/wrv/plugins/ExcelExpansions/release-state.txt | live-pull/release-state.txt | 2517 | 20fdf15a469c733390fe80a00927ae40f6be2aa327f14cb813ca7972803d5fd9 |
| D:/muse-servers/wrv/plugins/ExcelExpansions/level-store.txt | live-pull/level-store.txt | 2245 | a6bfbd20ba404e73a0a36e8df9ec7b9f8cc70c56bb16e6de132aa5a56af3416c |

## Candidate
| Artifact | Size | SHA-256 |
|---|---|---|
| build/ExcelExpansions-0.1.4.jar | 69733 | 0fc8d82e3eaf7a789ed6042bf39d40084991448b1dd5a20a33fbf3fc313de4ca |
| build/config.yml.settled (= packet-014/config.yml.settled) | 5236 | aad8aea66e34c2192402d6bdd7539c768dfc087716ba69990a813fd998754d3a |
| packet-014/INSTALL-PACKET.md | 5311 | see RECORD.md |

Determinism: build.sh run twice, jar hash identical both runs.
Mirror stage candidate hash verified on PC: 0FC8D82E... (stage-log.txt).
Mirror pre-state jar was ExcelExpansions-0.1.3.jar 68624 / 33C967BF... =
the live jar (mirror refreshed from the current live install; EE fixture
data refreshed from the Dec 3, 2026 22:24 UTC live pull above - the
snapshot/refresh source for this run, per MIRROR-BOOT-PROCEDURE refresh
step + the accepted 0.1.2/0.1.3 precedent; no full-server snapshot
restore was performed).
