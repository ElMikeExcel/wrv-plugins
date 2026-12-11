package excelemfixes.bedrockabilities;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.Set;

/**
 * The hotbar swap's event surface (ExcelEMFixes v35,
 * bedrock-abilities): thin by design - every decision is
 * delegated to the pure classes through SwapManager
 * (transitions, the vault) and IconPolicy (the leak
 * matrix). Platform-neutral on purpose: this is the
 * module's first leg that never asks whether the player
 * is Bedrock, because a hotbar means the same thing on
 * both platforms (parity is design law).
 *
 * Fire inputs (design section 5.3): while SWAPPED and
 * the held slot is 1, 2 or 3, an attack click fires the
 * slot's ability and a use click fires it too unless the
 * config turned that leg off; BOTH are cancelled as
 * events either way, because the held stack is an icon,
 * not a weapon. A landed swing reports as a damage event
 * instead of an interact event (the same dual surface
 * GestureListener handles); it is cancelled and fired
 * here too, and the module's FireArbiter makes the two
 * reports of one physical click a single cast.
 */
public final class SwapListener implements Listener {

    private final BedrockAbilitiesModule module;
    private final SwapManager manager;

    SwapListener(BedrockAbilitiesModule module, SwapManager manager) {
        this.module = module;
        this.manager = manager;
    }

    // ------------------------------------------------------------- fire

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Action action = event.getAction();
        boolean attack = action == Action.LEFT_CLICK_AIR || action == Action.LEFT_CLICK_BLOCK;
        boolean use = action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK;
        if (!attack && !use) {
            return;
        }
        Player player = event.getPlayer();
        if (!manager.isSwapped(player)) {
            return;
        }
        // I13: a wand click while swapped yields first -
        // the restore runs, and Magic's own handling of
        // this same click proceeds against the real hotbar.
        if (WandCheck.isWand(player.getInventory().getItemInMainHand())) {
            manager.restoreNow(player, "Hotbar swap off - your items are back.");
            return;
        }
        int held = player.getInventory().getHeldItemSlot();
        if (!SwapSlots.isSwapSlot(held)) {
            return;
        }
        // An ability slot is held: the click belongs to the
        // swap. It is cancelled whether or not it fires -
        // an icon must never place, break or use anything.
        event.setCancelled(true);
        if (attack) {
            manager.fireInput(player, true);
        } else if (manager.settings().fireOnUseClick()) {
            manager.fireInput(player, false);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDamageByEntity(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) {
            return;
        }
        if (!manager.isSwapped(player)) {
            return;
        }
        int held = player.getInventory().getHeldItemSlot();
        if (!SwapSlots.isSwapSlot(held)) {
            return;
        }
        // The swing was a cast input, not a hit: cancel the
        // damage and fire. If the same click already fired
        // through the interact surface, the module's
        // FireArbiter drops this second report.
        event.setCancelled(true);
        manager.fireInput(player, true);
    }

    // ------------------------------------------------- wand yield (I13)

    @EventHandler
    public void onItemHeld(PlayerItemHeldEvent event) {
        Player player = event.getPlayer();
        if (!manager.isSwapped(player)) {
            return;
        }
        ItemStack next = player.getInventory().getItem(event.getNewSlot());
        if (WandCheck.isWand(next)) {
            manager.restoreNow(player, "Hotbar swap off - your items are back.");
        }
    }

    // ------------------------------------------------------ leak matrix

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        boolean swapped = manager.isSwapped(player);
        IconPolicy.Zone zone = zoneOf(event);
        IconPolicy.ClickKind kind = kindOf(event.getClick());
        int hotbarButton = event.getClick() == ClickType.NUMBER_KEY
                ? event.getHotbarButton() : -1;
        ItemStack current = event.getCurrentItem();
        ItemStack cursor = event.getCursor();
        boolean currentIsIcon = manager.isIcon(current);
        boolean cursorIsIcon = manager.isIcon(cursor);
        boolean cursorMaterialIsIcon = cursor != null
                && SwapSlots.isIconMaterialName(cursor.getType().name());
        IconPolicy.Verdict verdict = IconPolicy.click(swapped, zone, kind,
                hotbarButton, currentIsIcon, cursorIsIcon, cursorMaterialIsIcon);
        switch (verdict) {
            case CANCEL -> event.setCancelled(true);
            case DELETE_ICON -> {
                event.setCancelled(true);
                Inventory clicked = event.getClickedInventory();
                if (clicked != null) {
                    clicked.setItem(event.getSlot(), null);
                }
            }
            case ALLOW -> { /* ordinary play */ }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        boolean swapped = manager.isSwapped(player);
        boolean touches = false;
        int topSize = event.getView().getTopInventory().getSize();
        for (int raw : event.getRawSlots()) {
            if (raw >= topSize) {
                int bottomSlot = raw - topSize;
                if (SwapSlots.isSwapSlot(bottomSlot)) {
                    touches = true;
                    break;
                }
            }
        }
        IconPolicy.Verdict verdict = IconPolicy.drag(swapped, touches,
                manager.isIcon(event.getOldCursor()));
        if (verdict == IconPolicy.Verdict.CANCEL) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDropItem(PlayerDropItemEvent event) {
        if (IconPolicy.drop(manager.isIcon(event.getItemDrop().getItemStack()))
                == IconPolicy.Verdict.CANCEL) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onSwapHandItems(PlayerSwapHandItemsEvent event) {
        Player player = event.getPlayer();
        if (IconPolicy.swapHands(manager.isIcon(event.getMainHandItem()),
                manager.isIcon(event.getOffHandItem())) == IconPolicy.Verdict.CANCEL) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        Player player = event.getPlayer();
        ItemStack held = event.getHand() == EquipmentSlot.OFF_HAND
                ? player.getInventory().getItemInOffHand()
                : player.getInventory().getItemInMainHand();
        if (IconPolicy.interactEntity(manager.isIcon(held)) == IconPolicy.Verdict.CANCEL) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player player && manager.isSwapped(player)) {
            // I7: verify the icon slots after any inventory session.
            manager.repairSlots(player, manager.currentView(player));
        }
    }

    // --------------------------------------------------- lifecycle paths

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        if (manager.isSwapped(player)) {
            manager.handleDeath(player, event.getDrops(), event.getKeepInventory());
        }
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        manager.handleRespawn(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onQuit(PlayerQuitEvent event) {
        manager.handleQuit(event.getPlayer());
        module.clearArbiter(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onJoin(PlayerJoinEvent event) {
        manager.handleJoin(event.getPlayer());
    }

    @EventHandler
    public void onGameModeChange(PlayerGameModeChangeEvent event) {
        Player player = event.getPlayer();
        if (!manager.isSwapped(player)) {
            return;
        }
        org.bukkit.GameMode next = event.getNewGameMode();
        if (next == org.bukkit.GameMode.CREATIVE || next == org.bukkit.GameMode.SPECTATOR) {
            // R7: restore as the change lands - icons never
            // exist in creative, whose inventory is
            // client-authoritative.
            manager.restoreNow(player, "Hotbar swap off - your items are back.");
        }
    }

    // ------------------------------------------------------------ helpers

    /**
     * Where the clicked slot lives, in IconPolicy's terms.
     * The clicked inventory decides: the player's own
     * inventory maps by its slot number (0-2 swap slots,
     * 3-8 the rest of the hotbar, everything else a main
     * row - armor and the offhand included, since no icon
     * rule distinguishes them), any other inventory is a
     * container, and no clicked inventory is outside.
     */
    private static IconPolicy.Zone zoneOf(InventoryClickEvent event) {
        Inventory clicked = event.getClickedInventory();
        if (clicked == null) {
            return IconPolicy.Zone.OUTSIDE;
        }
        if (clicked instanceof PlayerInventory) {
            int slot = event.getSlot();
            if (SwapSlots.isSwapSlot(slot)) {
                return IconPolicy.Zone.SWAP_SLOT;
            }
            return slot >= 0 && slot <= 8
                    ? IconPolicy.Zone.HOTBAR_OTHER : IconPolicy.Zone.MAIN_ROW;
        }
        return IconPolicy.Zone.CONTAINER;
    }

    /** The Bukkit click type in IconPolicy's vocabulary. */
    private static IconPolicy.ClickKind kindOf(ClickType click) {
        return switch (click) {
            case NUMBER_KEY -> IconPolicy.ClickKind.NUMBER_KEY;
            case SWAP_OFFHAND -> IconPolicy.ClickKind.SWAP_OFFHAND;
            case DOUBLE_CLICK -> IconPolicy.ClickKind.DOUBLE_CLICK;
            case SHIFT_LEFT, SHIFT_RIGHT -> IconPolicy.ClickKind.SHIFT;
            case DROP, CONTROL_DROP -> IconPolicy.ClickKind.DROP;
            case LEFT, RIGHT -> IconPolicy.ClickKind.PLAIN;
            default -> IconPolicy.ClickKind.OTHER;
        };
    }
}
