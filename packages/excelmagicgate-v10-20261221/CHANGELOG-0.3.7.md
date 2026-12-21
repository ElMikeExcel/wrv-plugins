# ExcelMagicGate 0.3.7 — dependency declaration fix (Dec 3, 2026)

- plugin.yml only. No code changed.
- Magic promoted from `softdepend` to hard `depend: [Magic]`; removed from the softdepend list.
- Why: the plugin's entire function is bridging to Magic (stage config swaps, /magic reload, wand rank reconcile). Without Magic it is a no-op that retries forever — the honest declaration is a hard depend (dependency-map REPORT.md §c item 2).
- Verified in source: all Magic access is reflection (`Class.forName` on Magic's classloader, `getPlugin("Magic")` null checks; zero direct `com.elmakers` imports), so this is a declaration-honesty change, not a class-load fix. On WRV Magic is always installed, so operational behaviour is unchanged.
- Other softdepends unchanged: ExcelGuildGate, LuckPerms, ExcelPouch (all genuinely fail-soft: no stage eligible / grants skipped / pouch-parked wands deferred).
