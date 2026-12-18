package excelemfixes.bedrockabilities;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Join/quit wiring for the guide-text leg (ExcelEMFixes
 * v39): on join the runtime resolves the player's standing
 * style and installs the packet handler when it is
 * non-stock; on quit the handler is removed and the
 * runtime state dropped. Everything else (fire stamps,
 * toggle refreshes) reaches the runtime through the
 * module's own paths.
 */
public final class GuideTextListener implements Listener {

    private final GuideTextRuntime runtime;

    public GuideTextListener(GuideTextRuntime runtime) {
        this.runtime = runtime;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        runtime.onJoin(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        GuideTextBridge.remove(event.getPlayer());
        runtime.onQuit(event.getPlayer().getUniqueId());
    }
}
