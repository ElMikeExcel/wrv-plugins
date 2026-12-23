import excelemfixes.thornswatch.ThornsWatchLines;
import excelemfixes.thornswatch.ThornsWatchLines.Hit;
import excelemfixes.thornswatch.ThornsWatchSettings;
import excelemfixes.thornswatch.ThornsWatchSettings.Scope;
import org.yaml.snakeyaml.Yaml;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.util.Map;

/**
 * thorns-hit-watch (v91): settings and scope parsing, the DYING-branch
 * condition at Binder scale, exact line formats, thorns totals, scope
 * rules, the shipped config section, wiring, and the observability
 * source guard.
 */
public final class ThornsHitWatchTest {

    /** Stub armor piece: only its Thorns level matters. */
    private record Piece(int thorns) {}

    // Binder of Worlds phase 2 (run 12 capture): tracked HP at the perch and phase max.
    private static final double BINDER_HP = 845_571_686_400.0;
    private static final double BINDER_MAX = 1_127_428_915_200.0;
    // The code-traced thorns proc for Thorns 10 x 4 (REF-THORNS-TRACE section 2).
    private static final double THORNS_PROC = 3_131_746_987.0;
    private static final String FILE = "em_id_binder_of_worlds_phase_2.yml";

    public static void run() {
        try { runInner(); } catch (Exception e) { throw new RuntimeException(e); }
    }

    private static void runInner() throws Exception {
        System.out.println("ThornsHitWatchTest");

        // ---- Settings ----
        ThornsWatchSettings d = ThornsWatchSettings.defaults();
        Check.eq(false, d.enabled(), "settings: defaults OFF");
        Check.eq(Scope.ALL_ELITES, d.scope(), "settings: default scope all-elites");
        Check.eq("all-elites", d.scope().key(), "settings: default scope spelled all-elites");
        Check.eq(false, ThornsWatchSettings.DEFAULT_ENABLED, "settings: DEFAULT_ENABLED is false");
        Check.eq(false, ThornsWatchSettings.of(null, null).enabled(), "settings: missing enabled key = OFF");
        Check.eq(Scope.ALL_ELITES, ThornsWatchSettings.of(null, null).scope(), "settings: missing scope key = all-elites");
        Check.eq(true, ThornsWatchSettings.of(true, null).enabled(), "settings: enabled true honoured");
        Check.eq(Scope.DRAGONS, ThornsWatchSettings.of(true, "dragons").scope(), "settings: scope dragons");
        Check.eq(Scope.PHASE_BOSSES, ThornsWatchSettings.of(true, " Phase-Bosses ").scope(),
                "settings: scope trimmed and case-insensitive");
        Check.eq(Scope.ALL_ELITES, ThornsWatchSettings.of(true, "all-elites").scope(), "settings: scope all-elites");
        Check.eq(Scope.ALL_ELITES, ThornsWatchSettings.of(true, "everything").scope(),
                "settings: bad scope degrades to all-elites");
        Check.eq(true, ThornsWatchSettings.of(true, "everything").enabled(), "settings: bad scope does not change enabled");
        Check.eq(Scope.ALL_ELITES, ThornsWatchSettings.of(true, "").scope(), "settings: blank scope degrades to all-elites");
        Check.ok(ThornsWatchSettings.isBadScope("everything"), "settings: bad scope is flagged for the warning");
        Check.ok(!ThornsWatchSettings.isBadScope(null), "settings: absent scope is not flagged");
        Check.ok(!ThornsWatchSettings.isBadScope("DRAGONS"), "settings: known scope is not flagged");
        Check.eq(Scope.ALL_ELITES, new ThornsWatchSettings(true, null).scope(), "settings: null scope -> default, no crash");
        String mod = Files.readString(Path.of("src/src/excelemfixes/thornswatch/ThornsHitWatchModule.java"));
        Check.ok(mod.matches("(?s).*public boolean enabledByDefault\\(\\) \\{\\s*return ThornsWatchSettings\\.DEFAULT_ENABLED;.*"),
                "module: enabledByDefault() returns DEFAULT_ENABLED (false)");
        Check.ok(mod.contains("if (sec == null) return ThornsWatchSettings.defaults();"),
                "module: missing section loads as OFF");
        Check.ok(mod.contains("ThornsWatchSettings.isBadScope(scope)") && mod.contains("warning("),
                "module: bad scope logs a warning");

        // ---- DYING_ENTRY condition at Binder scale ----
        Check.ok(!ThornsWatchLines.entersDying(BINDER_HP, THORNS_PROC),
                "dying: code-traced thorns proc 3,131,746,987 on 845,571,686,400 -> NO marker");
        Check.ok(ThornsWatchLines.entersDying(BINDER_HP, BINDER_HP), "dying: damage = hp -> marker");
        Check.ok(!ThornsWatchLines.entersDying(BINDER_HP, BINDER_HP - 1.0),
                "dying: damage = hp - 1 (hp - damage = 1.0) -> NO marker");
        Check.ok(ThornsWatchLines.entersDying(BINDER_HP, BINDER_HP - 0.5), "dying: damage = hp - 0.5 -> marker");
        Check.ok(ThornsWatchLines.entersDying(BINDER_HP, BINDER_HP * 2), "dying: overkill -> marker");
        Check.ok(!ThornsWatchLines.entersDying(null, BINDER_HP), "dying: unavailable hp -> NO marker");
        Check.ok(!ThornsWatchLines.entersDying(BINDER_HP, Double.NaN), "dying: NaN damage -> NO marker");
        Check.ok(ThornsWatchLines.entersDying(0.5, 0.0), "dying: zero damage on hp 0.5 -> marker (same arithmetic as EM)");
        Check.eq("842439939413.0", ThornsWatchLines.remainingAfter(BINDER_HP, THORNS_PROC), "remainingAfter: thorns proc");
        Check.eq("1.0", ThornsWatchLines.remainingAfter(BINDER_HP, BINDER_HP - 1.0), "remainingAfter: hp - 1");
        Check.eq("0.5", ThornsWatchLines.remainingAfter(BINDER_HP, BINDER_HP - 0.5), "remainingAfter: hp - 0.5");
        Check.eq("unavailable", ThornsWatchLines.remainingAfter(null, 5), "remainingAfter: unavailable hp");

        // ---- Number formats ----
        Check.eq("18038862643200.0", ThornsWatchLines.hp(18_038_862_643_200.0), "hp: boss scale, no grouping, no exponent");
        Check.eq("3131746987.000", ThornsWatchLines.dmg(THORNS_PROC), "dmg: boss scale, no grouping, no exponent");
        Check.eq("0.250", ThornsWatchLines.dmg(0.25), "dmg: three decimals");
        Check.eq("1970-01-01T00:00:00.000", ThornsWatchLines.wallTime(0, ZoneId.of("UTC")), "time: epoch UTC");
        Check.eq("2026-12-22T14:51:55.250", ThornsWatchLines.wallTime(1_797_972_715_250L, ZoneId.of("America/Chicago")),
                "time: local wall time with millis");

        // ---- Line formats (exact) ----
        Hit a = new Hit("A", 123456L, "2026-12-22T14:51:55.250", "ENTITY_ATTACK", "Binder of Worlds", FILE, "2",
                true, "Steve", null, 78_943_000_000.0, null, BINDER_HP, null, BINDER_MAX, 0,
                false, 0.0, false, false);
        Check.eq("[ThornsHitWatch] HIT layer=A tick=123456 time=2026-12-22T14:51:55.250 cause=ENTITY_ATTACK"
                        + " elite=\"Binder of Worlds\" file=em_id_binder_of_worlds_phase_2.yml phase=2 dragon=true"
                        + " damager=Steve damage=78943000000.000 hp=845571686400.0 max=1127428915200.0"
                        + " remainingAfter=766628686400.0 thorns=0 crit=false classAbilityBonus=0.000"
                        + " cancelled=false dying=false",
                ThornsWatchLines.hitLine(a), "line: layer A exact");

        Hit b = new Hit("B", 200L, "2026-12-22T14:51:55.000", "PROJECTILE", "Binder of Worlds", FILE, "2",
                true, "ARROW(shooter=Steve)", 12.5, 78_943_000_000.0, 78_943_000_000.0, null, "no-living-entity",
                BINDER_MAX, 12, null, null, true, null);
        Check.eq("[ThornsHitWatch] HIT layer=B tick=200 time=2026-12-22T14:51:55.000 cause=PROJECTILE"
                        + " elite=\"Binder of Worlds\" file=em_id_binder_of_worlds_phase_2.yml phase=2 dragon=true"
                        + " damager=ARROW(shooter=Steve) base=12.500 damage=78943000000.000 final=78943000000.000"
                        + " hp=unavailable(no-living-entity) max=1127428915200.0 remainingAfter=unavailable"
                        + " thorns=12 cancelled=true dying=-",
                ThornsWatchLines.hitLine(b), "line: layer B exact");

        Hit ta = new Hit("A", 123457L, "2026-12-22T14:51:55.300", "THORNS", "Binder of Worlds", FILE, "2",
                true, "Steve", null, THORNS_PROC, null, BINDER_HP, null, BINDER_MAX, 40,
                false, 0.0, false, false);
        Check.eq("[ThornsHitWatch] THORNS layer=A tick=123457 time=2026-12-22T14:51:55.300 cause=THORNS"
                        + " elite=\"Binder of Worlds\" file=em_id_binder_of_worlds_phase_2.yml phase=2 dragon=true"
                        + " damager=Steve damage=3131746987.000 hp=845571686400.0 max=1127428915200.0"
                        + " remainingAfter=842439939413.0 thorns=40 crit=false classAbilityBonus=0.000"
                        + " cancelled=false dying=false",
                ThornsWatchLines.hitLine(ta), "line: THORNS (layer A) exact");

        Hit tb = new Hit("B", 123457L, "2026-12-22T14:51:55.300", "THORNS", "Plain Zombie", null, null,
                false, "PLAYER(Steve)", 0.0, 0.25, 0.25, 20.0, null, 20.0, 12, null, null, true, false);
        Check.eq("[ThornsHitWatch] THORNS layer=B tick=123457 time=2026-12-22T14:51:55.300 cause=THORNS"
                        + " elite=\"Plain Zombie\" file=- phase=- dragon=false damager=PLAYER(Steve)"
                        + " base=0.000 damage=0.250 final=0.250 hp=20.0 max=20.0 remainingAfter=19.8"
                        + " thorns=12 cancelled=true dying=false",
                ThornsWatchLines.hitLine(tb), "line: THORNS (layer B, tiny hit) exact");

        Hit kill = new Hit("A", 123460L, "2026-12-22T14:51:55.450", "THORNS", "Binder of Worlds", FILE, "2",
                true, "Steve", null, BINDER_HP, null, BINDER_HP, null, BINDER_MAX, 40,
                true, 0.0, false, false);
        Check.ok(ThornsWatchLines.entersDying(kill.hp(), kill.damage()), "dying: kill sample enters the branch");
        Check.eq("[ThornsHitWatch] DYING_ENTRY layer=A tick=123460 time=2026-12-22T14:51:55.450 cause=THORNS"
                        + " elite=\"Binder of Worlds\" file=em_id_binder_of_worlds_phase_2.yml phase=2 dragon=true"
                        + " damager=Steve damage=845571686400.000 hp=845571686400.0 max=1127428915200.0"
                        + " remainingAfter=0.0 thorns=40 crit=true classAbilityBonus=0.000"
                        + " cancelled=false dying=false",
                ThornsWatchLines.dyingEntryLine(kill), "line: DYING_ENTRY exact");
        Check.ok(ThornsWatchLines.dyingEntryLine(kill).startsWith("[ThornsHitWatch] DYING_ENTRY"),
                "line: DYING_ENTRY begins with the marker");

        Hit none = new Hit("A", -1L, null, null, null, null, null, false, null, null, 1.0, null,
                null, null, null, null, null, null, false, null);
        Check.eq("[ThornsHitWatch] HIT layer=A tick=-1 time=- cause=unavailable elite=\"\" file=- phase=- dragon=false"
                        + " damager=- damage=1.000 hp=unavailable(unknown) max=unavailable remainingAfter=unavailable"
                        + " thorns=- crit=- classAbilityBonus=- cancelled=false dying=-",
                ThornsWatchLines.hitLine(none), "line: all-absent layer A guarded");

        Check.eq("[ThornsHitWatch] thorns-hit-watch active (scope=all-elites)",
                ThornsWatchLines.bootLine(Scope.ALL_ELITES), "boot line: exact (all-elites)");
        Check.eq("[ThornsHitWatch] thorns-hit-watch active (scope=dragons)",
                ThornsWatchLines.bootLine(Scope.DRAGONS), "boot line: exact (dragons)");
        Check.eq("[ThornsHitWatch] thorns-hit-watch active (scope=phase-bosses)",
                ThornsWatchLines.bootLine(Scope.PHASE_BOSSES), "boot line: exact (phase-bosses)");
        Check.ok(ThornsWatchLines.inertNoEliteMobsLine().startsWith("[ThornsHitWatch] INERT"),
                "inert line: tagged INERT");

        // ---- Thorns total ----
        Piece[] t10 = {new Piece(10), new Piece(10), new Piece(10), new Piece(10)};
        Piece[] t3 = {new Piece(3), new Piece(3), new Piece(3), new Piece(3)};
        Piece[] empty = {null, null, null, null};
        Piece[] mixed = {new Piece(3), null, new Piece(0), new Piece(-2)};
        Check.eq(40, ThornsWatchLines.totalThorns(t10, Piece::thorns), "thorns: 10+10+10+10 = 40");
        Check.eq(12, ThornsWatchLines.totalThorns(t3, Piece::thorns), "thorns: 3+3+3+3 = 12");
        Check.eq(0, ThornsWatchLines.totalThorns(empty, Piece::thorns), "thorns: empty slots = 0");
        Check.eq(0, ThornsWatchLines.totalThorns(new Piece[0], Piece::thorns), "thorns: no armor array entries = 0");
        Check.eq(0, ThornsWatchLines.totalThorns((Piece[]) null, Piece::thorns), "thorns: null armor = 0");
        Check.eq(3, ThornsWatchLines.totalThorns(mixed, Piece::thorns), "thorns: mixed, negatives count 0");

        // ---- Scope ----
        for (Scope s : Scope.values()) {
            Check.ok(ThornsWatchLines.inScope(s, true, false, false), "scope: dragon in scope under " + s.key());
            Check.ok(ThornsWatchLines.inScope(s, true, true, false), "scope: phase-boss dragon in scope under " + s.key());
            Check.ok(ThornsWatchLines.inScope(s, false, false, true), "scope: THORNS on a plain elite bypasses " + s.key());
            Check.ok(ThornsWatchLines.inScope(s, false, true, true), "scope: THORNS on a phase boss bypasses " + s.key());
        }
        Check.ok(!ThornsWatchLines.inScope(Scope.DRAGONS, false, true, false), "scope: phase boss out of dragons");
        Check.ok(!ThornsWatchLines.inScope(Scope.DRAGONS, false, false, false), "scope: plain elite out of dragons");
        Check.ok(ThornsWatchLines.inScope(Scope.PHASE_BOSSES, false, true, false), "scope: phase boss in phase-bosses");
        Check.ok(!ThornsWatchLines.inScope(Scope.PHASE_BOSSES, false, false, false), "scope: plain elite out of phase-bosses");
        Check.ok(ThornsWatchLines.inScope(Scope.ALL_ELITES, false, false, false), "scope: plain elite in all-elites");
        Check.ok(ThornsWatchLines.inScope(null, false, false, false), "scope: null scope = all-elites");
        Check.ok(ThornsWatchLines.isThorns("THORNS") && !ThornsWatchLines.isThorns("thorns")
                && !ThornsWatchLines.isThorns(null) && !ThornsWatchLines.isThorns("ENTITY_ATTACK"),
                "scope: THORNS recognised by exact DamageCause name");

        // ---- Shipped config.yml section ----
        @SuppressWarnings("unchecked")
        Map<String, Object> root = new Yaml().load(Files.readString(Path.of("src/config.yml")));
        @SuppressWarnings("unchecked")
        Map<String, Object> sec = (Map<String, Object>) ((Map<String, Object>) root.get("modules"))
                .get("thorns-hit-watch");
        Check.ok(sec != null, "config.yml: thorns-hit-watch section present");
        Check.eq(Boolean.FALSE, sec.get("enabled"), "config.yml: enabled false");
        Check.eq("all-elites", sec.get("scope"), "config.yml: scope all-elites");
        Check.eq(ThornsWatchSettings.DEFAULT_SCOPE.key(), sec.get("scope"), "config.yml: scope matches the code default");
        String reg = Files.readString(Path.of("src/src/excelemfixes/ModuleRegistry.java"));
        Check.ok(reg.contains("new ThornsHitWatchModule()"), "registry: module listed");
        Check.ok(reg.contains("import excelemfixes.thornswatch.ThornsHitWatchModule;"), "registry: module imported");
        Check.ok(mod.contains("public static final String ID = \"thorns-hit-watch\";"), "module: id thorns-hit-watch");

        // ---- EM isolation and purity ----
        String lines = Files.readString(Path.of("src/src/excelemfixes/thornswatch/ThornsWatchLines.java"));
        String settings = Files.readString(Path.of("src/src/excelemfixes/thornswatch/ThornsWatchSettings.java"));
        String reads = Files.readString(Path.of("src/src/excelemfixes/thornswatch/ThornsReads.java"));
        String listener = Files.readString(Path.of("src/src/excelemfixes/thornswatch/ThornsHitListener.java"));
        Check.ok(!lines.contains("org.bukkit") && !lines.contains("magmaguy"), "purity: lines class has no Bukkit/EM types");
        Check.ok(!settings.contains("org.bukkit") && !settings.contains("magmaguy"), "purity: settings class has no Bukkit/EM types");
        Check.ok(!mod.contains("magmaguy") && !reads.contains("magmaguy"), "isolation: module and reads classes have no EM types");
        Check.ok(listener.contains("import com.magmaguy."), "isolation: EM types live in the listener");
        Check.ok(mod.indexOf("em == null || !em.isEnabled()") >= 0
                        && mod.indexOf("em == null || !em.isEnabled()") < mod.indexOf("new ThornsHitListener("),
                "isolation: listener created only after the EliteMobs presence check");
        Check.ok(listener.contains("if (event instanceof EntityDamageByEntityEvent) return;"),
                "layer B: EntityDamageEvent handler skips EntityDamageByEntityEvent (logged once)");

        // ---- Observability only: the module source never mutates anything ----
        StringBuilder src = new StringBuilder();
        try (var files = Files.list(Path.of("src/src/excelemfixes/thornswatch"))) {
            for (Path p : files.sorted().toList()) src.append(Files.readString(p));
        }
        String all = src.toString();
        Check.ok(all.length() > 5000, "guard: module source read");
        for (String forbidden : new String[]{"setDamage", "setCancelled", "setHealth", "setMaxHealth", "setPhase",
                "setDying", "remove(", "callEvent", "EventCaller", "addDamager", "syncPluginHealth",
                "setLastDamage", "setNoDamageTicks", "applyClassAbilityDamageMultiplier", "applySkillBonuses",
                "setMagicHit", "setRangedSkill", "teleport(", "kill(", "setInvulnerable", "setAI", "setVelocity",
                "setTarget(", "setMetadata", "removeMetadata", "getPersistentDataContainer", "dispatchCommand",
                "setDeathDrops", "getDrops()", "dropItem", "addItem", "setItem", "setArmorContents",
                "setEnchant", "addEnchant", "removeEnchant", "runTask"}) {
            Check.ok(!all.contains(forbidden), "observability: module source never calls " + forbidden);
        }
        // LivingEntity.damage(amount[, source]) takes an argument; the Hit record's
        // no-argument damage() accessor is a read and is allowed.
        Check.ok(!java.util.regex.Pattern.compile("\\.damage\\(\\s*[^)\\s]").matcher(all).find(),
                "observability: module source never calls .damage(<amount>)");
        Check.ok(java.util.regex.Pattern.compile("\\.damage\\(\\s*[^)\\s]").matcher("le.damage(5.0)").find()
                        && !java.util.regex.Pattern.compile("\\.damage\\(\\s*[^)\\s]").matcher("hit.damage()").find(),
                "observability: .damage(<amount>) guard self-check");
        Check.ok(listener.contains("if (elite.getLivingEntity() == null) return new HpRead(null, \"no-living-entity\");"),
                "observability: EM getHealth() only behind the living-entity guard");
        Check.eq(1, count(all, "elite.getHealth()"), "observability: exactly one EM getHealth() call");
        Check.eq(3, count(all, "EventPriority.MONITOR"), "listeners: all three handlers at MONITOR");
        Check.eq(3, count(all, "@EventHandler"), "listeners: three handlers");
        Check.ok(!all.contains("EventPriority.LOW") && !all.contains("EventPriority.HIGH")
                && !all.contains("EventPriority.NORMAL") && !all.contains("EventPriority.LOWEST")
                && !all.contains("EventPriority.HIGHEST"), "listeners: no non-MONITOR priority");
        Check.ok(!all.contains("registerCommand") && !all.contains("hasPermission") && !all.contains("saveResource")
                && !all.contains("getDataFolder"), "no commands, permissions or data files");
    }

    private static int count(String s, String needle) {
        int n = 0;
        for (int i = s.indexOf(needle); i >= 0; i = s.indexOf(needle, i + needle.length())) n++;
        return n;
    }
}
