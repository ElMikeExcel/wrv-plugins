package excelair;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * ExcelAir: a server-side underwater air meter on the action bar.
 *
 * Vanilla shows a submerged player's remaining air only as the
 * bubble row in the stock HUD. Clients whose HUD replaces the stock
 * one (modded HUDs) may show no air indicator at all, and on every
 * client the bubbles are easy to miss mid-fight. The action bar is
 * rendered by the server for every client — vanilla, modded HUD and
 * Bedrock (Geyser maps it) alike — so the meter lives there.
 *
 * While a player's head is underwater the meter is refreshed every
 * config refresh-ticks; when they surface, sending stops and the
 * action bar fades on its own. Players can opt out with /air; the
 * opt-outs persist in optouts.yml in this plugin's data folder.
 */
public final class ExcelAir extends JavaPlugin implements CommandExecutor {

    private boolean enabled;
    private long refreshTicks;
    private int barLength;
    private int warnPercent;
    private int criticalPercent;
    private boolean showSeconds;

    private final Set<UUID> optOuts = new HashSet<>();
    private File optOutFile;
    private BukkitTask task;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        reloadSettings();
        loadOptOuts();
        var cmd = getCommand("air");
        if (cmd != null) {
            cmd.setExecutor(this);
        }
        if (enabled) {
            startTask();
        }
        getLogger().info("ExcelAir ready (enabled=" + enabled
                + ", refresh=" + refreshTicks + " ticks, bar=" + barLength
                + ", warn<=" + warnPercent + "%, critical<=" + criticalPercent
                + "%, opt-outs=" + optOuts.size() + ")");
    }

    @Override
    public void onDisable() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    private void reloadSettings() {
        reloadConfig();
        enabled = getConfig().getBoolean("enabled", true);
        refreshTicks = Math.max(1L, getConfig().getLong("refresh-ticks", 4L));
        barLength = Math.max(1, getConfig().getInt("bar-length", 10));
        warnPercent = getConfig().getInt("warn-percent", 50);
        criticalPercent = getConfig().getInt("critical-percent", 30);
        showSeconds = getConfig().getBoolean("show-seconds", true);
    }

    private void startTask() {
        task = getServer().getScheduler().runTaskTimer(this, this::tick,
                refreshTicks, refreshTicks);
    }

    private void tick() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (optOuts.contains(player.getUniqueId())) continue;
            GameMode mode = player.getGameMode();
            if (mode == GameMode.CREATIVE || mode == GameMode.SPECTATOR) continue;
            if (player.isDead()) continue;
            // Water breathing means the air supply never drains;
            // a pinned full meter would be noise.
            if (player.hasPotionEffect(PotionEffectType.WATER_BREATHING)) continue;
            if (!headUnderwater(player)) continue;
            AirBar.Rendered rendered = AirBar.render(
                    player.getRemainingAir(), player.getMaximumAir(),
                    barLength, warnPercent, criticalPercent, showSeconds);
            NamedTextColor color = switch (rendered.level()) {
                case OK -> NamedTextColor.AQUA;
                case WARN -> NamedTextColor.YELLOW;
                case CRITICAL -> NamedTextColor.RED;
            };
            player.sendActionBar(Component.text(rendered.text(), color));
        }
    }

    private static boolean headUnderwater(Player player) {
        Block eyeBlock = player.getEyeLocation().getBlock();
        Material type = eyeBlock.getType();
        return type == Material.WATER || type == Material.BUBBLE_COLUMN;
    }

    // ------------------------------------------------------------ /air

    @Override
    public boolean onCommand(CommandSender sender, Command command,
                             String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("The air meter toggle is player-only.");
            return true;
        }
        if (!enabled) {
            player.sendMessage(Component.text(
                    "The air meter is disabled in the server config.",
                    NamedTextColor.RED));
            return true;
        }
        UUID id = player.getUniqueId();
        boolean nowOn;
        if (optOuts.remove(id)) {
            nowOn = true;
        } else {
            optOuts.add(id);
            nowOn = false;
        }
        saveOptOuts();
        player.sendMessage(Component.text(
                "Air meter: " + (nowOn ? "ON" : "OFF"),
                nowOn ? NamedTextColor.GREEN : NamedTextColor.GRAY));
        return true;
    }

    // ------------------------------------------------------------ opt-outs

    private void loadOptOuts() {
        optOutFile = new File(getDataFolder(), "optouts.yml");
        optOuts.clear();
        if (!optOutFile.exists()) return;
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(optOutFile);
        for (String raw : yml.getStringList("opted-out")) {
            try {
                optOuts.add(UUID.fromString(raw));
            } catch (IllegalArgumentException ignored) {
                getLogger().warning("Skipping bad opt-out UUID: " + raw);
            }
        }
    }

    private void saveOptOuts() {
        YamlConfiguration yml = new YamlConfiguration();
        List<String> list = new ArrayList<>();
        for (UUID id : optOuts) {
            list.add(id.toString());
        }
        yml.set("opted-out", list);
        try {
            yml.save(optOutFile);
        } catch (IOException e) {
            getLogger().log(java.util.logging.Level.WARNING,
                    "Could not save opt-outs", e);
        }
    }
}
