# BUILD RECORD — IrisBody combat deposit (Dec 8, 2026)

Task: FO-DROP-1796794710857 (follow-on of FO-DROP-1796791020179)
Scope: deposit IrisBody combat changes to GitHub (wrv-plugins,
packages/irisbody-combat-20261208) via Homebase native git.
ExcelTestMode v6 source+jar were already deposited in this repo:
commits 4ff67f7 (v6 Combat Mode) and 0d17f40 (plugin.yml packaging
fix, final jar 34,547 B sha256 99cf7211878c91ac43e0839aba48ebc21a8445a1b860e462f34ba018663ab8c4),
branch record/exceltestmode-v6-20261208, pushed to origin.
This package completes the second half of the deposit.

Contents: full mod source (BodyCore, ControlServer, IrisBodyMod,
Json), fabric.mod.json, build.sh, the built IrisBody-0.1.0.jar,
README (mod Q&A), CHANGELOG (combat changes in detail),
SHA256SUMS, FILE-LIST.

Jar verification before deposit: jar opened locally; BodyCore.class
carries BodyCore$Combat, combatArmed / combatArmedAccuracy /
lastCombatMarker fields and combat_start / combat_status verbs —
the deposited jar is built from the deposited source.
No AI attribution in any file or commit message.
