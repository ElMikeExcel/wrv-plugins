# MIRROR-BOOT RECORD — dependency-declaration candidates (EMFixes v56 / BossTrial v12 / Protect v18)

- Lane: WRV worker, Board Supervisor run 1513
- Claim handle: drop-1796370492682.json, claimer board-supervisor, run 1513 — re-checked CLAIMED before starting (dispatch_claim.py check, 2026-12-04T08:10Z claim)
- Venue: MIRROR (C:\Users\MikeExcel\wrv-testserver\server, Paper paper-26.3-272.jar, port 25566, RCON 25511). Live server and panel NOT touched; the only java touched was the mirror's (live server PID 11828, D:\muse-servers\wrv, left running throughout).
- Procedure: ~/workspace/mirror-boot-procedure-20261126/MIRROR-BOOT-PROCEDURE.md (canonical local copy; the PC-side path named in the brief does not exist — same content). Scripts used on PC: depfix2-prep.ps1 / boot-mirror.ps1 (standing) / depfix2-restore.ps1, staged candidates in wrv-testserver\depfix2-stage.
- Full boot log: `mirror-boot-latest.log` in this folder (1,346 lines, copied from the mirror after shutdown).

## Snapshot used (refresh step)

**snapshot-12042026.0032** (D:\muse-servers\backups\snapshot-12042026.0032) — robocopy /MIR refresh, exit 3 (success band), originals verified in place post-refresh.

Snapshot-selection finding: the drop brief named snapshot-12062026.1136 as "last-used", and it is also newest by folder mtime — but its CONTENT is stale (ExcelBossTrial-0.5.10, ExcelEMFixes v52-era set in its siblings 12062026.0722/.0859, ExcelDetails-0.2.0, ExcelAutoSort-0.2.3). snapshot-12042026.0032 is the only snapshot matching all three G1 live premises exactly:

| Jar in snapshot-12042026.0032 | Size | Matches G1 live premise |
|---|---|---|
| ExcelEMFixes-v55.jar | 1,039,824 B | yes |
| ExcelBossTrial-0.5.11.jar | 511,925 B | yes |
| ExcelProtect-0.1.17.jar | 310,803 B | yes |

(It also carries the already-installed ExcelDetails-0.2.3 / ExcelAutoSort-0.2.4.) The 1206-named snapshots' name/mtime ordering does not reflect content recency — content won.

## Candidates placed (hashes verified on the mirror after copy)

| Candidate | Size | SHA-256 | Matches RECORD.md |
|---|---|---|---|
| ExcelEMFixes-v56.jar | 1,039,835 B | c36f73878b405ddbe6e330eb5ee9ca2a5fad9d5424dde2af5102fe8baa660807 | yes |
| ExcelBossTrial-v12.jar | 511,984 B | 0d4d6ff73d99f97476d4c60a6ffa00af9c2ab05aa362b828325f10e4ca4d605a | yes |
| ExcelProtect-v18.jar | 310,801 B | cde5b4e28f496116f07caf6f2cc79c05695f5d9f09e3f99a7441adabd7899bb1 | yes |

Hold-jars: ExcelRestartCountdown-1.2.0.jar held (.held) before boot, restored after. DungeonRig.jar is ABSENT from this snapshot — nothing to hold (prep and restore both confirm exists=False).

## Boot result — PASS for all three

Boot: WMI launch of start-testserver.cmd; `Done (44.257s)!` at 02:17:06 PC time; stopped via RCON `stop` at 02:17:47; mirror java processes after stop: 0.

| Check | ExcelEMFixes v56 | ExcelBossTrial v12 | ExcelProtect v18 |
|---|---|---|---|
| Loading line | `[ExcelEMFixes] Loading server plugin ExcelEMFixes vv56` (02:16:32) | `[ExcelBossTrial] Loading server plugin ExcelBossTrial vv12` (02:16:31) | `[ExcelProtect] Loading server plugin ExcelProtect vv18` (02:16:31) |
| Enabling line | `Enabling ExcelEMFixes vv56` (02:16:40) | `Enabling ExcelBossTrial vv12` (02:16:39) | `Enabling ExcelProtect vv18` (02:16:39) |
| Version/ready line | `ExcelEMFixes v56 ready — modules: [quest-destinations, …, expansions]` (32 modules, 02:16:43) | `ExcelBossTrial v12 awake: ENABLED (share gate 70% of max HP, presence 128 blocks, cooldown 6h 0m)` (02:16:39) | `[ExcelProtect] READY version=v18 dir=plugins\ExcelProtect gp=on vault=on mcmmo=on we=on retention-days=30` (02:16:39) |
| New-declaration evidence | sibling seams loaded with no dependency complaint (BossTrial/Downed/Summons all present + enabled) | floodgate/mcMMO/Vault declarations resolved, no complaint | **`[ExcelProtect] economy: Jobs payment feed hooked`** — the newly declared Jobs softdepend resolves and the seam hooks (02:16:39) |
| Disabling lines | 0 | 0 | 0 |

Whole-log counts (final log, 1,346 lines):
- **SEVERE: 0**
- **Dependency errors: 0** — `UnknownDependency` 0, `Could not load` 0, any "dependenc*" mention 0.
- WARN/ERROR lines present are pre-existing mirror-environment items, none naming the three candidates as subject: Essentials "unsupported server version" (standing), ExcelShops protection-only mode (mirror session-proof environment), Geyser failed to bind 0.0.0.0:20795 (snapshot carries the live Geyser port while the live server is up — mirror artifact), ExcelWhatsNew changelog long-line WARN (pre-existing content), ExcelEMFixes LEASH note "EliteMobs boss registry is empty" (normal at fresh boot).
- RCON `version <plugin>` readback was attempted for all three; the stock rcon-mirror.py crashed decoding the §-prefixed colour codes in the reply (the replies were received — auth + response OK). Version evidence therefore rests on the boot-log lines above, which are unambiguous.

## Restore verification — mirror byte-identical to the refreshed snapshot state

Restore script waited for mirror java exit (0 processes), removed the three candidates, copied the three originals back from snapshot-12042026.0032, un-held ExcelRestartCountdown:

| Jar | Mirror SHA-256 = Snapshot SHA-256 | Match |
|---|---|---|
| ExcelEMFixes-v55.jar | fcc0b9ca2c1feca48a50f5bf9414c01fa82073cb53387422d616ceb991f19b29 (= G1 live hash) | True |
| ExcelBossTrial-0.5.11.jar | 44da4b9cd122c90429b9810c9391fd66e875838b0e5dcfbce327440bda403f96 (= G1 live hash) | True |
| ExcelProtect-0.1.17.jar | d217c84b2d9141eb09afa47d95fd90ebc07ff2d2706a9556d516feb67d27cd65 (= G1 live hash) | True |
| ExcelRestartCountdown-1.2.0.jar | 50dfa7b89b6bad50ce368bda198314d6b3d429522c77c8f811e95124f04530cd | True |

- Candidates remaining in mirror plugins: **0**
- `.held` files remaining: **0**

## Verdict

Mirror-boot proof PASSES for ExcelEMFixes v56, ExcelBossTrial v12, and ExcelProtect v18: enable + version lines present for all three, SEVERE 0, dependency errors 0. The three PENDING packets' pre-install proof gate is satisfied. No installs performed, nothing live touched.

Follow-ons: none owed by this lane — the post-install records/surfaces close-out is already filed as drop-1796370492683.json by the run-1512 lane, and install itself is the failsafe's on the Supervisor's filing. No D228 drop written.
