package com.winkreyes.exceltestgear;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** ExcelTestGear — tester-only TEST GEAR for server proofs.
 *  /testgear give|clear|status, tester-locked by config list + permission. */
public final class ExcelTestGear extends JavaPlugin {
    private GearFactory factory;
    private GearGuard guard;
    private final Set<String> testerNames = new HashSet<>();
    private final Set<UUID> testerUuids = new HashSet<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadTesters();
        factory = new GearFactory(this);
        guard = new GearGuard(this, factory);
        getServer().getPluginManager().registerEvents(guard, this);
        long period = Math.max(20L, getConfig().getLong("sweep-period-ticks", 100L));
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) guard.sweep(p);
        }, period, period);
        getLogger().info("ExcelTestGear enabled (gear rev " + GearFactory.gearRevision()
                + ", testers: " + testerNames.size() + " names / " + testerUuids.size() + " uuids)");
    }

    private void loadTesters() {
        testerNames.clear();
        testerUuids.clear();
        for (String n : getConfig().getStringList("testers.names")) testerNames.add(n.toLowerCase());
        for (String u : getConfig().getStringList("testers.uuids")) {
            try { testerUuids.add(UUID.fromString(u.trim())); }
            catch (IllegalArgumentException e) { getLogger().warning("Bad tester UUID in config: " + u); }
        }
    }

    public boolean isTester(Player player) {
        return player.hasPermission("exceltestgear.use")
                || testerUuids.contains(player.getUniqueId())
                || testerNames.contains(player.getName().toLowerCase());
    }

    public double armorDamageMultiplier() {
        double m = getConfig().getDouble("armor-damage-multiplier", 0.01);
        return Math.min(1.0, Math.max(0.0, m));
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("[TEST GEAR] Players only.");
            return true;
        }
        if (!isTester(player)) {
            player.sendMessage("[TEST GEAR] Locked to tester accounts.");
            return true;
        }
        String sub = args.length == 0 ? "give" : args[0].toLowerCase();
        switch (sub) {
            case "give" -> {
                List<ItemStack> set = factory.fullSet();
                for (ItemStack item : set) {
                    var leftover = player.getInventory().addItem(item);
                    leftover.values().forEach(i -> player.getWorld().dropItemNaturally(player.getLocation(), i));
                }
                // Plain, untagged ammo on purpose: the lock protects the bow, not the arrows.
                var arrowLeftover = player.getInventory().addItem(new ItemStack(Material.ARROW, 64));
                arrowLeftover.values().forEach(i -> player.getWorld().dropItemNaturally(player.getLocation(), i));
                player.sendMessage("[TEST GEAR] Full test set given: sword + bow + 4 armor pieces + 64 arrows (rev "
                        + GearFactory.gearRevision() + "). Stage the sword or bow in hand or select its hotbar slot.");
            }
            case "clear", "remove" -> {
                int removed = 0;
                var inv = player.getInventory();
                ItemStack[] contents = inv.getContents();
                for (int i = 0; i < contents.length; i++) {
                    if (factory.isTestGear(contents[i])) { inv.setItem(i, null); removed++; }
                }
                player.sendMessage("[TEST GEAR] Removed " + removed + " test item(s).");
            }
            case "status" -> {
                int held = 0;
                for (ItemStack i : player.getInventory().getContents()) if (factory.isTestGear(i)) held++;
                player.sendMessage("[TEST GEAR] You are a tester. Tagged items on you: " + held
                        + ". Armor damage multiplier: " + armorDamageMultiplier() + ".");
            }
            default -> player.sendMessage("[TEST GEAR] Usage: /testgear give|clear|status");
        }
        return true;
    }
}
