import excelemfixes.classlootwatch.CreditWatchCore;
import excelemfixes.classlootwatch.CreditWatchSettings;
import excelemfixes.classlootwatch.DeathSnapshot;
import excelemfixes.classlootwatch.DeathSnapshot.Damager;
import excelemfixes.classlootwatch.DeathSnapshot.Lockout;
import excelemfixes.classlootwatch.ShareMath;
import org.yaml.snakeyaml.Yaml;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * class-loot-credit-watch (v90): share/gate math at Binder scale,
 * zero damagers, unusable denominators, the module toggle, player
 * warnings, settings validation and the shipped config defaults.
 */
public final class ClassLootCreditWatchTest {

    // Binder of Worlds, run 6 (REF-CODE-TRACE-257): encounter max and its 10% gate.
    static final double BINDER_MAX = 5_989_466_112_000.0;
    static final double BINDER_GATE = 598_946_611_200.0;

    public static void run() {
        try { runInner(); } catch (Exception e) { throw new RuntimeException(e); }
    }

    private static CreditWatchSettings on(boolean warn) {
        return CreditWatchSettings.of(true, null, warn, null);
    }

    private static DeathSnapshot binder(Double encounterMax, List<Damager> damagers) {
        return new DeathSnapshot("em_id_binder_of_worlds_phase_4.yml", "Binder of Worlds",
                true, true, true, encounterMax, "phase-encounter-max", damagers);
    }

    private static Damager dmg(String name, double damage, Lockout lockout) {
        return new Damager(name, UUID.nameUUIDFromBytes(name.getBytes()), damage, lockout);
    }

    private static void runInner() throws Exception {
        System.out.println("ClassLootCreditWatchTest");

        // ---- Binder-scale gate math (EM rule: share >= 0.1) ----
        Check.close(0.1, BINDER_GATE / BINDER_MAX, "binder: 598,946,611,200 / 5,989,466,112,000 is exactly 0.1");
        ShareMath.Result exact = ShareMath.evaluate(BINDER_GATE, BINDER_MAX, 0.1);
        Check.eq(ShareMath.Verdict.PASS, exact.verdict(), "binder: exactly 10% PASSES (>=)");
        Check.eq("10.00%", ShareMath.percent(exact.share()), "binder: exactly 10% prints 10.00%");
        ShareMath.Result nine = ShareMath.evaluate(0.09 * BINDER_MAX, BINDER_MAX, 0.1);
        Check.eq(ShareMath.Verdict.FAIL, nine.verdict(), "binder: 9% FAILS");
        Check.eq("9.00%", ShareMath.percent(nine.share()), "binder: 9% prints 9.00%");
        ShareMath.Result eleven = ShareMath.evaluate(0.11 * BINDER_MAX, BINDER_MAX, 0.1);
        Check.eq(ShareMath.Verdict.PASS, eleven.verdict(), "binder: 11% PASSES");
        Check.eq("11.00%", ShareMath.percent(eleven.share()), "binder: 11% prints 11.00%");
        ShareMath.Result oneBelow = ShareMath.evaluate(BINDER_GATE - 1.0, BINDER_MAX, 0.1);
        Check.eq(ShareMath.Verdict.FAIL, oneBelow.verdict(), "binder: 1 HP under the gate FAILS");
        ShareMath.Result run6 = ShareMath.evaluate(9_723.59, BINDER_MAX, 0.1);
        Check.eq(ShareMath.Verdict.FAIL, run6.verdict(), "binder: run-6-scale melee (9,723.59) FAILS");
        Check.ok(ShareMath.percent(run6.share()).contains("e-"),
                "binder: a tiny share keeps its magnitude (" + ShareMath.percent(run6.share()) + ")");
        Check.eq("5,989,466,112,000.00", ShareMath.amount(BINDER_MAX), "amount: thousands separators");

        // ---- Full death at Binder scale: one line per damager, verdicts in order ----
        CreditWatchCore.Outcome o = CreditWatchCore.evaluate(on(false), () -> binder(BINDER_MAX, List.of(
                dmg("Exact", BINDER_GATE, Lockout.FRESH),
                dmg("Nine", 0.09 * BINDER_MAX, Lockout.FRESH),
                dmg("Eleven", 0.11 * BINDER_MAX, Lockout.FRESH))));
        Check.eq(3, o.logLines().size(), "death: one log line per damager");
        Check.ok(o.logLines().get(0).contains("player=Exact") && o.logLines().get(0).contains("verdict=PASS"),
                "death: exact-10% line says PASS");
        Check.ok(o.logLines().get(1).contains("player=Nine") && o.logLines().get(1).contains("verdict=FAIL"),
                "death: 9% line says FAIL");
        Check.ok(o.logLines().get(2).contains("player=Eleven") && o.logLines().get(2).contains("verdict=PASS"),
                "death: 11% line says PASS");
        String l0 = o.logLines().get(0);
        Check.ok(l0.startsWith(CreditWatchCore.TAG), "line: tagged");
        Check.ok(l0.contains("boss=em_id_binder_of_worlds_phase_4.yml"), "line: boss id");
        Check.ok(l0.contains("name=\"Binder of Worlds\""), "line: boss name");
        Check.ok(l0.contains("damage=598,946,611,200.00"), "line: recorded damage");
        Check.ok(l0.contains("encounterMax=5,989,466,112,000.00"), "line: encounter max health");
        Check.ok(l0.contains("share=10.00%"), "line: share as a percentage");
        Check.ok(l0.contains("gate=10.00%"), "line: gate as a percentage");
        Check.ok(l0.contains("lockout=FRESH"), "line: lockout state");
        Check.ok(o.warnings().isEmpty(), "death: warn-players off -> no warnings");

        // ---- Zero damagers: no log lines, no error ----
        CreditWatchCore.Outcome zero = CreditWatchCore.evaluate(on(true), () -> binder(BINDER_MAX, List.of()));
        Check.ok(zero.isEmpty(), "zero damagers: no lines, no warnings");
        CreditWatchCore.Outcome nullList = CreditWatchCore.evaluate(on(true), () -> binder(BINDER_MAX, null));
        Check.ok(nullList.isEmpty(), "null damager list: no lines, no error");

        // ---- Denominator zero / unavailable: no crash, share unavailable ----
        for (Double bad : new Double[]{0.0, null, -5.0, Double.NaN, Double.POSITIVE_INFINITY}) {
            ShareMath.Result r = ShareMath.evaluate(1_000.0, bad, 0.1);
            Check.ok(!r.shareAvailable() && r.verdict() == ShareMath.Verdict.UNKNOWN,
                    "denominator " + bad + ": share unavailable, verdict UNKNOWN");
            CreditWatchCore.Outcome u = CreditWatchCore.evaluate(on(true), () -> binder(bad,
                    List.of(dmg("Solo", 1_000.0, Lockout.FRESH))));
            Check.eq(1, u.logLines().size(), "denominator " + bad + ": still one log line");
            Check.ok(u.logLines().get(0).contains("share=unavailable")
                    && u.logLines().get(0).contains("verdict=UNKNOWN"),
                    "denominator " + bad + ": line says share=unavailable verdict=UNKNOWN");
            Check.ok(u.warnings().isEmpty(), "denominator " + bad + ": no warning (no exact share to state)");
        }
        Check.ok(!ShareMath.evaluate(null, BINDER_MAX, 0.1).shareAvailable(), "null damage: share unavailable");

        // ---- Module toggle off: does nothing, never even reads the boss ----
        AtomicInteger reads = new AtomicInteger();
        CreditWatchSettings off = CreditWatchSettings.of(false, null, true, null);
        CreditWatchCore.Outcome offOut = CreditWatchCore.evaluate(off, () -> {
            reads.incrementAndGet();
            return binder(BINDER_MAX, List.of(dmg("Nine", 0.09 * BINDER_MAX, Lockout.FRESH)));
        });
        Check.ok(offOut.isEmpty(), "toggle off: no lines, no warnings");
        Check.eq(0, reads.get(), "toggle off: boss never read");
        Check.ok(CreditWatchCore.evaluate(CreditWatchSettings.defaults(), () -> {
            reads.incrementAndGet(); return binder(BINDER_MAX, List.of(dmg("A", 1, Lockout.FRESH)));
        }).isEmpty() && reads.get() == 0, "shipped defaults: inert");
        Check.ok(CreditWatchCore.evaluate(null, () -> { reads.incrementAndGet(); return null; }).isEmpty()
                && reads.get() == 0, "null settings: inert");

        // ---- Scope: instanced + boss classLoot + global classLoot ----
        Check.ok(CreditWatchCore.evaluate(on(true), () -> new DeathSnapshot("x", "X", false, true, true,
                BINDER_MAX, "max-health", List.of(dmg("A", 1, Lockout.FRESH)))).isEmpty(),
                "scope: non-instanced boss ignored");
        Check.ok(CreditWatchCore.evaluate(on(true), () -> new DeathSnapshot("x", "X", true, false, true,
                BINDER_MAX, "max-health", List.of(dmg("A", 1, Lockout.FRESH)))).isEmpty(),
                "scope: boss without classLoot ignored");
        Check.ok(CreditWatchCore.evaluate(on(true), () -> new DeathSnapshot("x", "X", true, true, false,
                BINDER_MAX, "max-health", List.of(dmg("A", 1, Lockout.FRESH)))).isEmpty(),
                "scope: global class loot off ignored");
        Check.eq(1, CreditWatchCore.evaluate(on(false), () -> new DeathSnapshot("x", "X", true, true, null,
                BINDER_MAX, "max-health", List.of(dmg("A", 1, Lockout.FRESH)))).logLines().size(),
                "scope: unreadable global switch does not block logging");
        Check.ok(CreditWatchCore.evaluate(on(true), () -> null).isEmpty(), "scope: null snapshot -> nothing");

        // ---- Player warnings (warn-players on) ----
        List<Damager> mixed = new ArrayList<>();
        mixed.add(dmg("FreshFail", 0.09 * BINDER_MAX, Lockout.FRESH));
        mixed.add(dmg("FreshPass", 0.11 * BINDER_MAX, Lockout.FRESH));
        mixed.add(dmg("LockedFail", 0.01 * BINDER_MAX, Lockout.ALREADY_LOCKED));
        mixed.add(dmg("NoLockoutFail", 0.01 * BINDER_MAX, Lockout.NONE));
        mixed.add(dmg("UnknownFail", 0.05 * BINDER_MAX, Lockout.UNKNOWN));
        CreditWatchCore.Outcome w = CreditWatchCore.evaluate(on(true), () -> binder(BINDER_MAX, mixed));
        Check.eq(5, w.logLines().size(), "warn: every damager still logged");
        List<String> warned = w.warnings().stream().map(CreditWatchCore.Warning::playerName).toList();
        Check.eq(List.of("FreshFail", "UnknownFail"), warned,
                "warn: only failed + freshly locked (or lockout unknown) damagers are warned");
        String msg = w.warnings().get(0).message();
        Check.ok(msg.contains("9.00%") && msg.contains("10.00%") && msg.contains("Binder of Worlds"),
                "warn: message states exact share, required share and boss");
        Check.ok(!msg.contains("{"), "warn: no unfilled placeholders");
        Check.eq(UUID.nameUUIDFromBytes("FreshFail".getBytes()), w.warnings().get(0).uuid(), "warn: addressed by uuid");
        CreditWatchCore.Outcome custom = CreditWatchCore.evaluate(
                CreditWatchSettings.of(true, null, true, "{player}: {share} < {required} on {boss} ({damage}/{encounter-max})"),
                () -> binder(BINDER_MAX, List.of(dmg("P", 0.09 * BINDER_MAX, Lockout.FRESH))));
        Check.eq("P: 9.00% < 10.00% on Binder of Worlds (539,051,950,080.00/5,989,466,112,000.00)",
                custom.warnings().get(0).message(), "warn: custom template, all placeholders");

        // ---- gate-share is config-driven ----
        CreditWatchSettings g20 = CreditWatchSettings.of(true, 0.2, false, null);
        String g20line = CreditWatchCore.evaluate(g20, () -> binder(BINDER_MAX,
                List.of(dmg("E", 0.11 * BINDER_MAX, Lockout.FRESH)))).logLines().get(0);
        Check.ok(g20line.contains("verdict=FAIL") && g20line.contains("gate=20.00%"),
                "gate-share 0.2: 11% now FAILS and the line shows gate=20.00%");

        // ---- Settings defaults and validation ----
        CreditWatchSettings d = CreditWatchSettings.defaults();
        Check.ok(!d.enabled(), "settings: toggle default OFF");
        Check.close(0.1, d.gateShare(), "settings: gate-share default 0.1");
        Check.ok(!d.warnPlayers(), "settings: warn-players default OFF");
        Check.ok(!CreditWatchSettings.of(null, null, null, null).enabled(), "settings: absent enabled key -> OFF");
        for (double bad : new double[]{0.0, -0.1, 1.5, Double.NaN}) {
            Check.ok(CreditWatchSettings.gateShareRejected(bad), "settings: gate-share " + bad + " rejected");
            Check.close(0.1, CreditWatchSettings.of(true, bad, false, null).gateShare(),
                    "settings: gate-share " + bad + " falls back to 0.1");
        }
        Check.close(1.0, CreditWatchSettings.of(true, 1.0, false, null).gateShare(), "settings: gate-share 1.0 allowed");
        Check.eq(CreditWatchSettings.DEFAULT_WARN_MESSAGE, CreditWatchSettings.of(true, null, true, "  ").warnMessage(),
                "settings: blank warn-message -> default");

        // ---- Shipped config.yml section ----
        @SuppressWarnings("unchecked")
        Map<String, Object> root = new Yaml().load(Files.readString(Path.of("src/config.yml")));
        @SuppressWarnings("unchecked")
        Map<String, Object> sec = (Map<String, Object>) ((Map<String, Object>) root.get("modules"))
                .get("class-loot-credit-watch");
        Check.ok(sec != null, "config.yml: class-loot-credit-watch section present");
        Check.eq(Boolean.FALSE, sec.get("enabled"), "config.yml: enabled false");
        Check.eq(0.1, sec.get("gate-share"), "config.yml: gate-share 0.1");
        Check.eq(Boolean.FALSE, sec.get("warn-players"), "config.yml: warn-players false");
        Check.eq(CreditWatchSettings.DEFAULT_WARN_MESSAGE, sec.get("warn-message"),
                "config.yml: warn-message matches the code default");
        String core = Files.readString(Path.of("src/src/excelemfixes/ExcelEMFixes.java"));
        Check.ok(core.contains("module.enabledByDefault()"), "core: missing toggle uses the module's own default");
        String reg = Files.readString(Path.of("src/src/excelemfixes/ModuleRegistry.java"));
        Check.ok(reg.contains("new ClassLootCreditWatchModule()"), "registry: module listed");

        // ---- Observability only: the module source never mutates EM state ----
        StringBuilder src = new StringBuilder();
        try (var files = Files.list(Path.of("src/src/excelemfixes/classlootwatch"))) {
            for (Path p : files.toList()) src.append(Files.readString(p));
        }
        String all = src.toString();
        for (String forbidden : new String[]{"setCancelled", "addDamager", "clearDamagers", "setLockoutPlayers",
                "addLockout", "getDrops()", "dropItem", "addItem(", "setClassLoot", "setHealth"}) {
            Check.ok(!all.contains(forbidden), "observability: module source never calls " + forbidden);
        }
        Check.ok(all.contains("EventPriority.MONITOR"), "listener: MONITOR priority");
    }
}
