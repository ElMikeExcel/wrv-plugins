# RECORD — ExcelTestMode v3 (fix: v2 gain suppression inert live)

Lane: TESTMODE V3 FIX LANE, Sat Nov 28, 2026, ~5:42 AM CT onward.
Trigger: burn-down Lane 26 Phase 2b (Nov 28, ~5:35 AM CT) proved
live that ExcelTestMode v2's gain suppression does not engage:
test mode ON, MikeExcel listed, four natural digs paid in full
(mcMMO Excavation +485, Jobs Digger +1.72, Jobs money +$0.75) and
plugins/ExcelTestMode/suppressed-gains.log was never created.
Mike's rule (Nov 28, ~4:23 AM CT): a player in test mode gains
NOTHING from Jobs, mcMMO, or EliteMobs, with suppressed amounts
logged. That rule is not in force live until this fix lands and
is re-proven. Backlog: P-TESTMODE-V2-SUPPRESSION-DEFECT-20261128.
This lane does NOT install and makes NO live changes (read-only
bridge pulls of the live log only).

## DIAGNOSIS (written before the fix, from source + live log)

### The live evidence (D:\muse-servers\wrv\logs\latest.log, read-only pull)

- [05:12:11] boot after the v2 install: "[ExcelTestMode]
  ExcelTestMode present but DISABLED (enabled: false in
  config.yml) - nobody is protected." — the ONLY enable-path
  line for ExcelTestMode in the whole boot. There is NO
  "Test Mode ready" line and NO "Gain suppression ON - hooks
  attached" line, and no hook-attach warning either:
  attachGainHooks() never ran.
- [05:36:29] "[ExcelTestMode] TEST-MODE ON: player=MikeExcel
  ... by=Rcon" and [05:38:25] TEST-MODE OFF — the /testmode
  command WORKED while the plugin was in its disabled state.
- Twice around those toggles: "org.bukkit.command.
  CommandException: Unhandled exception executing command
  'testmode' in plugin ExcelTestMode vv2 at
  exceltestmode.ExcelTestMode.sendStatus(ExcelTestMode.java:
  519)" — /testmode status CRASHED (see secondary defect).

### The mechanism (v2 source, ExcelTestMode.java)

onEnable() reads the config master switch FIRST:

    saveDefaultConfig();
    if (!getConfig().getBoolean("enabled", false)) {
        ... log DISABLED ... return;          // <-- early return
    }
    loadSettings();                            // never reached
    active = true;                             // never reached
    registerEvents(this, this);                // never reached
    attachGainHooks();                         // never reached

With the shipped config (enabled: false — the v1/v2 "ships
OFF" posture) the early return skips EVERYTHING: loadSettings
never runs (so suppressionLog stays null and the suppress
toggles stay at field defaults), the damage-floor listener is
never registered, `active` stays false, and no gain hook is
ever attached. Suppression could not have fired; neither
could the floor.

But the /testmode command is NOT gated by that return.
Bukkit's PluginCommand defaults its executor to the plugin
instance itself, and ExcelTestMode overrides onCommand — so
the command keeps working in the inert state: it mutates the
in-memory player list, writes the list through to config.yml,
logs "TEST-MODE ON", tells the operator "Test Mode ON for
MikeExcel (floor 2.0 HP)", and tells the PLAYER "...Gains
from mcMMO, Jobs and EliteMobs are suppressed and logged
while you are listed." Every word of that feedback was false
in the booted-disabled state. The plugin's feedback surface
lies about its activation state.

Lane 26's session recipe (from the gated proof entry) even
specified the safe sequence — set enabled: true, restart,
then toggle — but the lane found the toggle responding
without the restart and reasonably concluded the restart was
unnecessary ("the command layer is live despite the config
shipping enabled: false"). The plugin invited that error:
a command that answers is indistinguishable from a plugin
that is armed.

### Secondary defect found in the same evidence

/testmode status throws in the booted-disabled state:
sendStatus() unconditionally dereferences suppressionLog
(the "Log: <file>" part of the suppression line), which is
null because loadSettings never ran. CommandException at
ExcelTestMode.java:519, three times in the live log. The
operator's one diagnostic command crashes in exactly the
state where it is needed most. (Lane 26 saw only the first
status line — "1 player(s) listed" prints before the crash —
which is why its record says "status: 1 listed".)

### What this does to Lane 26's Phase 2a verdict — flagged plainly

Lane 26 used the floor as a discriminator: "the floor handler
engages under the runtime toggle even though the plugin
booted with enabled: false, so the suppression failure is
suppression-specific." That premise is FALSE on this
evidence: on the 05:12 boot the floor handler was never
registered and `active` was never true, so ExcelTestMode
cannot have clamped the Phase 2a crossing hit (the staged
40-damage hit at 05:38:01 that landed the player at exactly
2.0 HP). No plugin logged any intervention around the two
staged hits (05:37:55 / 05:38:01), and ExcelDowned's log
shows no event there; what produced the exact 2.0 landing is
NOT identified by this lane's evidence. Consequences:
(1) the defect is NOT suppression-specific — it is the
plugin's whole activation model; (2) Lane 26's Phase 2a
"floor PASS" should be treated as UNPROVEN for ExcelTestMode
and re-proven after v3 installs, alongside the suppression
re-proof (the packet below carries both). The fight-delivery
investigation's three downings with "test mode ON" (Nov 28,
pre-v2, on v1 — same early-return design, same
booted-disabled posture) are consistent with the floor never
having been live in that session either.

### Root cause, one sentence

The config master switch `enabled` gates the plugin's entire
activation (settings, listener, hooks) but not its command,
so in the shipped posture (enabled: false) the plugin is a
zombie: its command surface accepts toggles and reports
success while nothing it promises — floor or suppression —
is actually running.

### Why the v2 rig missed it

Every v2 rig boot that exercised the machinery booted with
enabled: true (boots B and C). The one shipped-defaults boot
(boot A) asserted only the DISABLED line and a clean Done.
No rig boot ever ran the live sequence: boot disabled →
toggle on at runtime → gain. The unit suites test the pure
classes (floor math, log format) through the GainGate seam —
they cannot see activation state at all.

## REPRODUCTION (rig, before the fix)

Rig copy of the v2 rig (Paper 26.3-256) + the v2 jar
(6c692808…, the installed build) + the shipped deploy config
(enabled: false) + mcMMO 2.3.003 and EliteMobs 10.9.17 present
and enabled. Console sequence after boot: `testmode RigTester
on`, then `testmode status`. Result
(rig-logs/repro-v2-bootdisabled-toggleon.log):

- Boot: "ExcelTestMode present but DISABLED (enabled: false
  in config.yml)" — no "Test Mode ready", no "hooks attached"
  line, although two of the three source plugins were present.
- Toggle: "TEST-MODE ON: player=RigTester ... by=CONSOLE" —
  accepted and logged in the inert state.
- Status: CommandException at ExcelTestMode.sendStatus
  (ExcelTestMode.java:519) — the identical crash, line number
  included, as the live log.

The live sequence is reproduced end for end. The v2 rig never
ran it: its machinery boots all had enabled: true, and its one
disabled boot asserted only the DISABLED line.

## THE FIX (v3) — design

One predicate, honest states, no third state:

1. **Settings always load; the executor is explicit.**
   onEnable now runs loadSettings() unconditionally (the
   suppression log object exists in every state) and registers
   the /testmode executor itself instead of relying on
   Bukkit's PluginCommand default — the default-executor
   behavior is what kept the v2 command alive in the inert
   state.
2. **Armed state (shipped posture):** the shipped config now
   carries enabled: true with an EMPTY players list. The
   floor listener registers and the gain hooks attach at
   boot; with nobody listed, every handler returns on its
   first check and nothing changes for anyone. The list —
   and only the list — turns test mode on per player, and a
   toggle's promise is true the moment it is made (no config
   edit, no restart in the session flow).
3. **Dormant state (hard off):** a boot with enabled: false
   registers no listener and no hooks, sets a dormant flag,
   and /testmode refuses EVERY invocation — toggle and
   status alike — with the reason and the remedy ("Set
   enabled: true ... and restart"). No list mutation, no
   write-through, no ON message, no player message. The
   refusal is the diagnostic.
4. **One seam:** the floor handler now calls the same
   GainGate.isTestPlayer predicate the three hooks read
   (armed + listed), replacing its private active+contains
   pair. Floor and suppression can no longer disagree about
   whether a player is in test mode.
5. **Status can no longer crash:** with loadSettings
   unconditional, suppressionLog is never null on the armed
   path, and the dormant path never reaches sendStatus.

Unchanged from v2: the floor math, the three hooks and their
event points, the suppression log format, the command surface
and messages on the armed path, the config keys, and the
pure classes (all 64 v2 unit checks re-run against v3 below).
The deliberate posture change — shipping enabled: true — is
stated here and in the packet in plain language: the
enabled: false ship posture WAS the defect's trigger, and
"ships off" is preserved in the only way that ever mattered
(an empty list affects nobody), while the hard off remains
available as enabled: false + restart, now with an honest
command surface.

Implementation: only ExcelTestMode.java changed (class doc +
a dormant flag + the onEnable restructure + the onCommand
dormant gate + the floor handler reading isTestPlayer), plus
plugin.yml (version v3, posture sentence), config.yml
(enabled: true, comments rewritten to describe the states
truthfully), the build README's Use/Config sections, and
build.sh's output name. The three hook classes, GainGate,
GainLogFormat, SuppressionLog and TestModeMath are byte-for-
byte the v2 sources.

## Candidate

- ExcelTestMode-v3.jar — 25,436 B / SHA-256
  aa21352cd50acca12eb85dc5a9c4e6245e10915733fb7efa9d42ae6016b6187d
  Deterministic (two builds byte-identical, cmp-verified).
  Contents: plugin.yml (v3, softdepend [mcMMO, Jobs,
  EliteMobs]), config.yml (enabled: true, players: []),
  6 exceltestmode classes + 3 hook classes; nothing foreign.
- deploy-config.yml — 8,363 B / SHA-256
  8d436d0297942309c759b60c42ee5eee8b3c4d96b2e23042476224995c928f51
  = the jar's bundled config (extraction-verified, cmp-equal
  to the build config).

## Tests

- Unit suites (run-tests.sh): 64 passed / 0 failed — the full
  v2 suite (TestModeTest 33 floor + GainSuppressionTest 31)
  re-run against the v3 tree, unchanged.
- Rig regression (rig-regression.sh, three Paper 26.3-256
  boots; rig-logs/regression-v3-s1-armed.log, -s2-dormant.log,
  -s3-absence.log): 19/19 assertions PASS.
  - S1 ARMED LIVE SEQUENCE (the regression proper): v3 jar +
    shipped config + the live plugin set (EliteMobs 10.9.17,
    Jobs 5.2.6.3 + CMILib 1.6.1.2 + Vault 2.0.0 pulled
    read-only from live, fleet mcMMO 2.3.003, ExcelEMFixes
    v32). Boot: "Gain suppression ON - hooks attached:
    [mcMMO, Jobs, EliteMobs]" and "Test Mode ready ...
    (0 player(s) listed)", Done (44.370s), SEVERE 0. Console
    toggle on -> TEST-MODE ON logged; status answered in
    full (1 player listed, suppression state, no exception);
    toggle off clean. All three hook families attach on the
    shipped posture — the exact sequence that was inert on v2.
  - S2 DORMANT KILL-SWITCH: v3 + enabled: false. Boot logs
    the DISABLED line (now naming the refusal); no hooks
    line; the toggle attempt and the status attempt both
    received the refusal message; NO "TEST-MODE ON" line;
    no CommandException; the config players list was still
    [] after the boot (no zombie mutation).
  - S3 ABSENCE PATH: v3 alone. "hooks attached: none; absent
    or disabled: [mcMMO, Jobs, EliteMobs]", Test Mode ready,
    status clean, SEVERE 0, no NoClassDefFoundError,
    Done clean — the softdepend absence path proven on v3.
  - Rig limit, disclosed: the rig has no joined player, so a
    behavioral gain (dig -> suppressed) cannot be staged in
    it; what the rig proves is the activation + attach state
    for every hook family, which is the layer that failed.
    The behavioral re-proof is owed on the live server after
    install and is named in the packet (suppression dig +
    floor crossing hit, one session).

## Filing (D212 — finish line = FILED)

- Packet: ~/workspace/testmode-v3-20261128/packet/
  (INSTALL-PACKET.md, RECEIPTS.md, SURFACES.md, SHA256SUMS,
  the jar, deploy-config.yml, pull-g1/ with the fresh live
  v2 jar + config + census).
- Fresh G1 receipts (Nov 28, 2026 ~5:52 AM CT, bridge router,
  read-only): live ExcelTestMode-v2.jar 6c692808… (= the v2
  candidate as installed); live config 161ECA79… = the v2
  deploy config (enabled: false, players: [] — Lane 26's
  byte-identical restore confirmed independently by this
  pull); census: exactly one ACTIVE ExcelTestMode jar on
  live (plus the inert ExcelTestMode-v1.jar.bak-20261128-prev2
  backup file).
- MANIFEST entry filed and read-back verified (see the
  filing note in the entry itself). The failsafe owns the
  install at the next verified-empty moment. This lane did
  NOT install and made NO live changes beyond read-only
  pulls.
