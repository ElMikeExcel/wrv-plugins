# GEAR SETS v46 - SURFACES (STAGED ONLY - DO NOT PUBLISH)

Wink Reyes Valley - Staged Dec 1, 2026, ~5:45 PM CT -
board-supervisor surfaces/records worker lane (workflow
v46-gearsets-surfaces-records). Nothing here is published,
placed, pushed, or sent.

PUBLISH GATE: publish in one pass ONLY AFTER BOTH hold,
verified from primary evidence:
  (a) ExcelEMFixes v46 is INSTALLED via the failsafe -
      marker INSTALLED-V46.txt exists in
      ~/workspace/gear-sets-build-20261201/; AND
  (b) its post-install EM-world self-test has PASSED -
      a SELFTEST-V46 record exists in the same folder.
At staging time NEITHER holds (see
SURFACES-V46-STAGING-RESULT.md). The in-game
ExcelWhatsNew changelog leg is NOT part of this file's
publish pass: it is already filed separately as a
PENDING (TEXT) entry in
~/workspace/wrv-install-queue/MANIFEST.md (Dec 1, 2026)
and is placed by the failsafe under the TEXT exemption
once the same gate holds. Do not place any in-game text
from this lane.

RELATION TO OTHER STAGING: the v46 carrier build lane
staged its own draft at packet-v46/surfaces/
SURFACES-V46-STAGED.md (follow-on drop-1796167822198).
This file is the surfaces/records lane's staging and
supersedes that draft for the desk legs below; where the
two agree, the wording is carried over. Where they
differ, this file governs.

## 0. Auto-register wording - PENDING VERIFICATION

Every auto-register player-facing sentence in sections
1, 2 and 4 below is marked [PENDING-V46-RECORD]: it is
drafted from the carrier build's design record
(STATE-CHECK.md section 1: every set ships ENABLED;
whether a set is ACTIVE is decided at runtime from pack
live state - ExcelExpansions released state OR the
pack's EliteMobs descriptor isEnabled: true; milestone
spacing from the pack's LOADED quest-line quest count;
Mike, Dec 1, 2026, 1:07 PM CT) and from the carrier
lane's staged draft. It must be re-verified line by
line against the COMPLETED v46 build record and the
installed jar's actual behaviour at publish time, and
rewritten wherever the finished build differs. Do not
publish auto-register mechanics the finished build does
not have. The sweep-reply line (section 1) is NOT
pending: it is the folded fix's drafted What's New line
and is final in substance.

## 1. What's New - WEBSITE entry (staged)

Entry id (proposed, following the v45 cl- pattern):
cl-gear-sets-auto-register
Title: Gear sets now wake up with their expansions
(ExcelEMFixes v46)

Body:
Gear sets are ready the moment their expansion is.
[PENDING-V46-RECORD]

When a new expansion releases, its quest-line set bonus
starts working on its own - no waiting for a follow-up
update. [PENDING-V46-RECORD]

Trickster's, the Yggdrasil set, is already in place: it
switches on by itself when Yggdrasil opens.
[PENDING-V46-RECORD]

Also fixed: Gear Sets: the /gearsets sweep reply now
reports pieces that are still being verified
accurately, instead of leaving them out of the count.

(The last paragraph carries the sweep-reply line drafted
in V46-FOLDIN-RECORD-20261201.md verbatim in substance:
"Gear Sets: the /gearsets sweep reply now reports pieces
that are still being verified accurately, instead of
leaving them out of the count.")

## 2. Guide knowledge + intents (staged)

NOTE: Guide knowledge/intents placement is TEXT work.
At publish time, build candidates from the live Guide
files and FILE them as a MANIFEST TEXT (LIVE-EDIT
EXEMPTION) entry for the failsafe, exactly as the v45
pass did (V45-SURFACES-PUBLISH-20261201.md section 5) -
this lane does not place Guide text by hand.

Add to the gear sets knowledge (extends the v42 chunk
and the v45 milestone section):

> **When does a set start working?**
> [PENDING-V46-RECORD]
>
> A set's bonus works while its expansion pack is live.
> Sets switch on by themselves when their pack
> releases - there is nothing to enable and no command.
> Today the Primis, Story Mode, Oasis (all five sets)
> and Goblin Kingdom sets are live. Trickster's belongs
> to Yggdrasil, which is not released yet, so its bonus
> starts when Yggdrasil opens.

Also add (final wording - the folded sweep-reply fix,
not pending):

> **What does the /gearsets sweep count mean?**
>
> The sweep reply counts every piece routed to your
> /bossrewards, including pieces whose claim is still
> being verified. A piece that is still being verified
> lands with a "You earned" message once the check
> finishes - the count you see is the real count.

Intent phrasings to add:
- "When does the Trickster's set work?"
- "Why doesn't my set bonus work yet?"
- "Do gear sets turn on automatically?"
- "What does the gearsets sweep count mean?" / "Why
  does the sweep say a piece is being verified?"

## 3. Website plugin-row update (staged)

winkreyesvalley site, ai-knowledge.json all-plugins
chunk + index plugin listing (same edit shape as the
v45 pass, PR #368):
- ExcelEMFixes row: version v45 -> v46.
- Row note addition [PENDING-V46-RECORD]: "Gear sets:
  quest-line sets now activate automatically when their
  expansion pack goes live (auto-register); milestone
  grants unchanged. Folded fix: /gearsets sweep reply
  counts pieces still being verified."
Publish route at gate time: Homebase native git via
bridge router, duplicate check first (pr-exists guard),
one PR, merged only after read-back - same as v42
(#366) and v45 (#368).

## 4. README-gear-sets update draft (staged)

Full draft staged separately, following the v45
precedent file shape:
~/workspace/gear-sets-build-20261201/
README-gear-sets-v46-STAGED.md
= the published v42 README Q&A + the v45 milestone
addendum + a NEW v46 addendum (auto-register
[PENDING-V46-RECORD] + the sweep-reply count fix).
Ships inside the v46 records package (section 5) as
README-gear-sets.md, as the v45 addendum did.

## 5. Records package manifest (staged - deposit at gate)

Deposit as an OPEN DRAFT PR in wrv-plugins (never
merged, never marked ready), branch
record/excelemfixes-v46-20261201, package dir
packages/excelemfixes-v46-20261201/, following the v45
records package shape (PR #341, 353 files). File list:

- ExcelEMFixes-v46.jar - the INSTALLED jar; hash must
  match the failsafe-placed jar recorded in
  INSTALLED-V46.txt (candidate at staging time:
  packet-v46/ExcelEMFixes-v46.jar, 910,100 B /
  SHA-256 f100726a19bc5996f7bb7cd859bba393e940e758c5
  faf579cfcfa48769c92462 - RE-VERIFY at deposit; if the
  installed jar differs, deposit the installed one).
- src/ - the full v46 source tree from
  emfixes-v46-gearsets-autoregister/src/ (incl.
  gearsets/PackBinding.java, PackBindings.java,
  PackState.java, grant/SweepOutcome.java, and
  tests/GearSetAutoRegisterTest.java).
- README.md - the v46 tree README.
- build.sh, run-tests.sh - the v46 tree scripts.
- deploy/ + deploy-config-v29.yml + the v46 config
  candidate (packet-v46/config-v46-candidate.yml) as
  placed by the install.
- The v46 carrier build record (owed by the build
  lane; does not exist at staging time - deposit
  blocker if still missing at gate time).
- V46-FOLDIN-RECORD-20261201.md - the folded
  sweep-reply fix record.
- SWEEP-REPLY-FIX-SPEC-20261201.md - the fix spec.
- STATE-CHECK.md - the Dec 1, 2026 state check.
- packet-v46/ install packet + receipts + live-pull
  receipts (INSTALL-PACKET.md / RECEIPTS.md are owed
  by the filing lane; the packet dir at staging time
  holds only the jar, the config candidate, live-pull/
  and surfaces/).
- INSTALLED-V46.txt - the failsafe install marker
  (exists only after the gate's first half holds).
- SELFTEST-V46 record - the post-install EM-world
  self-test PASS record (gate's second half).
- SURFACES-V46-STAGED.md - this file.
- SURFACES-V46-STAGING-RESULT.md - the staging result
  record.
- README-gear-sets.md - = README-gear-sets-v46-STAGED.md
  byte-identical at deposit.
- run-tests-v46.log - the carrier suite log.

Deposit route at gate time: Homebase native git ONLY,
after the pr-exists.sh duplicate guard; Drive deposit
of the v46 jar + source per the standing records rule.
This lane deposits nothing now.

## 6. Rotation tips check

Verdict: NO new tip (carried from the carrier lane's
staging, re-check at publish). The v42 gear-sets tip
already in rotation teaches the 4-of-4 rule;
auto-activation needs no player action and is announced
in What's New; the sweep count is explained at the
moment it happens.

## 7. Menus check (ExcelMenu + ExcelBedrockMenu)

Verdict: NO menu change (carried from the carrier
lane's staging, re-check at publish). v46 adds no
player command and no per-player setting; the
/gearsets status output's pack-state lines are
console/op only. Java and Bedrock stay in parity by
both staying unchanged.

## 8. Publish checklist (run in one pass, in this order)

1. Verify the gate from primary evidence:
   INSTALLED-V46.txt present + SELFTEST-V46 PASS
   record present; placed jar hash = candidate hash.
2. Re-verify every [PENDING-V46-RECORD] line against
   the completed v46 build record; rewrite or drop
   any line the finished build does not support.
3. What's New website entry (section 1) + plugin row
   (section 3): one winkreyesvalley PR via Homebase
   git, duplicate check first; verify the Pages deploy
   after merge.
4. Guide knowledge + intents (section 2): build
   candidates from live files, FILE as a MANIFEST
   TEXT entry for the failsafe; do not hand-place.
5. In-game What's New: confirm the already-filed
   PENDING (TEXT) v46 entry in the MANIFEST is placed
   by the failsafe after install; verify the entry
   from the live ExcelWhatsNew changelog file. (Not
   this lane's placement.)
6. Records package (section 5): deposit as OPEN
   DRAFT PR in wrv-plugins; read back OPEN + isDraft
   before reporting.
7. README-gear-sets.md ships inside the records
   package (step 6).
8. Record the publish in a SURFACES-V46 publish
   result file in this folder, per-surface verdicts,
   PR numbers/links included.

Hard limits observed by the staging lane: no installs,
no panel/server actions, no in-game text placement, no
messages/posts/emails in Mike's name, no purchases,
nothing published.
