# INSTALL PACKET - ExcelTestMode v4

Lane: build (filed Nov 28, 2026). SINGLE
install, no chain: a jar swap + config
placement for the standalone fleet test tool.
This packet implements Mike's ruling of
Nov 28, 2026, 4:32 PM CT ("Yes, block
knockdowns in test mode"). Full diagnosis +
build record: ~/workspace/testmode-v4-20261128/RECORD.md.
Backlog: P-TESTMODE-DOWNED-20261128.
Lint: 8821 B / max line 66 / non-ASCII 36

## What ships

ExcelTestMode v4 — the standalone fleet
testing tool (NOT a gameplay feature, NOT an
EliteMobs fix), upgraded from the live v3.

v3 behavior, UNCHANGED: the activation model
(armed at boot with an empty list; dormant
hard off whose command refuses toggles), the
damage floor (listed players take full, real
damage but a hit cannot carry them below the
configured floor, shipped 2.0 HP; never a
cancel), and the gain suppression (for LISTED
players, gains from mcMMO, Jobs and EliteMobs
are blocked at those plugins' own cancellable
events, EliteMobs kill rewards by damager-table
exclusion, every blocked gain written with its
amount to plugins/ExcelTestMode/
suppressed-gains.log). The three hook classes,
the suppression log format and the command
surface (plus status/boot/message mentions of
the new toggle) are the v3 sources.

## The defect v4 fixes (plain language)

Mike's rule: while a player is in test mode,
ExcelDowned must never down them. v3 could
not promise that, for two reasons, both
verified against the LIVE ExcelDowned
1.0.5 jar (bytecode read by the build lane):

1. ExcelDowned downs a standing player when
   the damage event it reads has final damage
   at or above the player's current health
   (its FixPolicy.entersDowned lethal input).
   It reads at HIGHEST priority — the SAME
   priority as v3's floor handler. Within one
   priority, handler order is registration
   order, which is not guaranteed: on any boot
   where ExcelDowned's handler runs first, it
   reads the UNCLAMPED damage and downs a
   listed player at the floor before the
   clamp ever runs. (The Nov 28 re-proof's
   single-crossing PASS exercised only the
   shape where the clamp happened to win.)
2. ExcelDowned's check ignores absorption
   hearts. A listed player at the 2.0 floor
   carrying 10 absorption, hit for 11, is
   clamped by v3 to the pool allowance 10 —
   health would stay 2.0 — but 10 >= 2.0
   health, so ExcelDowned downs them anyway.

ExcelDowned offers no veto: its
DownedEnterEvent is explicitly non-cancellable
and its API has no bypass registration. The
only outside pre-emption is to make the number
it reads fail its own test.

WHAT V4 CHANGES (the downed block only):

1. A pre-emption handler at HIGH — one full
   priority BEFORE ExcelDowned's HIGHEST read,
   so registration order can never matter —
   applying a combined cap (TestModeMath.
   combinedCap): the v3 floor allowance and a
   downed-safe cap (current health minus
   1e-6) take the tighter of the two. The
   number ExcelDowned reads is therefore
   always strictly below the listed player's
   health; its lethal test is false; and the
   floor still prices the hit exactly as v3.
2. The HIGHEST floor handler is kept and
   applies the same combined cap, re-pricing
   anything changed between the priorities.
3. New config toggle block-downed (shipped
   true per the ruling). Off restores exact
   v3 behavior — the escape hatch for a
   session that deliberately tests
   ExcelDowned itself while keeping gain
   suppression. /testmode status and the
   boot log report the toggle state.
4. plugin.yml softdepend gains ExcelDowned
   (load-order documentation only; the block
   compiles against no ExcelDowned class).

PROOF AT BUILD: unit suites 116/116 (the v3
suite of 64 re-run unchanged + DownedBlockTest
52: the mirrored trigger, the cap values, v3
parity where the floor binds, repeated hits
at the floor, a crossing hit with a same-tick
follow-up, the absorption corner stated in
numbers then closed, unlisted players
unaffected, toggle-off mid-combat restoring
stock). Rig regression 28/28 on the mirror
(Paper 26.3-256) in co-residency with the
LIVE ExcelDowned 1.0.5 jar and its depends:
boot Done (44.732s), ExcelDowned enabled
before ExcelTestMode (softdepend order),
hooks attached for all three families,
toggle + status clean, block-off scenario
clean, absence scenario clean, SEVERE 0.
RIG LIMIT, stated plainly: the rig has no
joined player, so no damage could be staged
against a real victim and no live downing
attempt was made or is claimed; the
behavioral proof is the trigger analysis
from the live jar + the priority placement
+ the unit simulation. A live mauling proof
after install is named below as proof owed,
not as an install gate (Mike's bypass
posture: ship it, players find edge cases).

## Candidate

- ExcelTestMode-v4.jar — 26,940 B / SHA-256
  859f6f3884ead7243b91f7da5cfb3db9e67fc26bee411862f9b7cc77df091774
  Deterministic (two builds byte-identical,
  cmp-verified). Contents: plugin.yml (v4,
  softdepend [mcMMO, Jobs, EliteMobs,
  ExcelDowned]), config.yml (enabled: true,
  block-downed: true, players: []), the 6
  exceltestmode classes + 3 hook classes;
  nothing foreign.
- deploy-config.yml — 9,269 B / SHA-256
  3acd656fec442796416b840075055951b47fb7b51515f331f7faf34d81225cf9
  = the jar's bundled config
  (extraction-verified, cmp-equal to the
  build config). It is the v3 deploy config
  plus the block-downed key and its reason
  block; the live config is byte-identical
  to the v3 deploy config (RECEIPTS.md), so
  placing it changes nothing else — the
  players list stays empty.

## Live-premise receipts (G1)

In this packet's RECEIPTS.md, from read-only
bridge pulls Nov 28, 2026, ~4:52 PM CT
(copies in pull-g1/):
- Live jar plugins/ExcelTestMode-v3.jar =
  25,436 B / aa21352cd50acca12eb85dc5a9c4
  e6245e10915733fb7efa9d42ae6016b6187d
  (byte-identical to the v3 candidate as
  installed Nov 28, 06:48).
- Live config plugins/ExcelTestMode/
  config.yml = 8,363 B / 8d436d0297942309
  c759b60c42ee5eee8b3c4d96b2e23042476224995c928f51
  (byte-identical to the v3 deploy config;
  enabled: true, floor-hp: 2.0, players: []).
- Census (positive dir listing of the live
  plugins folder, 634 entries): exactly one
  ACTIVE ExcelTestMode jar (v3; v1/v2 only
  as inert .bak files), one ExcelTestMode
  data folder, ExcelDowned-1.0.5.jar the one
  active Downed jar.

## Scope

- REPLACES plugins/ExcelTestMode-v3.jar
  with ExcelTestMode-v4.jar (v3 jar renamed
  to ExcelTestMode-v3.jar.bak-20261128-prev4
  in place, the standing pattern) and
  PLACES plugins/ExcelTestMode/config.yml
  with deploy-config.yml (live config first
  copied to config.yml.bak-20261128-pre-v4).
- NOTHING else changes: no other jar, no
  other config, no data folder content
  (suppressed-gains.log untouched), no
  player data. The inert .bak jars stay.
- Rollback: swap the .bak jar back and
  restore the config backup; v3 behavior
  returns whole (the block is v4-only code;
  block-downed: false in the v4 config is
  the softer rollback and needs no swap).

## Gates (failsafe-owned)

- Marker discipline with re-checks before
  Shut Down and before Start; BACKUP FIRST
  + cap-at-6 per the standing spec.
- Emptiness: RCON list = 0/10 twice.
- Live-jar gate (STOP on mismatch): live
  plugins/ExcelTestMode-v3.jar must equal
  25,436 B / aa21352c... (RECEIPTS.md)
  at swap time; live config must equal
  8,363 B / 8d436d02... before placement.

## Boot verify

- "[ExcelTestMode] Gain suppression ON -
  hooks attached: [mcMMO, Jobs, EliteMobs]"
  and "[ExcelTestMode] Test Mode ready -
  listed players take full damage but
  cannot drop below 2.0 HP (0 player(s)
  listed). ExcelDowned downing is BLOCKED
  for listed players (pre-empted at HIGH,
  before ExcelDowned's HIGHEST lethal
  read). Toggle with /testmode <player>
  on|off."
- Console /testmode status answers in full
  (floor line, "Downed block ON" line,
  suppression state, no exception).
- Guild state per the standing boot scan;
  SEVERE 0 attributable.
- Marker: ~/workspace/testmode-v4-20261128/packet/INSTALLED.txt

## Same-pass surfaces

None player-facing (operator tool — see
SURFACES.md). Owed with the install, fired
as a D228 follow-on by the installing lane:
GitHub release "ExcelTestMode v4" with the
jar attached + the wrv-plugins records
package updated with the build RECORD.md
(full text in SURFACES.md).

## Proof owed after install (not a gate)

One staged session, ExcelTestMode ON with
the test player listed: park the player at
the 2.0 floor under repeated elite hits
(the mauling shape) and confirm no downed
state, no downed.yml entry, health pinned
at 2.0 — plus the absorption corner if a
golden-apple staging is convenient. Closes
P-TESTMODE-DOWNED-20261128's proof leg;
the build + filing close the rest now.
