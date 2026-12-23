package excelemfixes.gearsets.farmable;

import excelemfixes.ModuleContext;
import excelemfixes.gearsets.GearSetDef;
import excelemfixes.gearsets.GearSetMath;
import excelemfixes.gearsets.grant.ClaimRouter;
import excelemfixes.gearsets.grant.GrantLedger;
import excelemfixes.gearsets.vault.VaultService;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * The unwired-slot grant service (Mike's Decision 1, Dec 3,
 * 2026): when a player owns every WIRED piece of a farmable set
 * (by name or class-loot template identity, any difficulty
 * variant), each UNWIRED piece is routed into their rewards
 * chest - exactly once per player + set + slot (GrantLedger) -
 * through the verified ClaimRouter. Never a direct give; a
 * failed route ledgers nothing and retries on the next sweep.
 * Sweeps run on join and via /gearsets farmablesweep.
 *
 * Retirement: a def whose set id appears in the config's
 * farmable-grants.retired list stands down (a future pack
 * version wired the drops); pieces already granted stay granted.
 *
 * The defs themselves are DATA (GAP-2 fix, Dec 4, 2026): the
 * grantDefs supplier hands this service the merged registry -
 * the bundled farmable-grants.yml plus any farmable-grants.defs
 * config overrides - recomputed per sweep, so a config edit
 * lands on reload with no code change.
 */
public final class FarmableGrantService {

    private final ModuleContext ctx;
    private final Supplier<List<GearSetDef>> activeSets;
    private final Supplier<List<FarmableGrantDef>> grantDefs;
    private final Supplier<Set<String>> retiredSetIds;
    private final ClaimRouter router;
    private final File ledgerFile;
    private GrantLedger ledger;
    private boolean ledgerBroken;

    public FarmableGrantService(ModuleContext ctx, Supplier<List<GearSetDef>> activeSets,
                                Supplier<List<FarmableGrantDef>> grantDefs,
                                Supplier<Set<String>> retiredSetIds, ClaimRouter router,
                                File dataFolder) {
        this.ctx = ctx;
        this.activeSets = activeSets;
        this.grantDefs = grantDefs;
        this.retiredSetIds = retiredSetIds;
        this.router = router;
        this.ledgerFile = new File(dataFolder, "farmable-grant-ledger.yml");
        try {
            this.ledger = GrantLedger.load(ledgerFile);
        } catch (Throwable t) {
            this.ledgerBroken = true;
            ctx.logger().severe("Farmable grant ledger LOAD FAILED (" + t + ") - grants disabled.");
        }
    }

    public boolean ledgerBroken() { return ledgerBroken; }
    public int grantDefCount() { return grantDefs.get().size(); }
    public int grantCount() { return ledgerBroken ? 0 : ledger.grantCountTotal(); }

    private GearSetDef defById(String setId) {
        for (GearSetDef def : activeSets.get()) {
            if (def.id().equals(setId) && def.enabled()) return def;
        }
        return null;
    }

    /** Names + template ids of everything the player holds (armour + inventory). */
    private List<String[]> ownedPairs(Player player) {
        List<String[]> out = new ArrayList<>();
        List<ItemStack> items = new ArrayList<>();
        for (ItemStack item : player.getInventory().getArmorContents()) items.add(item);
        for (ItemStack item : player.getInventory().getContents()) items.add(item);
        for (ItemStack item : items) {
            if (item == null || item.getType().isAir()) continue;
            ItemMeta meta = item.getItemMeta();
            String name = meta != null && meta.hasDisplayName() ? meta.getDisplayName() : "";
            String id = "";
            if (meta != null) {
                try {
                    String v = meta.getPersistentDataContainer()
                            .get(VaultService.CUSTOM_ITEM_ID, PersistentDataType.STRING);
                    if (v != null) id = v;
                } catch (Throwable ignored) {
                    id = "";
                }
            }
            out.add(new String[] {name, id});
        }
        return out;
    }

    private boolean ownsSlot(GearSetDef def, int slot, List<String[]> ownedPairs) {
        for (String[] pair : ownedPairs) {
            if (GearSetMath.slotMatches(def, slot, pair[0], pair[1])) return true;
        }
        return false;
    }

    /**
     * One sweep for one player. Returns how many pieces were
     * routed (their ledger marks land asynchronously, when the
     * ClaimRouter verifies each claim).
     */
    public int sweepPlayer(Player player, String source) {
        if (ledgerBroken || player == null) return 0;
        if (router.hasPendingFor(player.getUniqueId())) return 0;
        List<String[]> owned = ownedPairs(player);
        int routed = 0;
        for (FarmableGrantDef grant : grantDefs.get()) {
            if (!grant.enabled() || !grant.wellFormed()) continue;
            if (retiredSetIds.get().contains(grant.setId())) continue;
            GearSetDef def = defById(grant.setId());
            if (def == null || !def.farmable()) continue;
            boolean wiredComplete = true;
            for (int slot : grant.wiredSlots()) {
                if (!ownsSlot(def, slot, owned)) { wiredComplete = false; break; }
            }
            if (!wiredComplete) continue;
            for (int slot : grant.grantSlots()) {
                if (ledger.isGranted(player.getUniqueId(), grant.setId(), slot)) continue;
                String itemFile = grant.itemFiles().get(slot);
                UUID uuid = player.getUniqueId();
                String setId = grant.setId();
                router.route(uuid, player.getName(), itemFile, new ClaimRouter.Callback() {
                    @Override public void onLanded() {
                        ledger.markGranted(uuid, setId, slot,
                                java.time.OffsetDateTime.now().toString(), source);
                        try {
                            ledger.save(ledgerFile);
                        } catch (Throwable t) {
                            ctx.logger().severe("Farmable grant ledger SAVE FAILED: " + t);
                        }
                        ctx.logger().info("FARMABLE-GRANT player=" + player.getName()
                                + " set=" + setId + " slot=" + slot + " item=" + itemFile
                                + " source=" + source + " route=/rewardschest");
                        Player online = org.bukkit.Bukkit.getPlayer(uuid);
                        if (online != null) {
                            online.sendMessage("§6[Gear Set] §fA " + def.displayName()
                                    + " piece that never drops ("
                                    + VaultName(slot) + ") was granted into your §e/rewardschest§f - "
                                    + "you farmed every piece that does drop.");
                        }
                    }

                    @Override public void onFailed(String reason) {
                        ctx.logger().warning("FARMABLE-GRANT FAILED player=" + player.getName()
                                + " set=" + setId + " slot=" + slot + " item=" + itemFile
                                + " reason=" + reason + " - not ledgered; next sweep retries.");
                    }
                });
                routed++;
                // One piece per sweep per set: the claims count rise
                // must be attributable to a single dispatch.
                break;
            }
        }
        return routed;
    }

    private static String VaultName(int slot) {
        return switch (slot) {
            case 0 -> "helmet";
            case 1 -> "chestplate";
            case 2 -> "leggings";
            default -> "boots";
        };
    }

    /** Granted counts per set id (status surface). */
    public Map<String, Integer> statusCounts() {
        Map<String, Integer> out = new HashMap<>();
        if (ledgerBroken) return out;
        for (UUID uuid : ledger.playerUuids()) {
            for (FarmableGrantDef grant : grantDefs.get()) {
                int n = ledger.grantedPieces(uuid, grant.setId()).size();
                if (n > 0) out.merge(grant.setId(), n, Integer::sum);
            }
        }
        return out;
    }
}
