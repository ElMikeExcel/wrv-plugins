package excelemfixes.gearsets.vault;

import com.magmaguy.elitemobs.api.EliteMobDeathEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

/**
 * The only Vault class that touches EliteMobs types - isolated
 * so the module registers it only when EliteMobs is present
 * (the GearSetQuestListener shape). Forwards the killer + the
 * elite's display name to the Vault service for kill banking.
 * Only custom bosses bank (a farmable set's boss is always a
 * custom boss); trash elites never match a def's boss name, so
 * the service's name match is the gate.
 */
public final class VaultKillListener implements Listener {

    private final VaultService service;

    public VaultKillListener(VaultService service) {
        this.service = service;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEliteDeath(EliteMobDeathEvent event) {
        if (event.getEliteEntity() == null || event.getEntityDeathEvent() == null
                || event.getEntityDeathEvent().getEntity() == null) return;
        Player killer = event.getEntityDeathEvent().getEntity().getKiller();
        if (killer == null) return;
        String name = event.getEliteEntity().getName();
        if (name == null || name.isBlank()) return;
        service.onBossKilled(killer, name);
    }
}
