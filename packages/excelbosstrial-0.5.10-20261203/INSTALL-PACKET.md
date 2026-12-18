# INSTALL PACKET — ExcelBossTrial 0.5.10 (rewards chest rename: /rewardschest)

- **P3 lint (this packet file):** bytes 2,540 / max line 560 / non-ASCII lines 5.
- **Item:** P-FARMABLE-SETS-BUILD-20261203 (the rename leg; Mike's Decision 6, Dec 3, 2026).
- **Build record:** ~/workspace/farmable-sets-build-20261203/BUILD-RECORD.md.
- **Candidate jar (in this folder):** ExcelBossTrial-0.5.10.jar — 502,767 bytes — sha256 98485b39338345fa11a27c6c61b8b51a72abb8b93a5780a8bc41e6dae9875a12 (deterministic: two builds byte-identical; full house test suite green).
- **Build stamp:** EXC-BOSSTRIAL-0.5.10-WRV-20261203-01-rn510 (minted fresh for this build, carried in BuildInfo.java, excel-build.txt and plugin.yml).
- **Live-premise receipts:** RECEIPTS.md beside this file (same-day pull, Dec 3, 2026).

## What 0.5.10 does

One change: the rewards chest command's primary name becomes /rewardschest, with /bossrewards kept as a quiet alias (plugin.yml command entry renamed, aliases: [bossrewards]; the executor registration follows the new name). Every player-facing string in the plugin (17 in sources plus config.yml) now says /rewardschest. No behaviour changes: same chest, same claims file, same team rewards. The companion ExcelEMFixes v50 packet carries the matching text updates on its side; the two packets are independent and may install in either order in the same window.

## Install steps (failsafe lane)

1. Standard window backup first.
2. **Remove or rename the live jar file named plugins/ExcelBossTrial-0.4.1.jar** (its contents are 0.5.9 — see RECEIPTS.md; keep it as the rollback backup per standing naming, e.g. ExcelBossTrial-0.4.1.jar.bak-20261203-pre0510). This step is REQUIRED: leaving both jars in place makes Paper log an ambiguous-plugin ERROR and pick one (mirror-verified Dec 3, 2026).
3. Place the candidate ExcelBossTrial-0.5.10.jar into plugins/.
4. No config placement: 0.5.10 reads the live 0.5.9 config as-is (the candidate's bundled config only refreshes the one help line; the live config's values govern).
5. Boot and verify from the log: "Enabling ExcelBossTrial v0.5.10", no ambiguous-plugin ERROR, SEVERE count 0. In game, /rewardschest opens the chest and /bossrewards still answers (alias) — the in-game half is proven by the post-install self-test follow-on, not the install lane.
6. Beacon-sync section: NOT APPLICABLE — no pack state or beacon data involved.

## Rollback

Remove ExcelBossTrial-0.5.10.jar, restore the backed-up 0.4.1-named jar, restart.
