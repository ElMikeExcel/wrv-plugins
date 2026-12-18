# SURFACES — sigil distribution packet (same-pass drafts)

All drafts below ship WITH the packet; the parent applies them in
the install window's surfaces pass. Nothing here was sent or
posted by the build lane.

## What's New — website + in-game ExcelWhatsNew (SAME text both)

> **A home for EliteMobs gear, and a free Class Sigil**
> The shop has a new tab: **EliteMobs**. The Class Sigil is its
> first listing — a **free claim** for anyone who has a class
> (also free at the new Class Sigil vendor in the Adventurer's
> Guild). Claim it, confirm, and it is yours; lose it and you can
> claim another. The Mount Charm and Ghast Charm moved into the
> EliteMobs tab too — same prices, same everything, new shelf.
> One rule to know: **mounts can't be called in the Overworld**
> anymore. They work in EliteMobs worlds, and your mount will
> tell you why if you try.

(In-game changelog.yml entry shape follows the file's existing
entries; key suggestion: `v38-sigil-distribution`.)

## Website — shop page / guide pages

- Shop page: add the EliteMobs tab to the shop's category list
  (Class Sigil $0 claim, Mount Charm $15,000, Ghast Charm
  $50,000); remove the charms from Travel & Animals. Note the
  guild vendor prices ($11,250 / $37,500) unchanged, and that the
  sigil is also at the guild vendor (free — the 25% NPC discount
  is moot at $0).
- Mount pages/descriptions: add the world rule line — "Works in
  EliteMobs worlds. Can't be called in the Overworld."
- Class abilities page: the Class Sigil is now obtainable — free
  claim in the shop's EliteMobs tab or at the guild vendor, class
  required, one at a time, re-claimable after a loss. (Pairs with
  the updated Bedrock Abilities README in this packet.)

## GitHub release notes (draft)

**ExcelEMFixes v38** — Class Sigil claim + mount overworld rule.
- bedrock-abilities: new /classsigil claim flow (arm/confirm,
  class gate via the module's gateway, possession scan incl.
  ender chest) so the Class Sigil (ExcelItems ID 8) is finally
  obtainable — free, both shops. Toggle: sigil-claim.enabled.
- summon-mount: overworld messaging — config overworld-names
  selector; refused summons and ride-in dismissals in the
  overworld explain the rule on chat + action bar (5 s throttle);
  dismissal settles the rider gently (Slow Falling). Charm lore
  now states the world rule.
- Tests: 2661/0 (+48). Rig-proven end-to-end (claim four cases,
  D204 gate refusal, overworld refusal + dismissal messages).

**ExcelShops 1.3.13** — the EliteMobs shelf.
- MobileCatalog: new compiled-in `elitemobs` category (all-
  specials shelf, the potions_protection shape); root menu gains
  its door.
- Money.parseListingPrice: special-product LISTING prices may be
  0 (a free claim); every money-moving price keeps the positive
  rule. Used only by SpecialProducts.parse and the catalog's
  special price check.
- Tests: 461/461 JUnit (+4). Deployment harness vs the WRV
  config: 11/11.

## Guide knowledge note (for the Guide's canon)

- The Class Sigil is OBTAINABLE (this closes the Nov 29 open
  gap): free claim, shop EliteMobs tab or Adventurer's Guild
  vendor NPC; requires an EliteMobs class; one per player;
  re-claim after loss. Claim steps: start the claim at either
  venue, then /classsigil confirm within 30 seconds.
- Mount Charm + Ghast Charm now live in the shop's EliteMobs
  tab (moved from Travel & Animals); guild vendor listings
  unchanged.
- Mounts cannot be called in the Overworld (summon refused with
  an explanation; riding in dismisses the mount with a message).
  They work in EliteMobs worlds; the guild and dungeon instances
  stay blocked as before.

## Rotation tips — CHECKED

Checked against the LIVE AutoBroadcaster config (pulled Nov 29,
2026 via the bridge router, `research/live/AutoBroadcaster-
config-LIVE.yml`): none of the rotation's interval messages
mentions the sigil, the charms, mounts, horses or ghasts — no tip
contradicts the move or the world rule, and none announces the
sigil yet. One tip is PROPOSED for the parent's next tips pass,
not filed by this lane:
- "Got a class? Your Class Sigil is a free claim — find it in
  the shop's EliteMobs tab."

## README

`README-bedrock-abilities.md` in this packet is the updated
`~/workspace/bedrock-abilities-readme-20261129/README.md` (the
lane updated the living file in place; the packet copy is the
same bytes): new "How do I get a Class Sigil?" Q&A — free claim,
both shops, class required, confirm step, one-at-a-time,
re-claim after loss — plus the v38 line in the shipped-in-pieces
intro.
