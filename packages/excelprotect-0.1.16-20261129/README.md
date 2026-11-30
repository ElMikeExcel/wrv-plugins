# ExcelProtect 0.1.16 — the /deathrecord label fix

The basic questions, in plain language.

**What is this?**
A small fix for a name clash. Two plugins both answered to the command
/deathrecord. ExcelProtect had an old, simple lookup under that name,
and ExcelDeathRecord (the plugin that actually restores items from a
death) could only be reached in game by typing the long form
/exceldeathrecord:deathrecord. ExcelProtect's old command is now
retired, so /deathrecord means ExcelDeathRecord, the way everyone
expects.

**What changed for players?**
Almost nothing, and what changes gets better. Typing
/deathrecord restore <player> in game now reaches the real restore
instead of a lookup that treated the word "restore" as a player name.
Players never had a reason to use Protect's old lookup (it was staff
only, behind the op permission).

**I used Protect's old /deathrecord <player> lookup. Where did it go?**
It counted that player's death snapshots and destroyed items in
Protect's own records and pointed you at the export command for
detail. The same job, with more detail, is still there:
**/excelprotect deaths <player>** lists the snapshots with times and
death messages and can restore from them, and
**/excelprotect export stream=deaths player=<player>** gives the full
detail. Nothing was lost.

**What happens to my stuff?**
Nothing. No records, snapshots, or saved items change. This is only
about which plugin answers a typed command.

**How do I turn it off?**
There is nothing to turn off. If the owner ever wanted Protect's old
lookup back, that would be a new build, not a setting — and it would
bring the clash back, so it is not offered as an option.

**What stays unchanged?**
Everything else in ExcelProtect: /excelprotect (all of its subcommands,
including deaths, restores, rollback, and import), /lostfound, all
recording, and all data files. ExcelDeathRecord itself does not change
at all in this release — it just gets its own command name back.
