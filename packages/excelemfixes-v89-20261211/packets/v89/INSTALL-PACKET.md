## PENDING-HELD — ExcelEMFixes v89 (Rewards Inbox async hand-off fix) — Dec 11, 2026

**Candidate:** ExcelEMFixes v89

# INSTALL PACKET — ExcelEMFixes v89 (Rewards Inbox async hand-off fix)

Filed Dec 11, 2026 by fleet worker FO-DROP-1796971732605 (attempt 3).
NOT installed by the filer.

## GATE — DO NOT INSTALL UNTIL THE V89 MIRROR RETEST PASSES

This packet is PENDING-HELD. It may only be installed after the v89
mirror retest of the failed BUG-V88-ASYNC-HANDOFF legs passes on a
real Bedrock client, on BOTH form hosts (TapDetails + shared
Floodgate/Cumulus):
- opens-source Select (list entry -> source screen opens, no
  IllegalStateException)
- view-toggle-to-chest Select (list -> chest view opens)
- claim-all-with-screen (Claim everything -> confirm -> hand-off
  completes)
- plus the REVIEW.md residual: Close-from-list-form and a
  chest->list->Close sequence.
Retest rows in flight at filing: FO-DROP-1796971732603,
FO-DROP-1796972365959-A (session legs). The window lane requires a
retest PASS evidence file naming jar SHA-256 02173417561df42ddd…
before touching this packet. On that pass, this packet SUPERSEDES
the PENDING-HELD v88 packet
(~/workspace/wrv-install-queue/packets/2026-12-10-excelemfixes-v88-rewards-inbox-viewchoice/)
— mark the v88 MANIFEST entry SUPERSEDED at that point; never
install the v88 jar.

## Why

v88 added the per-player Rewards Inbox view choice (View button:
chest view / list view, choice persisted per player; TapDetails
first-tap-details / Select-to-claim in list view). Its mirror test
FAILED: both Bedrock form hosts deliver callbacks off the Bukkit
main thread, and v88's list hand-offs (handleListSelect,
handleAction, handOff) opened/closed inventories inline, throwing
IllegalStateException ("InventoryOpenEvent/InventoryCloseEvent
may only be triggered synchronously"). v89 is v88 plus exactly one
fix: those three entry points re-dispatch onto the Bukkit main
thread when called off-thread (onMainThread helper). Java clicks
and commands already run on the main thread and are unchanged.
Everything else — including all v86 protected delivery paths — is
byte-identical to v88 (verified by full tree diff in REVIEW.md).

## Source of record

Reviewed tree: ~/workspace/rewards-inbox-v89-20261211/claude-v89-tree/
Build evidence: ~/workspace/rewards-inbox-v89-20261211/EVIDENCE-MINIMAL-NX.md
Independent review: ~/workspace/rewards-inbox-v89-20261211/REVIEW.md
— verdict PASS (desk review; explicitly does NOT clear install —
the mirror retest above is the install gate).

- ExcelEMFixes-v89.jar — SHA-256
  02173417561df42ddd072cc6d5672a4e32b8655ceb833fe87792687b20d9af6e
  (1,542,426 bytes; copy in this packet folder, hash verified at
  filing time; canonical VM build, deterministic — independent
  rebuild byte-identical per REVIEW.md)
- Verification (per EVIDENCE-MINIMAL-NX.md + REVIEW.md re-run):
  RewardsInboxHarness 83/83 PASS, RewardsInboxWiringTest 40/40
  PASS (incl. the 4 new v89 re-dispatch checks + v86 protected
  delivery paths byte-identical: ExcelDropsModule/StateStore/
  Delivery, gearsets ClaimRouter/ClaimVerification/
  GearSetGrantService/VaultService/FarmableGrantService).
  Full run-tests.sh: 2703 pass / 9 fail — all 9 pre-existing
  harness artifacts (8x deploy/*.yml cwd + 1 stale v79 plugin.yml
  expectation, identical on v88).

## What changes at install

- Jar swap: live ExcelEMFixes v87 jar -> v89 jar in this packet
  folder (v88 was never installed; the swap is v87 -> v89).
  Predecessor held aside as .bak.
- CONFIG PLACEMENT (keys only — NO wholesale replacement): in
  live plugins/ExcelEMFixes/config.yml, under the existing
  `modules.rewards-inbox` section, add `view-toggle: true` if
  absent (carried from the v88 packet — the only new key vs v87;
  v89's config.yml is byte-identical to v88's). Leave every other
  line untouched.
- NO ExcelMenu change: the rewards_inbox.yml drop-in installed
  with v87 is byte-identical to the v89 tree's copy (verified at
  filing time, v88<->v89 cmp SAME). Do not re-place it.
- NO TapDetails change: v89 only soft-depends on it, same as v88.

## Install notes for the window

- Standard gated jar swap: window backup first (cap-at-6),
  emptiness 0/10 twice + immediately before the swap, pull-back
  hash EXACT vs this packet's jar SHA-256 above.
- Boot-verify (hard): boot Done line, SEVERE 0 attributable,
  "Enabling ExcelEMFixes v89", /rewards command registered,
  rewards-inbox module present, PlaceholderAPI expansion
  excelrewards registered, guild state unchanged.
- Self-test after install (our code — live player-style proof
  with screenshots, filed as its own follow-on): /rewards opens
  on Java and Bedrock in both views, View toggle switches and
  persists, the three fixed Bedrock list hand-offs work live,
  staged rewards show and claim, login line fires, ExcelMenu
  shows the waiting count.
- Rollback: restore the held-aside v87 jar + remove the added
  `view-toggle` config key, restart.
- Surfaces after install (filed as follow-ons, NOT in this
  packet): Guide knowledge + What's New copy (website AND
  in-game ExcelWhatsNew) covering the view choice + async fix.
  README already ships in the reviewed tree (v89 Q&A note).
- Marker on install:
  ~/workspace/wrv-install-queue/packets/2026-12-11-excelemfixes-v89-rewards-inbox-asyncfix/INSTALLED.txt
