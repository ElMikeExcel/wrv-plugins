# Class Abilities — How They Work

EliteMobs class abilities were built around a Java keyboard gesture (the F-key layer). Bedrock players never had a working way to fire them. This module fixes that. It gives every player several ways to fire their class abilities, and every way is optional, per player. Use one, use all of them, or use none and stay on the menu.

This is part of ExcelEMFixes (the Bedrock Abilities module). It shipped in pieces: the gestures in v34, the hotbar swap in v35, the access fix plus per-player toggles in v36, and the Class Sigil claim in v38.

## The basics

**What are the three abilities?**
Every class has three active abilities:

- **Signature** and **Utility** come from your current form (your class specialization).
- **Mobility** comes from your root class.

Once you pick a class, all three slots are filled. Change forms and your Signature and Utility change with it.

**How do I open my ability controls?**
Run `/abilities`. You can also get there from the compass: open the menu, pick the EliteMobs door, then the **Class Abilities** door.

**Do I need a permission, a rank, or a special item?**
No. `/abilities` is open to every player. Your own status and settings show your setup, nobody else's.

**Does firing an ability cost anything?**
Yes, stamina, same as always in EliteMobs. The action bar shows the cost when you fire (for example, "Haste! activate −20 Stamina"). EliteMobs decides when an ability can fire. This module only adds ways to press the button.

**Does this work outside EliteMobs areas?**
The module follows EliteMobs' own rules for where abilities can fire. On this server, class abilities are allowed outside EliteMobs worlds, so the inputs work there too. If EliteMobs says no, the input does nothing.

## The hotbar swap

**What is the hotbar swap?**
With the swap on, hotbar slots 1–3 stop being item slots and become your three abilities:

- Slot 1 = Signature
- Slot 2 = Utility
- Slot 3 = Mobility

Tap or scroll to an ability slot and click to fire it. Scroll back to a normal slot and you fight like always. Slots 4–9 are never touched.

**How do I turn it on or off?**
`/abilities swap`, or the Hotbar swap row in `/abilities settings`. It is off by default. Your choice is saved per player and stays how you left it.

**Does it work with any weapon?**
Yes. Any weapon works once you have a class. No enchant, no special item. That was a design rule from the start.

**I play melee. Can I fire abilities and still use my sword?**
Yes. Keep your sword in slots 4–9. Scroll to it to fight, scroll to an ability slot and click to cast. One honest limit: casting and swinging are two different clicks. The ability slot has to be the selected slot when you cast.

**What happens to the items that were in slots 1–3?**
They are stored safely server-side while the swap is on, and put back exactly as they were when you turn it off. The same restore happens if you log out or die with the swap on. The ability icons are not real items. They never drop, and they are never saved as items.

**I'm a mage. What about my wand?**
Keep your bound wand in slots 4–9 and the swap works normally. If your bound wand is sitting in slots 1–3, the swap will not turn on. It tells you why and asks you to move the wand first. The wand is never stored by the swap, and it is never duplicated.

## The Bedrock gestures

These are for Bedrock players. Java players already have the F-key layer, the swap, and the menu.

**Double-tap sneak (the sneak chord)**
Tap sneak twice, fast. That opens a short window (about a second). The action bar names your live abilities so you know what will fire.

- Attack click = Signature
- Use click = Utility
- A third sneak tap = Mobility

**Sneak-hold**
Hold sneak down, then click.

- Attack click = Signature
- Use click = Utility

Mobility is not on this input on purpose. A held sneak is too easy to fire by accident while you are just crouching.

**How do I get a Class Sigil?**
It is a free claim, in two places:

- **The shop:** open the shop and pick the **EliteMobs** tab. The Class Sigil is the first listing, price $0.
- **The Adventurer's Guild:** the Class Sigil vendor stands on the ground-floor vendor row. Talk to them.

Either way, the claim starts a short review. Type `/classsigil confirm` within 30 seconds to take it. Nothing is charged, ever.

You need an EliteMobs class first. No class, no claim. And one is all you can hold: if you already carry a sigil, the claim tells you so. Lose yours and you can claim another the same way, free again.

**The Class Sigil**
Hold the Class Sigil item and click.

- Left click = Signature
- Right click = Utility
- Sneak + left click = Mobility

## Your settings

**Can I turn each input on or off for myself?**
Yes. `/abilities settings` shows every input with its own toggle: sneak chord, sneak-hold, Class Sigil, and the hotbar swap. Your choices are saved and survive relogs. Turn off the ones you do not like and keep the ones you do.

**I like the old menu. Can I just keep using it?**
Yes. The `/abilities` menu works exactly like it always did. Nothing in this module removes or changes it. New inputs are added options, never replacements.

**Do I have to set this up again on every login?**
No. Toggles and the swap choice are saved per player.

## Who fires what, quick table

| Input | Signature | Utility | Mobility |
|---|---|---|---|
| Hotbar swap | Select slot 1, click | Select slot 2, click | Select slot 3, click |
| Double-tap sneak | Attack click | Use click | Third sneak tap |
| Sneak-hold | Attack click (holding sneak) | Use click (holding sneak) | Not bound |
| Class Sigil | Left click | Right click | Sneak + left click |
| Menu | `/abilities` | `/abilities` | `/abilities` |
