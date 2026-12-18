# ExcelEMFixes Gear Sets — `/gearsets sweep` Reply Under-Report: Triage + Fix Spec

- **Date:** Dec 1, 2026 (~2:10 PM CT) · **Lane:** Board Supervisor run 1305 desk worker (follow-on drop-1796155517114)
- **Item:** P-GEAR-SETS-MILESTONE-GRANTS-REWORK-20261201 (follow-on)
- **Scope:** TRIAGE / SPEC ONLY. No source, config, or build file was edited by this lane.
- **Source tree examined (v45, read-only):** `~/workspace/gear-sets-build-20261201/emfixes-v45-gearsets-milestone/src/`
- **Symptom evidence:** `~/workspace/gear-sets-build-20261201/SELFTEST-V45-20261201.md` (Leg 2) + `~/workspace/gear-sets-build-20261201/v45st-evidence/v45st-sweep-out.txt` + `~/workspace/gear-sets-build-20261201/v45st-evidence/v45st-ledger-leg2.txt`

## 1. Symptom, quantified

In the v45 self-test leg 2 (Dec 1, 2026, 13:53:53 CT), `gearsets sweep MikeExcel` produced:

```
RESP> Gear Sets sweep for MikeExcel: 0 piece(s) routed to /bossrewards.
```

…while the same sweep actually ledgered **2 pieces** seconds/milliseconds later:

| Piece | Slot | Ledger time (CT) | Source | How it ledgered |
|---|---|---|---|---|
| chestplate (`primis_pontis_mille_reward_chest.yml`) | 1 | 13:53:53.233488-06:00 | `manual-sweep` | Deferred verify poll — "appeared after 1 poll(s)" |
| leggings (`primis_pontis_mille_reward_leggings.yml`) | 2 | 13:53:53.241579700-06:00 | `manual-sweep` | Chained re-sweep fired by the deferred verifier (see §2.4) |

Reply count **0** vs actual routed count **2** — under-report of 2. The ledger, the BossTrial claims (`console-grant:20261201-135353-2` and `-3`), and `/gearsets status` (= 3 total) were all correct. Only the synchronous reply (and, in part, the player notification — §2.5) is wrong. Cosmetic/reporting defect only; no grant, exactly-once, or ledger defect.

## 2. Exact code path (v45 tree)

All line numbers are the v45 tree as read Dec 1, 2026. Both files below are **byte-identical in the v46 auto-register tree** (`emfixes-v46-gearsets-autoregister/src/…`, verified by `diff` — exit 0, no differences for either file), so every line number in this spec applies verbatim to the tree the fix must land in (§5).

### 2.1 The reply — computed and sent synchronously, before any deferred work can land

**File:** `src/src/excelemfixes/gearsets/GearSetsModule.java`
**Method:** `GearSetsModule.onCommand(...)`, sweep branch, **lines 231–238** (reply at 236–237):

```java
int routed = grantService.sweepPlayer(target, "manual-sweep");
sender.sendMessage("Gear Sets sweep for " + target.getName() + ": " + routed + " piece(s) routed to /bossrewards.");
```

The reply is composed from the `int` returned by the synchronous call, in the same tick. There is no callback, no stored sender, and no second message — anything that ledgers after `sweepPlayer` returns is structurally invisible to this reply.

### 2.2 The count — sums only synchronous, immediately-verified routes

**File:** `src/src/excelemfixes/gearsets/grant/GearSetGrantService.java`
**Method:** `sweepPlayer(Player, String)`, **lines 218–226**:

```java
public int sweepPlayer(Player player, String source) {
    if (player != null) reconcilePlayer(player.getUniqueId(), player.getName());
    int routed = 0;
    for (GearSetGrantDef line : lines) {
        if (!line.grantEnabled() || !line.sweepEligible()) continue;
        routed += grantLineIfComplete(player, line, source);
    }
    return routed;
}
```

**Method:** `grantLineIfComplete(Player, GearSetGrantDef, String)`, **lines 236–333**. The counter increments at exactly one place, **lines 319–320**, after the *immediate* read-back verifies landing:

```java
ledgerPiece(player.getUniqueId(), player.getName(), line.setId(), slot, itemFile, source);
routed++;
```

### 2.3 The fork — where a dispatched piece leaves the count

Same method, **lines 284–301**. When the immediate read-back misses (cold/lagging BossTrial claims persist) and the verify window is open, the piece is handed to the deferred verifier and the loop **breaks without incrementing `routed`**:

```java
ok = ClaimVerification.landed(claimsBefore, readClaimsFile(), player.getUniqueId());
if (!ok && verifyPollMs > 0 && verifyTask != null) {
    int maxPolls = ClaimVerification.maxPolls(verifyPollMs, VERIFY_TASK_TICKS * 50L);
    pending.add(new PendingGrant(player.getUniqueId(), player.getName(),
            line.setId(), slot, itemFile, source,
            new ClaimVerification.PollTracker(claimsBeforeCount, maxPolls)));
    ctx.logger().info("GEAR-SETS grant verify pending player=" + …);
    break;   // <-- routed NOT incremented; rest of the line also waits behind this piece
}
```

Two consequences, both by design of the exactly-once fix and both invisible to the count:

1. The pending piece itself contributes **0** to the returned count even though it was dispatched.
2. The `break` (plus the `hasPending(...)` guard at line 264) defers **every later piece of that line** behind it — so one lagging piece zeroes the whole line's reply count, not just its own.

### 2.4 Where deferred pieces actually ledger

Same file, **method `processPendingGrants()`, lines 368–402** — the scheduler task started in the constructor (lines 181–187, `runTaskTimer`, `VERIFY_TASK_TICKS = 5` ticks ≈ 250 ms, window `grant.verify-poll-ms` default 4000 ms = 16 polls). On `PollState.LANDED` it ledgers at **line 383**:

```java
ledgerPiece(p.uuid, p.playerName, p.setId, p.slot, p.itemFile, p.source);
```

`processPendingGrants` returns `void`; the original command sender no longer exists in this context, so nothing can correct the reply. This is where leg-2 piece 1 ledgered ("appeared after 1 poll(s) … ledgering", 13:53:53 CT).

Then, **lines 396–400**, the verifier chains a follow-up sweep for each landed piece — and **discards its return value**:

```java
for (PendingGrant p : landedNow) {
    Player online = Bukkit.getPlayer(p.uuid);
    if (online != null && online.isOnline()) {
        sweepPlayer(online, p.source);   // <-- return value discarded
    }
}
```

This chained sweep is what dispatched leg-2 piece 2, which landed on its immediate read-back (no "verify pending" line for piece 2 in the log) and ledgered synchronously inside the chained call at 13:53:53.241 — its `routed = 1` was computed and thrown away.

### 2.5 Secondary under-report (same defect family, same fix pass)

The player-facing "You earned N piece(s)" notification lives inside `grantLineIfComplete`, **lines 322–331**, gated on the same synchronous `routed > 0`. A purely deferred piece therefore earns the player **no** "Gear Set Earned" chat/title from `processPendingGrants` (which never notifies), and when the chained sweep routes a later piece it announces only that later piece's count. In leg 2 the player-visible total for the sweep was likewise understated. Any fix that only rewords the console reply leaves this gap; §3 includes the one-block companion fix.

### 2.6 Complete caller inventory (blast radius)

`grep` over the whole v45 tree — the only gear-sets callers of the two methods:

| Caller | Location | Uses return? |
|---|---|---|
| `/gearsets sweep` reply | `GearSetsModule.java:236` | **Yes — the defect site** |
| Join sweep | `GearSetsModule.java:187` | No (discarded) |
| Quest-completion check | `GearSetGrantService.java:205` (`onQuestFileCompleted`) | No (discards `grantLineIfComplete` result) |
| Deferred-verifier chained sweep | `GearSetGrantService.java:399` | No (discarded — §2.4) |

No other module calls either method (same-named `sweepPlayer` methods in `bedrockabilities/SwapManager.java` and `foodstack/FoodStackNormalizeModule.java` are unrelated private methods).

## 3. The fix — smallest change that makes the reply truthful

**Recommended shape: count-and-say-both (routes verified + routes initiated/pending), not an async reply.**
Do NOT make the command wait for or call back after the verify window: holding a `CommandSender` across up to 4 s × N chained lines, RCON-sender lifetime, and recursive chained sweeps make an async final-count reply a disproportionate change for a cosmetic defect, and a blocked reply would reintroduce exactly the main-thread waiting the PollTracker design exists to avoid. The reply must instead *say what it knows at reply time*: pieces verified-landed now, plus pieces dispatched and awaiting claim verification.

### 3.1 New pure type — `SweepOutcome` (testable, no Bukkit)

New file: `src/src/excelemfixes/gearsets/grant/SweepOutcome.java`

```java
package excelemfixes.gearsets.grant;

/** Outcome of one sweep / grant-line check: pieces verified as
 *  landed synchronously, plus pieces dispatched whose claim
 *  verification is deferred to the poll task (they ledger - or
 *  fail, retryable - inside grant.verify-poll-ms). The /gearsets
 *  sweep reply reports BOTH numbers; reporting only the first
 *  understated deferred-verified routes as 0 (v45 self-test
 *  leg 2, Dec 1, 2026: reply 0, ledger +2 in the same sweep). */
public record SweepOutcome(int routed, int pendingInitiated) {
    public static final SweepOutcome ZERO = new SweepOutcome(0, 0);
    public SweepOutcome plus(SweepOutcome other) {
        return new SweepOutcome(routed + other.routed, pendingInitiated + other.pendingInitiated);
    }
    /** The /gearsets sweep reply line. With nothing pending this
     *  is byte-identical to the pre-fix wording. */
    public String replyText(String playerName) {
        String base = "Gear Sets sweep for " + playerName + ": " + routed + " piece(s) routed to /bossrewards.";
        if (pendingInitiated <= 0) return base;
        return base + " " + pendingInitiated + " piece(s) dispatched, claim verification pending"
                + " - each ledgers as routed when the verify poll sees its claim (log: 'GEAR-SETS grant verify'),"
                + " or fails retryable on the next sweep.";
    }
}
```

Keeping the wording in the pure type is deliberate: `GearSetGrantService` and `GearSetsModule` are Bukkit-bound and are **not** compiled by `run-tests.sh` (see §4), so any wording/count logic left inside them is untestable in the existing harness.

### 3.2 `GearSetGrantService` — thread the pending count through (same file, 3 touch points)

1. **`grantLineIfComplete` (line 236):** change the return type `int` → `SweepOutcome`.
   - Line 257: `int routed = 0;` → `int routed = 0; int pendingInitiated = 0;`
   - Lines 292–300 (the pending branch): set `pendingInitiated = 1;` immediately before the `break;` at line 300. (At most 1 per line per call is an invariant of the design: the branch breaks, and `hasPending` at line 264 blocks any second dispatch for that line.)
   - Lines 322–331: the player notification gate/text is unchanged (still keyed on synchronous `routed`).
   - Line 332: `return routed;` → `return new SweepOutcome(routed, pendingInitiated);`
   - All early `return 0;` in the method (lines 237, 239) → `return SweepOutcome.ZERO;`
   - Javadoc at lines 228–235: "Returns pieces routed." → "Returns the SweepOutcome (verified routes + deferred-verification dispatches)."
2. **`sweepPlayer` (lines 218–226):** change the return type `int` → `SweepOutcome`; aggregate with `outcome = outcome.plus(grantLineIfComplete(player, line, source));` starting from `SweepOutcome.ZERO`. Javadoc line 216 updated likewise.
3. **`onQuestFileCompleted` (line 205):** call site unchanged in behaviour (result already discarded); it compiles as-is against the new return type.

### 3.3 `GearSetsModule` — reply from the outcome (lines 236–237)

```java
SweepOutcome outcome = grantService.sweepPlayer(target, "manual-sweep");
sender.sendMessage(outcome.replyText(target.getName()));
```

(Add `import excelemfixes.gearsets.grant.SweepOutcome;` — the module already imports from the `gearsets` package family; place with the existing imports.) The join-sweep call at line 187 compiles unchanged (result discarded, as today).

Expected reply for a replay of self-test leg 2:

```
Gear Sets sweep for MikeExcel: 0 piece(s) routed to /bossrewards. 1 piece(s) dispatched, claim verification pending - each ledgers as routed when the verify poll sees its claim (log: 'GEAR-SETS grant verify'), or fails retryable on the next sweep.
```

(1 pending, not 2: piece 2 was not yet dispatched at reply time — it is dispatched by the chained sweep after piece 1 verifies. The wording says exactly that: initiated routes are named as pending, not promised.)

### 3.4 Companion fix — deferred landings get counted *somewhere* player/log-visible

In `processPendingGrants` (lines 368–402), two minimal additions so the final total exists in the record and the player hears about deferred pieces:

1. **Notify on deferred landing.** Extract the existing notification block (`grantLineIfComplete` lines 322–331) into a private helper `notifyEarned(Player, GearSetDef, int)` used by both sites; in `processPendingGrants`, after the `landedNow` loop, group `landedNow` by set and call the helper once per set with that set's landed count for the online player. (If extraction is judged too invasive for the fold-in build, the fallback is duplicating the chat line only — no title — inside `processPendingGrants`. Either is acceptable; do not ship §3.1–3.3 without one of them.)
2. **Log the chained sweep's outcome instead of discarding it** (lines 396–400):

```java
SweepOutcome chained = sweepPlayer(online, p.source);
if (chained.routed() > 0 || chained.pendingInitiated() > 0) {
    ctx.logger().info("GEAR-SETS sweep (deferred chain) player=" + p.playerName
            + " set=" + p.setId + " routed=" + chained.routed()
            + " pending=" + chained.pendingInitiated());
}
```

### 3.5 Explicitly NOT changed

- No change to dispatch, verification, ledgering, reconcile, exactly-once, or milestone logic — counts and wording only.
- No change to the verify window, poll cadence, or config keys.
- No change to any other command's output (`status`, `reconcile` replies are already synchronous-accurate).
- Failure semantics unchanged: a pending piece whose window expires still logs the plain `GEAR-SETS grant FAILED …` line (lines 386–395) and stays retryable; the new reply wording (§3.1) already discloses that outcome, so the reply never over-promises either.

## 4. Test additions (existing harness)

Harness: `run-tests.sh` (project root) compiles the pure grant classes plus `src/tests/com/winkreyes/excelemfixes/GearSetGrantTest.java` and runs it as a plain-JVM suite. Note the harness's explicit javac list includes `ClaimVerification.java`, `GrantLedger.java`, `GrantPolicy.java`, `MilestonePolicy.java`, `GearSetGrantDef.java`, `GearSetGrantDefaults.java` — but **not** `GearSetGrantService.java` / `GearSetsModule.java` (Bukkit-bound). Therefore:

1. **`run-tests.sh`:** add one line to the gear-sets javac group, after `MilestonePolicy.java`:
   `src/src/excelemfixes/gearsets/grant/SweepOutcome.java \`
2. **`GearSetGrantTest.java`** — append a new section before the final summary print (after the Milestone rework section, ~line 267), pure-JVM checks in the existing `check(...)` style:
   - `new SweepOutcome(0,0).replyText("MikeExcel")` equals the exact pre-fix string `"Gear Sets sweep for MikeExcel: 0 piece(s) routed to /bossrewards."` (pins backward-compatible wording when nothing is pending).
   - `new SweepOutcome(2,0).replyText("MikeExcel")` equals `"Gear Sets sweep for MikeExcel: 2 piece(s) routed to /bossrewards."`.
   - `new SweepOutcome(0,1).replyText("MikeExcel")` contains `"0 piece(s) routed"` and `"1 piece(s) dispatched, claim verification pending"` (the leg-2 regression case: reply must not read as a bare 0).
   - Aggregation: `new SweepOutcome(1,0).plus(new SweepOutcome(0,1)).plus(SweepOutcome.ZERO)` equals `new SweepOutcome(1,1)` (record equality — pins the `sweepPlayer` summation shape across lines).
   - Invariant pin: a comment + check pair documenting that one `grantLineIfComplete` call contributes at most 1 pending (`SweepOutcome(0,1)` is the max-pending shape per line), mirroring the existing PollTracker section's style of simulating the service path in pure logic.
3. **Acceptance re-test (in the fold-in build's own rig/self-test, not this spec lane):** replay the v45 leg-2 staging (full Primis record, boots owned) on the mirror/live self-test and require: (a) reply shows `0 piece(s) routed … 1 piece(s) dispatched, claim verification pending`; (b) log then shows piece 1 "appeared after N poll(s) … ledgering", the §3.4 chained-sweep log line with `routed=1`, and ledger = 3 entries total; (c) the player receives a "You earned …" notification covering the deferred piece. This is a re-run of an already-proven leg, not a new proof design.

## 5. How this folds into the next build — do NOT ship alone

- **Carrier build:** the ExcelEMFixes gear-sets **auto-register rework** (v46 line), dispatched by the follow-on relay Dec 1, 2026, 1:39 PM CT, working tree `~/workspace/gear-sets-build-20261201/emfixes-v46-gearsets-autoregister/`. Both target files are currently **byte-identical to v45** in that tree (verified by `diff`, Dec 1, 2026), so §3's line numbers apply there verbatim at fold-in time; re-check the diff before applying, since the rework may touch `GearSetGrantDefaults`/registration first — the two files in §3 (`GearSetGrantService.java`, `GearSetsModule.java`) plus the one new file (`SweepOutcome.java`) and the two test files (§4) are the complete change set.
- **Shape inside that build:** one module change under the gear-sets module (reply + notification truthfulness), listed in that build's record/README alongside the auto-register change, with this spec cited as its evidence (`SWEEP-REPLY-FIX-SPEC-20261201.md`). Version number, packet, and MANIFEST filing are the carrier build's own — this fix gets **no** separate version, packet, window, or install.
- **Surfaces:** no new player-facing behaviour, so no new Guide/website surface is owed; the carrier build's What's New / README pass should carry one plain line noting the sweep reply now reports verification-pending pieces accurately. The `/gearsets` command usage string (`GearSetsModule.java:220`) is unchanged.
- **Risk:** minimal and one-directional — the change can only make reported numbers larger/more qualified, never alters a grant decision. Rollback is the carrier build's standard jar rollback.

## 6. Structured evidence index

| # | Fact | Source |
|---|---|---|
| 1 | Reply said "0 piece(s) routed" in leg 2 | `v45st-evidence/v45st-sweep-out.txt`: `RESP> Gear Sets sweep for MikeExcel: 0 piece(s) routed to /bossrewards.` |
| 2 | 2 pieces ledgered in that sweep (slots 1, 2; 13:53:53.233 / .241 CT; source `manual-sweep`) | `v45st-evidence/v45st-ledger-leg2.txt` (ledger dump section) |
| 3 | Piece 1 went through the deferred poll ("verify pending … appeared after 1 poll(s) … ledgering") | `v45st-evidence/v45st-ledger-leg2.txt` log lines, 13:53:53 CT |
| 4 | Piece 2 has NO "verify pending" log line — it ledgered inside the chained sweep | Same log extract: piece 2 shows only the BossTrial grant + `GEAR-SETS grant …` lines |
| 5 | Reply computed synchronously from `sweepPlayer`'s `int` | `GearSetsModule.java:236–237` (v45 tree) |
| 6 | `routed++` only after immediate verification (line 320); pending branch breaks without counting (lines 292–300) | `GearSetGrantService.java:284–320` |
| 7 | Deferred ledgering at `processPendingGrants` line 383; chained sweep return discarded at line 399 | `GearSetGrantService.java:368–402` |
| 8 | Only 4 gear-sets call sites for the two methods (grep, whole tree) | §2.6 table |
| 9 | v46 auto-register tree's two target files byte-identical to v45 (`diff` exit 0, both files) | This lane's read-only `diff`, Dec 1, 2026 |
| 10 | Harness compiles pure grant classes only; `GearSetGrantService`/`GearSetsModule` not in `run-tests.sh` | `emfixes-v45-gearsets-milestone/run-tests.sh` javac list |
| 11 | Self-test's own observation names this exact defect ("only the reply count under-reports deferred-verified routes") | `SELFTEST-V45-20261201.md`, Leg 2, final bullet |

*Spec ends. No code was edited by this lane.*
