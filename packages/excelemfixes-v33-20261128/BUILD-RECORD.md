# RECORD — ExcelEMFixes v33 (CalmBars fold, Wave 5) + Skills Menu probe fix

Lane: WAVE 5 BUILD LANE, Sat Nov 28, 2026, ~12:37 PM CT onward.
Desk work only — build + file; the failsafe owns the install.

## What this release carries

1. **CalmBars fold (consolidation programme Wave 5, D245/D246):**
   the standalone ExcelCalmBars 0.1.0 folds into ExcelEMFixes as
   the toggleable module `calm-bars` (config toggle
   `modules.calm-bars.enabled`). Behavior is D227: Jobs / mcMMO /
   EliteMobs XP-gain boss bars are held until 30 s out of combat
   (quiet period is a config value). Live-proven as a standalone
   Nov 28 (Lane 26: combat frame no XP bar, release frame bar
   present). Frozen per programme gate 8: `/calmbars` (+ alias
   `/calm`), its status|flush|reload shape, and the
   `excelcalmbars.admin` permission node.
2. **Skills Menu probe fix (P-SKILLSMENU-FIX-20261128):** one line
   in EmSkillsBridge.probe() — `getAllEnabledBonuses()` (removed
   by EliteMobs Nov 25) → `getAllBonuses()` (verified present in
   the live EM jar). Root cause:
   ~/workspace/skillsmenu-fallback-20261128/ROOT-CAUSE.md.
   Expected post-install: boot log shows "Skills Menu ready",
   fallback WARN count 0.

Version: v33 (D247 plain sequential; next after v32).
Big-release check (§4 gate 11): NOT big — an ordinary fold plus
a one-line fix; Wave 5 is not among the recorded big candidates.
Ships plain "v33", no star, no short name.

## Live premises (G1, pulled Nov 28, 2026 ~12:37 PM CT, bridge
## router — copies in packet/pull-g1/)

- plugins/ listing (positive listing, plugins-listing.txt):
  the only active ExcelEMFixes jar is ExcelEMFixes-v32.jar;
  ExcelCalmBars-0.1.0.jar present with data folder ExcelCalmBars.
- Live jar ExcelEMFixes-v32.jar — 708,298 B / SHA-256
  0a5815192ca179e255a7a4d62ffe08cf9236bde64972eb2f20874510aab98012
  (byte-identical to the v32 packet's installed candidate).
- Live config plugins/ExcelEMFixes/config.yml — 108,601 B /
  SHA-256 30812b3d0daf3c591ad45f7bad21036c0a81a2728dec1f40598c2656da73ff95
  NOTE: this is the v31-era config — it still carries the inert
  68-line test-mode section (enabled: false; no test-mode module
  exists in v32+, so the section is dead text). Diffed against
  the v32 packet's deploy-config.yml: exactly those 68 lines,
  nothing else. The v33 deploy-config composes on these LIVE
  bytes (house rule: compose on live, never on lineage).
- Live jar ExcelCalmBars-0.1.0.jar — 19,006 B / SHA-256
  111794a81c830f6886a5fe5881d358ccfc0387b83ab2d7a58c0ca6f877c899e0.
- Live config plugins/ExcelCalmBars/config.yml — 2,868 B /
  SHA-256 dede5592eded53bfa2f045d712c06d6d577aad80fd9d416abc383f5dd741a8f4
  = BYTE-IDENTICAL to the standalone's shipped defaults
  (diffed against the 0.1.0 source zip). WRV runs the shipped
  defaults unchanged: enabled true, quiet 30 s, max-hold 120 s,
  debug off, never-hold ["inventory protected"], patterns as
  shipped. Shipped defaults vs WRV values: IDENTICAL (D246).

## D227 vehicle judgment, preserved (programme Wave 5 note)

D227 kept CalmBars standalone "because the gate covers Jobs and
mcMMO bars as well as EliteMobs skill bars and must not depend
on any bar owner." The fold does not make it depend on a bar
owner — ExcelEMFixes owns no bars. The module keeps the property
that judgment protected: bars are identified by packet title
patterns derived from live configs, nothing unidentifiable is
held, every error path fails open, and there is NO hard depend
on Jobs or mcMMO (gate 7) — their bars are identified by packet
pattern only, so if either plugin is absent there are simply no
bars of that type to hold and the gate's behavior is unchanged.
No new softdepend is added either: the gate never calls Jobs,
mcMMO or EliteMobs APIs at all (damage events + Netty packets +
reflection-only NMS bridge, exactly as the standalone).

## Build

Tree: `build-v33/` (copy of the v32 build tree). New package
`excelemfixes/calmbars` (6 classes): CalmBarsModule (the module —
gate owner, listener, /calmbars executor), BossBridge, GateHandler,
BarPatterns, BarState, PlayerBars. The five logic classes are
verbatim ports of the standalone 0.1.0 sources (package name and
javadoc cross-references only); BarPatterns takes the module config
section instead of a whole plugin config; CalmBarsModule carries the
standalone's logic 1:1 with ctx accessors. D227 property kept: no
bar-owner API called, no depend added, no softdepend added
(compile-only Netty added to build.sh; Paper provides it at runtime).
Skills Menu fix: exactly one line — EmSkillsBridge.java:54
`getAllEnabledBonuses()` → `getAllBonuses()` (the optional probe
extra in the root-cause doc was considered and left out; task pins
the one-line scope). Version pins rolled v32 → v33 (VERSION
constant, plugin.yml, BridgeStatusTestMain, TimedEventGuideTest).

Candidate: **ExcelEMFixes-v33.jar — 727,429 B / SHA-256
64eeed330bb9b5a8c7a652c8d77e511ac072b5d2199168d94c0644b2eedc5e71**,
deterministic (two builds byte-identical). Jar census: 6 calmbars
classes present; bundled plugin.yml version v33, no `depend:` line,
excelcalmbars.admin declared; bundled config parses to 29 module
sections incl. calm-bars; the calm-bars values (enabled, quiet 30,
max-hold 120, debug off, never-hold list, all 5 patterns) parse
IDENTICAL to the live standalone config.

Tests: main suite **2,267 passed / 1 failed** — the 1 failure is the
pre-existing ClassFormTable pin ("Jester-shaped: armor named first
on the tie"), identical on pristine v30 (2,237/1), v31 (2,270/1) and
v32 (2,237/1); the +30 over v32 is the new CalmBarsModuleTest (22
standalone pattern expectations + null-section fail-open + plugin.yml
and config guards), all passing. Bedrock-abilities suites (run
separately — run-tests.sh stops at TestMain's exit(1) on the
pre-existing failure): Run A (no EM jar) BridgeTestMain 71/0 +
BridgeStatusTestMain 24/0; Run B (EM jar present) 71/0 +
BridgeEmMappingTestMain 26/0 + BridgeStatusTestMain 24/0 — including
the rolled "version: v33" pin, green.

Deploy config: live config (108,601 B / 30812b3d…) + the calm-bars
section ONLY, appended → **deploy-config.yml — 113,676 B / SHA-256
412a24be83fd7168c3e2303ee11b532797051b23b74eb14867c3e35eaf216c2f**;
live bytes are a strict prefix (additions only); parses to 30 module
sections (29 live incl. the inert test-mode remnant + calm-bars);
the test-mode remnant is preserved untouched and disclosed in the
packet.

## Rig proof (local Paper 26.3-256 rig, copy of the fleet rig tree)

Logs: `rig-proof/bootA.log`, `rig-proof/bootB.log`. The original rig
tree was not touched (work done in a copy).

- Boot A (v33 jar + deploy-config, calm-bars ON, EliteMobs present):
  "ExcelEMFixes v33 ready" with all 29 modules incl. calm-bars;
  "Calm Bars ready — quiet period 30s, max hold 120s, bridge ok";
  **"Skills Menu ready — native skill-bonus screens" present and the
  fallback WARN ("did not answer") count 0** — the probe fix proven
  against the live EliteMobs jar; Done (31.824s); SEVERE 0. (3 ERROR
  lines are Paper's version fetcher failing to reach the network
  from the sandbox — environment noise, present on any offline rig
  boot, unrelated to the plugin.)
- Boot B (same, calm-bars enabled: false): boot clean, 28 modules,
  calm-bars absent from the module list, zero Calm Bars lines,
  SEVERE 0, Done (33.105s) — the programme's module-off leg.
- The joined-player behavioral legs (hold/release/relog) cannot run
  on this rig without a client. The module is a class-for-class port
  of the standalone whose behavior was live-proven Nov 28 in Lane 26
  (combat frame: no XP bar; release frame: bar present), and its bar
  identification is covered by the unit suite. The packet states
  exactly this rather than claiming the legs were re-run.

## Filing (finish line: FILED, D212)

Packet **P-EXCELEMFIXES-V33-CALMBARS-20261128** at
`~/workspace/emfixes-v33-calmbars-20261128/packet/`:
INSTALL-PACKET.md (8,656 B / max line 66 / non-ASCII 0),
RECEIPTS.md, SURFACES.md, SHA256SUMS, deploy-config.yml,
staged/ExcelEMFixes-v33.jar, pull-g1/ (5 G1 copies).
MANIFEST PENDING stub filed under `## PENDING entries` in
~/workspace/wrv-install-queue/MANIFEST.md (heading at line 35);
read-back verified: the packet id appears exactly once.
NOT installed — the failsafe owns the install at the next
verified-empty moment. Same-pass surfaces are owed with the
install per the packet's SURFACES.md.

Module config toggle: **modules.calm-bars.enabled**.

---

## AMENDMENT — Nov 28, 2026, ~1:13 PM CT: CalmBars fold REVERSED (Mike's ruling)

Mike ruled in chat Nov 28, 2026, 1:13 PM CT: **"Pull CalmBars back
out standalone."** His reasoning, stated in the same exchange:
CalmBars holds mcMMO and Jobs XP boss bars during ANY combat,
anywhere on the server — its spam problem is server-wide, not
EliteMobs-only — so it does not belong inside ExcelEMFixes. It is
an explicit exception to the consolidation programme (D245/D246).
The standalone ExcelCalmBars 0.1.0 stays live, untouched, exactly
as it is now. (My earlier claim in chat that CalmBars "only
matters inside EM fights" was wrong and was corrected to Mike
before this ruling.)

The packet was FILED + PENDING and never installed (two failsafe
gate attempts failed on an occupied server), so the reversal is
entirely desk-side:

- The `calm-bars` module is REMOVED from the v33 tree: package
  `excelemfixes/calmbars` (6 classes) deleted, ModuleRegistry
  import + registration removed, plugin.yml description paragraph
  + `excelcalmbars.admin` node removed, bundled config.yml
  calm-bars section removed, CalmBarsModuleTest + its TestMain
  line + its run-tests.sh compile line removed, build.sh
  calm-bars comment + Netty compile-classpath lines removed (no
  remaining source imports io.netty), README calm-bars section
  removed. Post-edit grep of src/, build.sh, run-tests.sh,
  README.md for "calm": zero matches.
- v33's sole payload is now the Skills Menu probe fix
  (P-SKILLSMENU-FIX-20261128) — verified still in place:
  EmSkillsBridge.java:54 calls `getAllBonuses()`; zero references
  to `getAllEnabledBonuses()` remain.
- Pack returns to 28 modules.
- The deploy-config candidate returns to the live config bytes
  exactly (the calm-bars append is struck; see below).
- The ExcelCalmBars-0.1.0.jar removal is STRUCK from the window
  scope; the standalone jar is NOT touched by this window.

## Amendment results (Nov 28, 2026, afternoon CT)

- **Candidate: ExcelEMFixes-v33.jar — 708,293 B / SHA-256
  7a96368a376bf4247a1cdd8ecc5025319d0d9d15ec8c384c2918ba679f0162fe**,
  deterministic (two consecutive builds byte-identical, cmp
  clean). For scale: the v32 jar is 708,298 B — the amended v33
  is 5 B smaller, exactly the shorter method name in the one-line
  fix (getAllEnabledBonuses → getAllBonuses). Jar census: zero
  calmbars classes; bundled plugin.yml version: v33, no
  excelcalmbars.admin node, no calm text; bundled config.yml
  parses to exactly 28 module sections, calm-bars absent.
- **Tests:** main suite — across repeated runs of the same
  compiled classes the only failure that ever appears is the
  pre-existing ClassFormTable pin ("Jester-shaped: armor named
  first on the tie"), and it is intermittent per JVM run:
  2,237 passed / 1 failed on pin-failing runs, 2,238 passed /
  0 failed on pin-passing runs (4-run sample: 2 of each). That
  is the v32 shape exactly (v32 was recorded 2,237/1) with the
  +30 CalmBarsModuleTest checks gone with the module; no other
  failure appears in any run, and nothing in the amendment
  touches the ClassFormTable code or its test. Bedrock-abilities
  suites (run past TestMain's exit(1) per house procedure):
  Run A (no EM jar) BridgeTestMain 71/0 + BridgeStatusTestMain
  24/0; Run B (EM jar present) 71/0 + BridgeEmMappingTestMain
  26/0 + BridgeStatusTestMain 24/0 — identical to the pre-
  amendment v33 runs, incl. the "version: v33" pin.
- **Deploy config:** the pre-amendment candidate was verified
  byte-wise as live config (108,601 B) as a strict prefix + the
  calm-bars appendix ONLY. Amended deploy-config.yml =
  **108,601 B / SHA-256
  30812b3d0daf3c591ad45f7bad21036c0a81a2728dec1f40598c2656da73ff95**
  — byte-identical to the live config in pull-g1/; zero "calm"
  matches. Placing it at install is a content no-op; the release
  is jar-only in effect.
- **Rig proof** (fresh copy of the fleet Paper 26.3-256 rig
  tree at rig-amended/server, original untouched; new jar +
  amended deploy-config, EliteMobs present; log
  rig-proof/boot-amended.log): "ExcelEMFixes v33 ready" with
  exactly 28 modules (calm-bars absent, counted from the boot
  line); "Skills Menu ready — native skill-bonus screens"
  present; fallback WARN ("did not answer") count 0 — the probe
  fix proves on the amended build; "Calm Bars"/"calmbars" line
  count 0; Done (33.192s); SEVERE 0. Rig stopped cleanly after
  the checks.
- **Standalone jar, live-verified:** fresh read-only bridge pull
  of the live plugins/ExcelCalmBars-0.1.0.jar (Nov 28, 2026,
  ~1:19 PM CT) = **19,006 B / SHA-256
  111794a81c830f6886a5fe5881d358ccfc0387b83ab2d7a58c0ca6f877c899e0**
  — byte-identical to the G1 pull. It was never removed; it
  stays the live jar, untouched.
- **Packet amended in place** (same packet id): INSTALL-PACKET.md
  amendment section added + scope/gates/boot-verify rewritten;
  RECEIPTS.md + SURFACES.md + SHA256SUMS updated to the new jar
  and config. MANIFEST PENDING entry retitled "ExcelEMFixes v33
  (Skills Menu fix)" with the amendment in its step text, still
  PENDING, exactly once. FIRE-REQUESTED.txt re-created at
  ~/workspace/wrv-install-queue/FIRE-REQUESTED.txt naming the
  amended candidate (the earlier flag was consumed by the
  12:54 PM gate-failed run).
