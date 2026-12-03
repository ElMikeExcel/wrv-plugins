# INSTALL PACKET — ExcelEMFixes v49 (/emguide broken routes fix)

Item: P-EMGUIDE-BROKEN-ROUTES-20261202 (burn-down BOT-1
LANE-BOT1.md item U3). One jar swap only.
Lint: 6074 B / max line 77 / non-ASCII 15

## Live-premise receipts (G1)

Full receipts in RECEIPTS.md in this folder:
- Live jar today: plugins/ExcelEMFixes-v46.jar = 910,300 B /
  201b1742322cdf0af83f948a3d3ae680df561d927d1fdef56c7d5a38087f20e0
  (Homebase bridge pull, re-hashed Dec 2, 2026, 20:21 CT).
- Live EliteMobs jar = 7822a42a838b95528d7427def3a3bcff8cf3d94
  cde0ccae263373d5b7ef1b1b6 (same pull).
- No clarity-menus.yml exists in the live ExcelEMFixes data
  folder (positive folder listing in RECEIPTS.md) — the jar's
  bundled route table is the live one; no text placement owed.
- ExcelEMFixes v47 and v48 were both INSTALLED on Dec 2, 2026
  (failsafe window wrv-install-failsafe-20261202-2005, 20:11
  and 20:16 CT; INSTALLED.txt markers in their folders) — the
  live jar at filing time is v48, and this packet's gate below
  is already satisfiable.

## Candidate

- ~/workspace/emguide-broken-routes-20261202/ExcelEMFixes-v49.jar
  — 915,630 B / SHA-256
  4b6c9dee4b2bb076ff440aad9d143f988fcfa256f81155322d95a5e7387e3b47
- Build: manual javac via the tree's build.sh (deterministic,
  double-build byte-identical); build tree
  ~/workspace/emguide-broken-routes-20261202/build-emfixes-v49
  (the REAL v48 tree + the clarity route fix; v48 itself is
  untouched — its candidate stays 913,062 B / 66cee94b...).
- Tests: run-tests.sh full suite 2863 passed / 0 failed on the
  final tree (ClarityMenusTest carries the route checks: all
  eight broken routes are em-menu routes with the right
  targets; loader rejects both/neither/unknown route shapes).
  One intermittent failure seen in 2 of 4 runs —
  SkillNudgeMathTest "Jester-shaped: armor named first on the
  tie" — reproduces on the pristine v48 tree: PRE-EXISTING
  flake, unrelated to this change.
- Mirror proof (venue MIRROR, snapshot-12022026.2008): refresh
  verified byte-for-byte for both tested surfaces; boot of the
  exact candidate jar — "ExcelEMFixes v49 ready" with
  clarity-menus among 31 modules, Done (46.355s), SEVERE 0;
  mirror restored byte-identical, no .held left. Log:
  receipts/mirror-boot-v49.log; full record in RECEIPTS.md.
- EliteMobs API: every bridge call javap-verified against the
  live EliteMobs jar (RECEIPTS.md).

## Live-jar gate (STOP on mismatch)

- PRECONDITION: the v47 packet, then the v48 packet, must be
  INSTALLED first, in that order. At swap time the live jar
  must be plugins/ExcelEMFixes-v48.jar = 913,062 B /
  66cee94b8a2dfce3ab70922c7c30dbebdacea282321ddc175cf7b866dc7c8c0f.
  If live is v47, v46, or anything else, STOP — v49 is built
  on the v48 source and would silently drop the v47 Raise Ally
  confirm row and the v48 /questwhere honesty fix.
- Verification by script output: `sha256sum` of the live jar
  in the window's pre-flight pull equals the hash above.

## Scope

- ONE jar swap: ExcelEMFixes v48 -> v49. No config, data, or
  earned-file change. (The candidate jar bundles updated
  config.yml comments and clarity-menus.yml; neither overwrites
  a live data-folder file on a jar swap — and no live
  clarity-menus.yml override exists, per the G1 receipts.)
- The change (clarity-menus module only): the eight broken
  /emguide routes stop running EliteMobs commands and instead
  open EliteMobs' own screens / read its own data directly
  through the module's EliteMobs bridge — "See my quests"
  (was /em quest check: EM "Unknown command"), "Check my Elite
  Coins" (was /em money check: silent status screen), "Open
  the set shop" (was permission-denied), "Open the rolling
  shop" + Repair / Enchant / Elite Scrolls / Unbind (their
  commands teleported to the Adventurers Guild instead of
  opening the screen). Route table in clarity-menus.yml;
  reason recorded in the module's config section + README.
  All other modules are byte-identical to v48 except the
  version pins (plugin.yml, ExcelEMFixes.VERSION, test pins).

## Gates

- Standard failsafe discipline: marker v2 with re-checks
  before Shut Down and before Start; BACKUP FIRST + cap-at-6
  (name prunees; never the Daily newest or the two newest
  manuals); emptiness `list` = 0/10 twice.
- This entry installs only in a window where the v48 packet
  has already converted to INSTALLED (marker
  ~/workspace/questwhere-honesty-20261202/INSTALLED.txt
  exists) — packets may ride the same window only in
  v47-then-v48-then-v49 order with the gate re-verified
  between swaps.

## Boot verify

- ExcelEMFixes v49 enable lines present; clarity-menus module
  loads; SEVERE 0 attributable; guild LOCKED count unchanged
  from the window's pre-flight read.
- Verification by script output: grep the boot log for the
  ExcelEMFixes ready line + `version v49`; count SEVERE lines.
- Marker on install: ~/workspace/emguide-broken-routes-20261202/INSTALLED.txt

## Same-pass surfaces (owed at install)

- What's New BOTH surfaces (website section + in-game
  ExcelWhatsNew changelog): one entry — "The /emguide buttons
  for your quests, Elite Coins, both shops, and the gear tools
  now open the right screens from anywhere."
- Guide knowledge check: any Guide text describing the broken
  routes as command-based gets corrected; if none, record
  "checked, no change".
- Website pair: plugin page line for v49 if the page tracks
  per-version changes; else record "checked, no change".
- Broadcaster tips check + in-game menus check: menu shape is
  unchanged (same pages, same buttons — only the actions
  behind eight buttons changed); record the check in the
  window record.
- A D228 follow-on drop for these surfaces is filed with this
  packet (owner: install window lane).

## Proof owed after install

- Post-install self-test (live exception 1, our own code):
  on the live server, open /emguide and walk all eight fixed
  routes — quest list prints in chat, coin balance prints in
  chat, set shop + rolling shop + repair + enchant + elite
  scrolls + unbind screens open in place with NO teleport to
  the Adventurers Guild. Screenshots to Mike per the
  screenshots rule.
- Beacon-sync: not applicable — this packet flips no
  expansion pack state.
