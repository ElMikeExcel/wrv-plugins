package excelemfixes.classlootwatch;

import com.magmaguy.elitemobs.api.EliteMobDeathEvent;
import com.magmaguy.elitemobs.config.ClassLootSettingsConfig;
import com.magmaguy.elitemobs.config.contentpackages.ContentPackagesConfigFields;
import com.magmaguy.elitemobs.config.custombosses.CustomBossesConfigFields;
import com.magmaguy.elitemobs.instanced.dungeons.DungeonInstance;
import com.magmaguy.elitemobs.mobconstructor.EliteEntity;
import com.magmaguy.elitemobs.mobconstructor.custombosses.CustomBossEntity;
import com.magmaguy.elitemobs.mobconstructor.custombosses.InstancedBossEntity;
import excelemfixes.shared.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.logging.Logger;

/**
 * The single class of this module that references EliteMobs API
 * types; it is loaded and registered only when EliteMobs is present
 * (see {@link ClassLootCreditWatchModule#onEnable}).
 *
 * MONITOR priority on EliteMobDeathEvent: it runs after EM's own
 * DungeonBossLockoutHandler (LOW, writes lockouts) and CustomBossDeath
 * (HIGHEST, rolls class loot), so it sees the lockout set EM just
 * computed and the same damagers map EM's class-loot gate read. It
 * only reads; the event is not cancellable and is never modified.
 *
 * EliteMobs API surface used (verified with javap against the
 * publisher EliteMobs-10.9.29.jar, SHA-256 5bad7574...a7c1):
 *   EliteMobDeathEvent.getEliteEntity()
 *   InstancedBossEntity (instanceof), .getLockoutPlayers(), .getDungeonInstance()
 *   CustomBossEntity.getCustomBossesConfigFields(), .getPhaseBossEntity(), .getName()
 *   CustomBossesConfigFields.isClassLoot(), .getFilename()
 *   ClassLootSettingsConfig.enabled()  (static, global class-loot switch)
 *   EliteEntity.getDamagers()
 *   DungeonInstance.getContentPackagesConfigFields()
 *   ContentPackagesConfigFields.getDungeonLockoutMinutes()
 *   CustomBossEntity.getEncounterMaxHealth()  -- REFLECTIVE, see below
 *
 * getEncounterMaxHealth() is public in 10.9.29 (CustomBossEntity:
 * phase boss -> PhaseBossEntity.getEncounterMaxHealth(), otherwise
 * EliteEntity.getEncounterMaxHealth() = getMaxHealth()), and it is
 * exactly the denominator EM's gate uses. The pack's compile jar
 * (EliteMobs 10.9.10) predates it, so it is looked up by reflection
 * once; on an EliteMobs build without it the share is logged as
 * unavailable and no denominator is guessed.
 */
public final class CreditWatchListener implements Listener {

    private static final Method ENCOUNTER_MAX = lookupEncounterMax();

    private final Supplier<CreditWatchSettings> settings;
    private final Logger logger;

    public CreditWatchListener(Supplier<CreditWatchSettings> settings, Logger logger) {
        this.settings = settings;
        this.logger = logger;
    }

    /** True when the running EliteMobs exposes getEncounterMaxHealth(). */
    public static boolean encounterMaxAvailable() {
        return ENCOUNTER_MAX != null;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onEliteMobDeath(EliteMobDeathEvent event) {
        CreditWatchCore.Outcome outcome;
        try {
            outcome = CreditWatchCore.evaluate(settings.get(), () -> read(event.getEliteEntity()));
        } catch (Throwable t) {
            logger.warning(CreditWatchCore.TAG + " could not read this boss death ("
                    + t.getClass().getSimpleName() + ": " + t.getMessage() + "); nothing logged for it");
            return;
        }
        for (String line : outcome.logLines()) logger.info(line);
        for (CreditWatchCore.Warning w : outcome.warnings()) {
            try {
                Player p = w.uuid() == null ? null : Bukkit.getPlayer(w.uuid());
                if (p != null && p.isOnline()) p.sendMessage(TextUtil.component(w.message()));
            } catch (Throwable t) {
                logger.warning(CreditWatchCore.TAG + " could not message " + w.playerName()
                        + ": " + t.getMessage());
            }
        }
    }

    /** Builds the plain-value snapshot; cheap checks first, damagers last. */
    static DeathSnapshot read(EliteEntity elite) {
        if (!(elite instanceof InstancedBossEntity boss)) {
            return new DeathSnapshot("", "", false, false, null, null, "", List.of());
        }
        CustomBossesConfigFields fields = boss.getCustomBossesConfigFields();
        String id = fields == null || fields.getFilename() == null ? "" : fields.getFilename();
        String name = TextUtil.plain(boss.getName());
        boolean classLoot = fields != null && fields.isClassLoot();
        if (!classLoot) {
            return new DeathSnapshot(id, name, true, false, null, null, "", List.of());
        }
        Boolean global;
        try {
            global = ClassLootSettingsConfig.enabled();
        } catch (Throwable t) {
            global = null; // unreadable: do not block on it
        }
        if (Boolean.FALSE.equals(global)) {
            return new DeathSnapshot(id, name, true, true, false, null, "", List.of());
        }

        Double encounterMax = null;
        String source;
        if (ENCOUNTER_MAX == null) {
            source = "unavailable(no-getEncounterMaxHealth-in-this-EliteMobs)";
        } else {
            try {
                Object v = ENCOUNTER_MAX.invoke(boss);
                encounterMax = v instanceof Number n ? n.doubleValue() : null;
                source = boss.getPhaseBossEntity() != null ? "phase-encounter-max" : "max-health";
                if (!ShareMath.usableDenominator(encounterMax)) {
                    source = "unavailable(non-positive-or-non-finite)";
                }
            } catch (Throwable t) {
                encounterMax = null;
                source = "unavailable(" + t.getClass().getSimpleName() + ")";
            }
        }

        LockoutContext lc = LockoutContext.of(boss);
        List<DeathSnapshot.Damager> rows = new ArrayList<>();
        Map<Player, Double> damagers = boss.getDamagers();
        if (damagers != null) {
            for (Map.Entry<Player, Double> e : new ArrayList<>(damagers.entrySet())) {
                Player p = e.getKey();
                if (p == null) continue;
                rows.add(new DeathSnapshot.Damager(p.getName(), p.getUniqueId(), e.getValue(),
                        lc.stateOf(p)));
            }
        }
        return new DeathSnapshot(id, name, true, true, global, encounterMax, source, rows);
    }

    /**
     * Mirrors EM's DungeonBossLockoutHandler (10.9.29): no dungeon
     * instance, no content package, or lockout minutes &lt;= 0 means no
     * lockout is written; otherwise every damager not already locked
     * gets a fresh one, and the already-locked are recorded in
     * InstancedBossEntity.getLockoutPlayers().
     */
    private record LockoutContext(boolean known, boolean writes, Set<Player> alreadyLocked) {
        static LockoutContext of(InstancedBossEntity boss) {
            try {
                DungeonInstance di = boss.getDungeonInstance();
                if (di == null) return new LockoutContext(true, false, Set.of());
                ContentPackagesConfigFields cp = di.getContentPackagesConfigFields();
                if (cp == null || cp.getDungeonLockoutMinutes() <= 0) {
                    return new LockoutContext(true, false, Set.of());
                }
                Set<Player> locked = boss.getLockoutPlayers();
                return new LockoutContext(true, true, locked == null ? Set.of() : locked);
            } catch (Throwable t) {
                return new LockoutContext(false, false, Set.of());
            }
        }

        DeathSnapshot.Lockout stateOf(Player p) {
            if (!known) return DeathSnapshot.Lockout.UNKNOWN;
            if (!writes) return DeathSnapshot.Lockout.NONE;
            try {
                if (alreadyLocked.contains(p)) return DeathSnapshot.Lockout.ALREADY_LOCKED;
                // EM skips NPC-tagged players when writing lockouts.
                if (p.hasMetadata("NPC")) return DeathSnapshot.Lockout.NONE;
            } catch (Throwable t) {
                return DeathSnapshot.Lockout.UNKNOWN;
            }
            return DeathSnapshot.Lockout.FRESH;
        }
    }

    private static Method lookupEncounterMax() {
        try {
            Method m = CustomBossEntity.class.getMethod("getEncounterMaxHealth");
            Class<?> rt = m.getReturnType();
            return rt == double.class || rt == Double.class ? m : null;
        } catch (Throwable t) {
            return null;
        }
    }
}
