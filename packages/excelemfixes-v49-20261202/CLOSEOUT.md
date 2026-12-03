# CLOSE-OUT — P-EMGUIDE-BROKEN-ROUTES-20261202 (RE-DISPATCH)

**Claim handle:** followon-relay claim on drop-1796262442277.json,
claimer followon-relay, run
event-hook:b2b8a06a-29f7-4948-a544-23f1d6653351, claimed
2026-12-03T01:50:14Z. Owner lane: board-supervisor chain.
**Brief:** ~/workspace/goals/family-minecraft-server-build/hidden_files/dispatch-brief-P-EMGUIDE-BROKEN-ROUTES-20261202-REDISPATCH.md
**Venue:** MIRROR — refreshed/verified against latest snapshot
snapshot-12022026.2008; no live session.

## Result: BUILT + PROVEN + PACKET FILED (D212 finish line met)

### Resume audit (first lane's leftovers)
- The cancelled first lane's tree
  (build-emfixes-v48/ in this folder) was based on the **v47
  source**, NOT the real v48 tree: its QuestWhereMenus /
  QuestDestinationModule lacked the v48 /questwhere honesty
  fix, and its jar (914,997 B / 152eb979...) collided with the
  real PENDING v48 (913,062 B / 66cee94b...). That tree was
  used only as the source of the clarity fix; it was NOT
  shipped. The real v48 candidate and its MANIFEST entry were
  never altered.
- This build re-based the fix onto the REAL v48 tree
  (~/workspace/questwhere-honesty-20261202/build-emfixes-v48,
  copied pre-edit into build-emfixes-v49/) as **v49**.

### The fix (clarity-menus module only)
Ported from the first lane's work, re-verified file by file:
- clarity-menus.yml: the eight broken routes are now em-menu
  routes — my-quests, coin-balance, custom-shop (set shop),
  dynamic-shop (rolling shop), repair, enchant, elite-scroll,
  unbind. skillmenu/questwhere command routes unchanged.
- EmMenuBridge.java: opens EliteMobs' own screens via the exact
  post-guild-check calls its commands make, and reads the quest
  list (PlayerData.getQuests) + coin balance (EconomyHandler)
  directly. All 11 API signatures javap-verified against the
  LIVE EliteMobs jar and the compile libs jar (RECEIPTS.md).
- ClarityText.java: route model gains the em-menu target set +
  loader validation (exactly one of command/em-menu; unknown
  target rejected).
- ClarityMenusModule.java: route dispatch for all nine em-menu
  targets; quest list + balance printed to chat.
- config.yml + README.md: module reason recorded (V49 ROUTE
  FIX block / v49 route fix Q&A section) — defect, specimen
  (BOT-1 live-bot walk, Nov 24, 2026), no new toggle (rides the
  module's existing enabled switch).
- Version pins only elsewhere: plugin.yml v49,
  ExcelEMFixes.VERSION, build.sh jar name, 2 test pins.
  v49 labels applied to every fix comment the first lane had
  stamped "v48".

### Structured evidence
- Candidate: ~/workspace/emguide-broken-routes-20261202/
  ExcelEMFixes-v49.jar — 915,630 B / SHA-256
  4b6c9dee4b2bb076ff440aad9d143f988fcfa256f81155322d95a5e7387e3b47
- Deterministic build: two consecutive ./build.sh runs
  byte-identical (cmp clean, same SHA-256). Built jar's
  plugin.yml read back: `version: v49`.
- Tests: run-tests.sh full suite 2863 passed / 0 failed on the
  final tree (two of four runs; ClarityMenusTest route checks
  included). The other two runs each showed 1 failure —
  SkillNudgeMathTest "Jester-shaped: armor named first on the
  tie" — which reproduces on the PRISTINE v48 tree (verified
  this lane, 1 of 3 runs there): pre-existing intermittent
  flake, unrelated to this change.
- G1 live premise: live v46 jar 910,300 B / 201b1742... and
  live EliteMobs jar 7822a42a... (live-pull/ in this folder,
  re-hashed this lane); NO live clarity-menus.yml data-folder
  override (positive folder listing) — full record in
  RECEIPTS.md.
- Mirror proof (snapshot-12022026.2008): refresh verified
  byte-for-byte for both tested surfaces (v46 jar + EM jar,
  mirror = snapshot); candidate hash verified on the PC side
  before swap; boot log "ExcelEMFixes v49 ready" (31 modules
  incl. clarity-menus), Done (46.355s), SEVERE 0 — log at
  receipts/mirror-boot-v49.log. Mirror restored byte-identical
  (v46 back at 201b1742..., .held 0, v49 leftovers 0, port
  25566 free, mirror stopped). DungeonRig.jar absent on the
  mirror (hold-miss, same as the v47 lane).

### Filing (D212)
- Packet: INSTALL-PACKET.md in this folder — lint 6074 B /
  max line 77 / non-ASCII 15 (header count taken before two
  small wording updates; shape unchanged).
- MANIFEST: new PENDING pointer stub "ExcelEMFixes v49
  (/emguide broken routes fix) — Dec 2, 2026" filed at the top
  of PENDING entries. Live-jar gate: live must be v48
  (913,062 B / 66cee94b...). NOTE: v47 and v48 both converted
  to INSTALLED during this run (failsafe window
  wrv-install-failsafe-20261202-2005), so the gate is already
  satisfiable; the failsafe owns the install.
- Marker on install: ~/workspace/emguide-broken-routes-20261202/INSTALLED.txt

### Unproven remainder
- In-game click-walk of the eight routes (screens opening in
  place, chat prints) — the mirror is online-mode with no bot
  join in this lane's proof shape; this is the packet's
  post-install self-test (live exception 1), fired as the
  follow-on drop below.

### Follow-on still owed (D228)
- Drop filed: ~/hooks/state/followon-drops/drop-1796264591000.json
  — v49 install-window surfaces (What's New x2, Guide/website/
  tips/menus checks) + post-install self-test with screenshots
  + wrv-plugins records publication. Owner: install window
  lane / board-supervisor chain.
- GitHub records publication was NOT done by this lane: per
  the seat-blocked routing rule the write is staged durably
  (full v49 source tree + this close-out in this folder) for
  the supervisor's Homebase-capable lane; duplicate guard
  (pr-exists.sh, excelemfixes-v49 slug) runs before that push.
