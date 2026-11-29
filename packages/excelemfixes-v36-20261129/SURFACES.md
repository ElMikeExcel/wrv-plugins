# SURFACES - ExcelEMFixes v36 (abilities access)

Owed in the same pass as the install (parent /
surfaces lane owns these):

1. Website (winkreyesvalley): plugin table row
   ExcelEMFixes -> v36. What's New entry (see 3).
   If the website's plugin detail for
   bedrock-abilities describes the ability inputs,
   add: players can now turn each gesture input
   (sneak chord, sneak hold, Class Sigil) off or on
   for themselves in /abilities settings or on the
   /abilities form, the choices stick per player,
   and /abilities is open from the compass menu's
   EliteMobs page (Class Abilities door). Also worth
   one line wherever /abilities status is described:
   it now shows the player their own setup; the old
   admin-only denial for regular players is gone.
2. GitHub release (wrv-plugins): title
   "ExcelEMFixes v36" (D247 plain version; not a
   big-release star candidate - access fixes, no new
   feature name), detailed changelog leading with
   the permission fix (what was actually gated -
   only the status surface - and the new
   exceleitemobsabilitybedrockbridge.use node,
   default true), the per-player gesture toggles
   (three doors: /abilities settings, the form rows;
   persistence file; merge rule under the server
   master switches; the menu itself never
   toggleable), the compass door (entry + layout
   slot 10), the research-verification basis (v35
   source + live LuckPerms export + rig reproduction
   that REFUTED the broader gating claim before any
   fix was designed), tests disclosed (2,601 passed
   / 1 pre-existing intermittent SkillNudgeMath
   tie-break failure, proven against the pristine
   v35 tree; +46 net new checks), and the rig proof
   cited (de-opped player, every leg inside
   em_primis: status lines, swap engage + 3 logged
   casts, settings toggle + rejoin persistence,
   compass door end to end on the live menu data).
   Publication claim line required in the close-out
   record (G2: pr-exists check first; Homebase git
   lane default).
3. What's New BOTH surfaces (website section +
   in-game ExcelWhatsNew changelog), same words.
   Player-facing note, plain language, both
   platforms: /abilities now has a Class Abilities
   door in the compass menu under EliteMobs, and
   you can pick your own ability inputs - turn the
   sneak chord, sneak hold or Class Sigil off or on
   just for you in /abilities settings; your picks
   are saved. /abilities status now shows your own
   setup instead of a no-permission message.
4. Guide knowledge / intents: Guide development is
   hibernated - record NO CHANGE with the
   hibernation as the reason, unless the parent
   rules the abilities-access grammar in scope at
   the window.
5. Broadcaster / rotation tips: CHECK - a tip
   pointing players at the compass Class Abilities
   door or /abilities settings is a natural fit;
   add only if the tips surface takes new entries
   in the same pass without a separate window, else
   record the check as done with no change.
6. In-game menus (ExcelMenu + ExcelBedrockMenu):
   THIS PACKET carries the menu change itself (new
   entries/el_abilities.yml + layouts/
   elitemobs_menu.yml slot 10) - no separate menu
   surface is owed. ExcelBedrockMenu needs nothing:
   ExcelMenu renders the Bedrock form from the same
   registry (order-bedrock 90 = last button).

Records: the wrv-plugins records package for v36
(source + jar deposit per house pattern) rides with
the release leg. Upstream notes: NONE - the gated
status was our own module's design, not an EliteMobs
defect; nothing goes to MagmaGuy from this release
(the #249 follow-up is its own filed item,
P-MAGMAGUY-BEDROCK-ABILITIES-FOLLOWUP-20261129).

Screenshots (Mike's Nov 29 rule): the build lane's
rig is bot-driven (no client screenshots); the
settings-view rows and the compass door composition
are recorded as data in the build log's rig section.
In-game screenshots ride the post-install self-test
(standing rule: self-test after install is part of
the install) - the surfaces lane should attach the
settings view + the EliteMobs menu showing the
Class Abilities door to the close-out.
