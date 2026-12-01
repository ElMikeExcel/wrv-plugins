package excelemfixes.gearsets.grant;

import com.magmaguy.elitemobs.api.QuestCompleteEvent;
import com.magmaguy.elitemobs.quests.CustomQuest;
import com.magmaguy.elitemobs.quests.Quest;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

/**
 * The only grant class that touches EliteMobs types - isolated
 * so the module can register it only when EliteMobs is present
 * (the questxp QuestXpListener shape). Forwards the completing
 * player + the quest's config filename to the grant service.
 */
public final class GearSetQuestListener implements Listener {

    private final GearSetGrantService service;

    public GearSetQuestListener(GearSetGrantService service) {
        this.service = service;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onQuestComplete(QuestCompleteEvent event) {
        Player player = event.getPlayer();
        Quest quest = event.getQuest();
        if (player == null || quest == null) return;
        if (quest instanceof CustomQuest customQuest) {
            service.onQuestFileCompleted(player, customQuest.getConfigurationFilename());
        }
    }
}
