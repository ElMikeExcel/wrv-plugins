# ExcelCosmetics — README Q&A

**What is it?**
ExcelCosmetics sells looks, never power: chat colors, name effects, archetype sets, the emote pack — and, since v1, a **pet shelf**. Pets are delivered by FreeMinecraftModels (FMM); ExcelCosmetics owns the sale and the record of who bought what, FMM owns the animal itself.

**How do I use it (pet shelf)?**
Buy at the spawn shop's cosmetics shelf, like any other cosmetic — you must be **online** when you buy, because FMM delivers the pet to you in person. A base pet (Penguin) arrives right away in its base colour. **Penguin Colours** includes one claim: run `/cosmetics claim penguin-colours <colour model>` and a penguin arrives in that colour; unlocked colours can also be picked when you claim the base Penguin. See what you hold in `/cosmetics`; manage the pet itself (follow, stay, release) in `/fmm pets`. Both the Java menu and the Bedrock form show the same shelf.

**What does it cost?**
Placeholder prices (real tuning comes later): Penguin Pet **$500**, Penguin Colours **$750**, Driftjelly Pet **$500**, Driftjelly Colours **$750**. Pets are **own-it only — there are no pet rentals**. Driftjelly is listed as **Coming Soon** and cannot be bought until its pack releases. The other cosmetics keep their existing weekly-rent / own-it prices, unchanged.

**What happens to my money and my items?**
No items are involved — ownership is recorded against your account, so nothing can be forged, lost on death, or duped. If a pet delivery fails or has not happened, the refund is **automatic**; a sale is **final once the pet is delivered** (FMM cannot take a delivered pet back — releasing a pet is your own action in `/fmm pets`). If a delivery ever silently fails after purchase, your entitlement stays on record as *owned — not yet delivered* and `/cosmetics` offers a Claim that delivers it. **Every** pet purchase, claim, delivery and refund is written to a transaction record (`transactions.yml`), so there is always a full trail.

**How do I turn it off?**
Per pet: set that SKU's `available: false` in `config.yml` (it shows as Coming Soon and cannot be bought). Whole plugin: set the master `enabled: false` switch — grants and state are kept, just not applied.

**What stays unchanged?**
Everything else: all existing colors, effects, sets, the emote pack, their prices, and every grant players already hold. The pet shelf is a new, separate family; FMM's own pet behaviour, menus and settings are untouched.

---
ExcelCosmetics — an Excel plugin by WinkReyesValley. (Excel signature — MikeExcel)
