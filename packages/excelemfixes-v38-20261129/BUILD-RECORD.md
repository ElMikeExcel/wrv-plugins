# BUILD LOG — Class Sigil distribution + EliteMobs shop tab + mount overworld rule

Lane: sigil distribution build lane, dispatched Nov 29, 2026, 4:29 PM CT.
Scope as amended by Mike's taps the same afternoon:
1. Class Sigil (ExcelItems ID 8) obtainable in BOTH shops, FREE for anyone
   with an EliteMobs class (4:25–4:29 PM rulings).
2. Mount Charm + Ghast Charm MOVE from Travel & Animals into the new
   EliteMobs tab (4:34 PM tap). Category change only: prices, buy-flow
   protections and the Ghast D204 quest gate unchanged.
3. Mounts must NOT be callable in the overworld (4:35 PM ruling), WITH
   player-readable messaging (4:38 PM): chat + action bar refusal,
   messaged ride-in dismissal with a safe ghast settle, and the rule
   printed up front in listings/lore (4:39 PM: shop descriptions too).
Finish line: FILED (packet + MANIFEST PENDING entry). No install by this lane.

## LIVE BASELINE (LIVE FIRST, Nov 29, 2026 rule — pulled ~4:35 PM CT via the bridge router, read-only)

Stored in `research/live/`. Server dir on Homebase: `D:\muse-servers\wrv`.

| Artifact | Live version | Size | SHA-256 |
|---|---|---|---|
| ExcelShops jar | 1.3.12 | 276,462 B | 0cc4e8daba22ea2ee936fc358c3bee47003428000349d7b47da34637acfd6caf |
| ExcelShops config.yml | — | 3,055 B | e3714dd3c574dc4761d6cc4d5f967df2591d9481b4a4d21e865ea5871c327857 |
| ExcelShops spawn-catalog.yml | — | 6,062 B | 378421ae8b2934dd0ea499d3a1b38b50e11b584ed680c0b0c100b5c87042e83b |
| ExcelEMFixes jar | v37 | 778,845 B | 3ede2630c316c2a94f823bc6e8aedc6ce250b1b59521b5c4ba4bd1ae440d9fac |
| ExcelEMFixes config.yml | — | 113,990 B | 75bea54647691d0b58992f65346b89c72e928ab069baabc174e51b7e4c069f20 |
| ExcelMenu spawnshop.yml | — | 3,486 B | 8e5bc61576698097fdd7649eb803974ea9b7aa27fada924c1b9f5f9733089ff5 |
| ExcelMenu spawnshop_potions_protection.yml | — | 4,490 B | ff002dff6bff45de11c3275669218dfa0a3fcd3f4abc22682deb84ab737845b7 |
| ExcelMenu spawnshop_travel_animals.yml | — | 4,993 B | f4499be4b4de64afa9c961bc23822460f2f63bd12e058b7987490d8eafc4433f |
| NPC guild_vendor_mount.yml | — | 1,957 B | c2364e57b5edc718c565368139087cc3a440c43ebc1d28ca0110a892e94ded01 |
| NPC guild_vendor_ghast.yml | — | 1,698 B | ecf9d759262b65bf595d99bb8e332d589a5ac8b8f3005dfbb7bdbd93a16e4518 |
| NPC guild_vendor_potion.yml | — | 1,992 B | c4c80a90cbdacdae87d310bd53de2e36b265f2c4dde01b24e05438166339c71c |
| NPC guild_vendor_pearls.yml | — | 1,963 B | c4d2c56a6f6e18520d5b40ed59c2362d807f1ce8b06c33e739ba7fb8d1c0093a |
| NPC guild_vendor_emptymap.yml | — | 1,965 B | c314eb84eb3643e8217be48abf69a673bf0ce7bc0a103b689181695c7c11f0db |

Cross-checks: the live ExcelShops jar is byte-identical to the mounts lane's
candidate `ExcelShops-1.3.12-mountshop-both.jar`; the live ExcelEMFixes jar is
byte-identical to the v37 build artifact, so the v38 build root (copied from
the v37 build root) is byte-faithful to live. The ExcelShops 1.3.12 source of
record is `~/workspace/excelshops-mobile-desc-id7-20261123/work/fixed-tree/`
(full tree, plugin.yml 1.3.12, tests included); its compiled-in category list
matches the live jar's exactly (verified by javap on the live jar).

## RESEARCH-VERIFICATION (verified against the actual artifacts, not records)

Full detail in `research/RESEARCH.md`. The load-bearing facts:

- **ExcelShops never charges for specials.** A special listing carries a
  `delivery` console-command template; the guarded special review dispatches
  it as console exactly once; the OWNING plugin's flow arms/confirms/charges/
  delivers/refunds (mounts RECORD Nov 24, re-verified in 1.3.12 source:
  `SpecialProducts.parse` — [CORRECTED below: Money.parse DOES
  carry a positivity check; see RESEARCH CORRECTION. The $0 path
  is a new parseListingPrice used only at the listing sites.]
- **ExcelShops categories are compiled in** (`MobileCatalog.EXPECTED`, five
  specs). A new tab therefore needs an ExcelShops build → **1.3.13**: one new
  `CategorySpec("elitemobs", List.of())` (the potions_protection spec is the
  precedent for an all-specials shelf), a bundled `spawnshop_elitemobs.yml`
  menu, and a `category_elitemobs` door in the bundled root menu (slot 7,
  free). Menu pairing is fail-closed: per category, menu item keys must
  exactly equal ordinary offers + balance + back + that category's config
  specials; a special's block must carry left+right click commands exactly
  `[console] <delivery>` and exactly ONE lore line matching the price regex
  `(?:Bundle price:|Price:)\s*\$([0-9,]+…)` equal to the listing price.
  `$0` parses to 0 — the sigil block's price line is `Price: $0`.
- **Bedrock parity (Q4):** BedrockForms build from MobileCatalog categories,
  so the new tab and its specials surface on Bedrock forms automatically;
  the claim itself is a command flow (platform-neutral). Rig proof still run.
- **Guild vendor NPCs:** one file per good on the Adventurers Guild vendor
  row (`em_adventurers_guild`, y=78, z=276.5, facing -180, uniform 3-block
  spacing: ghast 287.5, mount 290.5, Greg 293.5, pearls 296.5, Grog 299.5,
  potion 302.5, emptymap 305.5). `interactionType: COMMAND`, `command:` is
  the buy flow's PLAYER form — EliteMobs runs it AS the interacting player
  (`player.performCommand`), no %player_name% substitution (bytecode-
  verified by a prior lane; stated in the live files' headers).
- **Claim design (house buy-flow pattern, mirrored in the bedrock-abilities
  module):** new command `classsigil` — console form
  `classsigil claim %player_name%` (the ExcelShops delivery template),
  player forms `classsigil claim` / `classsigil claim npc` (NPC), plus
  `classsigil confirm`. Arming shows the review; confirming re-checks the
  gate and delivers. Gate (pure core, re-checked at arm AND confirm):
  claim toggle on + sigil leg registered + class-system ready +
  `AcsGateway.classView(player).hasClass()` (the SAME determination the
  gesture/swap legs use — no parallel rule) + NOT in possession.
  Possession scan (via `SigilItems.isSigil`, ExcelItems ID 8): storage +
  armor + offhand + ender chest — wider than BuyFlow's inventory scan, per
  the brief's inventory + ender chest requirement. Delivery via
  `SigilItems.create(8)`; a full inventory refuses BEFORE delivery
  (NO_ROOM), so a claim can never half-deliver. No charge exists anywhere
  in the flow (price $0 is real: ExcelShops charges nothing for specials
  and the claim flow has no economy touch at all).
- **Mount owner + overworld branch:** mounts are ExcelEMFixes' summon-mount
  module (MountService = horse, GhastMountService = ghast) — same plugin as
  the rest of this build, so the overworld rule folds into THIS packet as
  Part 2 (no separate packet needed). LIVE config does NOT block the
  overworld (`summon-mount.worlds` blocked-prefixes [em_id_], blocked-names
  [em_adventurers_guild]; the live config comment even documents the
  overworld as allowed) → **branch 2: BUILD**. Existing machinery:
  `WorldRules.isBlocked` consulted at summon in both services; both
  services despawn on ANY world change (mounts never cross worlds);
  ghast despawn ejects before remove (rider never stranded on a removed
  entity); world-change despawn is currently SILENT, and the blocked-world
  summon refusal is a generic "You can't call your horse here."

## PART 2 DESIGN (mount overworld rule + messaging, per Mike 4:35/4:38 PM)

- Deploy config (staged from the LIVE ExcelEMFixes config):
  `summon-mount.worlds.blocked-names` gains `world` (name-exact: the main
  overworld only; `world_nether`/`world_the_end`, em_primis and every other
  world stay allowed), and the worlds comment is amended to record the
  Nov 29, 2026 ruling (the old comment documented the overworld as allowed).
  Shipped src/config.yml defaults stay generic (no WRV hardcoding).
- Code (ExcelEMFixes v38, summon-mount module):
  - `MountSettings` gains `worlds.overworld-names` (default ["world"]) —
    the set of world names the Overworld messaging applies to. Block
    membership still comes from blocked-names/prefixes; this list only
    selects WHICH blocked worlds get the Overworld explanation.
  - Pure core `mount.core.MountWorldMessages`: the two message texts +
    `isOverworld(name, overworldNames)`; pure core `mount.core.MessageThrottle`:
    per-player-per-kind send throttle, **5 seconds** (chosen: long enough
    that click-spam shows the line once, short enough that a player who
    missed it sees it again on the next deliberate try).
  - Summon refusal in a blocked world: if the world is an overworld name →
    chat + action bar: **"Mounts can't be called in the Overworld. They
    work in EliteMobs worlds."** (Mike's shape, plain punctuation per house
    style.) Other blocked worlds keep today's generic refusal.
  - Ride-in dismissal: `onWorldChange` in both services — if a mount was
    active and the destination is an overworld name → despawn (unchanged
    mechanics) + chat + action bar: **"Your mount was dismissed. Mounts
    can't be in the Overworld."** + SAFE SETTLE: fall distance reset and,
    if the player is airborne, Slow Falling for 6 seconds — the ghast
    rider crosses at a wormhole endpoint and is never left falling from a
    despawn at height. Other destinations keep today's silent despawn.
- Up-front text (descriptions, before → after in the next section): charm
  item lore (registry definitions in MountItem/GhastItem), the new tab's
  menu blocks, and the guild vendor dialogs for both charms all gain the
  rule line.

## DESCRIPTIONS — BEFORE / AFTER (Mike, 4:39 PM)

BEFORE (live, from the v37 source — byte-identical to the live jar):
- Mount Charm item lore: "Right-click: call your horse." / "Right-click
  again: send it away." / "Your own tamed horse, saddled" / "and ready.
  It can't fight and" / "can't be hurt." / "Works in the open worlds
  and" / "Primis. Not in dungeons/arenas." / "Yours forever — losing
  the horse" / "only ever costs a short wait."
- Ghast Charm item lore: same shape ("call your ghast", "A flying mount
  — ride it and / the sky is the road…", same works/not-in lines).
- Travel-menu blocks: price line + "Right-click the charm to call your
  horse." + guild-discount line + "Tap to buy. No charge yet."
- Vendor dialogs (mount/ghast NPCs): price + talk-to-me/confirm lines only.

AFTER (this packet): in both charm definitions the two "Works in the
open worlds and / Primis. Not in dungeons/arenas." lines are replaced by
**"Works in EliteMobs worlds."** / **"Can't be called in the
Overworld."** / **"(Not in dungeons/arenas either.)"**; both new-tab
menu blocks carry the two rule lines; both guild vendor dialogs gain
the line **"Works in EliteMobs worlds. Can't be called in the
Overworld."** The Class Sigil's
listing is written correctly from the start: menu block lore "Free claim
for anyone with a class." / "Price: $0" / "Tap to claim. No charge." and
the new vendor NPC's dialog states the free claim + class requirement +
confirm step.

## BUILD PLAN

1. ExcelEMFixes v38 (`build/emfixes-v38/`): sigil claim (pure cores
   SigilClaimGate + SigilClaimMachine, SigilClaimCommand glue, module
   wiring + `sigil-claim.enabled` toggle, SigilRegistration hasSigil/
   createSigil) + mount Part 2 (MountWorldMessages, MessageThrottle,
   MountSettings.overworldNames, both services' refusal/dismissal/settle,
   MountItem/GhastItem lore) + version v37→v38. Tests: claim gate four
   cases + loss-reclaim + expiry; WorldRules overworld cases; message
   selection + throttle. Full run-tests.sh green; deterministic build.sh.
2. ExcelShops 1.3.13 (`build/excelshops-1.3.13/` from the fixed-tree):
   EXPECTED += elitemobs spec; bundled menus (new elitemobs menu, root
   door slot 7, travel minus charms); bundled special-products.yml kept
   consistent; plugin.yml 1.3.13. Harness on the real classes: catalog
   loads with the staged config (sigil $0 + moved charms), tamper cases
   fail closed; tree test suite.
3. Staged configs from LIVE pulls: ExcelShops config (class_sigil listing
   added; mount_charm/ghast_charm category → elitemobs); ExcelEMFixes
   config (blocked-names += world + ruling comment; bedrock-abilities
   sigil-claim section explicit).
4. ExcelMenu staged menus from LIVE pulls: root (9→18 per the Nov 24
   travel precedent, slots 0–8 byte-identical, category_elitemobs door at
   slot 9), new spawnshop_elitemobs.yml, travel minus charms (back to 9).
5. NPC files: NEW guild_vendor_sigil.yml (row extension x=284.5, the next
   uniform 3-block slot west of the ghast stall; librarian; command
   `classsigil claim npc`); mount + ghast vendor dialogs gain the rule line.
6. README: bedrock-abilities README sigil section rewritten (free claim,
   both shops, class required, claim + confirm, re-claim after loss).
7. Rig proofs (timeboxed ~20 min/approach): catalog load; claim flow four
   cases end-to-end; Ghast D204 gate refusal from the new tab; mount
   Part 2 both directions + messages firing.
8. Packet + SURFACES.md + MANIFEST PENDING entry.

## RESEARCH CORRECTION (found by the new test, Nov 29, 2026)

The build log's earlier claim "Money.parse("0.00") = 0 passes" was
WRONG. `Money.parse` requires a POSITIVE price (requirePositive:
0.01 minimum) — a $0 listing throws at parse, in both
SpecialProducts.parse and MobileCatalog's menu-price check. The
ExcelShops tree's own test for the elitemobs shelf caught it
(elitemobsShelfCarriesTheSigilClaimAndBothCharms, first run).
FIX (surgical, in 1.3.13): a new `Money.parseListingPrice` used
ONLY by the two listing-price sites (SpecialProducts.parse +
MobileCatalog's SPECIAL-branch lore check). It accepts 0 and
still rejects negatives/over-max/junk. Every money-moving price
(catalog offers, checkout, player shops) keeps parse/
requirePositive untouched — a listing price never moves money
(ExcelShops charges nothing for specials; the owner's flow does
any charging, and the claim flow has no economy at all). The rest
of the special path was traced for price-0 safety: ShopUi's
special hub uses ShopText.price (own formatter, $0 renders fine),
max is hard-1 for specials (no division by price), the review
dispatches the delivery command with no price use, and
BalanceDisplay.preview renders a $0 cost cleanly. Boundary test:
listingPriceAllowsZeroWhileMoneyPricesStayPositive.

## TEST RESULTS

- ExcelEMFixes: run-tests.sh **2661 passed, 0 failed** (2613 v37
  baseline + 48 new: SigilClaimTest 24, MountWorldMessagesTest
  24), bedrock Runs A/B pass. One PRE-EXISTING FLAKY test on the
  v37 baseline: SkillNudge "armor named first on the tie" failed
  on the pristine v37 tree in the same session and passed on
  re-run (nondeterministic tie-break in SkillNudgeMath, untouched
  by this build) — flagged, not fixed here (out of scope; owned
  by whoever next touches skillnudge).
- ExcelShops: **461/461 JUnit pass** (457 baseline + 4 new:
  elitemobs shelf incl. $0 claim, price-drift fail-closed,
  missing-block fail-closed, money boundary). Seven old-shape
  pins updated deliberately (version 1.3.13 x2, category lists
  x3, root form button count/index x2).
- Deployment harness (final jar's classes + bundled menus vs the
  STAGED live config): **11/11 pass**, incl. sigil price 0,
  delivery resolution, charms at $15,000/$50,000, travel shelf
  restored, tamper + missing-block fail-closed.

## RIG RESULTS (local VM rig, copy of the v36 rig; Paper 26.3,
port 25577; bot mineflayer "PlainPlayer"; rig record in rig/)

Boot: ExcelEMFixes v38 ready (28 modules, ACS online, gesture
line "sigil on" = claim's registration leg live), ExcelShops
1.3.13 "Mobile shop descriptions loaded after all plugins
enabled: 57 products" (the catalog built against the staged
config + deployment menus), summon-mount ghast census primis=104
(after the live primis quest files were copied into the rig —
the rig's EM data lacked the subfolder), SEVERE 0.

Claim legs (all PASS, end-to-end on the real code):
- no class -> console claim refused NO_CLASS ("You need an
  EliteMobs class to claim a Class Sigil...")
- class staged (RigDriver rigclass, EM's own API) -> console
  claim (the ExcelShops delivery dispatch) arms the review ->
  /classsigil confirm delivers; bot inventory holds the sigil;
  server logs the claim
- claim while possessing -> ALREADY_OWNED refusal
- lose it -> player-form claim (classsigil claim npc, the NPC's
  exact shape) -> confirm -> delivered again
  (Round 1 of this leg failed on a RIG artifact: Essentials'
  /clear override did not remove the custom item; the vanilla
  minecraft:clear did — "Removed 1 item(s)". Not a product
  defect; recorded so the next lane uses namespaced commands
  on any rig carrying Essentials.)

Ghast D204 gate (PASS): console `ghastcharm buy PlainPlayer`
(the new tab's dispatch, byte-identical delivery string) with a
questless bot -> "The Ghast Charm is earned: finish at least
half the quests in one adventure pack. Your best progress: 0 of
104 quests in primis — 52 needed."

Mount Part 2 legs (all PASS):
- overworld summon -> refused, chat AND action bar both carry
  "Mounts can't be called in the Overworld. They work in
  EliteMobs worlds." (action-bar packet captured verbatim);
  no horse spawned
- em_primis summon -> horse spawns
- ride-in (world change into the overworld with the horse
  active) -> dismissed WITH "Your mount was dismissed. Mounts
  can't be in the Overworld." on chat AND action bar; horse
  gone; bot at full health

NOT rig-proven (stated plainly):
- The ghast ride-in dismissal specifically: the purchase gate
  (correctly) blocks a questless bot from owning a ghast charm,
  and the rig has no give path for one. The dismissal code path
  is the horse's proven shape mirrored (same MountWorldMessages
  + throttle + MountService.settle helper), and the ghast
  despawn's eject-before-remove was source-verified. The
  post-install self-test on live (parent-owned) can close this
  with a legitimately-owned charm.
- The ExcelShops in-game tap: the rig runs ExcelShops in
  protection-only mode (no GriefPrevention on the rig; the live
  config requires it, and live has it). The catalog build — the
  part 1.3.13 changes — is proven; the tap itself is ExcelShops'
  unchanged guarded-review dispatch, exercised here via its
  exact console command.
- Bedrock form rendering of the new tab: forms derive from the
  proven catalog by ExcelShops' unchanged machinery; a Bedrock
  client check belongs to the post-install self-test set.

## FIX-IT-FORWARD (walls hit, prevention recorded)

- Money positivity: the assumption "$0 parses" survived two
  research passes because both greps looked at call sites, not
  Money itself. Prevention: the elitemobs shelf test now pins
  the $0 path permanently in the ExcelShops suite.
- Essentials command overrides (/clear, /tp, /effect) silently
  reroute console staging on any rig carrying Essentials —
  round 1's reclaim failure and round 2's teleport no-ops both
  trace to it. Prevention: rig drivers use namespaced vanilla
  commands (minecraft:clear / minecraft:tp / minecraft:effect)
  whenever a rig carries Essentials; noted here and in the rig
  record for the next lane.
- Bot dimension detection: mineflayer's game.dimension reports
  the dimension TYPE (overworld) for custom EM worlds too —
  verify world identity via the server log / data get Dimension,
  never the bot's dimension string. (Round 2's false staging.)

