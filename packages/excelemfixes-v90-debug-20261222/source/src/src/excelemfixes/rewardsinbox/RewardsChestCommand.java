package excelemfixes.rewardsinbox;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.function.Consumer;
import java.util.logging.Logger;

/**
 * /rewardschest (and its quiet alias /bossrewards) opens the Rewards
 * Inbox (v87). The command belongs to ExcelBossTrial, whose files are
 * never edited: at runtime its PluginCommand's executor is wrapped —
 * the original executor is kept, a player typing the bare command
 * (or a menu button running it) lands in the inbox, anything else
 * (arguments, console) goes to BossTrial exactly as before, and the
 * rewards-chest provider opens BossTrial's own chest screen through
 * the kept original. Disabling the inbox module puts the original
 * executor back.
 *
 * A wrapper (not a chat-command listener) so the redirect also covers
 * commands run on a player's behalf — the Excel menu's "My Boss
 * Rewards" button runs "[player] bossrewards", which never fires a
 * chat-command event.
 */
public final class RewardsChestCommand implements CommandExecutor {

    private static volatile RewardsChestCommand installed;

    private final PluginCommand command;
    private final CommandExecutor original;
    private final Consumer<Player> openInbox;

    private RewardsChestCommand(PluginCommand command, CommandExecutor original,
                                Consumer<Player> openInbox) {
        this.command = command;
        this.original = original;
        this.openInbox = openInbox;
    }

    /** BossTrial's rewards chest command, or null when BossTrial is absent/off. */
    static PluginCommand bossTrialCommand() {
        Plugin bt = Bukkit.getPluginManager().getPlugin("ExcelBossTrial");
        if (!(bt instanceof JavaPlugin jp) || !bt.isEnabled()) return null;
        return jp.getCommand("rewardschest");
    }

    /** Wraps BossTrial's executor (idempotent). True when the wrap is in place. */
    static synchronized boolean install(Consumer<Player> openInbox, Logger log) {
        PluginCommand cmd = bossTrialCommand();
        if (cmd == null) return false;
        CommandExecutor current = cmd.getExecutor();
        if (current instanceof RewardsChestCommand) return true;
        RewardsChestCommand wrap = new RewardsChestCommand(cmd, current, openInbox);
        cmd.setExecutor(wrap);
        installed = wrap;
        if (log != null) {
            log.info("Rewards Inbox: /rewardschest (and /bossrewards) now open the inbox;"
                    + " the rewards chest itself still opens from inside it.");
        }
        return true;
    }

    /** Restores BossTrial's own executor if our wrap is still the live one. */
    static synchronized void uninstall() {
        RewardsChestCommand wrap = installed;
        installed = null;
        if (wrap == null) return;
        try {
            if (wrap.command.getExecutor() == wrap) wrap.command.setExecutor(wrap.original);
        } catch (RuntimeException ignored) {
            // BossTrial already gone; nothing to restore.
        }
    }

    /** BossTrial disabled under us: forget the wrap (its command object is dead). */
    static synchronized void forget() {
        installed = null;
    }

    /**
     * Opens BossTrial's own rewards chest screen for the player —
     * through the original executor when our wrap is installed, or
     * the live executor when it is not. Main thread.
     */
    static boolean openBossTrialChest(Player player, Logger log) {
        PluginCommand cmd = bossTrialCommand();
        if (cmd == null) return false;
        CommandExecutor exec = cmd.getExecutor();
        if (exec instanceof RewardsChestCommand wrap) exec = wrap.original;
        if (exec == null) return false;
        try {
            return exec.onCommand(player, cmd, "rewardschest", new String[0]);
        } catch (Throwable t) {
            if (log != null) log.warning("Rewards Inbox: the rewards chest failed to open for "
                    + player.getName() + ": " + t);
            return false;
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (sender instanceof Player player && args.length == 0) {
            openInbox.accept(player);
            return true;
        }
        return original != null && original.onCommand(sender, cmd, label, args);
    }
}
