# ExcelTestMode v6 — README Q&A

**What is it?**
ExcelTestMode is the fleet's internal testing tool (not a gameplay feature).
v6 adds Combat Mode: a player already on the Test Mode list can be armed
for machine-style combat so the IrisBody test body can fight on command
during staged proofs.

**How do I use it?**
From the console (or as an operator):
- `/testmode <player> on|off` — list/unlist a player for Test Mode (v1-v5 behavior, unchanged).
- `/testmode <player> combat on|off` — arm/disarm Combat Mode for a listed player.
- `/testmode <player> combat accuracy <0-100>` — set the accuracy dial (100 = terminator; below 100 the body deliberately misses at the set rate).
- `/testmode status` — current state.

**What does it require / cost?**
Nothing extra. It is a single jar swap from v5 in a normal verified-empty
install window. No purchases, no new dependencies (mcMMO, Jobs, EliteMobs
and ExcelDowned remain soft dependencies, hooked only when present).

**What happens to players' items / progress?**
Nothing. Combat state is session-scoped and in-memory only: default OFF,
never written to any file, and cleared when a player is delisted, quits,
or the server stops. Unlisted players cannot be armed at all. All v5
protections (damage floor, gain suppression for listed players) behave
exactly as before.

**How do I turn it off?**
Per player: `/testmode <player> combat off` (or delist them). Globally:
the v3 hard-off still applies — set `enabled: false` in the config and
restart, and the command refuses toggles outright.

**What stays unchanged?**
Everything else on the server: no config values change except one added
`combat-mode:` block (default-accuracy 100.0, log-file combat-mode.log),
no player data, no other plugin, no gameplay rules.
