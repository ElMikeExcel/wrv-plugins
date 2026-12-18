# Class Sigil Registry (class-sigil) — README Q&A

Staged addendum for the ExcelEMFixes README, covering the new
class-sigil module added in ExcelEMFixes v63 (installed
December 4, 2026). Written in plain language per the fleet's
Nov 29, 2026 README rule. This section is staged for insertion
into the build tree README.md (after the field-medic section,
which uses the same ExcelItems registration pattern) by the
records/push lane; the v63 build tree README itself was not
edited by the staging lane.

### class-sigil — Class Sigil Registry (default: ON; needs ExcelItems)

**What is it?**
A tiny behind-the-scenes module that registers the Class Sigil
item with ExcelItems as registry ID 8 (key `class_sigil`) every
time ExcelEMFixes starts. The Class Sigil is the held item
Bedrock players use to fire class abilities (see the
bedrock-abilities module). Before v63, that registration only
happened inside the bedrock-abilities gesture layer, so on any
start where that layer was off — or its settings were off — the
sigil was never registered at all, and other plugins (for
example ExcelShops, which sells the sigil by registry ID 8)
logged "unknown ExcelItems registry id 8" warnings.

**How do I use it?**
You don't — there are no commands and nothing to open. It runs
once at plugin enable, logs one line ("Class Sigil registered
with ExcelItems as id 8 (class_sigil)."), and is done. Players
keep using the Class Sigil exactly as before: hold it,
left-click for Signature, right-click for Utility,
sneak + left-click for Mobility.

**What does it require, and what does it cost?**
It needs ExcelItems present (the same dependency the Field
Medic bandages use). It costs nothing in game: no items, no
money, no permissions. If ExcelItems is missing or unusable,
the module logs one warning and stands down — the rest of
ExcelEMFixes still loads normally.

**What happens to players' items?**
Nothing. The module only writes one entry into ExcelItems'
in-memory registry at startup. It does not create, move,
change, or delete any player's sigil (or any other item), and
it does not touch the sigil's definition, price, or the claim
flow — those still belong to the bedrock-abilities module and
ExcelShops, unchanged.

**How do I turn it off?**
Set `modules.class-sigil.enabled: false` in
`plugins/ExcelEMFixes/config.yml` and restart (or reload
ExcelEMFixes). Note that turning it off brings back the old
behaviour: the sigil then registers only if the
bedrock-abilities gesture layer and its sigil leg are both on.
A config file with no class-sigil section at all still gets
the module — a missing toggle defaults to on.

**What stays unchanged?**
Everything else: the Class Sigil item itself (ID 8, key
`class_sigil`, same handler), how players claim it, what it
costs in the shop, how its ability clicks work, and every other
ExcelEMFixes module. ExcelShops and ExcelItems are untouched —
the shop's registry ID 8 reference was already correct; only
the registration was missing.
