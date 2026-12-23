import excelemfixes.dragondebug.DragonDebugLines;
import excelemfixes.dragondebug.DragonDebugLines.Pos;
import excelemfixes.dragondebug.DragonDebugSettings;
import excelemfixes.dragondebug.ErrorThrottle;
import org.yaml.snakeyaml.Yaml;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * dragon-vanish-debug (DEBUG BUILD): scope predicate, settings
 * parsing and interval clamp, line formats, the error throttle, the
 * shipped config section, wiring, and the observability source guard.
 */
public final class DragonVanishDebugTest {

    public static void run() {
        try { runInner(); } catch (Exception e) { throw new RuntimeException(e); }
    }

    private static void runInner() throws Exception {
        System.out.println("DragonVanishDebugTest");
        String scope = DragonDebugSettings.DEFAULT_SCOPE_FILENAME_CONTAINS;

        // ---- Scope predicate ----
        Check.ok(DragonDebugLines.inScope(true, null, null, scope), "scope: entity is an EnderDragon -> yes");
        Check.ok(DragonDebugLines.inScope(false, "ENDER_DRAGON", null, scope), "scope: Bukkit type ENDER_DRAGON -> yes");
        Check.ok(DragonDebugLines.inScope(false, "ZOMBIE", "em_id_binder_of_worlds_phase_4.yml", scope),
                "scope: binder filename on a non-dragon entity -> yes");
        Check.ok(DragonDebugLines.inScope(false, null, "binder_of_worlds_phase_1.yml", scope),
                "scope: binder filename with no entity -> yes");
        Check.ok(DragonDebugLines.inScope(false, "ZOMBIE", "EM_ID_BINDER_OF_WORLDS.yml", scope),
                "scope: filename match is case-insensitive");
        Check.ok(!DragonDebugLines.inScope(false, "ZOMBIE", "binder_reinforcement_cultist.yml", scope),
                "scope: other elite (reinforcement) -> no");
        Check.ok(!DragonDebugLines.inScope(false, "SKELETON", null, scope), "scope: plain elite, no file -> no");
        Check.ok(!DragonDebugLines.inScope(false, "ENDERMAN", "the_shredder.yml", scope), "scope: other boss -> no");
        Check.ok(!DragonDebugLines.inScope(false, "ZOMBIE", "binder_of_worlds.yml", ""), "scope: blank fragment matches no file");
        Check.ok(!DragonDebugLines.inScope(false, "ZOMBIE", "binder_of_worlds.yml", null), "scope: null fragment matches no file");
        Check.ok(DragonDebugLines.inScope(true, "ENDER_DRAGON", null, ""), "scope: dragons are traced even with a blank fragment");

        // ---- Settings ----
        DragonDebugSettings d = DragonDebugSettings.defaults();
        Check.eq(false, d.enabled(), "settings: missing section = OFF");
        Check.eq(20, d.watchIntervalTicks(), "settings: default interval 20");
        Check.eq("binder_of_worlds", d.scopeFilenameContains(), "settings: default scope fragment");
        Check.eq(false, DragonDebugSettings.of(null, null, null).enabled(), "settings: missing enabled key = OFF");
        Check.eq(true, DragonDebugSettings.of(true, null, null).enabled(), "settings: enabled true honoured");
        Check.eq(20, DragonDebugSettings.of(true, null, null).watchIntervalTicks(), "settings: missing interval = 20");
        Check.eq(1, DragonDebugSettings.of(true, 0, null).watchIntervalTicks(), "settings: interval 0 clamps to 1");
        Check.eq(1, DragonDebugSettings.of(true, -40, null).watchIntervalTicks(), "settings: negative interval clamps to 1");
        Check.eq(1, DragonDebugSettings.of(true, 1, null).watchIntervalTicks(), "settings: interval 1 kept");
        Check.eq(5, DragonDebugSettings.of(true, 5, null).watchIntervalTicks(), "settings: interval 5 kept");
        Check.eq("dragon_x", DragonDebugSettings.of(true, 20, "  dragon_x ").scopeFilenameContains(),
                "settings: scope fragment trimmed");
        Check.eq(false, DragonDebugSettings.DEFAULT_ENABLED, "settings: DEFAULT_ENABLED is false");
        String mod = Files.readString(Path.of("src/src/excelemfixes/dragondebug/DragonVanishDebugModule.java"));
        Check.ok(mod.matches("(?s).*public boolean enabledByDefault\\(\\) \\{\\s*return DragonDebugSettings\\.DEFAULT_ENABLED;.*"),
                "module: enabledByDefault() returns DEFAULT_ENABLED (false)");
        Check.ok(mod.contains("if (sec == null) return DragonDebugSettings.defaults();"),
                "module: missing section loads as OFF");

        // ---- Line formats ----
        Check.eq("12.3,64.0,-7.9", DragonDebugLines.pos(new Pos(12.34, 64.0, -7.86)), "pos: one decimal");
        Check.eq("-", DragonDebugLines.pos(null), "pos: null -> -");
        Check.eq("5989466112000.0", DragonDebugLines.hp(5_989_466_112_000.0), "hp: boss scale, no grouping, no exponent");
        Check.eq("200.0", DragonDebugLines.hp(200), "hp: one decimal");
        Check.eq("absent", DragonDebugLines.battle(false, null, null, null, false), "battle: absent");
        Check.eq("exit=0.0,64.0,0.0 respawn=NONE dragon=aaaa prevKilled=true",
                DragonDebugLines.battle(true, new Pos(0, 64, 0), "NONE", "aaaa", true), "battle: full");
        Check.eq("exit=null respawn=null dragon=null prevKilled=false",
                DragonDebugLines.battle(true, null, null, null, false), "battle: nulls guarded");

        String w = DragonDebugLines.watch("em_instance_7", "u-1", "CIRCLING", "150.0", "200.0", "150.0",
                new Pos(0.04, 80.25, -3.0), "absent");
        Check.eq("[DragonVanishDebug] WATCH world=em_instance_7 uuid=u-1 phase=CIRCLING bukkitHP=150.0/200.0"
                + " emHP=150.0 pos=0.0,80.3,-3.0 battle=absent", w, "watch: exact line");
        Check.ok(DragonDebugLines.watch("w", "u", "HOVER", "1.0", "2.0", null, null, "absent").contains(" emHP=unavailable "),
                "watch: null emHP -> unavailable");
        String wb = DragonDebugLines.watch("w", "u", "LAND_ON_PORTAL", "1.0", "2.0", "1.0", new Pos(0, 70, 0),
                DragonDebugLines.battle(true, null, "START", "u", false));
        Check.ok(wb.endsWith("battle=exit=null respawn=START dragon=u prevKilled=false"), "watch: battle tail");

        String r = DragonDebugLines.emRemove("UNSPECIFIED_WATCHDOG_REMOVAL", "Binder of Worlds",
                "em_id_binder_of_worlds_phase_4.yml", "5989466112000.0", "2048.0", new Pos(1, 2, 3), "inst", "HOVER");
        Check.eq("[DragonVanishDebug] EM_REMOVE reason=UNSPECIFIED_WATCHDOG_REMOVAL elite=Binder of Worlds"
                + " file=em_id_binder_of_worlds_phase_4.yml emHP=5989466112000.0 bukkitHP=2048.0 pos=1.0,2.0,3.0"
                + " world=inst phase=HOVER", r, "em_remove: exact line");
        Check.eq("[DragonVanishDebug] EM_REMOVE reason=null elite=- file=- emHP=unavailable bukkitHP=- pos=- world=- phase=-",
                DragonDebugLines.emRemove(null, null, null, null, null, null, null, null), "em_remove: all absent");
        Check.eq("[DragonVanishDebug] EM_DEATH elite=Binder of Worlds file=- damagers=3 emHP=0.0 pos=1.0,2.0,3.0 world=inst",
                DragonDebugLines.emDeath("Binder of Worlds", null, 3, "0.0", new Pos(1, 2, 3), "inst"), "em_death: exact line");
        Check.eq("[DragonVanishDebug] BUKKIT_DEATH uuid=u-1 pos=1.0,2.0,3.0 world=inst",
                DragonDebugLines.bukkitDeath("u-1", new Pos(1, 2, 3), "inst"), "bukkit_death: exact line");
        Check.eq("[DragonVanishDebug] BUKKIT_REMOVE cause=DISCARD uuid=u-1 pos=1.0,2.0,3.0 world=inst",
                DragonDebugLines.bukkitRemove("DISCARD", "u-1", new Pos(1, 2, 3), "inst"), "bukkit_remove: exact line");
        Check.eq("[DragonVanishDebug] DEBUG BUILD - mirror-only dragon vanish instrumentation active (watch every 20 ticks)",
                DragonDebugLines.bootLine(20), "boot line: exact");

        // ---- Error throttle: at most one line per minute ----
        ErrorThrottle t = new ErrorThrottle(60_000);
        Check.eq(0, t.admit(1_000), "throttle: first error logged");
        Check.eq(null, t.admit(2_000), "throttle: second within a minute held");
        Check.eq(null, t.admit(60_999), "throttle: still held at 59.999 s");
        Check.eq(2, t.admit(61_000), "throttle: next minute logs and reports 2 held");
        Check.eq(null, t.admit(61_001), "throttle: held again");

        // ---- Shipped config.yml section ----
        @SuppressWarnings("unchecked")
        Map<String, Object> root = new Yaml().load(Files.readString(Path.of("src/config.yml")));
        @SuppressWarnings("unchecked")
        Map<String, Object> sec = (Map<String, Object>) ((Map<String, Object>) root.get("modules"))
                .get("dragon-vanish-debug");
        Check.ok(sec != null, "config.yml: dragon-vanish-debug section present");
        Check.eq(Boolean.FALSE, sec.get("enabled"), "config.yml: enabled false");
        Check.eq(20, sec.get("watch-interval-ticks"), "config.yml: watch-interval-ticks 20");
        Check.eq(DragonDebugSettings.DEFAULT_SCOPE_FILENAME_CONTAINS, sec.get("scope-filename-contains"),
                "config.yml: scope fragment matches the code default");
        String reg = Files.readString(Path.of("src/src/excelemfixes/ModuleRegistry.java"));
        Check.ok(reg.contains("new DragonVanishDebugModule()"), "registry: module listed");

        // ---- Observability only: the module source never mutates anything ----
        StringBuilder src = new StringBuilder();
        try (var files = Files.list(Path.of("src/src/excelemfixes/dragondebug"))) {
            for (Path p : files.sorted().toList()) src.append(Files.readString(p));
        }
        String all = src.toString();
        Check.ok(all.length() > 1000, "guard: module source read");
        for (String forbidden : new String[]{"remove(", "setHealth", "damage(", "teleport(", "setPhase(",
                "setMetadata", "removeMetadata", "getPersistentDataContainer", "setCancelled", "setMaxHealth",
                "setPreviouslyKilled", "setRespawnPhase", "initiateRespawn", "resetCrystals", "generateEndPortal",
                "spawnNewGateway", "setBaseValue", "setAI", "setInvulnerable", "setVelocity", "kill(",
                "addPassenger", "setGlowing", "dispatchCommand", "setDeathDrops", "getDrops()", "setTarget("}) {
            Check.ok(!all.contains(forbidden), "observability: module source never calls " + forbidden);
        }
        Check.ok(all.contains("elite.getLivingEntity() == null"),
                "observability: EM getHealth() only behind the living-entity guard");
        Check.eq(4, count(all, "EventPriority.MONITOR"), "listeners: all four handlers at MONITOR");
        Check.ok(!all.contains("EventPriority.LOW") && !all.contains("EventPriority.HIGH")
                && !all.contains("EventPriority.NORMAL"), "listeners: no non-MONITOR priority");
        Check.ok(!all.contains("registerCommand") && !all.contains("hasPermission") && !all.contains("saveResource")
                && !all.contains("getDataFolder"), "no commands, permissions or data files");
    }

    private static int count(String s, String needle) {
        int n = 0;
        for (int i = s.indexOf(needle); i >= 0; i = s.indexOf(needle, i + needle.length())) n++;
        return n;
    }
}
