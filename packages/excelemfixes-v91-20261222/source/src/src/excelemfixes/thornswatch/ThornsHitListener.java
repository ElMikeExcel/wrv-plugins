package excelemfixes.thornswatch;

import com.magmaguy.elitemobs.api.EliteMobDamagedByPlayerEvent;
import com.magmaguy.elitemobs.config.custombosses.CustomBossesConfigFields;
import com.magmaguy.elitemobs.entitytracker.EntityTracker;
import com.magmaguy.elitemobs.mobconstructor.EliteEntity;
import com.magmaguy.elitemobs.mobconstructor.custombosses.CustomBossEntity;
import com.magmaguy.elitemobs.mobconstructor.custombosses.PhaseBossEntity;
import excelemfixes.shared.TextUtil;
import excelemfixes.thornswatch.ThornsWatchLines.Hit;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;

import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.logging.Logger;

/**
 * The only class of this module that references EliteMobs API types.
 * It is loaded and registered only when EliteMobs is present and
 * enabled (see {@link ThornsHitWatchModule}).
 *
 * Layer A: EliteMobDamagedByPlayerEvent at MONITOR. Its getDamage() at
 * MONITOR is the value EliteMobs' filter reads back (after every
 * listener) for the dragon DYING-branch check, so this layer is the
 * guaranteed capture for EliteMobs' synthetic thorns hit.
 *
 * Layer B: Bukkit EntityDamageByEntityEvent and EntityDamageEvent at
 * MONITOR, for victims EliteMobs tracks as elites. EntityDamageByEntityEvent
 * has no HandlerList of its own (it shares EntityDamageEvent's), so the
 * EntityDamageEvent handler skips EntityDamageByEntityEvent instances:
 * each Bukkit event is logged once.
 *
 * DIRECT binding. javap shows the same members in the pack's compile
 * jar (EliteMobs 10.9.10) and the publisher jar (10.9.29, SHA-256
 * 5bad7574...a7c1):
 *   EliteMobDamagedByPlayerEvent.getEliteMobEntity() / getEntity() /
 *     getPlayer() / getEntityDamageByEntityEvent() / getDamage() /
 *     isCancelled() / isCriticalStrike() / getClassAbilityBonusDamage()
 *   EntityTracker.getEliteMobEntity(Entity)  (static lookup)
 *   EliteEntity.getName() / getHealth() / getMaxHealth() /
 *     getLivingEntity() / isDying()
 *   CustomBossEntity.getCustomBossesConfigFields() / getPhaseBossEntity()
 *   PhaseBossEntity.getBossPhases(); PhaseBossEntity.BossPhase field
 *     customBossesConfigFields
 *   CustomBossesConfigFields.getFilename()
 *
 * READ-ONLY CAVEAT (as in dragon-vanish-debug): EliteEntity.getHealth()
 * falls through to EliteMobs' own max-health setter when the elite has
 * no living entity and no cached health. This class calls getHealth()
 * only while getLivingEntity() is non-null; then it is a plain read of
 * the living entity's health, the same value EliteMobs' dragon branch
 * reads (livingEntity.getHealth()). Otherwise it prints
 * "unavailable(no-living-entity)".
 *
 * OBSERVABILITY ONLY: every handler is at MONITOR and only reads.
 */
final class ThornsHitListener implements Listener {

    private static final long WARN_WINDOW_MS = 60_000L;

    private final Supplier<ThornsWatchSettings> settings;
    private final Logger logger;
    private long lastWarnAt = Long.MIN_VALUE;
    private int heldWarnings;

    ThornsHitListener(Supplier<ThornsWatchSettings> settings, Logger logger) {
        this.settings = settings;
        this.logger = logger;
    }

    /** Elite identity, read once per event. */
    private record Identity(String name, String file, String phase, boolean dragon, boolean phaseBoss) {}

    /** Tracked HP (null when unavailable) with the reason. */
    private record HpRead(Double hp, String note) {}

    // ---- Layer A ----

    @EventHandler(priority = EventPriority.MONITOR)
    public void onEliteDamagedByPlayer(EliteMobDamagedByPlayerEvent event) {
        try {
            ThornsWatchSettings s = settings.get();
            if (s == null || !s.enabled()) return;
            EliteEntity elite = event.getEliteMobEntity();
            EntityDamageByEntityEvent source = event.getEntityDamageByEntityEvent();
            String cause = ThornsReads.cause(source);
            Identity id = identity(elite, event.getEntity());
            if (!ThornsWatchLines.inScope(s.scope(), id.dragon(), id.phaseBoss(), ThornsWatchLines.isThorns(cause))) return;
            Player player = event.getPlayer();
            double damage = event.getDamage();
            HpRead hp = trackedHp(elite);
            Boolean crit = null;
            try {
                crit = event.isCriticalStrike();
            } catch (Throwable ignored) {
                // left as "-"
            }
            Double bonus = null;
            try {
                bonus = event.getClassAbilityBonusDamage();
            } catch (Throwable ignored) {
                // left as "-"
            }
            Hit hit = new Hit("A", ThornsReads.tick(), ThornsReads.now(), cause, id.name(), id.file(), id.phase(),
                    id.dragon(), player == null ? null : player.getName(), null, damage, null,
                    hp.hp(), hp.note(), maxHp(elite), ThornsReads.totalThorns(player), crit, bonus,
                    event.isCancelled(), dying(elite));
            emit(hit);
        } catch (Throwable t) {
            warn("layer A", t);
        }
    }

    // ---- Layer B ----

    @EventHandler(priority = EventPriority.MONITOR)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        bukkitLayer(event, event.getDamager());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onEntityDamage(EntityDamageEvent event) {
        if (event instanceof EntityDamageByEntityEvent) return; // logged by onEntityDamageByEntity
        bukkitLayer(event, null);
    }

    private void bukkitLayer(EntityDamageEvent event, Entity damager) {
        try {
            ThornsWatchSettings s = settings.get();
            if (s == null || !s.enabled()) return;
            Entity victim = event.getEntity();
            EliteEntity elite = victim == null ? null : EntityTracker.getEliteMobEntity(victim);
            if (elite == null) return;
            String cause = ThornsReads.cause(event);
            Identity id = identity(elite, victim);
            if (!ThornsWatchLines.inScope(s.scope(), id.dragon(), id.phaseBoss(), ThornsWatchLines.isThorns(cause))) return;
            Double base = null;
            try {
                base = event.getOriginalDamage(EntityDamageEvent.DamageModifier.BASE);
            } catch (Throwable ignored) {
                // left as "-"
            }
            Double fin = null;
            try {
                fin = event.getFinalDamage();
            } catch (Throwable ignored) {
                // left as "-"
            }
            HpRead hp = trackedHp(elite);
            Hit hit = new Hit("B", ThornsReads.tick(), ThornsReads.now(), cause, id.name(), id.file(), id.phase(),
                    id.dragon(), ThornsReads.describeDamager(damager), base, event.getDamage(), fin,
                    hp.hp(), hp.note(), maxHp(elite), ThornsReads.totalThorns(ThornsReads.owningPlayer(damager)),
                    null, null, event.isCancelled(), dying(elite));
            emit(hit);
        } catch (Throwable t) {
            warn("layer B", t);
        }
    }

    private void emit(Hit hit) {
        logger.info(ThornsWatchLines.hitLine(hit));
        if (ThornsWatchLines.entersDying(hit.hp(), hit.damage())) {
            logger.warning(ThornsWatchLines.dyingEntryLine(hit));
        }
    }

    // ---- reads ----

    /** getHealth() only when it is a pure read (see the class note). */
    private static HpRead trackedHp(EliteEntity elite) {
        try {
            if (elite == null) return new HpRead(null, "not-elite");
            if (elite.getLivingEntity() == null) return new HpRead(null, "no-living-entity");
            return new HpRead(elite.getHealth(), null);
        } catch (Throwable t) {
            return new HpRead(null, t.getClass().getSimpleName());
        }
    }

    private static Double maxHp(EliteEntity elite) {
        try {
            return elite == null ? null : elite.getMaxHealth();
        } catch (Throwable t) {
            return null;
        }
    }

    private static Boolean dying(EliteEntity elite) {
        try {
            return elite == null ? null : elite.isDying();
        } catch (Throwable t) {
            return null;
        }
    }

    private static Identity identity(EliteEntity elite, Entity eventEntity) {
        String name = null;
        String file = null;
        String phase = null;
        boolean phaseBoss = false;
        boolean dragon = eventEntity instanceof EnderDragon;
        try {
            if (elite != null) {
                name = TextUtil.plain(elite.getName());
                if (elite.getLivingEntity() instanceof EnderDragon) dragon = true;
            }
        } catch (Throwable ignored) {
            // keep what was read
        }
        try {
            if (elite instanceof CustomBossEntity cb) {
                CustomBossesConfigFields cfg = cb.getCustomBossesConfigFields();
                file = cfg == null ? null : cfg.getFilename();
                PhaseBossEntity pbe = cb.getPhaseBossEntity();
                if (pbe != null) {
                    phaseBoss = true;
                    phase = phaseNumber(pbe.getBossPhases(), cfg, file);
                }
            }
        } catch (Throwable ignored) {
            // keep what was read
        }
        return new Identity(name, file, phase, dragon, phaseBoss);
    }

    /**
     * 1-based index of the elite's own config in the phase list
     * (EliteMobs puts phase 1 first and sorts by health fraction,
     * descending), or "?" when it cannot be matched.
     */
    private static String phaseNumber(List<PhaseBossEntity.BossPhase> phases, CustomBossesConfigFields cfg, String file) {
        if (phases == null) return "?";
        for (int i = 0; i < phases.size(); i++) {
            PhaseBossEntity.BossPhase bp = phases.get(i);
            if (bp == null) continue;
            CustomBossesConfigFields f = bp.customBossesConfigFields;
            if (f == null) continue;
            if (f == cfg) return String.valueOf(i + 1);
            if (file != null && Objects.equals(file, f.getFilename())) return String.valueOf(i + 1);
        }
        return "?";
    }

    /** At most one warning line per minute, with a count of the ones held back. */
    private void warn(String where, Throwable t) {
        try {
            long now = System.currentTimeMillis();
            if (lastWarnAt != Long.MIN_VALUE && now - lastWarnAt < WARN_WINDOW_MS) {
                heldWarnings++;
                return;
            }
            lastWarnAt = now;
            int held = heldWarnings;
            heldWarnings = 0;
            logger.warning(ThornsWatchLines.TAG + " read failed in " + where + ": "
                    + t.getClass().getSimpleName() + ": " + t.getMessage()
                    + (held > 0 ? " (" + held + " more held back in the last minute)" : ""));
        } catch (Throwable ignored) {
            // logging itself failed; the server event must still proceed
        }
    }
}
