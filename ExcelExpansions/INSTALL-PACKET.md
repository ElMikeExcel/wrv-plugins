# INSTALL PACKET - ExcelExpansions 0.1.4 (auto-release for ladder packs)
Lint: 5311 B / max line 73 / non-ASCII 0
Item: P-EXCELEXPANSIONS-AUTO-RELEASE-20261203 (part 1, BUILD)
Ruling: Mike, Dec 3, 2026, 4:17 PM CT - a ladder pack whose proposer
verdict is DUE (its OWN per-pack gate + strict-majority in band) releases
AUTOMATICALLY, storyline order, one per evaluation cycle, no tap.

## Live-premise receipts (G1 - fresh pulls, Dec 3, 2026, 22:24 UTC,
## bridge router / chisel, no fallback; full table in RECEIPTS.md)
- Live jar plugins/ExcelExpansions-0.1.3.jar = 68,624 B /
  33c967bff78d5d727acf8a746e6cd377d127f8a3eb37cc4a7c61dd7ee652ebed
  (receipt: live-pull/ExcelExpansions-0.1.3-live.jar in the build folder)
- Live config.yml = 4,886 B /
  5dfc40f816f412cb47ea6f7b1f00e2e20a41441baf93fd2f1df7ef7e0c6fc698
  (dynamic-floor "25", 18 per-pack floors M-03=35..M-28=120, no
  auto-release key yet)
- Live release-state.txt = 2,517 B /
  20fdf15a469c733390fe80a00927ae40f6be2aa327f14cb813ca7972803d5fd9
  (exactly 8 released rows: M-02, M-06, M-08, M-11, M-12, M-25, M-26,
  M-30; M-12 + M-30 released dynamics stay released)
- Live level-store.txt = 2,245 B /
  a6bfbd20ba404e73a0a36e8df9ec7b9f8cc70c56bb16e6de132aa5a56af3416c

## Candidate
- ExcelExpansions-0.1.4.jar (packet-014/) - 69,733 B / SHA-256
  0fc8d82e3eaf7a789ed6042bf39d40084991448b1dd5a20a33fbf3fc313de4ca
  Build EXC-EXPANSIONS-0.1.4-WRV-20261203-01. Deterministic: two
  consecutive build.sh runs byte-identical (hash above both times).
- config.yml.settled (packet-014/) - 5,236 B / SHA-256
  aad8aea66e34c2192402d6bdd7539c768dfc087716ba69990a813fd998754d3a
  = live config bytes + header note + release.auto-release: true.
  Ladder map, persons, exclusions unchanged.
- Tests: 146/146 PASS (WatcherTest 60, ReleaseTest 41, MirrorProof 7,
  LadderTest 23, AutoReleaseTest 15). Result files in the build folder.

## Live-jar gate (STOP on mismatch)
Live plugins/ExcelExpansions-0.1.3.jar must equal 68,624 B /
33c967bff78d5d727acf8a746e6cd377d127f8a3eb37cc4a7c61dd7ee652ebed
at install time; outgoing jar renamed .bak-013 (0.1.3 precedent).

## Scope
CHANGES: (1) ReleaseService.autoRelease + host proposer-tick wiring -
a fresh RELEASE proposal for a dynamic, non-seasonal row WITH a
per-pack ladder gate is flipped + state-advanced in the same tick
(releasedBy "auto-release <date> (ExcelExpansions 0.1.4; Mike Dec 3
2026 ruling...)"; note names the automatic follow-ons). One headline
proposal per tick (existing DESIGN 3.6 rule) = one auto-release per
evaluation cycle, storyline order. Flip failure leaves the row
proposed and delivers the tap card as fallback. (2) Status header
literal fixed: "ExcelExpansions 0.1.4 ... auto-release ON for ladder
packs (Mike Dec 3 2026), tap for all other packs" (was stale "0.1.2").
(3) plugin.yml version 0.1.4 + description.
DOES NOT CHANGE: watcher math, ladder gates, ACTIVE definition
(14 days + >6h, Mike/Rylie excluded, guard 2), seasonal calendar
behavior (seasonals + retirements stay tap), fixed-band tap path,
releases.yml, level store format, release-state format.

## Gates (failsafe, standing)
Marker discipline with re-checks before Shut Down and before Start;
BACKUP FIRST + cap-at-6 (name prunees; never the Daily newest or the
two newest manuals); emptiness `list` = 0 twice.

## Boot verify (by script output)
- grep latest.log for the enable line: "ExcelExpansions 0.1.4: 57
  manifest rows loaded" + "per-pack dynamic floors: M-03=35 ...
  M-28=120" (verbatim shape in RECORD.md mirror evidence).
- RCON `excelexpansions status` first segment reads "ExcelExpansions
  0.1.4 - rows: 57" (the cosmetic fix - 0.1.3 read "0.1.2").
- Post-boot config.yml SHA-256 = the settled candidate hash above.
- release-state.txt unchanged at boot (8 released rows; no AUTO-RELEASE
  line in latest.log unless a ladder pack was genuinely DUE at a tick).
- SEVERE 0 attributable; guild state unchanged.
Marker: ~/workspace/excelexpansions-autorelease-20261203/INSTALLED.txt

## Beacon-sync (required - this build enables future pack flips)
No pack flips in THIS window. Every future AUTO-RELEASE line in the
live log triggers the standing same-pass follow-ons automatically:
beacon sync verification (beacon_check.py against a fresh pull),
What's New BOTH surfaces, Guide note, player announcement. The
plugin's release-state note + log line name them on every release.

## Same-pass surfaces for THIS build
No player-facing change until a pack actually auto-releases (the
watcher change is fleet-facing): Guide / website / What's New both /
tips / menus = NO-CHANGE for the install itself, named here. The
per-release surfaces ride the auto-release follow-on (above).
README-014.md (plain-language Q&A) ships in the build folder.

## INTERIM RULE (until this build installs)
A pack that is DUE under the ladder rules - including M-03 at its
Dec 4, 2026 re-check (gate 35) - is released by the FLEET manually
without asking Mike (Mike, Dec 3, 2026, 4:17 PM CT). Do not hold a
DUE pack waiting for this install or for a tap.

## Proof owed after install
Fleet post-install verification (follow-on drop filed): live enable
line + status header + config hash + first proposer tick proposes /
auto-releases nothing below its ladder gate. Player proof: none -
no player-facing change at install.
