# ExcelEMFixes

**A plugin box for EliteMobs.** ExcelEMFixes is one plugin that holds a
collection of small, independent modules — each one fixes a defect or a
rough edge in EliteMobs (or adds one small companion feature), each one can
be switched on or off by itself, and each one is configured in its own
clearly separated section of one config file, like its own mini-plugin
living in the box.

Drop the jar in, restart, and turn on only the fixes you need. Everything
is data-driven from EliteMobs' own files wherever a fix touches content,
so new content packs are covered the day they are installed — no update
from us required.

Requires: Paper 1.21+ (built against Paper 26.x), EliteMobs 10.x.
Optional: Geyser-Spigot (the menus render as Bedrock forms automatically;
without Geyser everything works the same for Java players). Jobs — only
the jobs-dummy-gate module uses it, and that module simply idles when
Jobs is not installed. mcMMO — only the mcmmo-xp-connector module uses
it, and that module simply stands down when mcMMO is not installed.

## Install

1. Put `ExcelEMFixes-0.8.0.jar` in your `plugins/` folder and restart.
2. Open `plugins/ExcelEMFixes/config.yml`. Every module has its own
   headed section with an explanation of the defect it fixes and its
   `enabled` switch. All modules default to **on** except where noted.
3. Three modules read data files from `plugins/ExcelEMFixes/`:
   - **Quest Destinations** reads `quest-destinations.yml` — it ships as a
     blank template with the format documented inside. EliteMobs cannot
     tell you where an instanced boss's entrance is (that is the defect),
     so this one table is filled in by you, once per affected quest. The
     plugin logs a warning naming any quest it detects as tracker-blank
     that your table does not cover yet.
   - **Drop Guide** reads `drops-index.yml` and **Progress Tracker**
     reads `tracker-catalog.yml`. Both ship empty; generate yours from
     your own EliteMobs install with the two Python tools in the
     companion project (`generate_index.py`, `generate_tracker_catalog.py`
     — they read your `plugins/EliteMobs` folder and write the two files).
   - **Seal Restore** reads `seal-restore.yml` — ships empty; add a row
     only if you own content whose arena seal is not fully restored (see
     the module notes below).

## The modules

### quest-destinations — Quest Tracker Destinations (default: ON)

**The defect:** for any quest whose target is an instanced boss,
EliteMobs' quest tracker shows no destination at all. The tracker never
loads an instanced boss's spawn locations, so there is nothing to point
at (upstream: MagmaGuy/EliteMobs issue #241). The player is told to kill
something and given no idea where it lives.

**The fix:** `/questwhere` lists the player's active quests that have
this problem and gives each one's real destination — the place name,
coordinates, and how to get there (the wormhole or teleporter NPC at the
instance's entrance, which is the part the player actually needs). A
join hint tells affected players the command exists. Destinations come
from your `quest-destinations.yml` table; the module also scans
EliteMobs' quest and boss files at startup and warns about tracker-blank
quests your table does not cover.

**/questwhere honesty fix (v48, FIX-LIST B3).** The root view used to
key on the destinations table alone and showed "You're all set"
whenever no carried quest had a table row — so a carried quest whose
current objective resolved NO destination (no table row, no
derivation) silently vanished and the player got a false all-clear.
That is the exact defect Jester hit on "Stay a while and listen"
(Nov 26, 2026). Now the root view resolves every carried quest
through the module's shared per-player resolution (table row, then
the turn-in switch, then dialog/fetch derivation): a resolved quest
gets its destination button, an unresolved carried quest is listed
by name with "no destination available yet", and the all-clear
renders only when every carried quest resolves a destination (with
no carried quests at all, its lore says so plainly). There is
deliberately no config toggle for this: a switch that could
re-enable the false all-clear would defeat the fix. One known
breadth, kept as specified: a carried quest whose objective kind the
resolver never covers (for example a quest EliteMobs' own tracker
handles natively) resolves no destination in this system and is now
listed as "no destination available yet" rather than silently
omitted — if a future signal can tell those apart, the listing can
narrow then.

**Dialog destination derivation (0.19.0).** The table above only ever
covered tracker-blank kill quests - but a quest whose current
objective is a DIALOG ("go talk to X") had no destination at all when
it had no table row: on Wink Reyes Valley, 46 of 48 dialog quests had
no table row, so a tracked dialog quest got no quest beacon and
`/questwhere` had nothing to say. The report that surfaced it
(Jester, Nov 25, 2026): a carried quest's only objective was talking
to King Nemian, and there was no beam and no directions to him. The
module now derives the destination from EliteMobs' own data when -
and only when - a quest has no table row: while a player's quest has
an incomplete DIALOG objective, the destination is that objective's
target NPC, at its spawn location from EliteMobs' NPC registry (the
same source the quest-giver-glow module harvests). Because the
current incomplete objective is read each time, the beam follows the
current objective: when a dialog completes, the next incomplete
dialog objective takes over. Table rows keep precedence whenever a
row exists, because rows encode instance entry points EliteMobs'
data cannot express. Everything is derived at runtime, so no quest,
NPC or place is named in code and future content is covered the day
it lands - no hand-maintained rows duplicating data EliteMobs
already holds. The destination API
(`excelemfixes.api.QuestDestinationApi.destinationFor(file, player)`)
serves the player-aware resolution to the quest-beacon module and to
`/questwhere show`/`guide`; the derived destination's glow lights
the NPC itself. An NPC EliteMobs does not track, or one with no
parseable spawn location, derives nothing - never a guess.

**Turn-in destination switch (v27).** Guidance followed a quest's
objectives but never its final step: when the last objective
completed, the destination stayed wherever the objective phase had
pointed. The quest-guidance re-audit (Nov 26, 2026, FIX-LIST B2)
named the class with "Storm's end": its destination was the Storm
Temple instance entry, 414 blocks from Shogun Navita, the NPC the
finished quest turns in to - and the only stock signal was
EliteMobs' green glow once the player was already nearby. The
module now switches the resolved destination when - and only when -
a player's copy of a quest has ALL of its objectives complete: the
destination becomes the turn-in NPC's spawn (the quest file's
`turnInNPC`, or the quest giver when the quest names none), read
from EliteMobs' own quest/NPC data at the one shared resolution
point, so the beacon, `/questwhere` and the glow guidance move
together. Unlike the derivations above, the switch outranks a
table row: a row encodes where the quest's objectives happen, and
that place is spent once no objective remains (the
one-row-per-quest table cannot express the phase change). When the
turn-in NPC cannot be resolved, no switch happens and the ordinary
resolution stands - never a guess. Nothing is named in code, so
future content is covered the day it lands.

Sub-toggles and commands:
- `modules.quest-destinations.enabled` — the whole module. Off = the
  `/questwhere` and `/questdest` commands do not exist.
- `modules.quest-destinations.derive-dialog-destinations` (default
  on) - the dialog derivation above. Off = the exact pre-0.19.0
  behavior: table rows only.
- `modules.quest-destinations.derive-turn-in-destinations` (default
  on) - the turn-in destination switch above. Off = the exact
  pre-v27 behavior: a finished quest keeps its objective-phase
  destination.
- `modules.quest-destinations.join-hint` (default on) — the one-line
  login hint for players on an affected quest.
- `modules.quest-destinations.glow.enabled` (default on) — the glow
  guidance below, separately from the destination text.
- Commands: `/questwhere`, `/questwhere show <quest file>`,
  `/questwhere guide <quest file>` (destination + glow, your own active
  quests), `/questwhere glow <world> <x> <y> <z> [entity name]` (the
  general glow surface other plugins and menus can call).

**Glow guidance:** "Guide me there" lights the way for a short while
(`glow.duration-seconds`, default 90): the destination NPC itself glows
when the destination is a person; a temporary glowing marker stands at
the spot when it is a place. Guidance only — this plugin never teleports
anyone. A small developer API (`excelemfixes.api.GlowApi`) exposes the
same glow to other plugins, and the Drop Guide / Progress Tracker
modules in this box use it for their own "Glow the way in" buttons.

### arcane-bolt — Arcane Bolt Scaling (default: ON)

**Why it exists (player feedback):** casters reported that Arcane Bolt
and the other class abilities felt weaker with every gear upgrade.
They were right about the gear half: EliteMobs computes ACS ability
damage with the gear adjustment fixed at 1.0, so weapon hits grow
with gear and ability hits do not. EliteMobs' author agrees that is
a gap and is designing gear scaling for abilities (EliteMobs issue
#243).

**The fix:** the module watches EliteMobs' own ability events and,
for each ability hit on an elite, adds the missing scale as extra
damage: `extra = dealt × (ability-damage-scale − 1)`, where *dealt*
is the hit's final damage after everything EliteMobs itself applied
(default **1.0** = the module adds nothing; Wink Reyes Valley runs
**1.5**). The extra damage is a direct health adjustment, capped per
hit at a fraction of the target's max health
(`max-extra-fraction-of-max-health`, default 1.0). Because it is not
event damage, the extra share earns no loot share or threat in
EliteMobs' accounting — kill credit stays with the ability's own
damage. That trade-off is deliberate: dealing it as real damage
would send it back through EliteMobs' weapon formula and timed
modifiers and distort it.

**The 0.11.0 correction:** versions 0.1.0–0.10.0 also re-applied the
caster's timed damage buffs (Spell Echo), based on a decompile
reading that ability damage bypassed EliteMobs' damage events.
That reading was wrong. Measured on EliteMobs 10.9.14 with real
casts, ability damage flows through EliteMobs' damage event and
Spell Echo applies inside it (a 1.154× buff landed as exactly 1.154×
damage, tagged with the buff as its source) — and EliteMobs' author
confirmed the same from his own testing on issue #243. Re-applying
the buff counted it twice, so the buff half is removed (the old
`buff-application-enabled` key is ignored). The trigger also moved:
the old build watched the ability's carrier projectile hit, an
event EliteMobs' modeled-projectile path (FreeMinecraftModels,
which the mage class requires) never raises — on such servers the
old module silently never fired. It now pairs EliteMobs' own
ability events instead.

### drop-guide — Drop Guide (default: ON)

Not a defect fix — a companion feature that lives in the box. **The
gap:** EliteMobs has no in-game way to ask "what drops that?" — players
alt-tab to a wiki or guess. `/drops` answers it: places → mobs → the
mob's full drop list, read from a generated index of your own EliteMobs
content. Drop *chances* are never shown, by design. Places and mobs get
a **Glow the way in** button when the module can resolve an entrance
from EliteMobs' own data (boss spawns → content packages → wormholes /
teleporter NPCs, all read at runtime).

### progress-tracker — Progress Tracker (default: ON)

The other companion feature. **The gap:** EliteMobs tracks everything
about a player and shows almost none of it. `/progress` (alias
`/tracker`) opens the player's own record: quest completions and
distinct quests, the main chain, dungeon runs and per-boss kills,
combat totals, classes and skills — denominators from your content,
totals from EliteMobs' own player data. Quests whose tracker is broken
(see quest-destinations) get a **guide button** here too: directions in
chat plus the entrance glow.

### food-heal — Food Heal (default: ON)

**The behavior:** in EliteMobs worlds, food barely heals. EliteMobs'
own out-of-combat trickle is a hardcoded 1%/s of max health with no
config, and a steak does almost nothing against an ACS-raised health
pool in the hundreds.

**The fix:** eating food in an EliteMobs world grants a heal budget —
1% of max health instantly, the rest delivered at 0.5%/s while out of
combat — sized by the food: total = clamp(saturation × 0.75, 1%, 10%)
of max health (steak 9.6%, bread 4.5%, carrot 2.7%). Plus a base
out-of-combat bonus of +1%/s with no food needed, so the total base
out-of-combat heal is 2%/s next to EliteMobs' own 1%/s. Budgets pause
in combat (20-second window, mirroring EliteMobs), expire 90 seconds
after the meal, and are replaced — never stacked — by re-eating. Every
number is a knob in the module's config section.

### leash — MMO Leash (default: ON)

**The defect:** EliteMobs' built-in boss leash cannot behave like an
MMO leash. Its soft return starts at *half* the configured radius (a
boss set to leash at 96 starts walking home at 48 — mid-camp-fight),
its returning bosses are damage-invulnerable (so a player can never
re-aggro one on its way home), and it never clears the boss's target.

**The fix:** the module suppresses the native leash (every boss's
in-memory leash radius is set to 0; boss files are never written) and
runs a proper leash itself: within `range` blocks of its spawn point
(default **96**) an elite fights completely normally; pulled beyond
the range it drops aggro, walks home, and heals to full on arrival —
but player damage on the way home re-aggroes it instantly and cancels
the heal.

**Return-heal tuning (D251, added in v29):** players reported a boss
that was unkillable as a caster — an Enderman-type regional boss
whose vanilla teleport-on-damage (spells and projectiles trigger it)
kept carrying it past its leash, and every leash return healed it
back to full, resetting the fight forever (reports Nov 22 + Nov 26,
2026). With `no-return-heal-after-player-damage` on (the shipped
default), an elite that took player damage during the episode does
**not** heal when its return completes: it comes home at its current
HP, and the only recovery afterward is the standing out-of-combat
regen — no instant reset. The heal-to-full survives only for
genuinely untouched returns (pulled out by aggro alone, never
damaged). The tuning can be scoped to specific bosses with
`no-return-heal-boss-files` (exact EliteMobs custombosses filenames;
empty = all bosses), or switched off entirely to restore the
original heal-on-every-return behavior.

**Combat-end heal tuning (added in v30):** the v29 live proof found
the second heal path in the same reports. EliteMobs also heals a
custom boss to full the instant *combat ends*, wherever the boss
stands: a per-elite watchdog declares combat over when no player is
within the boss's follow range (30 blocks for the Nightmare), and
the combat-exit event heals it on the spot under EliteMobs'
`regenerateCustomBossHealthOnCombatEnd` setting. No leash return
is involved — a kiting or teleport-hopping player trips it
constantly, mid-chase, well inside the leash. With
`no-combat-end-heal-after-player-damage` on (the shipped default),
an elite that took player damage during the episode does **not**
get that heal either: EliteMobs still ends its combat, but the
boss keeps its current HP. Untouched elites keep the stock
combat-end heal exactly, and in-combat full heals (phase resets,
powers) are never affected. Scope it with
`no-combat-end-heal-boss-files`, or switch it off to restore
EliteMobs' stock combat-end behavior.

### fall-return — Fall Return (default: ON)

**The defect:** a boss can fall out of its own arena and softlock
its fight. Observed live (Nov 30, 2026): in the Primis Blood Temple
sanctum the final boss's own fireballs break the arena floor at
point-blank range, the boss falls through, is fall-damage
invulnerable, and ends up buried under the arena — its recorded
height stepped down seven blocks under the floor and its final
phase spawned down there, frozen, and never died. Players cannot
reach it, it cannot reach players, and nothing in EliteMobs notices:
its leash (and this pack's leash module) only measures *horizontal*
distance, and a boss that falls straight down barely moves
horizontally. Any pack whose boss breaks terrain, knocks itself
around, or fights over a pit can do this.

**The fix:** the module watches every EliteMobs elite in combat
against the point EliteMobs placed it — a custom boss's persistent
location (stable across phases and respawns; a phase spawns where
the previous phase died, so the plain spawn location would follow a
falling boss down), or any other elite's spawn location. An elite
that falls at least `y-drop-threshold` blocks below that point
(default **6**), stays there for `sustain-millis` (default 3 s)
without navigating (horizontal drift restarts the wait), and has no
player within `player-near-radius` (default 6 blocks) is teleported
back to the placement point. An elite in the void band at the
world's floor comes back at once.

**Questions, in plain language:**

- *What happens to the boss and the fight?* Only its position
  changes. Health, damagers, target and phase state are never
  touched — the fight continues from the top of the arena, at
  exactly the HP the boss had in the hole.
- *Will it yank a boss I'm legitimately fighting on a lower
  floor?* No. If a player is within `player-near-radius` of the
  boss, it is not returned — the fight is reachable where it
  stands. A boss that keeps moving (a designed descent, pacing a
  lower floor) restarts the wait by drifting and is left alone.
  And returns are capped per fight (`max-returns-per-fight`,
  default 5, with a cooldown between them), so a boss designed
  around dropping is never fought forever.
- *What is never moved?* Elites not in combat (a wandering elite
  that falls in a hole stays there), flying kinds (ghast, blaze,
  phantom, bee, bat, allay, vex, ender dragon, wither), anything
  without gravity or riding a vehicle, and any boss file you list
  in `excluded-boss-files`.
- *What does it cost / need?* Nothing but EliteMobs (a softdepend —
  without it the module logs one line and stays inert). No items,
  no player data, no EliteMobs files are ever read for writing or
  edited; every return is logged to the server log and, with
  `log-returns` on (default), appended to
  `fall-return-returns.log` in the data folder.
- *How do I turn it off?* Set `modules.fall-return.enabled: false`
  and reload. Nothing else changes: with the module off, bosses
  behave exactly as stock EliteMobs.
- *What stays unchanged?* Everything else — this module only ever
  teleports a stranded in-combat elite back to the point EliteMobs
  itself placed it. It composes with the leash module: a leash
  return deaggroes, which ends this module's combat condition, so
  the two never double-handle.

### seal-restore — Seal Restore (default: ON, no rows = no-op)

**The defect:** EliteMobs content can seal an arena when a boss spawns
(placing blocks over its doors) and restore the blocks from the boss's
onRemove list when it dies — but content exists whose restore list is
*shorter* than its seal list, so part of the arena stays walled up
forever after the fight, every fight.

**The fix:** list the affected boss and the blocks its arena should
end with in `seal-restore.yml`. When that boss dies, any registered
block still wearing its sealed state is restored; blocks changed to
anything else are never touched. Nothing is hardcoded — any boss, any
world, any blocks.

### jobs-dummy-gate — Jobs Dummy Gate (default: ON; needs Jobs)

**The defect:** EliteMobs' Adventurers Guild training dummies are
custom bosses whose entity type is HUSK — and as regional bosses they
respawn on the spot, forever. The Jobs plugin pays its Kill actions
by entity type, so every dummy death pays the killer the full husk
rate in money and job XP, and a player can stand at the guild and
farm a "training" target indefinitely (observed in the wild: three
kills in ten seconds, full pay each). EliteMobs itself paying nothing
for the dummy does not help — Jobs pays on the death event regardless
of EliteMobs' drop flags, and a death event cannot be cancelled.

**The fix:** a veto on Jobs' own payment events
(`JobsPrePaymentEvent` + `JobsExpGainEvent`, zeroed and cancelled),
keyed on EliteMobs' identity for the entity — its boss filename,
read through EliteMobs' own tagger — for the bosses in the module's
`boss-files` list. The shipped default is EliteMobs' own five guild
training dummies (`training_dummy_lv1` / `lv25` / `lv50` / `lv75` /
`lv100`), which ship with EliteMobs' Adventurers Guild content; the
list is a plain config knob, so any EliteMobs boss can be covered.
Identity is never entity type: a real husk anywhere else is not on
the list and keeps paying normally, and class-trial actors are NOT
listed — their kills are real objectives and keep paying. Without
the Jobs plugin there is nothing to veto and the module idles.
Wink Reyes Valley runs this module at the shipped defaults.

### enderman-resistance — Enderman Magic Resistance (default: ON)

**The defect:** an enderman can *never* be damaged by a projectile.
Vanilla refuses every projectile damage source outright — no damage
event, just a teleport away — and every EliteMobs magic attack is
projectile-delivered at the point of contact. Bows and tridents whiff
100% of their hits on endermen; wand and staff bolts land only when
the enderman happens not to blink during the bolt's flight; class
abilities whiff outright. A magic or ranged build cannot fight — or
earn any weapon/class XP — on enderman content (regional bosses,
event bosses, natural elites), while melee is completely unaffected.

**The fix:** endermen get *resistance* instead of immunity. The
module watches projectile hits and magic casts aimed at in-scope
endermen (elite endermen anywhere; natural endermen in EliteMobs
worlds — registry, config list, or the `em_` name prefix by default)
and reconciles each hit so only `damage-fraction` of it lands
(default **0.5**): a hit EliteMobs applied itself is trimmed by
restoring the resisted share; a hit vanilla refused is re-applied
once as a player-sourced hit — the one shape endermen accept — so
EliteMobs' own pipeline values it from the shooter's gear and
credits the shooter in its damager ledger, then trimmed the same
way. Melee is never observed or adjusted, and endermen keep
teleporting and hitting exactly as before. At 0.5 an enderman stays
the most magic-resistant mob in the game — roughly twice the hits
of anything else — but every hit counts and every build can level
on enderman content. Wink Reyes Valley runs this module at the
shipped defaults.

### field-medic — Field Bandage (default: ON; needs ExcelItems)

**The gap:** every meaningful heal in EliteMobs content is
out-of-combat-gated — EliteMobs' own trickle and this pack's
food-heal budgets both pause while a player is fighting — while
the hits that kill arrive *in* combat (elite hits at a median of
~10–12 HP against 62–76 HP player pools; a focus-fire burst can
take a whole pool in ~2 seconds). The only in-combat heal a player
owns is a brewed Instant Health II potion: 8 HP, and sold nowhere.

**The solution:** the **Field Bandage**, a consumable a player
right-clicks mid-fight (one gesture, identical on Java and
Bedrock) for **35% of max health over 5 seconds** — about three
potions' worth, or one to two elite hits: enough to turn a
mistimed fight, never enough to out-heal focus fire. One bandage
at a time, a 60-second cooldown from use, no stacking, and a
refused use consumes nothing. The cooldown survives relogging
(it is mirrored into the player's own data); death clears it.
Every delivery goes through `EntityRegainHealthEvent`, so heal
accounting (ExcelProtect and friends) sees every point — this
pack never heals silently.

The bandage is an *item*: it registers once through
[ExcelItems](#) (permanent registry ID 6, key `field_bandage`)
and this module is its behavior. ExcelItems is a softdepend of
the pack and a hard requirement of this module — without it the
module stays off and logs one line naming the missing dependency.
The registry ID is pinned in code, never in config. Wink Reyes
Valley runs this module at the shipped defaults.

**The second gap:** that brewed potion was sold *nowhere* — a
player who wanted the burst heal had to brew it or go without.

**The solution:** the **Strong Healing Potion**, a real Splash
Potion of Instant Health II (8 HP) that registers through
ExcelItems as permanent registry ID 7 (key
`strong_healing_potion`) and is minted by the registry at
delivery — never a plain effect-less splash potion under a
healing name. The ExcelShops special-products listing sells it
by that registry ID at **$150**; the guild vendor NPC sells it
at **$112.50** (the standing 25% vendor discount). Buying runs
this module's review/confirm flow: ExcelShops never charges for
special products itself — its menu hands the buyer to
`/fieldmedic buy`, which arms a review at the venue price (no
charge, price snapshotted), and `/fieldmedic confirm` charges
Excel Bucks through Vault and delivers. A delivery failure
after payment refunds automatically; a failed refund is logged
SEVERE rather than silently lost. Vault is needed only for the
purchases — without an economy the bandage and both items work
and the commands report purchases unavailable.

**The generic vendor flow (`/guildvendor`):** the same vendor
NPC also sells plain goods at the 25% vendor discount — **16
Ender Pearls for $300** (list $400) and an **Empty Map for
$75** (list $100). EliteMobs' own NPC shops are engine-driven
menus with no per-item price files, so a discounted fixed
listing for a vanilla item cannot be expressed in EliteMobs
content; the NPC's interaction instead runs `guildvendor buy
<good> <player>` into the same review/confirm engine
(`/guildvendor confirm` to pay), the pattern the summon-mount
module proved with its NPC venue. One armed review per player
is shared across both commands, so a player can never hold two
armed prices at once. Wink Reyes Valley runs the buy flows at
the shipped prices above, which are the module's defaults.

### melee-premium — Melee Premium (default: ON)

**The design gap:** in EliteMobs worlds a melee fighter pays for
every hit twice — once in the swing, and again in the contact
damage eaten at point-blank range, which EliteMobs' elite damage
scaling multiplies (on the reference server, natural elites deal
x1.94 and regional bosses x2.0) — while a ranged or magic fighter
kites the same mob for free. EliteMobs' damage multipliers are
weapon-neutral, so nothing compensates the melee fighter for
standing in the fire.

**The fix:** a melee-range risk premium. Direct melee hits by
players in EliteMobs-scope worlds (registry, config list, or the
`em_` name prefix by default) deal `damage-multiplier` more
damage (default **1.15** — melee slightly above magic
single-target, the reference server's standing balance ruling).
For ELITE targets the scaling happens inside EliteMobs' own
damage pipeline — on its `EliteMobDamagedByPlayerEvent`, after
its formula and before it credits the hit — so the damager
ledger, weapon/class XP and loot shares all price the premiumed
number (a side-channel HP top-up would move health while the
ledger kept the un-premiumed figure; a pre-pipeline Bukkit
modifier is overwritten by EliteMobs' formula — both were
measured on the rig and rejected). For NON-elite targets in
scope worlds, where stock vanilla damage applies, the hit's
base damage is scaled the vanilla way so defenses apply to the
stronger hit. Projectiles, magic weapons (wands/staves — a
wand in hand is magic delivery to EliteMobs), sweep echoes and
synthetic/custom damage get no premium, and the overworld is
never touched — including elites that appear there. Wink Reyes
Valley runs this module at the shipped defaults.

### melee-mitigation — Melee Mitigation (default: ON)

**What it does, in plain language:** a player who is holding a
melee weapon takes less damage. The weapon in the main hand is
the whole test — this is not tied to any class, skill, or player
list. A melee fighter has to stand where the hits land, so
holding a melee weapon takes a flat percentage off the damage
they take (default **15%**). An item in the off hand adds a
small extra slice, split by item: a shield or shield-like
defensive item adds **7%**, a totem adds only **2%** (a totem
already saves your life, negates a death and grants buffs, so
its slice stays small). The off-hand slice pays **only** while
the main hand holds a melee weapon — sword + totem earns the
2%, wand + totem earns nothing, because a wand is not a melee
weapon. While an off-hand slice is active, the off-hand item
itself says so in its lore (`7% mitigation activated` /
`2% mitigation activated`); when it stops being active the line
is gone and the item shows nothing. This module never heals
and never steals life — it only makes incoming hits smaller;
healing stays the healer's job.

**How it works:** the scaling reuses the TrainingWheels shield
shape — damage on the victim axis, multiplied by
(1 − total mitigation) inside the damage event itself at HIGH
priority, after armour has priced the hit, so health, death
and logs all see the one mitigated number. Every number is a
config knob (`base-percent`, `totem-bonus-percent`,
`shield-bonus-percent`, `max-total-percent`). Scope is
EliteMobs worlds (registry, config list, or the `em_` prefix),
with an `apply-in-all-worlds` switch; VOID and SUICIDE damage
are never mitigated. Which items count is data-driven and was
audited against the full EliteMobs custom-items tree: swords,
axes, maces, spears and scythes (EliteMobs builds scythes on
the hoe material family) count, plus a held trident; every
EliteMobs shield is the vanilla SHIELD material and its totems
are TOTEM_OF_UNDYING, and both families are config lists a new
custom item can join without code. One trap the audit caught:
EliteMobs builds its **staves on the WOODEN_SPEAR material**,
so a material-only test would call a staff a spear — the
module therefore asks EliteMobs' own magic-weapon identity
first, and a magic weapon (wand or staff) is never a melee
weapon, whatever its material says. Wink Reyes Valley runs
this module at the shipped defaults.

### skill-bonus-nudge — Skill Bonus Nudge (default: ON)

**The defect:** EliteMobs' skill system grants real power — the Armor
line alone holds Battle Hardened, Second Wind and Last Stand — but
nothing anywhere tells a player the picks exist or that theirs are
sitting unclaimed. The claim menu is three screens deep inside
EliteMobs' status screen, and EM never points at it. Observed live
(Nov 22, 2026): a player at Armor level 14 / Wands 17 had selected
zero bonuses in every skill while dying to the burst damage the
unclaimed Armor picks exist to answer.

**The fix:** once per session, a few seconds after a player joins,
the module compares their EliteMobs skill levels and selected
bonuses — read through EliteMobs' own public API, the same getters
its Skills page uses, strictly read-only — against EliteMobs' own
bonus catalog (the `skillbonuses` folder: per skill, how many
enabled bonuses each tier holds; tiers unlock at levels 10/25/50/75
and at most 3 bonuses can be active per skill, both EliteMobs' own
rules, both config knobs here). If a pick is genuinely claimable,
the player gets a short message naming the count and the full
claim path (`/elitemobs` → Skills → click the skill itself to
open its bonus menu → claim the [UNLOCKED] picks — the middle
step is the one players could not find, so the message spells
it out. Reworded in 0.9.0 after Jester's Nov 24, 2026 report:
he had unclaimed bonuses, got the nudge, and could not work
out where this unclaimed skill thing was claimed). Claiming
the bonuses stops the nudge on its own. The check is deliberately not world-gated: it is about the
player's progression, evaluated once at join, and changes no
gameplay. Wink Reyes Valley runs this module at the shipped
defaults.

### respawn-grace — Respawn Grace (default: ON)

**The problem:** a player who dies in an EliteMobs world drops
everything where they fell, and the run back to recover it goes
through the same mobs that just killed them — players die twice in
minutes on the corpse run, and the spiral, not the death, is what
hurts.

**The fix:** the server's Nether precedent (protection holds until
the player hits something) applied to the death-return — with a
fuse, because an open-ended shield is too strong. Dying in an
EliteMobs world arms a one-use **return ticket** and tags every
dropped stack with the owner's name and a per-death id. When the
player comes back into an EliteMobs world — respawning inside one,
or crossing back into one while the ticket is live — they take
**no damage from any cause** until the fuse burns:

- **Loot fuse** — the first pickup of their *own* tagged
  death-drops starts a `countdown-seconds` countdown (default
  **10**): action-bar numbers plus a tick sound each second and a
  distinct final tick. Still protected while it runs; at zero,
  protection ends with a **"Round start!"** title flourish.
  Other pickups never start it and never restart it.
- **Attack fuse** — dealing damage at any point ends protection
  immediately, cancels any countdown, and fires the same flourish.
  The hit itself lands in full.
- **Cap** — before any loot is recovered, `max-seconds` (default
  **60**) ends protection plainly; it cannot be sat on forever.

Moving does not end it: a corpse run is movement. Leaving the
EliteMobs area ends it. The ticket lapses after
`return-window-seconds` (default **600**), quitting clears ticket
and grace, and a plain world-hop with no death grants nothing —
one death buys exactly one protected return, so there is nothing
to farm. Every text, sound and timing is a config knob. Wink Reyes
Valley runs this module at the shipped defaults.

### summon-mount — Summon Mount (default: ON; needs ExcelItems)

**The gap:** EliteMobs has no mounts of its own — nothing in
its worlds carries a player — so crossing a big EliteMobs
region means ender pearls, one throw at a time. Until
EliteMobs ships the native mounts its developer has
announced, this module is the interim answer; it retires
the day those land, by config switch, without a rebuild.

**The product:** the **Mount Charm** (ExcelItems registry
ID 5, key `mount_charm`), a reusable item: right-click and
your own horse arrives — tamed, saddled, yours alone (no
other player can ride or move it), invulnerable, and never
saved to disk, so it exists only while called. Right-click
again and it goes home. It also leaves on its own when you
die, log out or change worlds, and if it is lost any other
way, a short cooldown (`lost-horse-cooldown-seconds`,
default 60) is the whole cost — never the purchase.
Summoning is refused briefly after combat
(`combat-window-seconds`, default 20), and the charm does
not work inside instanced dungeons or the Adventurers
Guild hub. The module's own buy flow (`/mountcharm buy`,
with an arm-and-confirm step) charges the server's Vault
currency at the config prices, and a vendor NPC can be
wired to the same flow at the discounted `npc-price`.
Purchases check the buyer's balance first and refuse
cleanly if it is short — nobody is ever charged into a
negative balance.
ExcelItems is a softdepend of the pack and a hard
requirement of this module — without it the module stands
down and logs one line naming the missing dependency;
Vault is needed only for purchases. Wink Reyes Valley
runs this module at the shipped defaults.

**The premium tier (0.8.0):** the **Ghast Charm**
(ExcelItems registry ID 9, key `ghast_charm`) — a second
carry-and-toggle charm on the same discipline: right-click
calls your own **happy ghast**, a flying mount you ride and
steer with the game's own flight controls (the module does
no steering; a harnessed happy ghast is flown by its rider
in vanilla). It wears a harness — without one the ghast
cannot be ridden, so a harness that cannot be equipped
refuses the summon instead of leaving a grounded mount.
The ghast obeys everything the horse obeys — the combat
gate (combat state is shared between the charms, so a
fight bars both), the blocked worlds, the follow rule,
the loss cooldown (its own clock), the retirement switch —
and it materializes a few blocks above the player, because
a ghast's body is four blocks wide. It needs a current
server: the rideable ghast and its harness exist only in
recent Minecraft versions, and the entity is resolved at
runtime (`ghast.entity-type`), so on an older server
summons refuse cleanly with the reason in the log. The
tier has its own switch (`ghast.enabled`) and its own
command (`/ghastcharm`, same buy/confirm shape, same
two venues — list price in a shop, the vendor price at an
NPC wired to the console form).

**Flight speed:** a vanilla happy ghast is slow — its
flying-speed attribute is 0.05, which cruises at only
~3.6 blocks/second, slower than a sprinting player and
barely a third of this module's horse (movement speed
0.29, ~12.2 blocks/second ridden). The `ghast.flying-speed`
knob overrides the attribute at summon (0 = vanilla).
Flight speed grows with the **square** of the attribute —
it scales both the rider's input and the travel
acceleration — so tune in small steps: 0.10 is roughly
14.4 blocks/second, about four times the vanilla cruise.
Wink Reyes Valley runs **0.097** (~13.6 blocks/second,
about 11% over its horse): the premium tier cruises
slightly faster than the horse, per Mike's ruling of
Nov 23, 2026. The figure was measured on the mirror rig
by stepping the game's own travel code (a ridden vehicle
is client-authoritative, so the server never simulates
it); the same rig reproduced vanilla's published
3.611 blocks/second at 0.05 exactly.

**The quest gate:** the Ghast Charm is earned as well as
bought. Buying requires finishing at least a configured
fraction (default one half) of the quests in **one**
package — halfway through a single adventure, never a
little of several added together. Quest totals are
counted from EliteMobs' own quest files (enabled quests
only) at enable and on reload; completions are read from
EliteMobs' quest-cooldown registry, the record it writes
on every completion. Packages are pure config — a list of
quest-filename prefixes (`ghast.gate.packages`) — so a
new content package enrolls with no rebuild. The gate is
checked when a purchase is armed and again when it is
confirmed, and a refusal quotes the player's real progress
in their best package. If the gate cannot be read at all
(EliteMobs absent or its data unreadable), sales refuse:
an earned item is never sold on a gate nobody could read.
The shipped config defines no packages — quest content is
the server's own — so a stock install logs plainly that
the charm cannot be bought until the owner defines one.
Wink Reyes Valley defines the Primis package (105 enabled
quests when the gate was built, so halfway is 53
completions); no other WRV content package ships quests
yet.

### mcmmo-xp-connector — mcMMO XP Connector (default: ON; needs mcMMO)

**The defect:** when mcMMO runs beside EliteMobs, mcMMO pays weapon
XP for every point of damage dealt to an elite — and EliteMobs
elites carry health pools hundreds of times larger than vanilla
mobs. One boss fight pays more weapon XP than hours of ordinary
play, and the "optimal" way to level becomes standing in front of
the biggest health pool on the server: elite health size, not
player skill or time, decides who levels. Practice targets make it
worse — a training dummy is an elite with an enormous pool that
cannot fight back, built for testing damage, and it pays like a
raid. The pool size is also content data: any future content pack
can ship a bigger pool and silently re-break the whole curve.

**The fix:** XP from EliteMobs content is settled at the kill,
never per point of damage. Per-damage mcMMO XP from any
EliteMobs-tracked entity is zeroed in every world — for the earner
and for party shares of that gain — and the kill pays a single
award: a flat rate for the elite's class multiplied by its level.
The class comes from EliteMobs' own class-loot rank for bosses
(BOSS 100, MINIBOSS 40, TRASH 10); natural elites, which carry no
loot rank, use the natural-elite rate (20). The numbers are the
design's defaults, not one server's tuning: a level-10 boss pays
100 × 10 = 1,000 XP, a level-100 Warden-class boss pays 10,000,
and a level-1 trash elite pays 10. Pool size, fight length,
healing and damage dealt are all irrelevant — only class and level
count, so no content file can inflate the payout.

The details that keep the award honest:

- **Practice targets pay nothing.** Custom bosses whose EliteMobs
  file defines them as passive (AI off and damage multiplier 0.0 —
  the shape every practice dummy ships in) and bosses whose file
  name is in the training-dummy set (`training_dummy_lv*.yml`,
  `damage_test_dummy.yml`) pay no award and no per-damage XP.
- **A rolling-hour ceiling.** Awards to one player in one skill
  are capped at 60,000 XP per rolling hour (config:
  `hourly-ceiling`), counted after mcMMO's own multipliers and
  perks have composed — the ceiling sees the final number that
  lands in the profile, so bonuses speed a player toward the cap
  but never leak past it. An award that would cross the cap is
  trimmed to fit; the remainder is forfeited. The ledger is the
  module's own data file (`mcmmo-connector-ledger.txt` in the
  plugin folder), so the cap survives restarts.
- **The award lands in the killing blow's weapon skill** — the
  skill mcMMO itself credits for that weapon or shot. A kill by an
  adopted (tamed) pet pays its owner in Taming at the same class
  rates; a kill by a magic CAST summon pays nothing, because a
  cast summon is the caster's weapon, not a companion. Acrobatics
  is untouched.
- **No world gate.** Nothing in this module pays less XP
  because of the world a player stands in: ordinary mcMMO play
  (mining, fishing, gathering, vanilla combat) pays normal rates
  in every world, EliteMobs worlds included, and awards land the
  moment they are earned, wherever the killer is standing. (An
  award is only ever held if the mcMMO pipeline produces no gain
  for it at all — for example a Creative-mode player, or an
  mcMMO build that still gates worlds in its own pipeline; then
  the module holds it and pays it through the normal pipeline
  the moment a gain can land, with multipliers and party sharing
  applying as usual.)
- **The XP watchdog.** The module totals EVERY mcMMO gain per
  player and per skill over rolling minute and hour windows
  (saved to disk, so a restart does not reset them). Crossing a
  flag threshold appends a record — player, skill, window
  total, world, time, live EliteMobs hit tokens — to
  `mcmmo-watchdog-flags.txt` in the plugin folder and logs one
  warning line; a flag never blocks anything. Crossing the
  hourly cap zeroes further gains in that skill until the
  rolling hour falls back under it (a kill award arriving
  while capped is held and paid after roll-off, not lost).
  Every legitimate rate sits far below the shipped thresholds
  — the largest single award is 10,000 XP and kill awards are
  separately capped at 60,000 per hour — so the watchdog only
  ever trips on a gain path nobody foresaw, which is exactly
  what it is for.
- **Party sharing composes.** Awards flow through mcMMO's own
  pipeline, so a kill in a party shares by mcMMO's own rules;
  shares of per-damage gains from elites are zeroed like the
  earner's own gain, so a vetoed gain mints no shares.
- **Off is off.** With the module disabled (or either switch below
  off), mcMMO behaves exactly as it does without the module.

**The knobs** (config section `modules.mcmmo-xp-connector`):
`per-damage-veto` (zero per-damage XP from EliteMobs-tracked
entities, default true), `kill-awards` (pay the kill-settled
awards, default true), `rates.boss` / `rates.miniboss` /
`rates.natural-elite` / `rates.trash` (XP per elite level by
class, defaults 100 / 40 / 20 / 10), `hourly-ceiling` (award XP
cap per player per skill per rolling hour, default 60000; 0 turns
the cap off), `watchdog.enabled` (the XP watchdog as a whole,
default true), `watchdog.flag-minute-xp` (flag one skill gaining
this much in a minute, default 25000), `watchdog.flag-hour-xp`
(same for one hour, default 90000), `watchdog.cap-hour-xp` (zero
further gains in a skill whose rolling hour reaches this,
default 120000), `share-veto-budget` (how many party-share events
one landed hit can veto, default 8), `hit-token-ttl-ticks` (how
long a landed hit's veto marker lives, default 6 ticks), `debug`
(default false). The module keeps small data files in the plugin
folder: the ceiling ledger, the held-awards queue, the watchdog
ledger, the watchdog flags file, and the EM-world ceiling
ledger. Wink Reyes Valley runs this module at the shipped
defaults.

### EM-world gain ceiling (part 5 of mcmmo-xp-connector)

**The defect:** mcMMO's Dodge pays XP per point of damage dodged —
800 XP per point at the stock rate — and EliteMobs elites deal
EliteMobs-sized damage, so a dodged boss hit pays like a small quest.
On Nov 24, 2026 a player gained 90,646 Acrobatics XP in one rolling
hour in Primis doing nothing but ordinary quests (the XP watchdog
flagged the rate; the play itself was legitimate). The kill-award
ceiling never counted these gains because they are not awards, and
the Nov 23 rebalance deliberately removed the old blanket world
gates, so nothing bounded the source at all.

**The fix (Mike's ruling, Nov 24, 2026 — sized from the server's
own ExcelProtect-era records):** Acrobatics gains earned *in
EliteMobs worlds* count toward their own per-player rolling-hour
ceiling, shipped at **100,000 XP** — about 10% above the heaviest
legitimate hour ever measured here, so ordinary play is never
trimmed, while a deliberate dodge-farm is bounded well under the
watchdog's 120,000 all-worlds hard cap. A crossing gain is trimmed
to the remaining budget rather than lost whole; once the budget is
spent, further in-world gains pay 0 until the hour rolls back
under. Gains in ordinary worlds are never counted and never
touched, gathering/mining/fishing in EliteMobs worlds still pay
normal rates, and kill awards are unaffected (Acrobatics is never
an award skill). The first time the ceiling bites in an hour, a
record lands in `mcmmo-watchdog-flags.txt` alongside the watchdog's
own flags.

**Knobs** (under `modules.mcmmo-xp-connector.em-world-ceiling`):
`enabled`, `skills` (default just ACROBATICS), `hourly-xp`
(default 100000 — Wink Reyes Valley's sizing from its own
measured play; another server should size this from its own
watchdog data, not copy the number), and `extra-world-names` /
`extra-world-prefixes` for a future content pack whose world
name breaks the built-in pattern (every `em_` world and the
Goblin Kingdom world are recognised out of the box).

### quest-beacon — Quest Beacon Guide (default: ON; needs quest-destinations)

**The gap.** EliteMobs' tracker tells a player what to kill, but for the
tracker-blank quests (issue #241) it shows no destination at all, and even
a working tracker gives no always-on visual to follow on a long walk. The
quest-destinations module answers with text directions, coordinates and a
short glow; this module adds the missing travel visual.

**What it does.** While you have a quest selected (tracked) in EliteMobs'
tracker, a tall pillar of light marks that quest's destination — the same
destination the quest-destinations module resolves (read through the
pack's destination API, so this module idles when that module is off
or EliteMobs is absent). A quest gets a beam when the resolution
covers it: a table data row, or - since 0.19.0 - a destination
derived from the tracked quest's current incomplete DIALOG objective
(the target NPC's spawn, from EliteMobs' own NPC data) when the table
has no row for it; the derivation is the quest-destinations module's
`derive-dialog-destinations` toggle, and the beam follows the current
objective as dialogs complete. The light is
per-player and purely visual: particles sent only to you. No beacon block
or pyramid is ever placed, nothing persists in the world, and no other
player sees your light. A real beacon beam is rendered by a ticking
beacon block entity, which a per-player fake block does not have, and an
end crystal's beam target renders only on Java — the particle pillar is
the mechanism that behaves identically on Java and Bedrock, so it is the
one shipped. From far away the pillar rides at the edge of your view in
the destination's direction, moving as you move; once the destination is
in range it stands on the destination itself. It ends when you untrack
or finish the quest, change worlds, or arrive. `/questwhere` and the
glow are unchanged — the beacon complements them.

**Commands.** `/questbeacon` (your beam's state), `/questbeacon off|on`
(your own beam, this session).

**Config** (`modules.quest-beacon`): `update-ticks` (refresh cadence,
default 10), `edge-distance` (how far the pillar rides from you, and the
settle range, default 48 — keep it inside your view distance),
`arrival-radius` (arrival ends the beam, default 8), `column-height`
(default 40) and `column-step` (mote spacing, default 2). Wink Reyes
Valley runs this module at the shipped defaults.

### quest-giver-glow — Quest-Giver Glow (default: ON)

**Why this exists.** A player asked for it — Jester on Wink Reyes
Valley, Nov 24, 2026: "can you make a menu or something so that i
can see the nearest quest giving npc (its kinda hard to find them
as you have to get close and sometimes just right click them to see
if you have a quest or not)". The server owner's direction: no
menu — quest-giving NPCs glow, per-player, for whoever currently
has a quest from them.

**The problem.** EliteMobs quest NPCs give no sign that they have a
quest for you until you walk up and right-click them. In a big quest
world there is no way to tell, from any distance, which of the many
NPCs around you is worth visiting — players click every NPC they
pass, or miss quests entirely.

**What it does.** Every refresh, the module asks EliteMobs' own
data — through EliteMobs' own accept check, the same one it runs
before offering a quest — which NPCs have a quest this player can
pick up right now, and lights exactly those NPCs up **for that
player only**. The light is a per-viewer entity-metadata packet
carrying the glow flag, not a real glow: the NPC lights up on your
screen and stays plain on everyone else's, so a player with
nothing to pick up sees a completely plain world, and nobody's
available quests are ever advertised to other players. A second
color marks an NPC you are carrying a finished quest back to;
when both are true at one NPC, the turn-in color wins. A third
color (0.17.0) marks the NPC a carried quest's outstanding
DIALOG objective sends you to talk to.

**Why the third state exists.** Jester's Nov 25, 2026 report:
he was carrying "The groves call!", whose only objective is
talking to King Nemian, and Nemian was not glowing — every
quest Nemian offers was chain-locked for him (no accept
light), and the turn-in light for that very quest can only
switch on after the talk it was meant to guide him to. A
glow/beacon audit the same night counted 71 dialog objectives
across 48 of 105 Primis quests, pointing at 64 NPCs; 29 of
those NPCs gave no quests and took no turn-ins, so they sat
outside this module's NPC world entirely and could never glow
for anyone. The objective state closes that hole: while a
player carries a quest with an incomplete DIALOG objective,
that objective's target NPC lights for that player only, in
the objective color. The NPC world now extends to dialog
targets of loaded quests — they are ordinary EliteMobs NPCs
and resolve through the same spawn-event / registry-harvest /
anchor-adoption machinery as givers and turn-ins; an NPC
EliteMobs itself does not track stays unlit, the same
truthful boundary as the other states. Precedence at one
NPC: turn-in green wins, then objective, then accept gold
(the carried quest is the player's declared intent). The
state is toggleable on its own (`objective-enabled`) and its
color is its own knob (`objective-color`). Quests you
already hold, quests you finished for good, and quests still in
their repeat lockout never light anything. Availability is never
re-derived here: accept permissions (including the chain gates
quest packs hang on earlier completions) and lockouts are
whatever EliteMobs itself says they are. Everything is read from
EliteMobs' loaded registries at runtime — NPCs, their quest
lists, turn-in links — so the module knows no quest, NPC or place
by name and works for any EliteMobs content, expansions included.
EliteMobs' dynamic quest givers (NPCs that invent offers on the
spot when talked to) hold no quest list in EliteMobs' data, so
there is nothing truthful to light for them; they never glow
here. Which body is which NPC is learned from EliteMobs' own
NPC spawn records — an NPC body is a plain villager with no
name of its own in the world data, and its floating nameplate
is a per-player visual that does not exist server-side, so the
spawn record is the only truthful identification there is. (An
NPC already standing when the module is enabled is adopted
from the post its data names, where EliteMobs quest NPCs
stand.) If the packet bridge cannot resolve on a future server
build, the module idles quietly — no glow, no errors.

**Commands.** None — it is a background fix.

**Config** (`modules.quest-giver-glow`): `refresh-ticks` (how
often lights are re-checked and refreshed, default 40 = 2
seconds), `view-radius` (how close to a quest NPC you must be
before it can light, default 64 — keep it inside your view
distance), `anchor-radius` (how far from its data home spot
the body on an already-spawned NPC's post may stand and still
be adopted as that NPC, default 8), `accept-color` (default
gold) and `turn-in-color` (default green), `objective-enabled`
(the dialog-target state, default true) and `objective-color`
(default aqua). Wink Reyes Valley
runs this module at the shipped defaults.

### clarity-menus — EliteMobs, Made Clear (default: ON)

Not a defect fix — a companion feature that lives in the box.
**Why it exists:** on Nov 24, 2026, an experienced MMO player on
our server (Jester) reported he could not find the "unclaimed
skill" bonuses our skill-bonus-nudge told him about — he had 12
earned picks waiting, and no EliteMobs screen ever states the
claiming step. A clarity audit of every EliteMobs menu followed
(findings F1–F9: the Skills page reads as a stats list and calls
the same thing "passive skills" while the claim screen calls
them just "skills"; the quest screen's "Accepted!" status line
secretly starts quest-abandoning; both shops' reroll button is
an unlabeled ad head; bonus types are named and never
explained; and a tail of wrong-verb cancel buttons). The server
owner's direction was to fix everything, remaking the menus
ourselves if that is what it takes.

**What it does:** `/emguide` opens "EliteMobs, Made Clear" — a
plain-language front door with four pages. **Skills & Skill
Bonuses** spells out the claim path step by step (Claim
button → pick the skill → click each [UNLOCKED] bonus) and
explains the five bonus types in plain words. **Quests** covers accept / track / turn in, carries the
"Accepted!" warning with the safe way to check a quest, and
routes to `/questwhere` for tracker-blank quests. **Shops &
Elite Coins** explains Elite Coins, the set shop vs the rolling
shop, the reroll button, and selling. **Gear Tools** explains
repair, enchant, elite scrolls and unbind in one line each.
Every page's route buttons close the menu and open the matching
EliteMobs screen for the player, so the explanation is always
one tap from the real thing.

**0.13.0 — the Claim button (the reason this version exists):**
on Nov 24, 2026, the same player reported the rest of the
story: EliteMobs' normal `/em` menu is a dialog whose Skills
page only lists levels and XP — nothing on it can be clicked,
and the skill-bonus claim screens exist only in EliteMobs'
alt (chest) menu style. So the guide's old "Open the
EliteMobs menu" route (bare `/em`) and the skill-bonus
nudge's wording both landed players on the one page that
cannot claim anything. The Skills page now carries a
**Claim skill bonuses** button that opens EliteMobs' own
skill-bonus screens directly, through EliteMobs' public menu
opener (a route kind of its own — `em-menu` — since no
command can reach those screens; if a future EliteMobs moves
the opener, the button falls back to naming the
`/elitemobs alt` path). The nudge's text and click target
were reworded the same way. EliteMobs' view-only dialog
Skills page is EliteMobs' own gap, not something wording can
fix; the wider menu-replacement design lives in the server's
feasibility record (em-menu-replacement, Nov 24, 2026).

Sub-toggles and commands:
- `modules.clarity-menus.enabled` — the whole module. Off = the
  `/emguide` command does not exist.
- Commands: `/emguide`, `/emguide <page>` (page: home, skills,
  quests, shops, gear).

All wording lives in `clarity-menus.yml` (bundled; a copy in
the plugin data folder overrides it), so the text can be
reworded without a rebuild. Menus render identically on Java
and Bedrock through the pack's shared renderer; every page
carries a Back button and the home page carries Close.

**v49 route fix (Dec 2, 2026):** eight of the guide's route buttons were
broken for players. *See my quests* ran a command that needs one quest's
ID, so EliteMobs answered "Unknown command". *Check my Elite Coins*
opened EliteMobs' status screen instead of showing the balance. *Open
the set shop* was permission-denied. The rolling shop and the four gear
buttons (Repair / Enchant / Elite Scrolls / Unbind) teleported the
player to the Adventurers Guild instead of opening their screens. All
eight now open EliteMobs' own screens — or read its own data, for the
quest list and the coin balance — directly, so every button lands where
its label says, from anywhere.

**Q: What changed for players?** The eight buttons above now work.
Nothing else about the menus changed — same pages, same words, same
buttons.
**Q: Does it cost anything or change my items?** No. Opening a shop or
gear screen is free, exactly as before; buying and repairing still work
inside EliteMobs' own screens, at EliteMobs' own prices.
**Q: How do I turn it off?** Set `clarity-menus.enabled: false` in
`plugins/ExcelEMFixes/config.yml` — that turns the whole /emguide menu
off, as before. There is no separate switch for the route fix.
**Q: What stays unchanged?** EliteMobs itself is never edited; the
module only calls EliteMobs' own screen openers and data reads, the
same ones its commands use.


### food-stack-normalize — Food Stack Normalize (default: ON)

**The defect (player report, Nov 24, 2026):** a player reported
that some of his items would not stack with each other — his
Fresh Rats sat in four separate piles (7 / 1 / 2 / 1) that
refused to merge. The cause is EliteMobs' Advanced Combat food
handling. While a player is in advanced combat, EliteMobs
rewrites every food item they carry: it backs the item's real
food values up into its own `advanced_combat_food` data keys
and swaps in a combat form (always edible, double the
consumption time). It restores each item when combat ends —
the copies its own passes touch. A copy that slips past those
passes (stored in a chest mid-combat, saved into a logout,
picked up at the wrong moment) keeps the combat form forever,
and because Minecraft stacks only identical items, it never
merges with resting copies of the same food again. Every
edible EliteMobs drop has the same exposure (Fresh Rat, Rat
Meat, …), and so does ordinary food carried through a fight.

**The fix:** this module finishes the restore EliteMobs
started. Any stack still carrying the combat-food stamp is
returned to its resting form — the same transformation
EliteMobs' own restore performs, using the backed-up values
EliteMobs itself stored (an item with no food of its own goes
back to having none, so its material's vanilla values apply; an
item with food of its own gets its exact component back,
including its own always-edible flag; the consumption time
returns to the backed-up original). The normalization runs
when a stamped stack appears in the world, when a player picks
it up, shortly after a player joins (inventory and ender
chest — EliteMobs' own join pass never looks in the ender
chest), and when a container is closed (chests are where
stamped copies hide longest). After a sweep, identical copies
in the swept inventory are merged into full stacks, so
already-split piles converge on the spot.

**Why this direction is safe:** the stamp's nutrition and
saturation are copies of the item's own resting values, so a
normalized copy nourishes exactly as much as a stamped one;
the combat form's only real deltas — always-edible and a
slower eat — are EliteMobs' to apply during combat, and
EliteMobs re-applies them to the whole inventory at every
combat start regardless. Normalizing everything UP to the
combat form instead would export always-edible, slow-eating
food to every chest and ground drop on the server, and
EliteMobs would still strip it at each combat end. The
resting form is the fixed point both systems agree on, and
EliteMobs' restore on an already-resting item is a no-op, so
the two can never fight. Stacks with no stamp are never
touched, and with the module off, stamped stacks simply stay
as EliteMobs left them.

Sub-toggles (all default ON):
- `modules.food-stack-normalize.normalize-on-pickup` — normalize at pickup.
- `modules.food-stack-normalize.normalize-ground-items` — normalize item drops as they appear.
- `modules.food-stack-normalize.sweep-on-join` (+ `join-sweep-delay-ticks`) — the join sweep.
- `modules.food-stack-normalize.sweep-on-inventory-close` — the container-close sweep.
- `modules.food-stack-normalize.merge-stacks` — merge identical copies after a sweep.

One honest limit: this module removes the *food-stamp* cause
of split stacks. A stack can also be split by other data
differences (another plugin's per-stack tracking stamp, a
different soulbind owner, wear) — those copies still will not
merge, by design: they are not the same item.

### skills-menu — Skills Menu (default: ON)

**Why this module exists (player report, Nov 24, 2026):**
Jester reported that EliteMobs' normal menus never let him
switch a skill bonus on. He was right: the dialog menu's
Skills page (`menus/player_status_screen.yml`) defines only
header/level/XP text formats — it is a view-only list with no
activation path at all. The one working screen is EliteMobs'
"alt" chest-style menu (`/elitemobs alt` toggles the style;
its Skills screen's click handler does the switching) — a
container GUI that Bedrock players get as a clunky emulated
inventory. Mike's direction the same day: build the skills
screen ourselves, the way our other menus work — one menu
definition that renders as the appropriate format per
platform. (The configuration shortcut — forcing EliteMobs'
`onlyUseBedrockMenus` on — was considered and declined: it
changes every EliteMobs menu for every player to work
around one broken page.)

**What it does:** `/skillmenu` (alias `/skills`) opens "My
Skills & Skill Bonuses" — every skill with the player's
level, XP and active-bonus count; tapping a skill opens its
bonus screen: every bonus with its unlock tier (10 / 25 / 50
/ 75), locked vs unlocked by the player's level, and its
active state (carried in the button name itself, so Bedrock
form users — who have no hover lore — can read it). Tapping
a bonus switches it on or off. The screen is also one tap
from `/emguide`'s Skills page ("My skill bonuses").

**The switching is EliteMobs' own.** The toggle performs
the exact sequence EliteMobs' own menu click handler
performs (bytecode-read from the live jar): derive the
level from total XP (`SkillXPCalculator.levelFromTotalXP`
over `PlayerData.getSkillXP`); refuse with EliteMobs' own
requires-level message when the level is short; when the
bonus is active, `PlayerSkillSelection.removeActiveSkill`
+ EliteMobs' deactivated message + `SkillBonus.onDeactivate`;
when all 3 slots (EliteMobs' `MAX_ACTIVE_SKILLS`) are used,
EliteMobs' max-active message; otherwise
`PlayerSkillSelection.addActiveSkill` + EliteMobs' activated
message + `SkillBonus.onActivate`. Selection state lives in
EliteMobs' own store (it persists through
`PlayerSkillSelection`'s database save), so EliteMobs' own
screens and this one always agree. Nothing is forged, no
EliteMobs file is edited, and there are no tuning knobs —
levels, tiers, the cap and the messages are read from
EliteMobs live.

**Dual format, one definition:** the screens are built as
the pack's shared view model and rendered by the shared
renderer — a chest GUI on Java, a native Cumulus SimpleForm
on Bedrock (the ExcelMenu / ExcelBedrockMenu pattern, via
the pack's reflection bridge to Geyser — no new dependency).
Every screen follows the pack's menu law: the overview is
the root (Close), every per-skill screen carries Back, and
after a toggle the screen refreshes in place (on Bedrock a
form closes on selection, so the refresh is also what keeps
the player in the flow; EliteMobs' own screen reopens itself
after a toggle too).

**Fallback:** if EliteMobs is absent, or a future EliteMobs
moves the bridged classes, opening the menu degrades to
EliteMobs' own chest claim screens (the clarity-menus
route), and failing that to a printed manual path — never
an error in a player's face. With the module off, nothing
changes: `/skillmenu` does not exist and EliteMobs' screens
are untouched.

Sub-toggles: none — the module is a screen, not a rule.
- `modules.skills-menu.enabled` — the whole module. Off =
  `/skillmenu` and `/skills` do not exist.

### quest-chain-clarity — Quest Chain Clarity (default: ON)

When a player clicks an EliteMobs quest NPC whose quest sits
behind earlier quests, EliteMobs answers with a single generic
red line — "This NPC has some quest(s) you can't accept yet!
Finish the quests that come before them first." — and names
none of them. On Nov 24, 2026 a player clicked Alanus Secundas
at the Pontis Groves lighthouse, got exactly that line, and had
no way to learn in game that the road there runs through King
Nemian's quests in the Groves; he had to ask a human. This
module adds the missing sentence: one line per locked chain
naming the NEXT quest the player can actually go and do — the
deepest unfinished link of the chain — with the NPC who gives
it and the place that quest's own text names when the content
provides one ("Locked: finish 'Population Control!' first —
King Nemian gives it."). EliteMobs has no quest-refusal event
(its api/ events cover accepts and completions only), so the
module observes the same click EliteMobs does, at MONITOR
priority, and replicates only the accept-permission segment
of EliteMobs' own accept check from its loaded quest data —
a player's progress is read from the same completion markers
EliteMobs' check reads. EliteMobs' own message is never
altered or blocked, and quests refused for any other reason
(already finished, already carried) earn no line. Everything
is computed from whatever content is loaded; the module knows
no quest, NPC or place by name. With the module off, nothing
changes at all.

**Completion signposting (0.18.0).** The click line covers a
player who goes looking; it does nothing for a player who
finishes a quest and unlocks the next one somewhere else.
The Nov 25, 2026 quest-guidance audit counted 14 such chain
starts in Primis whose prerequisite ends 151–531 blocks from
the new quest's giver, with nothing in the completion text
pointing onward. So the module also listens for EliteMobs'
own quest-completion event and, once the completion's end
permissions have landed, tells the player which quests that
completion just unlocked — same index, same style: "New
quest unlocked: 'Population Control!' — King Nemian gives
it." Only quests the completion directly unblocked are
named; a quest still missing another link stays silent
until its turn, and a quest already finished once or
already being carried is not news.

Sub-toggles:
- `modules.quest-chain-clarity.enabled` — the whole module.
- `modules.quest-chain-clarity.cooldown-seconds` — how long
  before the same NPC explains itself to the same player
  again (default 30).
- `modules.quest-chain-clarity.max-lines` — the most
  explanation lines one click can produce, and the most
  unlock lines one completion can produce (default 3).
- `modules.quest-chain-clarity.signposting-enabled` — the
  completion unlock messages (default true).
- `modules.quest-chain-clarity.debug` — log each explanation
  as it is sent.

### caster-xp-sharing — Class XP Sharing (default: ON)

EliteMobs' Advanced Combat System gives every class form
two "foundation skills" and sets the class level to the
LOWER of the two. Each track earns XP only from its own
weapon — a wand main earns zero staff XP — so the class
pauses at the lagging skill's level, and EliteMobs
discards (does not bank) class XP earned past the cap. On
Nov 25, 2026 a player reported exactly that: his
Spellcaster class "paused at spellcaster 12 because
staves is the limiting requirement — the staff and wand
exp dont share nor do they level equally", after fighting
a level-25 elite at an effective level of 10; his WANDS XP
was 240,760 (level 18) against STAVES 41,791 (level 12).
The system is alpha with a fixed baseline, so EliteMobs
exposes no setting for any of it. The server owner's
ruling (D242): let the PLAYER choose how the two tracks
share XP, and close the existing gap once for players
already caught by it. That shipped in 0.20.0 for the
Spellcaster pair (WANDS + STAVES), under this module id
and the display name "Caster XP Sharing".

The owner then asked what else of the same shape had
been missed, and a hidden-mechanics audit of EliteMobs
(jar bytecode + live data, Nov 25, 2026) found the min()
rule is universal: all 76 class forms in EliteMobs'
built-in catalog advance on the lower of two foundation
skills, and the pair CHANGES from form to form in every
tree except Spellcaster — Paladin's root pair is ARMOR +
SWORDS, Berserker's is AXES + MACES, Cleric's is MACES +
TRIDENTS. A second player was already capped by it: a
Paladin could not pass level 10 because his ARMOR (level
10) trailed his SWORDS (level 13). The owner's second
ruling (D243): extend the toggle to ALL classes. Since
0.21.0 the module covers every form: the pair is resolved
from the player's selected form against the audit's
probed catalog, the catch-up fires once per class TREE,
the skills-menu row sits on every skill page, and the
display name is "Class XP Sharing". The module id, its
config section and its data file keep the shipped
`caster-xp-sharing` names, and 0.20.0's stored records
are migrated on load (below).

Each player picks one of three modes — STOCK (EliteMobs
default, no intervention), SHARED (every gain on either
of their form's two foundation skills is split across
both tracks; the total is preserved), or CARRY (gains on
the leading track also grant the same XP into the
lagging track, so the class minimum rises with the
player's main weapon) — from a "Class XP Sharing" row on
every page of the skills menu (see skills-menu above),
or with `/classxp` (alias `/casterxp`). The mode is one
global per-player setting; the pair it applies to
follows the player's selected form. EliteMobs' class
formula is never edited: the module listens to
EliteMobs' own skill-XP-gain event (fired before the
gain is applied, with the final amount) and grants the
offsetting XP through EliteMobs' own public `PlayerData`
add call — the same call EliteMobs' own XP handler
makes, which fires no event, so the grants cannot
recurse and every EliteMobs screen agrees with the
result. The first time a player picks a non-STOCK mode
with a form of a class tree selected, a one-time
catch-up for that tree raises the lagging track of their
current form's pair to the leading track's XP (198,969
XP in the reported case); the grant is recorded per
player per tree in the module's `caster-xp-sharing.yml`
data file — when, which form, which track, how much —
and can never fire twice for that tree; if the grant
cannot land it stays owed rather than being marked
spent. Mode changes take effect immediately, no relog.
With the module off, or a player in STOCK, EliteMobs
behaves exactly as shipped.

Migration from 0.20.0: stored modes carry over as-is.
0.20.0 recorded its single (Spellcaster) catch-up in
flat fields; on load, a completed 0.20.0 catch-up
becomes the spellcaster tree's record, so it can never
fire again, and an unfired one stays owed. Saving
mirrors the spellcaster record back into the legacy
flat fields, so a rollback to 0.20.0 keeps honoring it.

Sub-toggles:
- `modules.caster-xp-sharing.enabled` — the whole module.
  Off = `/classxp` does not exist, the skills-menu row is
  gone, and no gain is ever touched.
- `modules.caster-xp-sharing.default-mode` — the mode a
  player who has never chosen gets (default STOCK).
- `modules.caster-xp-sharing.catch-up-enabled` — the
  one-time per-tree gap-closing grant on first non-STOCK
  selection (default true).
- `modules.caster-xp-sharing.mode-set-message` /
  `catch-up-message` — the two player-facing messages.
- `modules.caster-xp-sharing.debug` — log each shared or
  carried gain and each mode change.

### quest-xp — Quest XP (default: ON)

Quests pay no EliteMobs skill XP. EliteMobs'
QuestReward handles items and currency only — there is
no native route for a quest to pay skill XP in
EliteMobs 10.9.x. On Nov 19, 2026 a player asked why
completing a quest "does not boost your exp — is it
possible for that to be an award for most of the
quests?", because doing quests felt pointless next to
killing elites. The server owner's ruling the same
day (D136): quests pay EliteMobs XP, scaled to the
quest. That shipped Nov 20, 2026 as the standalone
bridge ExcelEMQuestXP (1.0.0; 1.0.1 added exactly-once
backpay for quests completed before the bridge
existed; 1.1.0 let each player choose where their
quest XP goes). On Nov 25, 2026 the owner's
consolidation ruling (D244) folded the bridge into
this pack as this module and retired the standalone
jar; the `/questxp` command name, its syntax, its
messages and its popup are the standalone's,
unchanged.

The module listens to EliteMobs' public quest
completion event and pays the quest's amount from a
config-driven table (`quest-xp/quest-xp.yml` in this
plugin's data folder — 112 quests, 130,355 total XP;
sizing XP = K x tier^2) into the player's chosen
weapon skill, plus Armor at 1/3, through EliteMobs'
own `PlayerData` calls — the same raw add EliteMobs'
own XP handler makes, which fires no event, so the
grants cannot recurse. Each player chooses the
target (ruling D159): a PINNED weapon skill, or
HIGHEST — their current highest weapon skill, the
shipped default and the exact pre-1.1.0 rule — via
`/questxp target [highest|<skill>]`, `/questxp menu`,
or bare `/questxp` (a popup with Java chest GUI /
Bedrock form parity through the pack's shared
renderer; 1.1.0's popup was its own code, and the
fold re-expresses its content and order in the
shared model). Choices persist in
`quest-xp/targets.yml`.

Backpay: `/questxp backpay <player>` (admin) pays the
staged backlog in `quest-xp/backpay.yml` — quests a
player completed before the system existed — guarded
by the persisted exactly-once paid ledger
`quest-xp/backpay-paid.yml`. The ledger is loaded at
enable, re-read from disk at the start of every
backpay run, and written through to disk after EVERY
grant, so a quest in the ledger can never pay again
and a crash mid-run cannot double-pay; a paid file
that exists but cannot be parsed disables backpay
outright rather than reading as "nothing paid". A
run also refuses unless the player is online with
EliteMobs data loaded and their live completed-quest
counter still equals the staged snapshot. Every grant
is audited to `quest-xp/grants.log`.

State + migration: everything this module owns lives
in the `quest-xp/` subfolder of this plugin's data
folder. The 0.22.0 install fills it by copying the
standalone ExcelEMQuestXP's whole data folder
byte-verified BEFORE the first 0.22.0 boot (the same
pattern as the standalone's own 1.1.0 rename
migration), and the standalone jar is removed in the
same window before that boot, so the two grant
listeners never run together; the boot log reports
the migrated paid-ledger count as the read-back
proof. With the module off, `/questxp` does not
exist and no quest pays XP — exact pre-bridge
EliteMobs behavior.

Sub-toggles:
- `modules.quest-xp.enabled` — the whole module. The
  quest table, backpay table, paid ledger, target
  pins and grant log are data files in the module's
  `quest-xp/` data subfolder, not config knobs —
  exactly as the standalone kept them.

### wither-skulls — Wither Skulls (default: ON)

**Why it exists (player feedback):** Jester's Oct 21, 2026 feedback —
"elite rewards aren't worth it." EliteMobs neither suppresses nor
boosts vanilla drops for natural elites (proven from EM bytecode in
the Oct 21, 2026 rewards audit: its drop-clearing path is gated on a
custom-boss-only state and its bonus path on a multiplier), leaving
elite wither skeletons at the vanilla 2.5% skull rate. This module
is the bonus. Folded in from the standalone ExcelEMWitherSkulls
0.1.0 under the consolidation programme (Wave 2, ruling D245,
Nov 25, 2026); `/witherskulls` (alias `/wskulls`), its
status|reload shape and its `excelwitherskulls.admin` permission
node are the standalone's, unchanged.

When an elite wither skeleton (EliteMobs' own tagger decides, read
through a reflective seam that fails safe to "not elite") dies to a
player kill and vanilla's roll (2.5% + 1% per Looting level) left
no skull in the drops, the module rolls the difference toward the
configured target once and adds exactly one skull on success. The
realized total is ~24.44% at the 25% target with no Looting — a
difference roll, stated honestly. It only ever adds; regular wither
skeletons, non-player kills and every other drop are untouched.
The module keeps no state and writes no files. EliteMobs is a
softdepend only: absent, the top-up stays inert and the pack boots
clean. With the module off, `/witherskulls` does not exist and
elite wither skeletons drop at the exact vanilla rate.

Sub-toggles:
- `modules.wither-skulls.enabled` — the whole module.
- `modules.wither-skulls.target-chance-percent` — the total skull
  chance topped up toward (shipped default 25.0; WRV runs the
  shipped default unchanged).
- `modules.wither-skulls.debug-log` — per-kill verdict lines.

### party-drops — Party Drops (default: ON)

**Why it exists (the reason):** Mike-approved spec, Oct 20, 2026 —
party play should make natural elites drop more (1x–3x by party
presence); solo stays exactly vanilla. Folded in from the
standalone ExcelEMPartyDrops 0.1.0 (live name ExcelEMPartyDrops)
under the consolidation programme (Wave 3, ruling D245,
Nov 25, 2026); `/partydrops`, its status|reload shape and its
`excelpartydrops.admin` permission node are the standalone's,
unchanged.

When a natural EliteMobs elite dies, the players present at the
death — online, alive, not spectators, same world, within the
50-block party radius of the death — scale the elite's vanilla
drop list by 1 + 0.5 x (participants - 1), capped at 3x,
participant cap 5, with per-stack probabilistic rounding that is
exact in expectation. The range test is a COPY of ExcelTogether's
`PartyBonus.within()` semantics (squared distance, inclusive
boundary), copied not called — this module has no Together
dependency, and the copy stays a copy when Together folds in
(programme wave 13). Only the vanilla list scales: EliteMobs'
generated gear and the coin shower never enter it. A quiet,
cooldown-gated action-bar hint sometimes tells the group it paid
off. The module keeps no state and writes no files. EliteMobs is
a softdepend only: absent, the module logs one line, stays
inert, and the pack boots clean. With the module off,
`/partydrops` does not exist and elite drops are exactly
vanilla, solo and in a party alike.

Sub-toggles:
- `modules.party-drops.enabled` — the whole module.
- `modules.party-drops.party-radius` — the participant range in
  blocks (shipped default 50.0; WRV runs the shipped default
  unchanged).
- `modules.party-drops.step-per-extra` — multiplier growth per
  extra participant (shipped default 0.5).
- `modules.party-drops.multiplier-cap` — the multiplier ceiling
  (shipped default 3.0).
- `modules.party-drops.participant-cap` — how many participants
  count (shipped default 5).
- `modules.party-drops.hint-cooldown-seconds` — the quiet
  hint's per-player cooldown (shipped default 600).
- `modules.party-drops.debug` — verbose console logging.

### bedrock-abilities — Bedrock Abilities (default: ON)

**Why it exists (the reason):** an EliteMobs platform gap —
EM's only class-ability input route is the Java F-key gesture
layer and `fLayerSupported` hard-returns false for Bedrock
players, so Bedrock players could not fire class abilities at
all. Folded in from the standalone ExcelEMAbilityBedrockBridge
0.2.0 (live name ExcelEMAbilityBedrockBridge) under the
consolidation programme (Wave 4, ruling D245, Nov 25, 2026);
`/abilities`, its `/classabilities` alias, its status shape
and its `exceleitemobsabilitybedrockbridge.admin` permission
node are the standalone's, unchanged. Built Oct 19, 2026 as
the standalone bridge.

For a Bedrock player, `/abilities` opens a Cumulus form
listing the player's three ability slots with their live
ability names and costs from EliteMobs; a tap calls
EliteMobs' own `useAbility` entry point — the exact method
EM's F-key router ends at. EliteMobs evaluates every gate
itself (class, controls, cost, targeting) and produces its
own feedback; on a refusal the module adds one short
plain-words chat line. The module adds no costs, cooldowns
or targeting of its own. Java players are untouched:
`/abilities` prints one line pointing at the F key, and EM's
native flow is never intercepted. If the form cannot be
sent, the same ability list is shown in chat (read-only;
firing is form-only). The module writes no files —
EliteMobs holds all class data.

**Gesture input (v2, added in v34, Nov 28, 2026):** the
form works, but firing from it means leaving the fight.
Three menu-free inputs now sit beside it, each
independently toggleable, all firing through the same
`useAbility` entry: a **sneak-chord window** (double-tap
sneak opens a ~1 s window — attack fires Signature, use
fires Utility, a third sneak tap fires Mobility, with an
action-bar cue naming the live abilities); a **sneak-hold
modifier** (while sneaking, attack/use fire
Signature/Utility; Mobility is deliberately unbound on
this leg — no pattern for it is false-fire-safe); and the
**Class Sigil** item (ExcelItems registry ID 8 — while it
is the held item, left-click fires Signature, right-click
Utility, sneak + left-click Mobility). The mappings follow
a live input probe on the reference stack (Nov 28, 2026):
sneak, attack and use signals all arrive reliably from
Bedrock through Geyser, but jump could not be produced
from a Bedrock client, so nothing binds to jump — the
design's jump slot moved to the third sneak tap. The
false-fire guards are the layer's release gate: the
double-tap opener, one fire per window, a reopen cooldown
after every window, and each leg off-able on its own. With
all three toggles off the module behaves exactly as v25.
The per-player gesture state is ephemeral and in-memory
only, dropped on quit and reload.

Since v35 the module also carries the ability hotbar swap,
its fourth input and the first that is platform-neutral —
Java and Bedrock alike, because a hotbar means the same
thing on both. A player with a class turns it on
(`/abilities swap`, or the toggle row on the form) and
hotbar slots 1–3 show their live class abilities — slot 1
Signature, slot 2 Utility, slot 3 Mobility, read from
EliteMobs through the same gateway view the form builds
from — and a click on an ability slot fires it through the
same entry point. Mike's ruling (Nov 28, 2026): no enchant
and no special item; any weapon works once the player has
a class, and gating follows EliteMobs' own ability
decisions exactly, so the leg adds no gating rule of its
own — EliteMobs' eligibility, control-mode, cost and
cooldown decisions all live inside its own fire call and
are inherited unchanged (verified against the EliteMobs
jar at build time; see the v35 build record's
RESEARCH-VERIFICATION section). One consequence of that
inheritance: outside EliteMobs content, firing needs the
player's per-session EliteMobs control opt-in, for this
leg and every other leg equally, and EliteMobs answers in
its own words when it is missing.

Item safety is the leg's hard requirement. While the swap
is on, the player's real slot 1–3 items live in a
server-side vault that is serialized to disk BEFORE any
icon is placed (write-ahead), and they are restored
exactly on toggle-off, death (where the real items are
what drops), logout, reload, disable, gamemode change and
every error path; a server crash is covered by the
persisted vault plus a join recovery. The icons are
display stacks identified only by a PersistentDataContainer
marker — never by material or name — sealed against every
inventory interaction (clicks, shift-clicks, number keys,
drags, drops, hand swaps) by one pure policy function, and
deleted on sight if one is ever found outside its slots.
The mode is a per-player preference, default OFF, persisted
across sessions. Precedence among the module's inputs:
swap (its own slots) > sigil > chord > hold, and one
arbiter allows a single accepted fire per player per tick
across all legs. If a player activates a Magic wand while
swapped, the swap disengages first — two inventory-owning
systems never run at once.

Update safety: the standalone refused to build against an
EliteMobs jar whose MD5 was not pinned. The module replaces
that compile-time pin with this pack's house posture —
guarded seams (only the gateway and the isolated probe name
EliteMobs types; every call is Throwable-guarded), the
failure-reason mapping by name (a future EliteMobs reason
degrades to a plain UNKNOWN line), and a boot-time ACS probe
that stands this module's leg down with one console line if
EliteMobs' surface has moved — because a compile pin inside
a multi-module pack would block every other module's build
on any EliteMobs bump. Geyser/Floodgate are softdepends
reached by reflection only: with neither installed, the form
leg stays inert and the chat fallback still works; the pack
boots clean in every case. With the module off, `/abilities`
does not exist.

Sub-toggles:
- `modules.bedrock-abilities.enabled` — the whole module.
- `modules.bedrock-abilities.debug-log-fires` — log every
  fire attempted through the bridge (player, slot, outcome)
  to the console (shipped default false; WRV runs the
  shipped default unchanged).
- `modules.bedrock-abilities.gesture-input.chord-enabled`
  — the sneak-chord window leg (default on).
- `modules.bedrock-abilities.gesture-input.hold-enabled`
  — the sneak-hold modifier leg (default on).
- `modules.bedrock-abilities.gesture-input.sigil-enabled`
  — the Class Sigil item leg (default on; needs
  ExcelItems, without which only this leg stands down).
- `modules.bedrock-abilities.gesture-input.third-tap-utility`
  — swap the chord window's third-tap and use-click slots
  (default off; see the config comments for when an owner
  would turn it on).
- `modules.bedrock-abilities.gesture-input.double-tap-window-ms`,
  `.open-window-ticks`, `.reopen-cooldown-ticks` — the
  chord timings.
- `modules.bedrock-abilities.hotbar-swap.enabled` — the
  ability hotbar swap leg (default on; the mode itself is
  a per-player preference, default off).
- `modules.bedrock-abilities.hotbar-swap.fire-on-use-click`
  — use/right-click on an ability slot also fires it
  (default on; attack/left-click always fires).
- `modules.bedrock-abilities.hotbar-swap.refresh-ticks` —
  how often a swapped player's icons refresh from
  EliteMobs' live class view and the icon slots are
  validated (default 20).

### timed-event-guide — Timed Event Guide (default: ON)

**Why it exists (the reason):** observed live, Nov 26, 2026 — a
full EliteMobs events pack (the Nightbreak Free Goblin Events)
sat installed and enabled on the reference server for ~11 days,
its ten TIMED events fired 17 times, and not one player ever
fought one: zero player damage, zero kills, zero of its
signature loot across the full server logs and the ExcelProtect
record. EliteMobs' own mechanics, read from its bytecode,
explain it. A timed event DOES anchor on an online player — a
random eligible one — but scatters its boss 24–128 blocks per
axis away (up to ~180 blocks, in an unknown direction, through
any terrain), and the anchor can be whoever happens to be
online, including someone AFK. The event config's own
announcement is the pack author's `startMessage`; this pack
sets none, so the event itself is silent, and the boss's spawn
message ("A Trophy Collector Goblin has appeared!") is
broadcast with no location, direction or distance — a player
who read it had no way to act on it. And with
`endEventWithBossDeath` at its default true, the event ends
the moment its boss stops existing: a boss nobody finds
despawns (chunk unload, nobody near) in as little as 30
seconds. The pack's 30-minute `eventDuration` was never the
problem, and this module does not touch duration — an event
instance shares its config object with EliteMobs' blueprint,
so no clean per-instance lever exists from outside.

When a TIMED custom event's boss spawns (EliteMobs' own
`CustomEventStartEvent` / `EliteMobSpawnEvent` signals; the
module scopes to timed events of ANY pack — nothing is named
per-content), the module: re-places the boss on a safe surface
spot inside the configured band around the nearest player in
its world when EliteMobs' scatter left it further out (a boss
stationary by design at spawn — AI off or zero movement speed,
a placed or sleeping setup — is never moved, only indicated);
disarms the vanilla far-away despawn so the boss survives the
walk over; broadcasts one chat line naming the event with each
player's own direction + distance; and stands the pack's
established particle pillar on the boss — following it as it
moves — until the event ends. EliteMobs' files and configs are
never edited; the only EliteMobs write is the spawned boss's
own spawn-location record after a relocation. The module keeps
no state on disk. EliteMobs is a softdepend only: absent, the
module logs one line, stays inert, and the pack boots clean.
With the module off, `/eventguide` does not exist and timed
events behave exactly as stock EliteMobs.

Sub-toggles:
- `modules.timed-event-guide.enabled` — the whole module.
- `modules.timed-event-guide.relocate` — move a too-far boss
  into the band (shipped default true).
- `modules.timed-event-guide.relocation-min-distance` /
  `relocation-max-distance` — the band around the anchor
  player, in blocks (shipped defaults 20.0 / 48.0; WRV runs
  the shipped defaults unchanged).
- `modules.timed-event-guide.safe-spot-attempts` — random
  safe spots tried per relocation (shipped default 24).
- `modules.timed-event-guide.prevent-far-despawn` — disarm
  the vanilla distance despawn on event bosses (shipped
  default true).
- `modules.timed-event-guide.broadcast` — the naming chat
  line (shipped default true).
- `modules.timed-event-guide.broadcast-server-wide` — tell
  every online player, not just the event's world (shipped
  default false).
- `modules.timed-event-guide.beacon` — the pillar of light
  (shipped default true).
- `modules.timed-event-guide.beacon-view-distance` — how far
  a player can be and still see the pillar (shipped default
  256.0).
- `modules.timed-event-guide.column-height` / `column-step`
  — pillar shape (shipped defaults 40 / 2).
- `modules.timed-event-guide.refresh-ticks` — sweep and
  pillar redraw cadence (shipped default 10).
- `modules.timed-event-guide.pending-timeout-seconds` — a
  tracked event whose boss never spawns is forgotten after
  this long (shipped default 300).
- `modules.timed-event-guide.max-track-minutes` — failsafe
  tracking age cap (shipped default 40).
- `modules.timed-event-guide.debug` — per-event verdict
  lines (shipped default false).

### elite-ladder — Elite Ladder (default: ON)

**Why it exists (the reason):** EliteMobs has no built-in
progression that makes the open world harder as a server's
guild seals break. This module is that progression — the fold
of the standalone ExcelEliteLadder 0.2.2 (fold programme,
rulings D245/D246), behavior unchanged.

**What it does:** it watches the guild seal count (read
reflectively from a guild plugin named ExcelGuildGate when one
is present and enabled — a soft seam, never a requirement; with
none present the watch idles). Each broken seal steps
EliteMobs' own `MobCombatSettings.yml` up one rung of a ladder
table (spawn fraction, level cap, dungeon and open-world
damage multipliers): up only, never down, applied at the next
empty-server moment with a dated backup, a verify pass, restore
on failure, and then the configured reload command (default
`em reload`). The table lives in the module's own `ladder.yml`
(`plugins/ExcelEMFixes/elite-ladder/ladder.yml`, generated from
the bundled default on first boot) and is strictly validated on
every load — a malformed table is refused whole, the defect is
named, and the last-good table keeps running. It also gives
every natural elite a small Speed buff through the same potion
channel EliteMobs' own movement_speed power uses (custom
bosses are never touched; an elite that already has Speed is
never overwritten). `/eliteladder status | check | retry |
reload` (permission `exceleliteladder.admin`, default op).

**Questions owners ask:** *How do I turn it off?* Set
`modules.elite-ladder.enabled: false` — the command disappears
and nothing is watched or written. *What happens to my
files?* The only outside file it ever writes is EliteMobs'
`MobCombatSettings.yml`, always with a dated backup in the
module's `backups/` folder first and a restore if the verify
fails. *What state does it keep?* Its own folder
(`state.yml`, `ladder.yml`, `backups/`, `apply-log.txt`); on
first enable it copies `state.yml` + `ladder.yml` byte-identical
from a retired standalone ExcelEliteLadder folder when one is
present, so an existing server keeps its exact applied step.
*Does it need anything besides EliteMobs?* No — EliteMobs is
the pack's only companion; the guild seam and the speed leg
each stand down cleanly when their counterpart is absent.

### shared-dungeon-loot — Shared Dungeon Loot (default: ON)

**Why it exists (the reason):** in an instanced EliteMobs
dungeon, the boss's equipment loot normally enters EliteMobs'
Need/Greed vote, so one party member gets the item and the
rest get nothing from that drop. This module — the fold of
the standalone ExcelSharedDungeonLoot 0.1.0 (fold programme,
rulings D245/D246), behavior unchanged — gives every eligible
party member an identical copy instead: it snapshots
eligibility before EliteMobs applies fresh boss lockouts,
rolls the boss equipment table once, suppresses the vote
through a fail-safe reflection seam (suppression is verified
before any copy is delivered; any failure stands down and the
stock vote proceeds, so loot is never duplicated or
destroyed), and delivers the clones. Coins, Elite Scrolls and
custom non-equipment items stay personal, exactly as
EliteMobs delivers them. `/sharedloot status` (permission
`excelshareddungeonloot.admin`, default op) shows the
EliteMobs link, the seam state and the intercept counters.
The listener registers only when EliteMobs is present and
enabled.

**Questions owners ask:** *How do I turn it off?* Set
`modules.shared-dungeon-loot.enabled: false` — the listener
is never registered, the command disappears, and the stock
EliteMobs vote runs untouched. *What happens to my files?*
Nothing: the module writes no files and keeps no state — it
is config-only, so no migration is needed when folding, and
removing the module restores stock EliteMobs behaviour.
*What does it need?* EliteMobs only (the pack's standing
compile-only companion; no new dependency).

### reward-guard — Reward Guard (default: ON)

**Why it exists (the reason):** farm-born mobs — from spawners,
spawn eggs or Nether portals — and sky-farm kills would
otherwise pay full Jobs and mcMMO rewards, so the fastest way
to earn is a farm, not the game. This module — the fold of the
standalone ExcelRewardGuard 1.7 (fold programme wave 3,
rulings D245/D246), behavior unchanged — marks farm-born mobs
at birth (the mark survives transformations), catches
sky farms by cumulative fall damage (a kill whose target took
at least `farm-fall-damage-percent`, shipped 50, of its max
health as fall damage counts as farmed), and pays a farmed
kill a reduced, per-path share: `jobs-farm-rate` and
`mcmmo-farm-rate`, both shipped 0.33 (0 = nothing on that
path, 1 = full). On top compose the seal step (Jobs money
+5% per broken guild seal, flat; Jobs/mcMMO XP +10% per seal
faded by the gaining player's gap to par — the top-3 mean
mcMMO power, pinned per seal) and the boss band governor
(out-of-band governed seal-boss hits pay `boss-band-rate`,
shipped 0.25, of their mcMMO XP, from ExcelBossTrial's
verdict feed). Vanilla XP is never touched; EliteMobs deaths
are verdict-logged only (EliteMobs offers no cancellable
reward event). `/rewardguard status` (permission
`excelrewardguard.admin`, default op) shows the effective
config and the intervention counters.

**Questions owners ask:** *How do I use it?* It runs by
itself once enabled; check it any time with
`/rewardguard status`, and tune it in the
`modules.reward-guard` section of config.yml — every
enforcement piece has its own knob or off switch there.
*What does it need?* Nothing hard: Jobs, mcMMO, EliteMobs,
ExcelGuildGate and ExcelBossTrial are all softdepends, each
used only when present (GuildGate and BossTrial are read by
reflection); with none of them installed it still records
provenance. *What happens to the state files?* The module
keeps `seal-step-state.txt` (pinned pars and the power cache)
and `audit.log` in its own folder
`plugins/ExcelEMFixes/reward-guard/`; on first enable both
are copied byte-identical from the retired standalone's
`plugins/ExcelRewardGuard/` folder when they only exist
there, and the legacy folder is never written or removed.
*How do I turn it off?* Set `modules.reward-guard.enabled:
false` — no listener, integration or command is registered
and every reward path pays exactly as it would without the
guard. *What stays unchanged?* Vanilla XP drops, Magic SP,
EliteMobs currency, the command name and shape, the
permission node, and every shipped value: WRV's live
standalone config at the fold gate carried exactly the
shipped defaults (the seal-step keys were absent live, so
the live effective seal values are the shipped defaults),
so the fold changes no live behaviour.

### seal-alerts — Seal Alerts (default: OFF — internal module)

**Why it exists (the reason):** guild seal fights happen when
nobody is watching, and the family wants to know when a seal
breaks, a trial is won or lost, or the server comes up or goes
down. This module — the fold of the standalone ExcelSealAlerts
0.1.3 (fold programme wave 4, rulings D245/D246), behavior
unchanged — taps the ExcelGuildGate and ExcelBossTrial plugins'
own log lines as they happen, re-reads their state files off
the main thread every `statePollSeconds` (shipped 30), and
pushes bundled events (fights, trials, seals, cooldowns), a
daily heartbeat and server start/stop to a seal-watch webhook
over HTTPS, async with retries; events that cannot post are
held in `outbox.jsonl` and go out when the webhook recovers.
It never changes gameplay and never posts on the main thread.

**Questions owners ask:** *How do I use it?* Set
`modules.seal-alerts.enabled: true`, fill in `webhook.url`
and `webhook.key` in the `modules.seal-alerts` section of
config.yml (your own webhook endpoint and its key — see
below), and check it with `/sealalerts status` (permission
`excelsealalerts.admin`, default op; also `test`, `flush`,
`reload`, and the console-only `diagnostics`). *What does it
need?* Nothing hard: ExcelGuildGate and ExcelBossTrial are
softdepends, tapped only when present, and their state files
are read from the plugins folder. *Where do the webhook
credentials live?* ONLY in the server's live config. The
shipped `webhook.url` and `webhook.key` are EMPTY on purpose —
no credential ships in this pack or its repo — and while
either is empty or a placeholder the module runs but holds
every event in `outbox.jsonl` and posts nothing. *What
happens to the state files?* The module keeps `data.yml`
(heartbeat/baseline state) and `outbox.jsonl` (held events)
in its own folder `plugins/ExcelEMFixes/seal-alerts/`; on
first enable both are copied byte-identical from the retired
standalone's `plugins/ExcelSealAlerts/` folder when they only
exist there, and the legacy folder is never written or
removed. *How do I turn it off?* Set
`modules.seal-alerts.enabled: false` — it ships OFF — and no
listener, tap, task or command is registered. *What stays
unchanged?* The command name and reply shapes, the permission
node, the event envelope (`source: wrv-sealwatch`), the batch
(600s), heartbeat (08:00 America/Chicago) and every other
shipped value: WRV's live standalone config at the fold gate
carried exactly the shipped defaults for every key except the
webhook credentials, which are live-config-only by design.

### guild-gate — Guild Gate (default: OFF in the shipped config)

**Why it exists (the reason):** the Adventurers Guild is the
valley's endgame hub, and the Road to the Guild — five boss
seals the family breaks together — is what earns it. This
module — the fold of the standalone ExcelGuildGate 0.4.1
(fold programme wave 5, rulings D245/D246), behavior
unchanged — keeps the guild world sealed until every enabled
seal is broken, celebrates each seal fall with broadcasts, a
narrator voice line and stage guide, sends a join catch-up to
anyone who was away, runs the repeatable raid seal with its
pressure mode, and carries the reviewed seal-recovery flow
and the PlaceholderAPI `guildgate` expansion the server
menus read.

**Questions owners ask:** *How do I use it?* Set
`modules.guild-gate.enabled: true` in config.yml; players
use `/seals` (alias `/road`), admins use `/guildgate
<status|recovery|grant|revoke|reset|open|catchup|narrate|
packreset>` (permission `excelguildgate.admin`, default op;
`excelguildgate.bypass` and `excelguildgate.recovery` keep
their standalone defaults). *What does it need?* Nothing
hard: Geyser/Floodgate (Bedrock forms), EliteMobs,
PlaceholderAPI and ExcelBossTrial are softdepends, used only
when present — the seal-credit veto hook and the API/event
classes keep their original packages
(`com.winkreyes.guildgate.api`) so other plugins bind
exactly as before. *What happens to the player's state?*
The module keeps `state.yml` (seal progress, catch-up and
raid-repeat state) and `narrator-pack-state.txt` (Java pack
offer state) in its own folder
`plugins/ExcelEMFixes/guild-gate/`; on first enable both are
copied byte-identical from the retired standalone's
`plugins/ExcelGuildGate/` folder when they only exist there,
and the legacy folder is never written or removed. *How do
I turn it off?* Set `modules.guild-gate.enabled: false` — it
ships OFF — and no listener, task or command is registered.
*What stays unchanged?* The command names and reply shapes,
the permission nodes, the enable log line (`ExcelGuildGate
enabled: ...`), the API/event class names, and every shipped
value: the shipped section carries WRV's live effective
values from the Dec 4, 2026 pull (the live config's wording
updates to the catch-up beats and narration guides, the
raid hint, and `pulse-hot-seconds: 45` included; the two
sections absent live run on the code defaults, which are
the standalone's shipped values). The one settled deviation
is `enabled`: the standalone was a plugin (always on); the
module ships `enabled: false` and the installer turns it on
in the live config.

### seal-log — Seal Log (default: OFF in the shipped config)

**Why it exists (the reason):** the seal watch can only report
a guild seal fight if something writes the fight down. This
module — the fold of the standalone ExcelEMSealLog 1.0.0
(fold programme wave 4b, rulings D245/D246), behavior
unchanged — is that writer: read-only MONITOR-priority
listeners that log one `[SealLog] EVENT key=value ...` line
for dragon / wither / elder guardian / warden fights and
raids (starts, 75/50/25 percent health milestones, deaths,
raid steps), in exactly the standalone's formats, so the
seal-alerts module's parser reads them unchanged.

**Questions owners ask:** *How do I use it?* Set
`modules.seal-log.enabled: true` in config.yml — there is
nothing else to configure and nothing for players to run:
no commands, no permissions. *What does it need?* Nothing:
no softdepends, no other plugin. *What happens to the
player's state?* Nothing is stored at all — the module is
stateless (the standalone wrote no files and had no data
folder), keeps only in-memory per-fight tracking while a
fight runs, and there is nothing to migrate. *How do I turn
it off?* Set `modules.seal-log.enabled: false` — it ships
OFF — and no listener is registered. *What stays
unchanged?* Every EVENT line format byte-for-byte, the
`[SealLog]` console prefix, and the `READY version=1.0.0`
line; the seal-alerts module keeps watching under the same
`ExcelEMSealLog` tap name, fed in-pack (the shared
SealLogFeed) now that there is no standalone plugin logger
to tap — the same in-pack-route solution the guild-gate
fold used for its state. The one settled deviation is
`enabled`: the standalone was a plugin (always on); the
module ships `enabled: false` and the installer turns it on
in the live config.

### quest-class-rewards — Quest Class Rewards (default: ON)

**The defect:** EliteMobs pays every quest's authored weapon
rewards identically to every class, and its quest reward format
has no class branching at all. A December 6, 2026 census of all
241 quests found 56 guaranteed weapon rewards — 34 melee, 13
ranged, 7 trident, and only 2 caster weapons, both in the
level-8 Adventurer's Guild starter bundle. A Spellcaster could
finish every quest on the server and never be handed a wand or
a staff from one (class loot existed only on boss kills). That
is the gap Jester, the server's mage, reported.

**Weapons — pick your weapon (v76 CHOICE, on top of the v75
unified parity fix):** when a quest pays a weapon your class
does not fight with, the weapon is NOT put in your bag. It is
saved as a pending choice in `/rewardschest` (it never expires
and is never lost), and you get a title, an action-bar line,
chat lines and a sound saying so. Open `/rewardchoice` (or
claim through `/rewardschest`) and pick ANY weapon family —
sword, axe, mace, spear, scythe, bow, crossbow, trident, wand
or staff — at the same level as the original reward; a confirm
step protects the pick, and "keep the original" is always an
option. Each family prefers its authored named unique; when a
family has none, a generated equivalent is made for you and
renamed from your original reward (a Blade of X becomes a
Staff of X). A login reminder runs while a choice is waiting.
The menu is a chest GUI on Java and a form on Bedrock, same
options both ways. Quests that deliberately hand out weapons
of three or more families (the Adventurer's Guild starter
bundle) are excluded — you keep everything they pay. In the
pick menu you can also turn on "Ask me about every weapon
reward" if you are about to change class and want even
matching rewards to wait for your pick.

**Books and the kill-switch path (v75 parity, unchanged):**
weapon-SKILL books still swap in your bag at turn-in for the
equivalent book of your class's family, and with
`modules.quest-class-rewards.choice-enabled: false` weapons
do too — that is the exact v75 behaviour: the exchange is
recorded exactly once per payout in a durable ledger
(`quest-class-rewards/swap-ledger.txt`), the equivalent is
handed over only after the original is confirmed removed, and
the chat line names both items and the level. Pending choices
live in `quest-class-rewards/pending-choices.txt`. Armor,
shields, currency, materials and armor/utility books are
class-neutral and are never touched.

**What it costs / requires:** nothing — no permissions, no
economy. It needs EliteMobs present and stands down silently
for a player whose class form it cannot resolve.

**Turning it off:** set
`modules.quest-class-rewards.choice-enabled` to `false` for
the v75 in-bag swap behaviour, or
`modules.quest-class-rewards.enabled` to `false` and restart
to turn the module off entirely; quest rewards then pay
exactly as stock EliteMobs pays them. Nothing else changes.

### test-mode — REMOVED in v32 (moved out to ExcelTestMode)

The test-mode module added in v31 (a damage floor for
proof and test sessions) was removed from this pack in
v32. Ruling (Mike, Nov 27, 2026): ExcelEMFixes is the
EliteMobs fix pack; test mode fixes nothing — it is a
fleet testing tool, so it now lives as its own
standalone plugin, **ExcelTestMode v1**, with identical
behavior (same floor clamp, same /testmode command,
same config keys at the plugin's own config root).
Servers that only want the EliteMobs fixes no longer
carry it.

## What Wink Reyes Valley runs differently

This pack is developed on the Wink Reyes Valley family server. Where
our deployed values differ from the shipped defaults, both numbers are
stated — here and as comments beside the knob in the shipped config:

| Knob | Shipped default | WRV runs | Why |
|---|---|---|---|
| `arcane-bolt.ability-damage-scale` | 1.0 (module adds nothing) | **1.5** | WRV casters gear for spell power; 1.5 makes weapon investment matter without trivializing bosses. |
| `food-heal.debug` | false | **true** (temporarily) | Until the first natural live heal case is witnessed in the log; then it flips off. |
| `food-heal.worlds` | empty list | `em_primis`, `em_adventurers_guild` | Belt-and-braces: EliteMobs' own world registry already covers these; the names are listed as a fallback. |
| `leash.debug` | false | **true** (temporarily) | Until the first natural leash return is witnessed in the log; then it flips off. |
| `progress-tracker.kill-records-folder` | empty (no per-boss counts) | `ExcelProtect` | WRV's per-boss kill counts come from our own records plugin's folder; owners without one lose nothing else. |
| `quest-destinations.yml` data | blank template | WRV's 11-row Primis table | Our content's tracker-blank quests; every server fills in its own. |
| `drops-index.yml` / `tracker-catalog.yml` data | empty stubs | Generated from WRV's EliteMobs install | The indexes describe the server's own content. |
| `seal-restore.yml` data | empty | One row: a phase boss whose second doorway was never restored (30 blocks) | The defect that motivated the module. |
| `summon-mount.price` / `npc-price` | 7500 / 5625 | **15000 / 11250** | Luxury pricing: the charm is currently the only mount that works in EliteMobs worlds (Mike's ruling, Nov 23, 2026). |
| `summon-mount.ghast.price` / `npc-price` | 30000 / 22500 | **30000 / 22500** (same) | The flying tier's set prices (D204, Nov 23, 2026): premium above the horse, with the standing 25% vendor-NPC discount. |
| `summon-mount.ghast.gate.packages` | *(none defined)* | **primis (prefix `primis_`)** | WRV's only quest package today (105 enabled quests, halfway = 53). Shipped empty because quest content is the server's own. |
| `summon-mount.ghast.flying-speed` | 0 (vanilla 0.05, ~3.6 blocks/s) | **0.097** (~13.6 blocks/s) | Mike's ruling (Nov 23, 2026): the flying tier cruises slightly faster than the module's horse (~12.2 blocks/s at movement speed 0.29). Flight speed grows with the square of the attribute — see the ghast tier section above. Rig-measured. |

| `elite-ladder` (all knobs + the ladder table) | shipped defaults | **shipped defaults (same)** | Verified at the v56 fold gate (Dec 4, 2026 live pull): WRV's live ExcelEliteLadder config values and ladder.yml are identical to the standalone's shipped defaults, so the fold changes no tuning. |
| `shared-dungeon-loot.debug` | **true** (the LIVE value, shipped deliberately) | **true** | The standalone ExcelSharedDungeonLoot shipped debug: false, but WRV's live standalone config runs debug: true (verified at the v58 fold gate, Dec 4, 2026 live pull), so the module ships the live value and the fold changes no live behaviour. `enabled` is true in both. |
| `reward-guard` (all knobs) | shipped defaults | **shipped defaults (same)** | Verified at the v59 fold gate (Dec 4, 2026 live pull): WRV's live ExcelRewardGuard config values equal the standalone's shipped defaults (boss-band-rate 0.25 appended, also the default), and the seal-step keys are absent from the live file, so the live effective seal values are the shipped defaults. The fold changes no tuning. |
| `seal-alerts` (all knobs except the webhook credentials) | shipped defaults | **shipped defaults (same)** | Verified at the v60 fold gate (Dec 4, 2026 live pull): WRV's live ExcelSealAlerts config values equal the standalone's shipped defaults. The two exceptions are by design (D246): `seal-alerts.enabled` ships **false** (internal module; WRV enables it in the live config at install), and `webhook.url` / `webhook.key` ship **empty** — WRV's live values exist only in the live server config and are never written into the pack or any record. |

Every other knob: WRV runs the shipped defaults.

## How it works / house rules

- **Fixes live in the box.** Every EliteMobs workaround we build from
  here on is a module in this plugin — never a one-off edit to
  EliteMobs' own content files — so the whole set installs, toggles and
  updates as one artifact. (One historical exception: a sleeping-boss
  wake fix that lives inside one of EliteMobs' own *power* files,
  because the power system cannot be reached from outside; it is a
  one-block addition documented in our build record, and the same fix
  was sent upstream as MagmaGuy/EliteMobs issue #242.)
- Modules are independent: the core loads each enabled module on its
  own, a disabled module's commands truly do not exist, and one
  module's data files are never read by another.
- Nothing in the shipped jar, code or default config names our server,
  our worlds or our content. Our values live only in our deployed
  config and data files.
- `/emfixes` shows module status; `/emfixes reload` re-reads the
  config (permission `excelemfixes.admin`).

## For developers

`excelemfixes.api.GlowApi` is the stable surface: check
`GlowApi.isAvailable()`, then `glowMarker(player, world, x, y, z, label)`
or `glowEntity(player, world, x, y, z, entityName)` (entity falls back
to a marker when the named entity is not there). It no-ops cleanly when
the quest-destinations module or its glow toggle is off.

## Farmable gear sets and the Vault (v50) — plain questions

**What is a farmable gear set?** The armour families that the ladder
packs' bosses already drop, registered as gear sets. Wearing 2 or more
pieces of a family gives a small bonus; all 4 gives the full bonus.
Bonuses are capped at about 5 percent and only cover damage and
survival (damage dealt, damage reduction, health regen, speed). Each
set switches on automatically when its pack releases.

**Where do the pieces come from?** Boss drops, as always. Two extra
routes cover the gaps: pieces a pack authored but never wired to a
drop are delivered through the rewards chest once you own every
dropping piece of the set, and the Vault (below) covers bad luck.

**What is the Vault?** Every boss kill you land banks in the Vault,
per boss, and banked kills never expire. On Wednesdays and Sundays,
if you have 30 banked kills of a boss and still miss a piece of that
boss's set, run /vault (or use the Excel menu) and pick one missing
piece. The pick spends 30 kills only after the piece is verified
inside your rewards chest.

**What happened to /bossrewards?** It was renamed to /rewardschest
(ExcelBossTrial 0.5.10). /bossrewards keeps working as an alias.
Gear-set grants, team boss rewards and Vault picks all land in that
same chest.

**v51 fix (internal, no player-facing change):** the pack-state copy
step (PackState.withActive) silently dropped a set's farmable
identity (boss name, piece files, class-loot files) whenever its
pack was not live, which made the Vault read every inactive
farmable set's bank as empty. v51 copies all 15 definition fields;
banked kills for a not-yet-released set now show correctly in
/vault and /gearsets vaultstatus, still gated until the pack
releases. Nothing else changed.

**v52 fix (creation reason: Finding F2, Dec 3, 2026 self-test):** a
Bedrock player could never complete a Vault pick. The Cumulus form
answer arrives on Geyser's async network thread, and the pick code
closed the player's inventory from that thread, which Paper refuses
- the pick stopped before anything was spent or delivered (Java
picks were unaffected). v52 moves every Vault form answer, and the
pick itself, onto the server's main thread before touching any
inventory, message, or rewards-chest routing. What you see as a
player does not change: Bedrock Vault picks now simply work the
same way Java picks already did. Nothing else changed.

**v53 change (Mike's direct, Dec 3, 2026):** the Vault now uses the
same chest screen on Bedrock as on Java - the old Bedrock form is
gone. Why: only the chest shows each piece's real description and
stats (its name and lore); the form could not show them. The chest
now shows the piece's REAL item, with its full description, on both
platforms. Picking also gained a confirm step on both platforms:
tap a piece and a confirm screen names the piece and says it spends
30 banked kills - nothing is spent or delivered until you tap
Confirm, and Back returns to the piece screen with nothing spent.
The Wednesday/Sunday days, the 30-kill cost, and the
missing-piece-only rule are unchanged, and the v52 async-thread
defect class disappears with the form path (the chest's clicks all
run on the server's main thread).

**How much does any of this cost?** Nothing. No shop, no currency.
Banked kills are the only counter, and they never expire.

**What happens to my items?** Nothing is ever taken or changed.
Grants and Vault picks only ADD a piece to your rewards chest, and
only when delivery is verified; a failed delivery spends nothing.

**How do I turn it off?** Server config, gear-sets section:
`farmable-grants.enabled: false` stops the never-dropping-piece
grants, `vault.enabled: false` closes the Vault, and
`farmable-grants.retired: [set-id]` retires one set's grant (for when
a pack update wires the drop itself; pieces already granted stay
granted). Setting `enabled: false` on the whole gear-sets module
turns off every set, quest-line and farmable alike.

**Where do the grant definitions live? (v65)** In data, not code.
The bundled `farmable-grants.yml` in the jar carries one entry for
every farmable set: the 7 sets with never-dropping pieces (with
their wired/grant slot splits) and the 14 sets a wiring census
verified drop every piece. To add or change a grant for a future
set, add a def under `farmable-grants.defs` in the gear-sets
config section (wired slots, grant slots, and the set's 4 item
files) and reload - no rebuild. At startup the log line "Farmable
grant registry ready" reports the coverage count, and any
farmable set missing an entry is named in a warning.

**What stays unchanged?** The nine quest-line sets work exactly as
before, drops are untouched, EliteMobs pack files are untouched, and
sanctum and event drop families stay set-less by design.

## ExcelEMFixes v67-v69 — plain questions (added Dec 6, 2026)

The v66 farmable-grants registry is documented in the
farmable gear sets section above. The three sections below
cover v67, v68 and v69.
## Drop Guide + Progress Tracker auto-regeneration (v67)

- What is it? At every enable and reload, the drop-guide and
  tracker modules scan the live EliteMobs data folder
  (customquests, custombosses, customitems) and merge in any
  enabled boss or quest missing from the drops index or the
  tracker catalog, so new content appears in /drops and
  /progress without a manual index rebuild.
- How do I use it? Nothing to use: it runs by itself at
  start/reload. Hand-written (explicit) index and catalog
  entries always win and are never overwritten; every
  generated entry is logged by name.
- Requirements / costs? None for players. No items, no fees.
- What happens to players' data? The generated entries are
  added to the same drops-index / tracker-catalog data the
  modules already load. If a scan fails, the existing data is
  left standing (nothing is cleared).
- How do I turn it off? Per module, with its auto-regenerate
  setting (absent = on).
- What stays unchanged? /drops and /progress themselves:
  same commands, same pages, same hand-written entries.

## Expansions reconcile (v68)

- What is it? An operator-visibility check inside the
  expansions module. On enable and at the head of every
  proposer tick it compares the bundled release rows, the
  live release-state overlay, and the actual EliteMobs
  content_packages folder, and registers any content package
  no bundled row references into
  plugins/ExcelEMFixes/expansions/discovered-packs.txt
  (first-seen preserved), logging a RECONCILE summary plus
  one warning per unknown pack or drift finding.
- How do I use it? Console/admin only:
  /excelexpansions reconcile re-runs the check; the status
  line reports the last summary. Packages known to be
  support/sub-piece files are classified ahead of time in
  modules.expansions.reconcile.known-unregistered (the 15
  evidence-backed names ship in the config).
- Requirements / costs? None. Read-only against live data
  apart from its own discovered-packs register.
- What happens to players' items/progress? Nothing.
  Unknown packs are REGISTERED ONLY: never auto-released,
  never given an invented id, band, phase or floor. A
  bundled data update (a human step) is what makes a new
  pack evaluable for release.
- How do I turn it off? It is part of the expansions
  module; disabling that module disables reconcile with it.
- What stays unchanged? Release gating, the release ladder,
  auto-release rules, and every already-released pack.

## Tracker dungeon derivation (v69)

- What is it? The tracker half of the v67 pattern, completed
  for dungeons: at every tracker load, enabled INSTANCED_
  DUNGEON / DYNAMIC_DUNGEON content packages are read from
  the live EliteMobs content_packages data and any dungeon
  missing from the tracker catalog is derived (name, world,
  objectives) and registered.
- How do I use it? Automatic, like v67. Hand-written catalog
  entries always win; every derived dungeon is logged by
  name (34 generated on the first live boot).
- Requirements / costs? None for players.
- What happens to players' data? Missing dungeons are added
  to the tracker catalog data; existing entries and player
  progress are untouched, and a failed derivation leaves the
  catalog standing.
- How do I turn it off? The tracker's existing
  auto-regenerate setting (absent = on) covers it.
- What stays unchanged? /progress: same pages, same
  buttons, same quest and boss entries.
### excel-drops — Group Chest Loot (default: ON)

ExcelDrops changes how boss loot works: instead of loot scattering on
the ground, a covered boss's drops go into one shared "group chest"
bound to the party that killed it, and players roll Need, Greed, or
Pass on each item (World of Warcraft-style group loot). Highest Need
roll wins; if nobody Needed, highest Greed wins; ties re-roll. Loot
nobody rolls on is never deleted — all-Pass items go to overflow and
are handed out to party members, and shares for players who left are
held in a pending pouch, claimed with `/exceldrops claim`. Loot modes
(group-loot, round-robin, master-loot, personal) are set by the party
leader with `/exceldrops mode`. Solo kills get a personal chest.

#### Automatic coverage (v86)

Coverage is automatic — there is no hand-kept boss list to maintain.
At boot and after every EliteMobs reload, ExcelDrops censuses the
live EliteMobs registry and classifies every custom boss:

- **Covered (default):** any custom boss with a non-empty loot table
  opens a group chest. This includes bosses from future EliteMobs
  content packs the moment they are installed — no ExcelDrops update
  or list edit is needed.
- **Excluded, by precedence:** a boss named in `opt-out-bosses`
  (config-driven, ships empty) > a boss driven by a `.lua` script
  (flagged REVIEW) > a boss summoned by a power > an arena-referenced
  boss > a quest target whose loot is quest items (its loot stays
  with the quest) > a boss with an empty loot table (skipped).

At spawn, a covered boss's loot list is snapshotted (first snapshot
wins) and its live per-player loot is suppressed so the chest is the
single source; on disable, all suppression is restored. The death
guard fires the chest exactly once per boss entity, and never after
the entity was removed. A hash watch over the boss files alarms on
any change ExcelDrops did not make itself.

Config (`modules.excel-drops` in the ExcelEMFixes config, mirrored in
`exceldrops.yml`): `auto-coverage: true`,
`opt-out-bosses: []`. The legacy `tracked-bosses` list is retained
only as a fallback and is no longer the source of coverage.

**Player Q&A additions (packet README):**

**Does this work for bosses from new adventure packs?** Yes —
automatically. When a new EliteMobs pack is installed, its bosses
are covered from the first boot: kill one with your party and its
loot goes into the group chest like every other boss. Nobody has to
update a list first.

**What if a boss shouldn't use the group chest?** A few special
bosses are left out on purpose (for example quest bosses whose loot
is quest items, or bosses summoned by a power). Their loot works
exactly as it always did. Server-side only: an admin can also add
any boss to `opt-out-bosses` in the config.

**What stays unchanged in v86?** How you play: the chest, the rolls,
the modes, and the commands (`/exceldrops chest`, `/exceldrops
claim`, `/exceldrops mode`) are exactly as before. Only the coverage
— which bosses open a chest — became automatic.

### rewards-inbox — Rewards Inbox (default: ON) — v89

One place to collect everything that has been saved for you. Before
v87 there were two separate spots — the rewards chest
(`/rewardschest`) and the boss loot pouch (`/exceldrops claim`) — and
neither said a word when you logged in, so boss loot could sit
unseen. Now there is one screen: **`/rewards`**.

The inbox lists every waiting reward with what it is, where it came
from ("Boss loot pouch", "Rewards chest — boss reward", "Rewards chest
— gear set piece or Vault pick", "Rewards chest — quest weapon pick")
and when it arrived. Tap one to claim it, or tap **Claim everything**
(you are asked to confirm first). It is the pack's usual menu: a chest
screen on Java, a native form on Bedrock, with the same buttons.

`/rewardschest`, `/bossrewards` and `/exceldrops claim` now open the
same inbox, and so does the Excel menu's "My Boss Rewards" button.

**Player questions, in plain language:**

**Q: Where do my rewards go now?** The same places as before — the
inbox is a window over them, not a new box. Nothing moved and nothing
was reset.

**Q: What happens when I tap a reward?** Boss loot goes straight into
your bag (anything that does not fit drops at your feet, as before).
A rewards chest item opens your rewards chest so you can take it there
— the chest still checks your inventory has room, exactly as it always
did. A quest weapon pick opens the pick-your-weapon screen.

**Q: Will I be told when something is waiting?** Yes. A few seconds
after you join, if anything is waiting you get one line: "You have N
rewards waiting — /rewards". If nothing is waiting you get nothing.
And if boss loot is saved for you while you are online, you get one
line naming the item right then.

**Q: Can I pick how the inbox looks?** Yes (v88). The inbox has a
**View** button: **chest view** (the items in a chest screen, as on
Java) or **list view** (a plain list, as on Bedrock). Your pick is
remembered per player — Java players start on chest view, Bedrock
players on list view, and either can switch at any time. In list
view, when the TapDetails plugin is installed, tapping a reward
first shows its details and only the separate **Select** button
claims it; without TapDetails a list tap claims directly, exactly
as in v87. Since v89, a Bedrock list tap that opens a screen (a rewards-chest reward, Claim everything, or switching to chest view) is handed to the server's main thread first, so those taps work on Bedrock in both list styles — before v89 they failed silently on the form's network thread. Chest view never changes: one click, with hover lore on
Java. **Claim everything** still asks you to confirm first, in
either view.

**Q: Can I lose an item by claiming from the inbox?** No. The inbox
claims through the same paths as before: a boss loot item is only
removed from the pouch after it is actually in your bag, and the
rewards chest marks a reward collected only when it hands it to you.
Tapping the same reward twice (or from an old screen) just says it was
already collected.

**Q: What does the Excel menu show?** A Rewards button with the
waiting count when anything is waiting (for owners: the count is the
PlaceholderAPI placeholder `%excelrewards_waiting%`; also
`%excelrewards_status%` = `waiting`/`none` and `%excelrewards_button%`
= "Rewards (3 waiting)" / "Rewards"). A ready ExcelMenu registry entry
is in `install/excelmenu-entries/rewards_inbox.yml` of this build tree.

**Owner questions:**

*How do I turn it off?* `modules.rewards-inbox.enabled: false`, then
`/emfixes reload`. `/rewards` disappears and `/rewardschest`,
`/bossrewards` and `/exceldrops claim` behave exactly as in v86.
Smaller switches: `view-toggle` (off = no View button; everyone gets
their platform default), `login-reminder`, `reminder-delay-seconds` (0-60,
default 5), `arrival-notice`, `open-from-old-commands` (off = the old
commands keep their v86 behavior, `/rewards` still works), and one
`providers.<id>.enabled` per reward source (`boss-loot-pouch`,
`rewards-chest`, `quest-weapon-picks`).

*Where is the view choice stored?* In
`rewards-inbox/view-choices.txt` in the pack's data folder, one
`uuid=CHEST|LIST` line per player who has switched; players who
never switch simply get their platform default. TapDetails is a
softdepend: the pack runs identically without it (list taps then
claim directly).

*Does it change how anything is stored?* No — display merge only. The
pouch stays in `exceldrops-state.yml`; the rewards chest stays in
ExcelBossTrial's `team-rewards.dat`, which the inbox only reads (the
same read-back the gear-sets grant verification uses) and never
writes; quest picks stay in `quest-class-rewards/pending-choices.txt`.

*How is `/rewardschest` redirected without editing ExcelBossTrial?* At
runtime the inbox wraps the command's executor and keeps the original:
a player typing the bare command gets the inbox, anything else
(arguments, console) goes to BossTrial unchanged, and the inbox opens
BossTrial's own chest screen through the kept original. Turning the
module (or `open-from-old-commands`) off puts the original back.

*How do I add a new reward source later?* Write one provider class
(implements `RewardProvider`: count, list, claim one, claim all —
each claim routed through that source's own existing path) and add
its line to `RewardProviders`. It then shows up in the inbox, the
login reminder, the arrival count and the menu count automatically,
with its own `providers.<id>.enabled` toggle (on by default). A source
never gets a box, command or inventory of its own.

### class-loot-credit-watch — Class Loot Credit Watch (default: OFF) — v90

**Q: What is it?** A log-only watcher for one silent rule in EliteMobs.
EliteMobs only gives you a class-loot roll from a boss if the damage it
*recorded* for you is at least 10% of the boss's total health (for a
phase boss, all phases added together). When you fall short, EliteMobs
says nothing, anywhere — and in a dungeon you still get the boss's
lockout, because the lockout is handed out by a different part of
EliteMobs that has no such rule. This module writes down, for every
player who hit the boss, what EliteMobs recorded and whether they made
the cut, so "why did nobody get class loot?" is answered by reading the
server log instead of by a code trace.

**Q: When does it write something?** When a boss dies that is (a) an
instanced (dungeon) boss, (b) has `classLoot: true` in its own config,
and (c) EliteMobs' global class loot is switched on. Then it writes one
line per player who damaged it, for example:

```
[ClassLootCreditWatch] boss=em_id_binder_of_worlds_phase_4.yml name="Binder of Worlds" player=Steve damage=9,723.59 encounterMax=5,989,466,112,000.00 denominator=phase-encounter-max share=1.62e-07% gate=10.00% verdict=FAIL lockout=FRESH
```

`verdict` is `PASS` or `FAIL` against the gate, or `UNKNOWN` when the
boss's total health could not be read (the share then says
`unavailable` — the module never guesses it). `lockout` is `FRESH`
(this kill just locked the player out), `ALREADY_LOCKED` (they were
locked out before this kill — EliteMobs skips them for class loot no
matter their share), `NONE` (this dungeon has no lockout) or `UNKNOWN`.
A boss with no recorded damagers writes nothing.

**Q: How do I use it?** Set `modules.class-loot-credit-watch.enabled:
true` in `plugins/ExcelEMFixes/config.yml` and run `/emfixes reload`
(or restart). There are no commands and no permissions. Optional:
`warn-players: true` also sends one chat message to each player who
FAILED the gate and was just locked out by that kill, with their exact
share and the share needed (text in `warn-message`, `&` colors and the
placeholders `{player} {boss} {share} {required} {damage}
{encounter-max}`).

**Q: What does it need, and what does it cost?** EliteMobs (it stays
inert without it). The exact share needs EliteMobs 10.9.29 or newer
(the version that has `getEncounterMaxHealth`); on an older EliteMobs
the lines are still written but say `share=unavailable`. Cost: a few
map reads and one log line per damager, once per qualifying boss
death — nothing runs between deaths.

**Q: What happens to player items?** Nothing. The module creates no
loot, moves no loot, copies no loot and changes no loot. It also
changes no damage, no lockout and no EliteMobs event. It reads and
writes text, nothing else.

**Q: How do I turn it off?** It ships off. To turn it off again, set
`enabled: false` and `/emfixes reload`. If the config has no section
for this module at all, it stays off.

**Q: What stays unchanged?** Everything EliteMobs does: who gets class
loot, the 10% rule itself, the dungeon lockout, ordinary loot, the
shared loot vote. `gate-share` (default `0.1`) only changes what the
*log* compares against — set it to match EliteMobs if EliteMobs ever
changes its own rule; it cannot change EliteMobs' rule.

*Where does the 10% come from?* EliteMobs 10.9.29,
`ClassLootCoverage.dropLoot`: `recorded damage / encounter max health
>= 0.1`. The module uses the same numbers (`getDamagers()` and
`getEncounterMaxHealth()`) and the same `>=`, so a player at exactly
10% shows `PASS`, as in EliteMobs. Health removed by commands (for
example `/data modify … Health`) is not damage, so it never counts
toward anyone's share.

*How does it know a lockout is fresh?* It runs after EliteMobs has
written the lockouts for that kill and mirrors EliteMobs' own rule: a
dungeon whose content package sets lockout minutes above 0 locks every
damager who was not already locked, and the already-locked are the
players EliteMobs lists in the boss's lockout set. If that cannot be
read, the lockout shows `UNKNOWN` and (with `warn-players` on) the
player is warned anyway.

### thorns-hit-watch — Thorns Hit Watch (default: OFF) — v91

**Q: What is it?** A log-only damage recorder for EliteMobs elites. For
every hit on an elite it writes one line to the server log with the
damage amount, the elite's health before the hit and its max health,
the health that would be left after the hit, and the attacker's total
worn Thorns level. It exists to answer one question with a real number:
*which hit, carrying how much damage, put a boss dragon into its dying
animation?* EliteMobs decides a dragon is dying when one hit would take
it below 1 health (`health - damage < 1`), and EliteMobs logs nothing
when that happens.

**Q: When does it write something?** On every damage event against an
elite in scope, at two layers, for example:

```
[ThornsHitWatch] THORNS layer=A tick=123457 time=2026-12-22T14:51:55.300 cause=THORNS elite="Binder of Worlds" file=em_id_binder_of_worlds_phase_2.yml phase=2 dragon=true damager=Steve damage=3131746987.000 hp=845571686400.0 max=1127428915200.0 remainingAfter=842439939413.0 thorns=40 crit=false classAbilityBonus=0.000 cancelled=false dying=false
```

- `layer=A` is EliteMobs' own player-damage event. Its `damage` is the
  number EliteMobs itself uses for the "is the dragon dying?" check.
- `layer=B` is the server's own damage event for the same elite, with
  the damage cause and the base, current and final damage.
- The line starts with `HIT`, or with `THORNS` for a Thorns hit. Thorns
  hits are always written, whatever the scope, even tiny ones.
- The same hit often shows up at both layers. Match them by `tick`.
- When one hit's damage would take the elite below 1 health, an extra
  warning line starting `[ThornsHitWatch] DYING_ENTRY` is written with
  the same details. That is the line the investigation is looking for.
- `hp=unavailable(...)` means EliteMobs had no live body for the elite
  at that moment; the module does not guess the number.

**Q: How do I use it?** Set `modules.thorns-hit-watch.enabled: true`
in `plugins/ExcelEMFixes/config.yml` and run `/emfixes reload` (or
restart). The log then shows
`[ThornsHitWatch] thorns-hit-watch active (scope=all-elites)`. There are
no commands and no permissions. `scope` picks which elites get lines:
`all-elites` (the default), `phase-bosses` (phase bosses and dragons)
or `dragons` (dragons only). Any other value uses `all-elites`, with a
warning in the log.

**Q: What does it need, and what does it cost?** EliteMobs. Without
it the module writes one `INERT` line and does nothing else. Cost: a
few reads and one or two log lines per hit on an elite. With
`all-elites` on a busy server that is a lot of log lines, so use it on
a test server, or narrow the scope to `dragons`.

**Q: What happens to player items?** Nothing. The module creates no
loot, moves no loot and changes no item. It reads the Thorns level on
the attacker's armor and changes nothing on it.

**Q: How do I turn it off?** It ships off. To turn it off again, set
`enabled: false` and run `/emfixes reload`. If the config has no
section for this module, or no `enabled` key, it stays off.

**Q: What stays unchanged?** Everything EliteMobs and the server do
with damage: how much a hit deals, whether it is cancelled, the
elite's health, the dragon's phase, the dying check itself, damage
credit, loot and lockouts. All of the module's listeners run last
(MONITOR priority) and only read. It never changes, cancels or re-fires
an event.
