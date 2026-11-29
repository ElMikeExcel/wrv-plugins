# SURFACES - ExcelEMFixes v35 (ability hotbar swap)

Owed in the same pass as the install (parent /
surfaces lane owns these):

1. Website (winkreyesvalley): plugin table row
   ExcelEMFixes -> v35. What's New entry (see 3).
   If the website's plugin detail for
   bedrock-abilities describes the ability inputs,
   add the hotbar swap: a per-player toggle
   (/abilities swap or the form's toggle row) that
   turns hotbar slots 1-3 into the player's class
   abilities while their real items are held safely
   server-side and restored on every exit.
2. GitHub release (wrv-plugins): title
   "ExcelEMFixes v35" (D247 plain version; big-
   release star only if Mike rules it at the
   window - the build lane did not judge it one),
   detailed changelog leading with the hotbar swap
   (the toggle and its two doors, the live
   EliteMobs read - root-class Mobility plus the
   current form's Signature/Utility, the
   write-ahead persisted vault and the restore
   paths, the leak-proof icon discipline, the
   precedence/arbiter rule across the input
   family, the Magic wand yield, the ExcelDowned
   downed-state seam), the research-verification
   basis (every EM-facing assumption re-checked
   against the 10.9.14/10.9.16 jars per Mike's
   Nov 28 standard; no cooldown display because
   EM's snapshots expose no cooldown field), the
   config block and defaults, tests disclosed
   (2,555 passed / 1 pre-existing intermittent
   SkillNudgeMath tie-break failure, proven against
   the pristine v34 tree; +230 new checks in six
   suites; bedrock suites A 71/0 + 24/0, B 71/0 +
   26/0 + 24/0), and the rig proof cited (phases
   A-E + parity + the 21/21 driven item-safety
   matrix). Publication claim line required in the
   close-out record (G2: pr-exists check first;
   Homebase git lane default).
3. What's New BOTH surfaces (website section +
   in-game ExcelWhatsNew changelog), same words.
   Player-facing note, plain language, aimed at
   both platforms: you can now turn on Hotbar Swap
   in /abilities - slots 1-3 show your class
   abilities and fire with attack/use clicks, and
   your real items are kept safe and come back
   exactly when you turn it off, die, log out or
   change class. It is off until you turn it on;
   /abilities works exactly as before either way.
4. Guide knowledge / intents: Guide development is
   hibernated - stage the swap grammar as a Guide
   knowledge addition only if the parent rules it
   in scope at the window; otherwise record NO
   CHANGE with the hibernation as the reason.
5. Broadcaster / rotation tips: CHECK - a tip
   pointing players at /abilities swap is a
   natural fit; add only if the tips surface takes
   new entries in the same pass without a separate
   window, else record the check as done with no
   change.
6. In-game menus (ExcelMenu + ExcelBedrockMenu):
   CHECK - no menu entry changes (no new command;
   /abilities gains the swap subcommand and the
   form gains its toggle row from the module
   itself, no menu config is involved).

Records: the wrv-plugins records package for v35
(source + jar deposit per house pattern) rides
with the release leg. Upstream notes: NONE with
the install - the swap is a Wink Reyes Valley
feature built on EliteMobs' public decisions, not
an EliteMobs defect report; nothing goes to
MagmaGuy from this release.
