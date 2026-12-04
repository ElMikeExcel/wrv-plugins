# ExcelMagicGate 0.3.8 — GuildGate fold companion (Dec 4, 2026)

- Code change, one method: `ExcelMagicGate.readSeals()`.
- Standalone route first and unchanged: when an `ExcelGuildGate` plugin exists, GuildGateAPI is read through its classloader exactly as before.
- New fallback when no standalone plugin exists: `ExcelEMFixes` plugin (if present and enabled) → `GuildGateAPI` loaded through the ExcelEMFixes classloader → module-bound proof `sealsTotalCount() > 0` (0 = treat as unavailable) → cached `sealsBrokenCount()` invoke. Mirrors the ExcelEMFixes v61 RewardGuard `readSeals()` sibling fix.
- Enable-time warning now names both sources ("ExcelGuildGate not found and ExcelEMFixes guild-gate module not answering - seal watch idle…"); the idle symptom only fires when neither source answers.
- plugin.yml: version 0.3.8; `depend: [Magic]` unchanged (no hard depend on ExcelGuildGate existed); `softdepend` gains `ExcelEMFixes` → `[ExcelGuildGate, ExcelEMFixes, LuckPerms, ExcelPouch]`.
- Build stamps rolled: BuildInfo / excel-build.txt → `EXC-MAGICGATE-0.3.8-WRV-20261204-01-guildgate`; test fingerprint pin rolled forward.
