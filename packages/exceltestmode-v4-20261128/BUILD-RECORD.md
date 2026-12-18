# RECORD — ExcelTestMode v4 (fix: ExcelDowned can down a test player at the floor)

Lane: TESTMODE V4 BUILD LANE, Sat Nov 28, 2026, ~4:33 PM CT onward.
Trigger: Mike's ruling Nov 28, 2026, 4:32 PM CT (tapped "Yes,
block knockdowns in test mode" + said it in words): while a
player is in test mode, ExcelDowned must NEVER put them into
the downed state, not even in multi-hit maulings at the 2.0 HP
floor. This settles P-TESTMODE-DOWNED-20261128 (parent backlog
line 1874). This lane BUILDS + FILES only — no install, no
live-server changes, no panel actions, no sends. The failsafe
owns the install.

## DIAGNOSIS (written before the fix, from source + live jar)

### How ExcelDowned decides to down (verified against the LIVE jar)

Read from two sources that agree byte-for-byte on the rule:
(a) the 1.0.4 source tree (~/workspace/downed-104-wandfix-
20261123/work/build-1.0.4/src/com/winkreyes/exceldowned/
DownedListener.java + FixPolicy.java), and (b) the LIVE
ExcelDowned-1.0.5.jar pulled by the Nov 28 plugin audit
(~/workspace/plugin-audit/pulls/20261128-040919/plugins/
ExcelDowned-1.0.5.jar), decompiled with javap this lane:
FixPolicy.entersDowned bytecode is identical to the 1.0.4
source, and DownedListener.onDamage carries
@EventHandler(priority = HIGHEST, ignoreCancelled = false)
with the standing-player branch reading
getFinalDamage() -> Player.getHealth() -> entersDowned ->
setCancelled.

The rule, exactly: for a STANDING (not already downed)
player, on an EntityDamageEvent, ExcelDowned enters the
downed state iff ALL of these hold at the moment ITS handler
reads the event:
  - cause is not VOID (VOID returns early);
  - the event is not already cancelled;
  - the player holds no totem of undying in either hand;
  - event.getFinalDamage() >= player.getHealth()
    (health BEFORE the hit applies; absorption is NOT
    counted — the check is blind to absorption hearts).
It then cancels the event and calls enterDowned. There is
NO veto surface: DownedEvents.DownedEnterEvent is explicitly
non-cancellable ("the state machine has already decided when
these fire"), and ExcelDownedAPI exposes only isDowned /
bleedOutRemainingMs / revive / reviveByCleric — no bypass
registration. (Its internal bypassDeath set is its own
finalize-death latch, not an API.)

### Why v3's floor does not reliably pre-empt it

v3's floor handler runs at EventPriority.HIGHEST — the SAME
priority as ExcelDowned's intercept. Within one priority,
Bukkit runs handlers in plugin registration order, which is
not a guaranteed contract. Two failure shapes follow:
  1. Same-priority race: on any boot where ExcelDowned's
     handler is registered first, it reads the UNCLAMPED
     final damage. At the 2.0 floor, any hit with final
     damage >= 2.0 satisfies its trigger and the test
     player is downed before the floor clamp ever runs.
  2. Absorption blindness: even when the floor clamp runs
     first, it prices the pool (health + absorption). A
     test player at 2.0 HP with 10 absorption taking an
     11-final hit is clamped to the pool allowance 10.0 —
     health would stay 2.0 — but 10.0 >= 2.0 health, so
     ExcelDowned's absorption-blind trigger still fires.
The Nov 28 re-proof's Leg A2 PASS (single crossing hit,
20.0 -> exactly 2.0f, Downed never intercepted) exercised
only the shape where the clamp happened to win and no
absorption was in play. The mauling-at-the-floor shape was
never covered. (The fight-delivery session's 3 downings on
v1 are NOT evidence here — v1's floor never armed at all;
see the v3 record.)

## THE FIX (v4) — design

Pre-empt at a strictly earlier priority, against Downed's
own trigger condition:

1. NEW handler onDamagePreDowned at EventPriority.HIGH —
   one full priority BEFORE ExcelDowned's HIGHEST read, so
   registration order can never matter. Same gates as the
   floor handler (isTestPlayer predicate, SURVIVAL/
   ADVENTURE only, excluded causes skipped). When the
   downed-block toggle is off it returns immediately and
   v4 behaves exactly as v3.
2. The clamp allowance becomes a COMBINED cap, computed in
   TestModeMath (pure, unit-tested):
     combinedCap = min( floorAllowance , downedSafeCap )
     floorAllowance = allowedDamage(health, absorption,
                      floor)            [v3, unchanged]
     downedSafeCap  = health - 1e-6     [new: the largest
                      final damage that cannot satisfy
                      Downed's finalDamage >= health test]
   After the clamp, the event's final damage is strictly
   below the player's health, so Downed's lethal test is
   false no matter what its handler sees — and the floor
   allowance still bounds the hit, so health lands exactly
   as v3 promised. The 1e-6 margin is ~6 orders of
   magnitude above the rescale's floating-point noise
   (the settle pass below re-checks the settled number)
   and ~6 orders below any real damage quantum.
3. The existing HIGHEST floor handler is kept and now
   applies the SAME combined cap (shared private method):
   it re-prices anything a third-party handler changed
   between HIGH and HIGHEST and keeps v3's "price the
   final hit" property for the damage that actually
   applies. In the normal case it finds nothing to trim.
4. Config toggle `block-downed: true` (shipped true per
   Mike's ruling). Setting it false restores exact v3
   behavior — the escape hatch exists for a session that
   deliberately tests ExcelDowned itself (downing the
   test player on purpose) while keeping gain
   suppression. /testmode status reports the toggle;
   the boot log and the player ON message state it.
5. plugin.yml gains softdepend: ExcelDowned — it
   documents the deliberate interop and fixes a
   deterministic enable order (ExcelDowned first). The
   guarantee does NOT rest on it: HIGH precedes HIGHEST
   by priority regardless of registration order.

What is NOT covered, stated plainly: a hypothetical third-
party HIGHEST handler registered between ExcelTestMode's
HIGH clamp and ExcelDowned's read that RAISES a test
player's incoming damage back to >= health would defeat
any outside pre-emption; nothing in the live stack does
this (player-damage modifiers in the fleet only reduce).
Damage from excluded causes (VOID, SUICIDE) keeps v3's
shipped semantics: VOID can never down anyone (Downed
itself skips it); SUICIDE (/kill) is an operator's own
act and Downed intercepts it for every player, listed or
not — unchanged from stock.

Unchanged from v3: the activation model, the floor math,
the three gain hooks and their event points, the
suppression log format, the command surface (plus the
status/boot/message mentions of the new toggle), the
config keys (one added), and the pure classes other than
TestModeMath's three new functions.

## PROGRESS LOG

- ~4:33 PM CT — lane opened; v3 record + sources read;
  Downed trigger verified against source AND the live
  1.0.5 jar (javap); design above written before any code.
- ~4:40 PM CT — code landed in the v4 tree (copied from
  the v3 build tree): TestModeMath gains wouldTriggerDowned
  / downedSafeCap / combinedCap; ExcelTestMode gains the
  HIGH pre-emption handler, the shared applyClamp (HIGHEST
  handler kept), the block-downed toggle (loadSettings,
  boot line, status line, player ON message); plugin.yml
  v4 + softdepend ExcelDowned; config.yml gains the
  block-downed key with its reason block. All other v3
  files byte-identical.
- ~4:47 PM CT — unit suites: 116 passed / 0 failed (the
  full v3 suite of 64 re-run unchanged + DownedBlockTest
  52: the mirrored trigger, the cap values, v3 parity
  where the floor binds, the mauling at the floor, the
  crossing hit + same-tick follow-up, the absorption
  corner — v3's hole stated in numbers, then closed —
  unlisted players untouched, toggle-off mid-combat,
  block-off restoring exact v3).
- ~4:50 PM CT — candidate built: ExcelTestMode-v4.jar,
  26,940 B / SHA-256 60b8394fa6e5098c5a50a68036fd307f
  70d61ca6bc3a911e88855915cf516894; two builds
  byte-identical (cmp-verified). Contents: plugin.yml
  (v4, softdepend [mcMMO, Jobs, EliteMobs, ExcelDowned]),
  config.yml (enabled: true, block-downed: true,
  players: []), the 6 exceltestmode classes + 3 hook
  classes; nothing foreign. SUPERSEDED at ~4:57 PM by
  the YAML fix below (new hash 859f6f38…).
- ~4:52 PM CT — G1 live receipts pulled read-only via
  the bridge router into packet/pull-g1/: live
  ExcelTestMode-v3.jar 25,436 B / aa21352c… (byte-
  identical to the v3 candidate as installed); live
  config.yml 8,363 B / 8d436d02… (byte-identical to
  the v3 deploy config; enabled: true, floor-hp: 2.0,
  players: [], no block-downed key yet); census = a
  positive dir listing of the live plugins folder
  (634 entries): exactly one ACTIVE ExcelTestMode jar
  (v3; v1/v2 present only as inert .bak files) and
  ExcelDowned-1.0.5.jar the active Downed jar.
- ~4:55 PM CT — RIG REGRESSION, FIRST RUN: FAILED, and
  the failure was this lane's defect, caught by the
  rig exactly as intended. The v4 plugin.yml
  description (a single-line plain YAML scalar)
  contained a colon-space ("can never down them:
  ExcelDowned…") from the appended v4 sentence —
  invalid YAML; Paper refused the plugin ("Invalid
  plugin.yml … mapping values are not allowed here")
  and every TestMode assertion in S1/S2 missed. The
  first attempt's S1 boot had also been cut mid-enable
  by a service restart and was re-run from scratch.
  FIX: the sentence now reads "can never down them.
  ExcelDowned downs…"; plugin.yml + config.yml both
  parse clean under a YAML loader (softdepend list
  [mcMMO, Jobs, EliteMobs, ExcelDowned] confirmed);
  jar rebuilt, still 26,940 B, new SHA-256
  859f6f3884ead7243b91f7da5cfb3db9e67fc26bee411862f9
  b7cc77df091774, two builds byte-identical. The unit
  suites do not read plugin.yml and were not re-run
  for this text-only fix; the regression re-run below
  is the proof.
- ~5:05 PM CT — RIG REGRESSION, SECOND RUN: 27 of 28
  assertions PASS; the one FAIL ("S1 all three hook
  families attached") was rig-state damage from this
  lane's own kill of the first run, NOT a code defect:
  the kill landed during S3's jar move-out, stranding
  mcMMO/Jobs/EliteMobs/CMILib/Vault/EMFixes in the
  script's /tmp hold dir, so S1 booted without them and
  TestMode honestly reported "hooks attached: none;
  absent or disabled: [mcMMO, Jobs, EliteMobs]". All
  stranded jars restored to the rig from the hold dir
  and the regression re-run clean (third run). S1's
  co-residency assertions all passed in run 2 as far as
  they went: ExcelDowned 1.0.5 enabled alongside v4,
  boot reported the BLOCKED line, toggle + status
  reported the block, SEVERE 0; S2 dormant, S3 absence
  (block armed with no ExcelDowned present, no
  NoClassDefFoundError) and S4 block-off all passed.
- ~5:13 PM CT — RIG REGRESSION, THIRD RUN: 28/28 PASS,
  FAIL=0 (rig-logs/regression-v4-run3.log; scenario logs
  regression-v4-s1-coresident.log / -s2-dormant.log /
  -s3-absence.log / -s4-blockoff.log).
  - S1 co-residency: the LIVE ExcelDowned 1.0.5 jar
    (audit pull, 233d20b8…) + its hard depends (live
    Magic + ExcelItems jars) + mcMMO/Jobs/EliteMobs:
    ExcelDowned enabled 22:48:36, ExcelTestMode v4
    enabled 22:48:37 (softdepend order as designed),
    "Gain suppression ON - hooks attached: [mcMMO,
    Jobs, EliteMobs]", boot Done (44.732s), the BLOCKED
    boot line present, console toggle ON logged,
    status reported "Downed block ON" + the listed
    player, SEVERE 0, no CommandException.
  - S2 dormant (enabled: false): refusal shape intact,
    players list untouched. S3 absence (v4 alone): the
    block arms with no ExcelDowned present and no
    NoClassDefFoundError — the pre-emption compiles
    against no Downed class. S4 (block-downed: false,
    Downed present): boot + status report the block
    OFF, toggle works, SEVERE 0.
  - WHAT THE RIG DOES AND DOES NOT PROVE, plainly: the
    rig has no joined player, so no damage could be
    staged against a real victim and NO live downing
    attempt was made or claimed. The rig proves
    activation, co-residency with the real Downed jar,
    enable order, and the toggle wiring. The behavioral
    proof of the block is (a) the trigger analysis
    verified from the live jar's bytecode (Downed
    downs iff the final damage it reads at HIGHEST is
    >= current health, absorption ignored, no veto
    event), (b) the HIGH-priority placement, which
    precedes that read by construction, and (c) the
    52-check unit simulation settling every briefed
    sequence (mauling at the floor, crossing + same-
    tick follow-up, the absorption corner) through the
    production math with Downed's test false on every
    hit. A live in-game mauling proof is NOT required
    to file (Mike's bypass posture); it remains the
    one unproven-in-live-play surface and is named as
    proof-owed in the packet.
- ~5:22 PM CT — FILED + CLOSED OUT. Packet complete at
  ~/workspace/testmode-v4-20261128/packet/
  (INSTALL-PACKET.md — lint 8821 B / max line 66 /
  non-ASCII 36; RECEIPTS.md; SURFACES.md; SHA256SUMS;
  the jar; deploy-config.yml 9,269 B / 3acd656f… =
  the jar's bundled config, extraction-verified;
  pull-g1/ with the live v3 jar + config + census).
  MANIFEST PENDING entry "ExcelTestMode v4
  (Nov 28, 2026)" filed under PENDING entries and
  read-back verified exactly once (heading grep
  count 1; the only other "## PENDING —" line is the
  MANIFEST's own template placeholder). Parent
  backlog P-TESTMODE-DOWNED-20261128 updated with
  Mike's YES + the built/filed state. Daily-log line
  appended. Surfaces owed with the install (GitHub
  release + records package) are named in
  SURFACES.md for the installing lane's D228
  follow-on. THIS LANE'S WORK IS DONE: v4 is built,
  proven at build level, and filed; the failsafe
  owns the install at the next verified-empty
  moment; live remains v3 until then.
