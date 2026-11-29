# INSTALL PACKET - ExcelTestMode v5

Lane: recovery build (filed Nov 28, 2026).
SINGLE install, no chain: a jar swap + config
placement for the standalone fleet test tool.
This packet fixes the v4 floor failure of
Nov 28, 2026, ~6:03 PM CT, in which a listed
test player was killed by a level-1 EliteMobs
husk. Full diagnosis + build record:
~/workspace/testmode-v5-floor-fix-20261128/RECORD.md.
Backlog: P-TESTMODE-V4-FLOOR-FAIL-20261128.

## What ships

ExcelTestMode v5 — the standalone fleet
testing tool (NOT a gameplay feature, NOT an
EliteMobs fix), upgraded from the live v4.

v4 behavior, UNCHANGED: the activation model
(armed at boot with an empty list; dormant
hard off whose command refuses toggles), the
damage floor (listed players take full, real
damage but a hit cannot carry them below the
configured floor, shipped 2.0 HP; never a
cancel), the ExcelDowned block (HIGH
pre-emption with the combined floor /
downed-safe cap), and the gain suppression
(for LISTED players, gains from mcMMO, Jobs
and EliteMobs are blocked at those plugins'
own cancellable events, EliteMobs kill
rewards by damager-table exclusion, every
blocked gain written with its amount to
plugins/ExcelTestMode/suppressed-gains.log).

## The defect v5 fixes (plain language)

On Nov 28, 2026, .MikeExcel was mauled by
level-1 elites at 17:58, BEFORE test mode was
toggled on, and left at ~0.24-1 HP — below
the 2.0 floor. He was listed at 17:59:30 and
sat below the floor for three minutes
(ExcelProtect location samples: health 1 at
18:00:53, 18:01:53, 18:02:53). At 18:03:22
the same Goblin Leader husk killed him
(ENTITY_ATTACK). ExcelProtect recorded NO
damage incident for the killing blow — its
nine incidents that day are all from the
17:58 fight, and the death record's damage
total (19.8) is that fight's exact sum. The
killing damage never traversed the damage
event pipeline where v4's clamps could
price it. Three structural holes in v4,
each sufficient on its own:

1. NO LAST WORD — v4's final clamp pass ran
   at HIGHEST. Anything that raises, restores
   or re-deals a listed player's damage after
   HIGHEST (EliteMobs carries its own combat
   layer that computes elite damage itself)
   lands in full.
2. ignoreCancelled BLINDNESS — both v4
   handlers skipped events cancelled at the
   moment they ran; an event cancelled before
   HIGH and un-cancelled later was never
   clamped at any priority, yet still applied.
3. NO BELOW-FLOOR RECOVERY — the floor only
   trimmed future hits. A player listed while
   already below it stayed below it, one
   bypassed hit from death.

WHAT V5 CHANGES (the floor fix only):

1. THREE-PASS CLAMP: HIGH (Downed
   pre-emption, unchanged), HIGHEST (final
   price, unchanged), and a NEW MONITOR pass
   — the last word before damage applies —
   re-applying the same combined cap. All
   three passes check isCancelled() at their
   own moment instead of ignoreCancelled, so
   a cancel-then-un-cancel event is clamped
   by the later passes; an event still
   cancelled at MONITOR applies nothing. The
   MONITOR pass logs every trim it makes at
   INFO — the audit trail whose absence hid
   the v4 failure.
2. FLOOR ENFORCEMENT (new config toggle
   floor-enforcement, shipped true): a listed
   player never SITS below the floor. Listing
   a below-floor player lifts him to the
   floor immediately; a repeating 10-tick
   task lifts any listed player found below
   it (bare health only, absorption
   untouched), logging every lift. In the
   Nov 28 shape, he would have been back at
   2.0 within half a second of listing,
   before the 18:03 hit.
3. Status and boot lines report the new
   protections (enforcement state + the
   three clamp passes).

Residual risk, stated plainly: a damage
application that bypasses the Bukkit event
system ENTIRELY (a direct setHealth kill)
cannot be intercepted by any event plugin.
The enforcer shrinks that window by never
leaving a listed player below the floor, so
a direct drain must do full floor-plus
damage in one go — and any post-HIGHEST
event-path raise now leaves a MONITOR log
line, so a future failure is diagnosable.

PROOF AT BUILD: unit suites 138/138 (the v4
suite of 116 re-run unchanged + FloorGuard-
Test 22: enforcement math, the below-floor
hit, the post-HIGHEST raise re-trimmed at
MONITOR, the cancel/un-cancel shape, the
mauling at the floor, and the full Nov 28
sequence replayed — pre-listing mauling,
enforcer lift on listing, the killing hit
settling at the floor). Rig regression 33/33
on the mirror (Paper 26.3-256) in
co-residency with the LIVE ExcelDowned 1.0.5
jar and its depends: S1 armed (hooks all
three families, boot + status report
enforcement ON and the three clamp passes),
S2 dormant, S3 absence, S4 block-off, S5
enforcement-off — SEVERE 0 throughout.
RIG LIMIT, stated plainly: a bot-driven
staged mauling was attempted and could not
run — every mineflayer install in the
sandbox rejects the 26.x protocol (the same
wall the Halloween toggles lane recorded);
no live-victim damage was staged on the rig.
The behavioral proof is the unit simulation
through the production math + the handler
placement, as with v4. A staged live proof
after install is named below as proof owed,
not as an install gate (Mike's bypass
posture).

## Candidate

- ExcelTestMode-v5.jar — 28,726 B / SHA-256
  c67e60c99ecb4b0cdbc2196b218c4ef9b4f4e6c2de5
  f7324c16c2dd540d15dc4
  Deterministic (two builds byte-identical,
  cmp-verified). Contents: plugin.yml (v5,
  softdepend [mcMMO, Jobs, EliteMobs,
  ExcelDowned]), config.yml (enabled: true,
  block-downed: true, floor-enforcement:
  true, players: []), the 6 exceltestmode
  classes + 3 hook classes; nothing foreign.
- deploy-config.yml — 10,192 B / SHA-256
  7480632975b41be2ebfe488fb3d13888b8cc2d8c3
  6f382ca0ff6a2105b007285
  = the jar's bundled config (extraction-
  verified, cmp-equal to the build config).
  It is the v4 deploy config plus the
  floor-enforcement key and its reason block;
  the live config is byte-identical to the
  v4 deploy config (RECEIPTS.md), so placing
  it changes nothing else — the players list
  stays empty.

## Live-premise receipts (G1)

In this packet's RECEIPTS.md, from read-only
bridge pulls Nov 28, 2026, ~8:16 PM CT
(copies in pull-g1/):
- Live jar plugins/ExcelTestMode-v4.jar =
  26,940 B / 859f6f38... (byte-identical to
  the v4 candidate as installed Nov 28).
- Live config plugins/ExcelTestMode/
  config.yml = 9,269 B / 3acd656f...
  (byte-identical to the v4 deploy config;
  enabled: true, floor-hp: 2.0, players: []).

## Scope

- REPLACES plugins/ExcelTestMode-v4.jar
  with ExcelTestMode-v5.jar (v4 jar renamed
  to ExcelTestMode-v4.jar.bak-20261128-prev5
  in place, the standing pattern) and
  PLACES plugins/ExcelTestMode/config.yml
  with deploy-config.yml (live config first
  copied to config.yml.bak-20261128-pre-v5).
- NOTHING else changes: no other jar, no
  other config, no data folder content
  (suppressed-gains.log untouched), no
  player data. The inert .bak jars stay.
- Rollback: swap the .bak jar back and
  restore the config backup; v4 behavior
  returns whole (floor-enforcement: false
  in the v5 config is the softer rollback
  for the enforcement leg only and needs
  no swap).

## Gates (failsafe-owned)

- Marker discipline with re-checks before
  Shut Down and before Start; BACKUP FIRST
  + cap-at-6 per the standing spec.
- Emptiness: RCON list = 0/10 twice.
- Live-jar gate (STOP on mismatch): live
  plugins/ExcelTestMode-v4.jar must equal
  26,940 B / 859f6f38... (RECEIPTS.md) at
  swap time; live config must equal
  9,269 B / 3acd656f... before placement.

## Boot verify

- "[ExcelTestMode] Gain suppression ON -
  hooks attached: [mcMMO, Jobs, EliteMobs]"
  and "[ExcelTestMode] Test Mode ready -
  listed players take full damage but
  cannot drop below 2.0 HP (0 player(s)
  listed). ExcelDowned downing is BLOCKED
  for listed players... Floor enforcement
  ON - a listed player below the floor is
  lifted back to it (checked every 10
  ticks). The clamp runs at HIGH, HIGHEST
  and MONITOR (v5 last-word guard)."
- Console /testmode status answers in full
  (floor line, "Downed block ON" line,
  "Floor enforcement ON" line, suppression
  state, no exception).
- Guild state per the standing boot scan;
  SEVERE 0 attributable.
- Marker: ~/workspace/testmode-v5-floor-fix-20261128/packet/INSTALLED.txt

## Same-pass surfaces

None player-facing (operator tool — see
SURFACES.md). Owed with the install, fired
as a D228 follow-on by the installing lane:
GitHub release "ExcelTestMode v5" with the
jar attached + the wrv-plugins records
package updated with the build RECORD.md
(full text in SURFACES.md).

## Proof owed after install (not a gate)

One staged session, test player listed:
drive him below the floor first (unlisted),
then list him and confirm the enforcement
lift to 2.0 in the log; then park him at
the 2.0 floor under repeated EliteMobs
elite hits (the mauling shape, including a
spawned elite — spawned elites count per
Mike's Nov 28 ruling) and confirm no death,
health pinned at 2.0, and any MONITOR-guard
trims logged. Closes P-TESTMODE-V4-FLOOR-
FAIL-20261128's proof leg; the build +
filing close the rest now.
