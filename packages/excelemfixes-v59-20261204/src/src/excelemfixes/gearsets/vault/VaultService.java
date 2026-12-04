package excelemfixes.gearsets.vault;

import excelemfixes.ModuleContext;
import excelemfixes.gearsets.GearSetDef;
import excelemfixes.gearsets.GearSetMath;
import excelemfixes.gearsets.grant.ClaimRouter;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.io.File;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * THE VAULT service (Mike's design, Dec 3, 2026): banks boss
 * kills per player (VaultLedger, persisted in the plugin data
 * folder, never expiring) and, on Wednesday and Sunday, opens a
 * per-boss selection box - inside the Excel menu family: ONE
 * chest GUI on both platforms (v53: the Bedrock form
 * path is gone - Geyser translates the chest inventory, and
 * only the chest shows each piece's real name + lore) rendering
 * the VaultMenuModel - where a player with 30 banked kills of a boss
 * picks ONE missing piece of that boss's farmable set. The pick
 * routes through the rewards chest via the verified ClaimRouter
 * and spends the 30 kills ONLY when the claim's landing is
 * verified; a failed route spends nothing.
 *
 * Kill credit: the killing player of a farmable set's boss
 * (matched by normalized boss display name against the shipped
 * defs). EliteMobs death events reach this service through
 * VaultKillListener, the only class touching EliteMobs types.
 */
public final class VaultService implements Listener {

    /** EliteMobs' custom-item identity stamp (spike-proven, Dec 3, 2026). */
    public static final NamespacedKey CUSTOM_ITEM_ID =
            new NamespacedKey("elitemobs", "custom_item_id");

    private static final ZoneId ZONE = ZoneId.of("America/Chicago");
    private static final String GUI_TITLE = "§6The Vault — pick a boss";
    private static final String GUI_TITLE_PIECES = "§6The Vault — pick a piece";
    private static final String GUI_TITLE_CONFIRM = "§6The Vault — confirm pick";

    private final ModuleContext ctx;
    private final Supplier<List<GearSetDef>> activeSets;
    private final ClaimRouter router;
    private final File ledgerFile;
    private VaultLedger ledger = new VaultLedger();
    private boolean ledgerBroken;
    private final Map<UUID, String> openBossByPlayer = new HashMap<>();
    private final Map<UUID, VaultConfirmFlow> confirmByPlayer = new HashMap<>();

    public VaultService(ModuleContext ctx, Supplier<List<GearSetDef>> activeSets,
                        ClaimRouter router, File dataFolder) {
        this.ctx = ctx;
        this.activeSets = activeSets;
        this.router = router;
        this.ledgerFile = new File(dataFolder, "vault-ledger.txt");
        try {
            if (ledgerFile.isFile()) {
                ledger = VaultLedger.parse(Files.readString(ledgerFile.toPath()));
            }
        } catch (Throwable t) {
            ledgerBroken = true;
            ctx.logger().severe("Vault ledger LOAD FAILED (" + t + ") - kill banking disabled.");
        }
    }

    public boolean ledgerBroken() { return ledgerBroken; }
    public int totalBanked() { return ledger.totalBanked(); }
    public int banked(UUID player, GearSetDef def) {
        return def == null ? 0 : ledger.banked(player, bossKey(def));
    }

    private static String bossKey(GearSetDef def) {
        return GearSetMath.normalize(def.bossName());
    }

    private void save() {
        try {
            Files.writeString(ledgerFile.toPath(), ledger.serialize());
        } catch (Throwable t) {
            ctx.logger().severe("Vault ledger SAVE FAILED: " + t);
        }
    }

    // ---- kill banking ----

    /** Credit a boss kill to its killer. Returns the banked total, or -1 when not a Vault boss. */
    public int onBossKilled(Player killer, String bossDisplayName) {
        if (killer == null || ledgerBroken) return -1;
        String key = GearSetMath.normalize(bossDisplayName);
        GearSetDef match = null;
        for (GearSetDef def : allFarmableDefs()) {
            if (!def.bossName().isBlank() && bossKey(def).equals(key)) { match = def; break; }
        }
        if (match == null) return -1;
        int total = ledger.recordKill(killer.getUniqueId(), key);
        save();
        if (total == VaultPolicy.PICK_COST) {
            killer.sendMessage("§6[The Vault] §fYou have banked " + total + " " + match.bossName()
                    + " kills. On Wednesday or Sunday, open §e/rewardschest vault§f to pick a missing "
                    + match.displayName() + " piece.");
        } else if (total > VaultPolicy.PICK_COST && total % VaultPolicy.PICK_COST == 0) {
            killer.sendMessage("§6[The Vault] §f" + total + " " + match.bossName()
                    + " kills banked - another Vault pick is ready (Wednesday / Sunday).");
        }
        return total;
    }

    private List<GearSetDef> allFarmableDefs() {
        List<GearSetDef> out = new ArrayList<>();
        for (GearSetDef def : activeSets.get()) if (def.farmable()) out.add(def);
        return out;
    }

    private boolean isActive(GearSetDef def) {
        for (GearSetDef active : activeSets.get()) {
            if (active.id().equals(def.id())) return active.enabled();
        }
        return false;
    }

    // ---- ownership ----

    private record Owned(List<String> names, List<String> templateIds) {}

    private Owned owned(Player player) {
        List<String> names = new ArrayList<>();
        List<String> ids = new ArrayList<>();
        List<ItemStack> items = new ArrayList<>();
        for (ItemStack item : player.getInventory().getArmorContents()) items.add(item);
        for (ItemStack item : player.getInventory().getContents()) items.add(item);
        for (ItemStack item : items) {
            if (item == null || item.getType().isAir()) continue;
            ItemMeta meta = item.getItemMeta();
            names.add(meta != null && meta.hasDisplayName() ? meta.getDisplayName() : "");
            String id = null;
            if (meta != null) {
                try {
                    id = meta.getPersistentDataContainer().get(CUSTOM_ITEM_ID, PersistentDataType.STRING);
                } catch (Throwable ignored) {
                    id = null;
                }
            }
            ids.add(id == null ? "" : id);
        }
        return new Owned(names, ids);
    }

    /** Missing slots of a set for a player, by name OR template identity. */
    public List<Integer> missingSlots(Player player, GearSetDef def) {
        Owned owned = owned(player);
        List<Integer> missing = new ArrayList<>();
        for (int slot = 0; slot < 4; slot++) {
            boolean has = false;
            for (int i = 0; i < owned.names().size(); i++) {
                if (GearSetMath.slotMatches(def, slot, owned.names().get(i), owned.templateIds().get(i))) {
                    has = true;
                    break;
                }
            }
            if (!has) missing.add(slot);
        }
        return missing;
    }

    // ---- the selection box ----

    private VaultPolicy.Gate gateFor(Player player, GearSetDef def) {
        return VaultPolicy.gate(
                VaultPolicy.isVaultDay(LocalDate.now(ZONE).getDayOfWeek()),
                isActive(def), banked(player.getUniqueId(), def), missingSlots(player, def));
    }

    private List<VaultMenuModel.BossRow> bossRows(Player player) {
        List<VaultMenuModel.BossRow> rows = new ArrayList<>();
        for (GearSetDef def : allFarmableDefs()) {
            int banked = banked(player.getUniqueId(), def);
            if (banked <= 0 && !isActive(def)) continue;
            rows.add(new VaultMenuModel.BossRow(def.id(), def.displayName(), def.bossName(),
                    banked, gateFor(player, def)));
        }
        return rows;
    }

    /** Open the Vault for a player: the chest GUI on BOTH platforms (v53). */
    public void openVault(Player player) {
        List<VaultMenuModel.BossRow> rows = bossRows(player);
        if (rows.isEmpty()) {
            player.sendMessage("§6[The Vault] §fNo banked boss kills yet. Farm a farmable set's boss - "
                    + "every kill banks, and banked kills never expire. The Vault opens on "
                    + "Wednesday and Sunday.");
            return;
        }
        confirmByPlayer.remove(player.getUniqueId());
        Inventory inv = Bukkit.createInventory(null, 54, GUI_TITLE);
        int slot = 0;
        for (VaultMenuModel.BossRow row : rows) {
            if (slot >= 45) break;
            ItemStack item = new ItemStack(row.openable() ? Material.ENDER_CHEST : Material.CHEST);
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setDisplayName("§e" + row.bossName() + " §f- " + row.setDisplayName());
                meta.setLore(List.of("§7" + row.label()));
                item.setItemMeta(meta);
            }
            inv.setItem(slot++, item);
        }
        inv.setItem(48, backItem());
        openBossByPlayer.put(player.getUniqueId(), null);
        player.openInventory(inv);
    }

    private void openBossGui(Player player, GearSetDef def) {
        List<VaultMenuModel.PieceEntry> entries =
                VaultMenuModel.pieceEntries(def, missingSlots(player, def));
        Inventory inv = Bukkit.createInventory(null, 54, GUI_TITLE_PIECES);
        int slot = 10;
        for (VaultMenuModel.PieceEntry entry : entries) {
            inv.setItem(slot, displayStack(player, def, entry));
            slot += 2;
        }
        inv.setItem(48, backItem());
        openBossByPlayer.put(player.getUniqueId(), def.id());
        player.openInventory(inv);
    }

    /**
     * The piece's display stack for the piece view and the
     * confirm screen (v53): the REAL EliteMobs stack with its
     * full name + lore intact - returned untouched (never
     * re-named, never re-lored here; players must see the real
     * description). Only when EliteMobs cannot produce the real
     * stack does the labelled fallback below stand in.
     */
    private ItemStack displayStack(Player player, GearSetDef def,
                                   VaultMenuModel.PieceEntry entry) {
        ItemStack real = EmVaultItems.realStack(
                itemFileFor(def, entry.slot()), player, ctx.logger());
        if (real != null) return real.clone();
        return fallbackStack(def, entry);
    }

    /** Labelled placeholder, used ONLY when the real stack is unavailable. */
    private ItemStack fallbackStack(GearSetDef def, VaultMenuModel.PieceEntry entry) {
        ItemStack item = new ItemStack(switch (entry.slot()) {
            case 0 -> Material.NETHERITE_HELMET;
            case 1 -> Material.NETHERITE_CHESTPLATE;
            case 2 -> Material.NETHERITE_LEGGINGS;
            default -> Material.NETHERITE_BOOTS;
        });
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName("§e" + entry.label());
            meta.setLore(List.of("§7Costs " + VaultPolicy.PICK_COST + " banked "
                    + def.bossName() + " kills.", "§7The piece waits in your rewards chest."));
            item.setItemMeta(meta);
        }
        return item;
    }

    /** The EliteMobs item file a pick of this slot routes (shared with pick()). */
    private static String itemFileFor(GearSetDef def, int slot) {
        if (def.classLootFiles().size() == 4) return def.classLootFiles().get(slot);
        if (slot >= 0 && slot < def.pieceItemFiles().size()) return def.pieceItemFiles().get(slot);
        return null;
    }

    /**
     * Open the CONFIRM screen for a tapped piece (v53, both
     * platforms): names the piece (its real stack, centre) and
     * the spend, with Confirm and Back/Cancel. Beginning the
     * confirm spends and delivers NOTHING - only the Confirm
     * click in onClick releases the pending pick to pick().
     */
    private void openConfirmGui(Player player, GearSetDef def, int slot) {
        String pieceName = def.pieceNames().get(slot);
        VaultConfirmFlow flow = confirmByPlayer.computeIfAbsent(
                player.getUniqueId(), uuid -> new VaultConfirmFlow());
        flow.begin(new VaultConfirmFlow.PendingPick(def.id(), slot, pieceName));
        Inventory inv = Bukkit.createInventory(null, 27, GUI_TITLE_CONFIRM);
        VaultMenuModel.PieceEntry entry = new VaultMenuModel.PieceEntry(
                def.id(), slot, VaultMenuModel.slotName(slot) + ": " + pieceName);
        inv.setItem(VaultConfirmFlow.DISPLAY_SLOT, displayStack(player, def, entry));
        ItemStack confirm = new ItemStack(Material.LIME_CONCRETE);
        ItemMeta confirmMeta = confirm.getItemMeta();
        if (confirmMeta != null) {
            confirmMeta.setDisplayName("§aConfirm");
            confirmMeta.setLore(List.of("§7" + VaultConfirmFlow.confirmText(pieceName, def.bossName()),
                    "§7The piece waits in your rewards chest."));
            confirm.setItemMeta(confirmMeta);
        }
        inv.setItem(VaultConfirmFlow.CONFIRM_SLOT, confirm);
        ItemStack back = new ItemStack(Material.RED_CONCRETE);
        ItemMeta backMeta = back.getItemMeta();
        if (backMeta != null) {
            backMeta.setDisplayName("§cBack - no spend");
            backMeta.setLore(List.of("§7Return to the piece view. Nothing is spent."));
            back.setItemMeta(backMeta);
        }
        inv.setItem(VaultConfirmFlow.BACK_SLOT, back);
        player.openInventory(inv);
    }

    private static ItemStack backItem() {
        ItemStack item = new ItemStack(Material.ARROW);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName("§fBack");
            item.setItemMeta(meta);
        }
        return item;
    }

    private GearSetDef defById(String setId) {
        for (GearSetDef def : allFarmableDefs()) if (def.id().equals(setId)) return def;
        return null;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        String title = event.getView().getTitle();
        boolean bossView = GUI_TITLE.equals(title);
        boolean pieceView = GUI_TITLE_PIECES.equals(title);
        boolean confirmView = GUI_TITLE_CONFIRM.equals(title);
        if (!bossView && !pieceView && !confirmView) return;
        event.setCancelled(true);
        int raw = event.getRawSlot();
        if (confirmView) {
            VaultConfirmFlow flow = confirmByPlayer.get(player.getUniqueId());
            VaultConfirmFlow.PendingPick pending = flow == null ? null : flow.pending();
            if (pending == null) { player.closeInventory(); return; }
            GearSetDef def = defById(pending.setId());
            if (def == null) { flow.clear(); player.closeInventory(); return; }
            switch (VaultConfirmFlow.actionForSlot(raw)) {
                case CONFIRM -> {
                    // The ONLY path from a piece tap to a pick:
                    // confirm() releases the pending pick exactly
                    // once; pick() itself spends only on a verified
                    // claim landing.
                    VaultConfirmFlow.PendingPick released = flow.confirm();
                    if (released != null) pick(player, def, released.slot());
                }
                case BACK -> {
                    // Back/Cancel: clear the pending pick, spend
                    // nothing, return to the piece view.
                    flow.cancel();
                    openBossGui(player, def);
                }
                default -> { /* display stack + filler: inert */ }
            }
            return;
        }
        if (raw == 48) {
            if (pieceView) openVault(player); else player.closeInventory();
            return;
        }
        if (bossView) {
            List<VaultMenuModel.BossRow> rows = bossRows(player);
            if (raw < 0 || raw >= rows.size()) return;
            VaultMenuModel.BossRow row = rows.get(raw);
            GearSetDef def = defById(row.setId());
            if (def == null) return;
            if (!row.openable()) {
                player.sendMessage("§6[The Vault] §f" + row.label());
                return;
            }
            openBossGui(player, def);
        } else {
            String setId = openBossByPlayer.get(player.getUniqueId());
            GearSetDef def = setId == null ? null : defById(setId);
            if (def == null) return;
            List<VaultMenuModel.PieceEntry> entries =
                    VaultMenuModel.pieceEntries(def, missingSlots(player, def));
            int idx = (raw - 10) / 2;
            if (raw < 10 || (raw - 10) % 2 != 0 || idx < 0 || idx >= entries.size()) return;
            // v53: a piece tap opens the CONFIRM screen only -
            // nothing spends or delivers until Confirm is clicked.
            openConfirmGui(player, def, entries.get(idx).slot());
        }
    }

    // ---- the pick ----

    /** Attempt one Vault pick. Spends kills only on a verified claim landing. */
    public void pick(Player player, GearSetDef def, int slot) {
        // Thread rule: pick() is main-thread-only Bukkit API -
        // inventory reads in gateFor/missingSlots,
        // player.closeInventory(), sendMessage, and ClaimRouter's
        // Bukkit.dispatchCommand. Since v53 the only entry is the
        // chest-GUI click path (InventoryClickEvent, main thread);
        // the Bedrock form path that produced Finding F2 is gone.
        // The off-thread re-dispatch below is retained purely as a
        // defensive guard so no future caller can re-open F2.
        if (!Bukkit.isPrimaryThread()) {
            FormCallbackDispatch.dispatch(false,
                    task -> Bukkit.getScheduler().runTask(ctx.plugin(), task),
                    () -> pick(player, def, slot));
            return;
        }
        VaultPolicy.Gate gate = gateFor(player, def);
        if (gate != VaultPolicy.Gate.OPEN) {
            player.sendMessage("§6[The Vault] §fThat pick is not open: "
                    + new VaultMenuModel.BossRow(def.id(), def.displayName(), def.bossName(),
                            banked(player.getUniqueId(), def), gate).label());
            return;
        }
        if (!missingSlots(player, def).contains(slot)) {
            player.sendMessage("§6[The Vault] §fYou already have that piece.");
            return;
        }
        if (router.hasPendingFor(player.getUniqueId())) {
            player.sendMessage("§6[The Vault] §fA rewards-chest delivery is still being verified - "
                    + "give it a few seconds and try again.");
            return;
        }
        String itemFile = itemFileFor(def, slot);
        UUID uuid = player.getUniqueId();
        String key = bossKey(def);
        player.closeInventory();
        player.sendMessage("§6[The Vault] §fSending your pick to your rewards chest...");
        router.route(uuid, player.getName(), itemFile, new ClaimRouter.Callback() {
            @Override public void onLanded() {
                boolean spent = ledger.spend(uuid, key, VaultPolicy.PICK_COST);
                save();
                ctx.logger().info("VAULT pick player=" + player.getName() + " set=" + def.id()
                        + " slot=" + slot + " item=" + itemFile + " spent=" + VaultPolicy.PICK_COST
                        + " spendApplied=" + spent + " route=/rewardschest");
                Player online = Bukkit.getPlayer(uuid);
                if (online != null) {
                    online.sendMessage("§6[The Vault] §fYour " + def.pieceNames().get(slot)
                            + " is waiting in §e/rewardschest§f. " + ledger.banked(uuid, key)
                            + " " + def.bossName() + " kills remain banked.");
                }
            }

            @Override public void onFailed(String reason) {
                ctx.logger().warning("VAULT pick FAILED player=" + player.getName() + " set=" + def.id()
                        + " slot=" + slot + " item=" + itemFile + " reason=" + reason
                        + " - no kills spent.");
                Player online = Bukkit.getPlayer(uuid);
                if (online != null) {
                    online.sendMessage("§6[The Vault] §fThat pick could not be delivered ("
                            + reason + "). No kills were spent - your bank is unchanged.");
                }
            }
        });
    }

    /** Status text for /gearsets vaultstatus and the menu header. */
    public String statusFor(Player player) {
        List<VaultMenuModel.BossRow> rows = bossRows(player);
        if (rows.isEmpty()) return "No banked boss kills yet.";
        StringBuilder out = new StringBuilder();
        for (VaultMenuModel.BossRow row : rows) {
            if (out.length() > 0) out.append(" | ");
            out.append(row.label());
        }
        return out.toString();
    }
}
