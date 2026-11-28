package exceltestmode.hooks;

import com.magmaguy.elitemobs.api.EliteMobDeathEvent;
import com.magmaguy.elitemobs.api.EliteSkillXpGainEvent;
import com.magmaguy.elitemobs.mobconstructor.EliteEntity;
import exceltestmode.GainGate;
import exceltestmode.GainLogFormat;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * EliteMobs gain suppression (API as shipped in
 * EliteMobs 10.9.17, the live version; the classes
 * below were read from that jar). Loaded and
 * registered ONLY when the EliteMobs plugin is
 * present and enabled (the main class checks first).
 *
 * SKILL XP — a real cancellable event exists:
 * EliteSkillXpGainEvent fires before a skill XP award
 * is committed, carrying the player, the skill and
 * the exact long amount. Cancelling suppresses the
 * award and its feedback; the amount is logged
 * verbatim. This is the clean half.
 *
 * KILL REWARDS (loot items + currency) — NO
 * cancellable event exists, and this class does not
 * pretend otherwise. EliteMobDeathEvent is not
 * Cancellable; EliteMobs pays kill rewards inside
 * its own listener on that event (LootTables.onDeath,
 * NORMAL priority), which generates per-player loot
 * and currency from the dead elite's DAMAGERS table
 * and delivers them itself (inventory or world drop
 * for items, a direct economy credit for currency
 * loot entries) — nothing passes through a vetoable
 * event or the Bukkit death drops. What the public
 * API does expose is the damagers table itself:
 * EliteEntity.getDamagers() returns the live map,
 * and reward generation pays exactly the players in
 * it. So at LOWEST priority on EliteMobDeathEvent —
 * before EliteMobs' NORMAL-priority reward and XP
 * handlers run — a listed test player is REMOVED
 * from the damagers table of the elite they helped
 * kill. No entry, no roll: they receive no loot
 * items and no currency from that kill. The log line
 * records the exclusion with the elite's name and
 * level and the player's damage contribution, and
 * its amount is EXCLUDED — no would-have-landed
 * number exists, because the roll never happens, and
 * the log says so rather than inventing one.
 *
 * Two honest consequences, disclosed in the build
 * record: (1) the same exclusion also pre-empts
 * EliteMobs' death-awarded skill XP for that kill
 * before EliteSkillXpGainEvent can fire (its handler
 * reads the same table at NORMAL), so for a
 * test-mode kill the skill XP is blocked by
 * exclusion and its amount is not observable — the
 * XP hook above still covers every award that does
 * reach the event; (2) other EliteMobDeathEvent
 * consumers that key off the damagers table (quest
 * kill objectives among them) see the same exclusion
 * — for a player who is explicitly in test mode and
 * must gain nothing, that is the intended posture,
 * and the fight itself (damage, phases, mechanics)
 * is untouched.
 *
 * VANILLA DROPS: the dead mob's stock drops ride the
 * Bukkit EntityDeathEvent list, which EliteMobs
 * itself clears for non-vanilla-loot elites. When a
 * listed test player is the killer AND was the sole
 * damager, the drops exist only because of their
 * test kill, so the list is cleared and the exact
 * items are logged. A shared kill is never cleared —
 * a real player's drops are not ours to take.
 */
public final class EliteMobsHook implements Listener {

    private final GainGate gate;

    private EliteMobsHook(GainGate gate) {
        this.gate = gate;
    }

    /** Registers the hook; returns the listener so the plugin can unregister it. */
    public static Listener register(Plugin plugin, GainGate gate) {
        EliteMobsHook hook = new EliteMobsHook(gate);
        plugin.getServer().getPluginManager().registerEvents(hook, plugin);
        return hook;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSkillXpGain(EliteSkillXpGainEvent event) {
        try {
            if (!gate.masterOn() || !gate.emSkillXpOn()) return;
            Player player = event.getPlayer();
            if (player == null || !gate.isTestPlayer(player.getUniqueId())) return;
            long xp = event.getXp();
            if (xp <= 0) return;
            event.setCancelled(true);
            String extra = "reason=" + GainLogFormat.token(
                    String.valueOf(event.getReason()));
            EliteEntity elite = event.getEliteEntity();
            if (elite != null) {
                extra += " eliteLevel=" + elite.getLevel();
            }
            gate.record(player.getName(), player.getUniqueId(),
                    "ELITEMOBS", "SKILL_XP",
                    String.valueOf(event.getSkillType()),
                    GainLogFormat.amount(xp), extra);
        } catch (Throwable failure) {
            // Never break the source plugin's event flow.
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onEliteDeath(EliteMobDeathEvent event) {
        try {
            if (!gate.masterOn() || !gate.emKillRewardsOn()) return;
            EliteEntity elite = event.getEliteEntity();
            if (elite == null) return;
            Map<Player, Double> damagers = elite.getDamagers();
            if (damagers == null || damagers.isEmpty()) return;

            // Read the kill credit BEFORE mutating the table:
            // the vanilla-drops rule needs to know whether a
            // test player was the sole damager.
            EntityDeathEvent death = event.getEntityDeathEvent();
            Player killer = death == null || death.getEntity() == null
                    ? null : death.getEntity().getKiller();
            boolean soleTestDamager = killer != null
                    && damagers.size() == 1
                    && damagers.containsKey(killer)
                    && gate.isTestPlayer(killer.getUniqueId());

            List<Player> testDamagers = new ArrayList<>();
            for (Player damager : damagers.keySet()) {
                if (damager != null && gate.isTestPlayer(damager.getUniqueId())) {
                    testDamagers.add(damager);
                }
            }
            if (testDamagers.isEmpty()) return;

            String eliteName = elite.getName();
            int eliteLevel = elite.getLevel();
            for (Player testDamager : testDamagers) {
                Double damage = damagers.remove(testDamager);
                gate.record(testDamager.getName(), testDamager.getUniqueId(),
                        "ELITEMOBS", "KILL_REWARDS", eliteName,
                        GainLogFormat.EXCLUDED,
                        "eliteLevel=" + eliteLevel
                                + " damage=" + GainLogFormat.amount(
                                        damage == null ? 0.0 : damage)
                                + " rewards=loot+currency");
            }

            if (soleTestDamager && death != null && !death.getDrops().isEmpty()) {
                List<ItemStack> drops = death.getDrops();
                Map<String, Integer> byType = new LinkedHashMap<>();
                int total = 0;
                for (ItemStack drop : drops) {
                    if (drop == null) continue;
                    byType.merge(drop.getType().name(), drop.getAmount(),
                            Integer::sum);
                    total += drop.getAmount();
                }
                if (total > 0) {
                    List<String> entries = new ArrayList<>();
                    for (Map.Entry<String, Integer> entry : byType.entrySet()) {
                        entries.add(entry.getKey() + "x" + entry.getValue());
                    }
                    drops.clear();
                    gate.record(killer.getName(), killer.getUniqueId(),
                            "ELITEMOBS", "VANILLA_DROPS", eliteName,
                            GainLogFormat.amount((long) total),
                            "eliteLevel=" + eliteLevel
                                    + " items=" + GainLogFormat.itemSummary(entries));
                }
            }
        } catch (Throwable failure) {
            // Never break the source plugin's event flow.
        }
    }
}
