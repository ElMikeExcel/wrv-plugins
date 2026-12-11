# Build brief — One Rewards Inbox (ExcelEMFixes v87) — Mike-directed Dec 10, 2026

Mike's call (Dec 10, 2026, 6:08 PM CT, tap on the design card): "Build it — one
inbox over both boxes", plus "Make sure it's future proof."

## Problem
Players have two separate claim spots and no reminder for either:
1. The rewards chest (/rewardschest, ExcelBossTrial claims storage team-rewards.dat)
   — holds gear-set grants (quest-line + farmable), Vault picks, and quest
   weapon pending choices.
2. The ExcelDrops pending pouch (/exceldrops claim) — boss-chest overflow items;
   no screen, no notice; the command just dumps items into the inventory.
Neither tells the player anything at login. Overflow items can sit unseen forever.

## The build (display merge — storage underneath stays exactly as-is)
A single player-facing **Rewards Inbox** in ExcelEMFixes:

1. **Provider registry (the future-proof core).** Define a small provider
   interface — for a player: count of waiting items, list of waiting items
   (item + source label + when it arrived), claim-one, claim-all — and a
   registry the inbox reads. Launch providers:
   - RewardsChestProvider: reads BossTrial's claims storage the same verified
     way ClaimRouter already does (read-back of team-rewards.dat); claims route
     through the existing verified grantclaim path.
   - ExcelDropsPouchProvider: the ExcelDrops pending pouches; claims route
     through the existing claimPouch real-item path (exactly-once semantics
     unchanged).
   **Any future reward source plugs in by adding one provider — it must never
   create a new player-facing box, command, or inventory.** The inbox, the
   login reminder, and the menu count all read the registry only.
2. **One inbox screen.** One shared menu definition rendered as a Java chest
   GUI or a Bedrock form (the pack's existing shared renderer pattern, as in
   /skillmenu and /abilities): every waiting item from every provider, labeled
   with its source ("Boss loot pouch", "Rewards chest — Vault pick", etc.).
   Claim one item, or claim all. Confirm step on claim-all.
3. **Commands.** New: /rewards opens the inbox. /rewardschest and
   /exceldrops claim open the same inbox (their underlying claim paths are the
   providers'; no behavior is lost).
4. **Login reminder.** On join (delayed a few seconds so it isn't buried in
   join spam), if the player's total waiting count across all providers is
   above zero: one line — "You have N rewards waiting — /rewards". Nothing
   when the inbox is empty.
5. **Mid-session heads-up.** When an ExcelDrops overflow item lands in an
   online player's pouch, that player gets one line at that moment naming the
   item and the /rewards command.
6. **Excel menu button** for Rewards showing the waiting count when non-zero.
7. **Config:** per-provider enable toggles, reminder on/off, all defaulting on;
   module toggle like every other ExcelEMFixes module.

## Hard constraints
- The pouch's proven no-loss delivery path (v84 mirror proof Dec 10, 2026;
  v86 live) and the rewards-chest verified grant route are NOT reworked —
  providers wrap them, exactly-once semantics preserved and regression-tested.
- Java + Bedrock parity on every screen (shared menu definition).
- Plain-language player text; no internal terms on player surfaces.
- Tests: unit/harness coverage for the registry (count/list across providers),
  claim routing exactly-once per provider, login-reminder firing only when
  non-empty, and a regression pass on the existing ExcelDrops + gear-set suites.
- Same-pass surfaces (standing rule): README Q&A for the feature, ExcelGuide +
  ExcelWhatsNew (website AND in-game changelog), in-game menus checked
  (ExcelMenu + ExcelBedrockMenu), version = next sequential (v87).
- Ship path: build in the canonical tree, mirror test, file the install packet,
  install at the next verified-empty moment (or Mike's directed push), then an
  Iris self-test on live with screenshots (our code) — inbox opens on both
  platforms, a staged pouch item and a staged chest grant both show, claim,
  and the login line fires.
