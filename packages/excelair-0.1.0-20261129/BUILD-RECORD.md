# BUILD RECORD — ExcelAir 0.1.0 (Nov 22, 2026)

## Why

Player report (Marvin, Java, Nov 22): his client runs a modded HUD
that replaces the vanilla HUD, so he has **no air bubbles at all** —
while fighting underwater (EliteMobs mariner quests) he cannot see
his oxygen; drowning ticks get lost among combat damage numbers.
Vanilla only exposes remaining air through the stock HUD's bubble
row, so the fix has to be server-side: an action-bar meter reaches
vanilla, modded-HUD and Bedrock (Geyser maps the action bar)
clients alike.

## What was built

`ExcelAir-0.1.0.jar` — a single-purpose Paper plugin, no plugin
dependencies (not EliteMobs-coupled, so no ExcelEM prefix).

- A repeating task (default every 4 ticks, `refresh-ticks`) checks
  every online player. When the player's **eyes are underwater**
  (eye-location block is water or a bubble column), it sends an
  action bar: `Air ▰▰▰▰▰▰▱▱▱▱ 9s` — a segment bar of remaining
  air (`getRemainingAir` / `getMaximumAir`) plus seconds left.
- Colours: aqua above the warn percent, yellow at or below
  `warn-percent` (50), red at or below `critical-percent` (30)
  with `LOW AIR` appended. At 0 air, still submerged, the empty
  red bar keeps being sent (pinned). On surfacing, sending stops
  and the action bar fades on its own.
- `/air` (alias `/airmeter`) toggles a player's own meter,
  default ON; opt-outs persist by UUID in
  `plugins/ExcelAir/optouts.yml`.
- Config (`config.yml`, one commented section per setting):
  `enabled`, `refresh-ticks`, `bar-length`, `warn-percent`,
  `critical-percent`, `show-seconds`. No hardcoded world or
  player names anywhere.
- Skips, by design: creative/spectator players (air does not
  apply), dead players, and players with Water Breathing (their
  air never drains; a pinned full meter would be noise).
- Action bar sent via Paper's Adventure API
  (`player.sendActionBar(Component)`).

Sources: `src/src/excelair/ExcelAir.java` (plugin + task +
command + opt-out store) and `src/src/excelair/AirBar.java`
(pure rendering math, Bukkit-free). Build mirrors the house
toolchain of the ExcelEMFixes build: manual javac, JDK 25 home,
`--release 21`, house build-libs Paper API jar + kyori 4.20 set.

## Artifact

- `~/workspace/excelair-20261122/ExcelAir-0.1.0.jar` — 9,220 B —
  SHA-256 `e1e226b06563ff987119beeabb7f3775e039599581d270498531cec0c02fab8a`
  (deterministic build: two consecutive builds, identical hash)

## Unit tests — 40/40 PASS

Plain-JVM suite (`./run-tests.sh`, house Check/TestMain pattern),
all against `AirBar.render`:

- Segment counts: 100% → 10/10, 65% → 7/10, 50% → 5/10,
  30% → 3/10, 0% → 0/10; bar-length 20 at 50% → 10.
- Colour thresholds: 100% and 65% OK; exactly 50% WARN
  (at-or-below), 51% OK; exactly 30% CRITICAL with `LOW AIR`;
  0% CRITICAL with `LOW AIR`.
- Seconds math (ceil; 300 ticks max = 15 s): 300→15, 195→10,
  180→9, 150→8, 90→5, 20→1, 19→1, 1→1, 0→0.
- Full text at 100% (`Air ▰▰▰▰▰▰▰▰▰▰ 15s`) and 0%
  (`Air ▱▱▱▱▱▱▱▱▱▱ 0s LOW AIR`); `show-seconds: false` renders
  the bar alone.
- Clamps: over-max renders as 100%, negative as 0%; degenerate
  maxAir 0 does not throw and renders as OK/full.

## Mirror rig proof — PASS, SEVERE 0

Rig: `~/workspace/excelair-20261122/rig/` — the house mirror rig
(Paper 26.2 jar, same libraries/versions as the ExcelEMFixes rig)
plus a rig-only driver plugin `AirRig` (never ships) that joins a
fake NMS player on an EmbeddedChannel and reads the packets the
server actually sends it. Boot line: `ExcelAir ready (enabled=true,
refresh=4 ticks, bar=10, warn<=50%, critical<=30%, opt-outs=0)`.
Runner result: done-marker reached, exit 0, **zero SEVERE lines**
(the only ERROR lines in the log are Paper's version fetcher
failing on the sandbox's blocked network — present before any
plugin code runs, unrelated).

Scenario `full` — 9/9 RIGRESULT PASS, with the captured packet
text as evidence:

- `BOOT-plugin` — ExcelAir present and enabled.
- `BOOT-commands` — `/air` and alias `/airmeter` registered.
- `SETUP-player` — fake player standing in a built water tank.
- `SEND-warn` — at ~50% air the channel received repeated
  `Air ▰▰▰▰▰▱▱▱▱▱ 8s` action-bar packets (no LOW AIR).
- `SEND-critical` — at 60 ticks the sends became
  `Air ▰▰▱▱▱▱▱▱▱▱ 3s LOW AIR`.
- `SEND-pinned-empty` — at 8 ticks the sends were the empty bar
  `Air ▱▱▱▱▱▱▱▱▱▱ 1s LOW AIR`, still arriving (pinned).
- `TOGGLE-off-silent` — after the player ran `/air`, zero
  action-bar packets while still submerged.
- `TOGGLE-persist` — `plugins/ExcelAir/optouts.yml` contains the
  tester's UUID.
- `TOGGLE-on-resumes` — after a second `/air`, sends resumed.
- `SURFACE-silent` — after the tank was drained (head out of
  water), zero action-bar packets.

So the underwater observation the task asked for **was**
possible and is proven end to end on the mirror: real packets,
real text, all three colour bands, toggle and surface behaviour.

## Spec deviations

None against the written spec. Two implementation choices worth
naming (both documented in the code): bubble columns count as
submerged (eye-block check accepts WATER and BUBBLE_COLUMN), and
players with Water Breathing are skipped since their air never
drains.

## Not done here (parent's lanes)

- Filing into the install queue and the install itself.
- Post-install surfaces owed at install time: in-game What's New
  entry and the website changelog/catalog rows (see
  INSTALL-PACKET.md).
- Live proof rides Marvin's next underwater fight, per
  mirror-proof acceptance.
