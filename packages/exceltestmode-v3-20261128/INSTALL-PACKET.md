# INSTALL PACKET - ExcelTestMode v3

Lane: fix (filed Nov 28, 2026). SINGLE
install, no chain: a jar swap + config
placement for the standalone fleet test tool.
This packet fixes the v2 defect proven live
by burn-down Lane 26 (Phase 2b, Nov 28, 2026,
~5:35 AM CT). Full diagnosis + fix record:
~/workspace/testmode-v3-20261128/RECORD.md.
Backlog: P-TESTMODE-V2-SUPPRESSION-DEFECT-20261128.

## What ships

ExcelTestMode v3 — the standalone fleet
testing tool (NOT a gameplay feature, NOT an
EliteMobs fix), upgraded from the live v2.

v1/v2 behavior, UNCHANGED: the damage floor
(listed players take full, real damage but a
hit cannot carry them below the configured
floor, shipped 2.0 HP; victim-axis handler at
HIGHEST pricing the FINAL damage, never a
cancel) and the v2 gain suppression (for
LISTED players, gains from mcMMO, Jobs and
EliteMobs are blocked at those plugins' own
cancellable events — McMMOPlayerXpGainEvent;
JobsExpGainEvent + JobsPrePaymentEvent +
JobsPaymentEvent; EliteSkillXpGainEvent —
and EliteMobs kill rewards are blocked by
exclusion from the dead elite's damagers
table; every blocked gain is written with
its amount to plugins/ExcelTestMode/
suppressed-gains.log, the measurement
oracle). The three hook classes, the floor
math, the log format and the command surface
are byte-for-byte the v2 sources.

## The defect v3 fixes (plain language)

v2's gain suppression NEVER ENGAGED on the
live server, and neither did its floor. The
root cause is the plugin's activation model,
not the hooks: v2's onEnable read the config
master switch (enabled: false, the shipped
posture) and returned BEFORE loading its
settings, registering its damage handler, or
attaching any gain hook. But the /testmode
command kept working anyway — Bukkit's
PluginCommand defaults its executor to the
plugin instance, which overrides onCommand —
so an operator could toggle a player ON, get
"Test Mode ON (floor 2.0 HP)" back, have the
list written through to config, and be told
(including the player) that gains were
suppressed and logged, while none of it was
running. /testmode status even crashed in
that state (it reads the suppression log
object the early return never built; the
live log shows the CommandException three
times). Lane 26 proved the outcome live:
test mode ON, four natural digs paid in full
(mcMMO Excavation +485, Jobs Digger +1.72,
Jobs money +$0.75), and suppressed-gains.log
was never created. The live boot log
(05:12:11, Nov 28) shows the DISABLED line
and no "Test Mode ready" / "hooks attached"
line — the machinery never started. Mike's
Nov 28 no-gains rule is NOT in force on the
live server until this fix is installed and
re-proven.

WHAT V3 CHANGES (the activation model only):

1. Settings load in every state and the
   command executor is registered explicitly
   — no reliance on Bukkit's default executor.
2. The shipped config arms the machinery at
   boot (enabled: true) with an EMPTY players
   list. Nobody is protected or suppressed
   until an operator lists them; a toggle
   takes effect immediately and its promise
   is true the moment it is made — no config
   edit, no restart in the session flow.
   DELIBERATE POSTURE CHANGE, stated plainly:
   v1/v2 shipped enabled: false, and that
   posture was the defect's trigger. "Ships
   off" survives in the only way that ever
   mattered: an empty list affects nobody.
3. enabled: false + restart remains available
   as a hard off, and it is now honest: the
   plugin loads DORMANT (no handler, no
   hooks) and /testmode REFUSES every
   invocation — toggle and status alike —
   with the reason and the remedy. No list
   mutation, no write-through, no false ON.
4. The floor handler reads the same
   isTestPlayer predicate the gain hooks read
   (armed + listed) — one runtime seam, so
   floor and suppression can never disagree
   about whether a player is in test mode.
5. /testmode status can no longer crash: the
   suppression log object exists in every
   state, and the dormant path never reaches
   the status printer.

## Ordering

Single install, any verified-empty window.
No chain, no pairing. Backup-first per
standing discipline (the jar + config being
replaced).

## Live-premise receipts (G1)

Fresh pulls, Nov 28, 2026 ~5:52 AM CT via the
bridge router (copies in this packet's
pull-g1/; see RECEIPTS.md):

- Live jar: plugins/ExcelTestMode-v2.jar —
  24,792 B / SHA-256 6c692808… = the v2
  candidate exactly, as installed Nov 28,
  05:14 (failsafe window 20261128-0504).
- Live config: plugins/ExcelTestMode/
  config.yml — 7,748 B / SHA-256 161eca79… =
  the v2 deploy config (enabled: false,
  floor-hp: 2.0, players: []) — Lane 26's
  close-out restore, confirmed byte-identical
  by this independent pull.
- Live plugins census (same session):
  exactly ONE active ExcelTestMode jar
  (ExcelTestMode-v2.jar) and one ExcelTestMode
  data folder; an inert
  ExcelTestMode-v1.jar.bak-20261128-prev2
  backup file also sits in the plugins folder
  (not a live jar; leave it).

## Candidate

- ExcelTestMode-v3.jar — 25,436 B / SHA-256
  aa21352cd50acca12eb85dc5a9c4e6245e10915733fb7efa9d42ae6016b6187d
  Deterministic build: two consecutive builds
  byte-identical (cmp-verified). plugin.yml
  inside the jar: name ExcelTestMode, version
  v3, main exceltestmode.ExcelTestMode,
  softdepend [mcMMO, Jobs, EliteMobs], NO
  hard depend. Jar contents: plugin.yml,
  config.yml, the exceltestmode classes
  (plugin, floor math, log format + writer,
  gate) and the three hook classes — nothing
  foreign bundled.
- deploy-config.yml — 8,363 B / SHA-256
  8d436d0297942309c759b60c42ee5eee8b3c4d96b2e23042476224995c928f51
  Byte-identical to the config bundled in
  the jar (extraction-verified): enabled:
  true, floor-hp: 2.0, players: [],
  suppress-gains section present with every
  toggle true; zero WRV values. The enabled
  flip false->true against the live config
  is the fix's posture change (see above);
  the live players list is empty, so the
  placement loses nothing.
- Tests: 64 passed / 0 failed — the full v2
  unit suite (TestModeTest 33 floor +
  GainSuppressionTest 31) re-run unchanged
  against the v3 tree.
- Rig regression (local Paper 26.3-256;
  rig-regression.sh; logs in the lane
  folder's rig-logs/): 19/19 assertions PASS
  across three boots, all with SEVERE 0.
  * BEFORE (v2 jar + v2 shipped config,
    mcMMO + EliteMobs present): the live
    sequence reproduced end for end —
    DISABLED boot, console toggle accepted
    ("TEST-MODE ON"), status crashed with
    the identical CommandException
    (sendStatus, ExcelTestMode.java:519) as
    the live log. rig-logs/
    repro-v2-bootdisabled-toggleon.log.
  * S1 ARMED LIVE SEQUENCE (v3 jar + v3
    shipped config + the live plugin set —
    EliteMobs 10.9.17, Jobs 5.2.6.3 with
    CMILib 1.6.1.2 + Vault 2.0.0 pulled
    read-only from live, fleet mcMMO
    2.3.003, ExcelEMFixes v32): boot lines
    "Gain suppression ON - hooks attached:
    [mcMMO, Jobs, EliteMobs]" and "Test Mode
    ready ... (0 player(s) listed)", Done
    (44.370s); console /testmode RigTester
    on logged ON; /testmode status answered
    in full (1 player listed, suppression
    state, log file); toggle off clean.
    ALL THREE hook families attach on the
    shipped posture — the exact sequence
    that was inert on v2.
  * S2 DORMANT KILL-SWITCH (v3 + enabled:
    false): DISABLED boot line, no hooks
    line, toggle AND status both answered
    with the refusal message, no TEST-MODE
    ON line, no exception, and the config
    players list still [] afterwards.
  * S3 ABSENCE PATH (v3 alone): "hooks
    attached: none; absent or disabled:
    [mcMMO, Jobs, EliteMobs]", Test Mode
    ready, status clean, no
    NoClassDefFoundError.
  Rig limit, disclosed: the rig has no
  joined player, so a behavioral gain (dig
  -> suppressed) cannot be staged in it;
  the rig proves the activation + attach
  layer for every hook family, which is
  the layer that failed. The behavioral
  re-proof is owed live after install —
  see Proof owed.

## Live-jar gate (STOP on mismatch)

STOP if, at the swap moment, the live
ExcelTestMode jar is not 24,792 B /
6c692808… or the live config is not
7,748 B / 161eca79… — a changed premise
means someone enabled test mode or listed
a player in the meantime, and the config
placement then needs a merge (preserve the
live players list and enabled value), not
a blind place. Marker re-checks before
Shut Down and before Start per standing
discipline; BACKUP FIRST (jar + config);
emptiness list = 0/10 twice (weekend
protocol if Mike directs otherwise).

## Scope

Replace plugins/ExcelTestMode-v2.jar with
ExcelTestMode-v3.jar (remove the v2 jar;
leave the inert v1 .bak file as it lies)
and place deploy-config.yml as plugins/
ExcelTestMode/config.yml. ONLY those two
paths. Untouched: every other plugin, all
EliteMobs / mcMMO / Jobs content and data,
all player data. No suppressed-gains.log
exists yet; v3 creates it lazily on the
first suppressed gain.
Rollback: remove ExcelTestMode-v3.jar,
restore ExcelTestMode-v2.jar + the
pre-window config from the window backup
(byte reference copies in pull-g1/) — the
exact pre-window state. (Rollback restores
the v2 defect along with v2; it is a
safety net, not a destination.)

## Boot verify

- Boot Done line present; SEVERE 0
  attributable.
- "Gain suppression ON - hooks attached:
  [mcMMO, Jobs, EliteMobs]" line present,
  and "Test Mode ready - ... (0 player(s)
  listed)" line present (the v3 shipped
  state: armed, nobody listed). The v2-era
  "present but DISABLED" line must NOT
  appear — if it does, the placed config
  is not this packet's deploy-config; stop
  and check.
- Console /testmode status answers in full
  (floor line + suppression line + nobody
  listed) with NO CommandException in the
  log.
- Guild state unchanged (OPEN 5 of 5 at last
  record; verify, do not assume).
Marker on install:
~/workspace/testmode-v3-20261128/packet/INSTALLED.txt

## Same-pass surfaces (owed with the install)

See SURFACES.md in this packet: operator
tool, no player-facing surfaces (no Guide,
no tips, no menus, no What's New). Owed with
the install: the wrv-plugins records package
update and a GitHub release "ExcelTestMode
v3" whose changelog states the activation
fix in plain language (v2's suppression was
inert whenever the server booted with the
shipped config; the toggle reported ON while
nothing ran), the shipped-posture change
(enabled: true with an empty list; enabled:
false + restart is now a dormant hard off
whose command refuses toggles), and that
the floor, hooks and suppression log are
otherwise unchanged from v2. To be fired as
a D228 follow-on drop by the installing
lane / parent seat per standing practice.

## Proof owed after install

Iris-first per standing testing split (NOT a
gate — ship-it rule). ONE live session, in a
verified-empty moment, discharges BOTH
re-proofs (suppression AND floor — Lane 26's
Phase 2a floor verdict does not stand as
ExcelTestMode evidence: on that boot the
plugin never armed, so its exact-2.0 landing
is unattributed; see RECORD.md):

With v3 installed the plugin boots armed —
NO config edit and NO extra restart: the
session is just /testmode MikeExcel on,
then verify:

(a) SUPPRESSION (the brief's re-proof):
    dig 4 natural dirt in the wild (Lane
    24's surveyed spot -900, -100, outside
    all GP claims). plugins/ExcelTestMode/
    suppressed-gains.log must EXIST and show
    the gains with amounts — JOBS XP and
    JOBS MONEY lines from the digs and an
    MCMMO XP line (Excavation) — AND the
    player's Jobs state, mcMMO profile and
    balance must show ZERO delta afterwards
    (any movement is the defect recurring,
    recorded, not restored away silently).
(b) FLOOR (re-proof): with test mode still
    on, one controlled single-source damage
    event that would be lethal (the Lane 26
    shape: a staged generic hit) lands
    health exactly on 2.0 HP and never
    below; damage above the floor registers
    fully first (a non-lethal hit lands its
    real number).
(c) CLOSE: /testmode MikeExcel off, status
    shows 0 listed, suppression log lines
    counted into the session record.

End state noted in the session record; the
suppression log stays in place (it is the
oracle, not drift).
