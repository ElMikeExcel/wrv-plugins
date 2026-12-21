# ExcelMagicGate v10 — wand carried-check identity fix (Dec 21, 2026)

- Root cause: `MagicFloorHook.itemIsCarried` compared the item rebuilt
  from the mage record (`wand.getItem()`) against live inventory stacks
  by reference identity and `ItemStack.equals`. A rebuilt stack is never
  the same object, and equals covers the full item meta, so any drift in
  the live wand's data (mana_timestamp, active_spell, credited-cast
  lore — all routine) failed the comparison. For a wand not in hand,
  Magic's active/offhand reads are null, so the "carried" verdict for a
  stored wand hung entirely on the `getIfWand` fallback scan in
  `discoverWand` — the single point of failure behind the Dec 20, 2026
  duplicate-wand re-issue (the live wand sat in a storage slot while a
  restore minted a second copy from the record).
- Fix 1: `itemIsCarried` now scans the live inventory contents through
  Magic's own `getIfWand` and identity-matches each real wand found
  against the bound record using the new pure helper `WandIdentity`:
  template keys must be equal, and owner id / wand id must never
  contradict (a field missing or empty on one side does not vote; a
  null template never matches). No snapshot equality anywhere.
- Fix 2: in `discoverWand`, the any-carried-wand fallback
  (`wandFromCarriedItem`) now runs only when the mage has no bound wand
  record, so an unrelated carried wand can no longer mask a missing
  bound wand.
- Ender chest still does not count as carried (unchanged design).
- Build stamps rolled: BuildInfo / excel-build.txt / plugin.yml ->
  `EXC-MAGICGATE-v10-WRV-20261221-01-wandgate`, version `v10`.
- Tests: 316 passed, 0 failed (307-test 0.3.8 baseline + 9 new
  `wandidentity:` checks).
- Mirror proof (Dec 21, 2026, wrv-testserver): wand staged at slot 30
  -> reconcile AT_TARGET, zero wand-loss lines, item byte-identical
  after (mana_timestamp unchanged). Wand excised -> DEFERRED +
  exactly one WAND-LOSS-SIGNATURE RECOVERED re-issue; relog -> no
  second re-issue, exactly one wand in the inventory.
