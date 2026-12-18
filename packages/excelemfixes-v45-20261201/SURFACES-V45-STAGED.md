# GEAR SETS v45 - SURFACES (STAGED ONLY - DO NOT PUBLISH)

Wink Reyes Valley - Staged Dec 1, 2026 - Filing lane,
Supervisor run 1304 addendum. Nothing here is published,
placed, pushed, or sent. Publish in one pass AFTER v45 is
INSTALLED (marker INSTALLED-V45.txt exists), per the
same-pass surfaces rule.

## 1. README (staged)

~/workspace/gear-sets-build-20261201/
README-gear-sets-v45-STAGED.md - the published v42 gear
sets README Q&A plus a v45 addendum: milestone grants
(spacing = total quests / pieces; Primis 8/16/24/31),
the login backfill sweep, exactly-once, and the no-loss
rule for players who already finished a line. Ships with
the v45 records package (wrv-plugins draft PR, never
merged).

## 2. What's New - website draft (staged)

Title: Gear set pieces now arrive as you go

Body:
Finished part of a quest line? Your set pieces now
arrive along the way.

Pieces are spread evenly across the line - finish a
quarter of the quests, earn the first piece.

Each piece waits for you in /bossrewards.

Already finished a line? Log in and your pieces are
backfilled - you keep everything you already earned.

## 3. What's New - in-game changelog draft (staged)

Entry id (proposed): 2026-12-01-gear-sets-milestones
Title: Gear sets: pieces at milestones
Body: Quest-line set pieces are now earned progressively:
one piece at each milestone across the line (a 31-quest
line pays at quests 8, 16, 24 and 31), claimed in
/bossrewards. Players who already finished a line are
backfilled on login and keep everything they earned.
File as a separate TEXT (LIVE-EDIT EXEMPTION) MANIFEST
entry at publish time; verify from the live
ExcelWhatsNew changelog file after placement.

## 4. Guide knowledge draft (staged)

Add to the gear sets knowledge (SURFACES-STAGED.md S1a):

> **Earning set pieces (milestones)**
>
> Set pieces are earned one at a time while you play a
> quest line, not all at the end. The milestones are
> spread evenly: the line's quest count divided by the
> number of pieces. In Primis that is quests 8, 16, 24
> and 31 of 31. When you pass a milestone, one piece you
> do not already own is put in your /bossrewards chest.
>
> If you finished a line before this change, logging in
> backfills every piece you passed a milestone for - a
> finished line means all of its pieces. You never lose
> pieces you already received, and a piece is never
> granted twice.

Intent phrasings to add:
- "How do I earn gear set pieces?" / "When do I get my
  next set piece?"
- "What is a milestone?" (gear sets)
- "I finished the quest line - where are my pieces?"
- "Why did a set piece appear in my boss rewards?"

## 5. Rotation tips check

Verdict: NO new tip. The v42 gear-sets tip already in
rotation teaches the 4-of-4 rule; milestone earning is
explained at the moment it happens (the piece lands in
/bossrewards with the grant notification). Re-check at
publish; if a tip is added it is one line only.

## 6. Menus check (ExcelMenu + ExcelBedrockMenu)

Verdict: NO menu change, same as v42. v45 adds no player
command and no per-player setting (the only command,
/gearsets sweep, is the module's existing operator /
player reconcile command from the grant service). Java
and Bedrock stay in parity by both staying unchanged.

## 7. Records package (staged, not published)

Staged in ~/workspace/gear-sets-build-20261201/:
V45-BUILD-RECORD-20261201.md, V45-FILING-20261201.md,
packet-v45/ (jar + INSTALL-PACKET.md + RECEIPTS.md +
config candidate + live-pull receipts), this file, and
README-gear-sets-v45-STAGED.md. Publication is a
follow-on (D228 drop written by the filing lane):
wrv-plugins record PR via Homebase native git ONLY,
after the pr-exists.sh duplicate guard; Drive deposit
of the v45 jar + source per the standing records rule.
This lane published nothing.

## 8. Player closure owed AFTER install (not this lane)

Marvin (the gear-set idea's author) gets the follow-up
once the milestone rework is INSTALLED and self-tested:
pieces now arrive at milestones through the line, the
completion lump grant is the catch-up only, and players
who finished a line are backfilled on login. Filed as a
D228 follow-on by the filing lane. Nothing was sent.
