package excelemfixes.bedrockabilities;

import excelemfixes.shared.TextUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

/**
 * The Bukkit seam of the hotbar swap (ExcelEMFixes v35,
 * bedrock-abilities): the ONLY code allowed to write
 * hotbar slots 1-3 or the store. Every decision comes
 * from the pure classes (SwapMachine for transitions,
 * SwapVault for the store bookkeeping, IconPolicy for
 * inventory interactions, IconRenderer for the icons);
 * this class executes them against live inventories.
 *
 * THE INVARIANT (design section 4.1): at every moment a
 * player is NORMAL (the module holds nothing of theirs)
 * or SWAPPED (the vault holds their real slot 1-3 items
 * as deep clones, and slots 1-3 hold exactly the module's
 * three PDC-marked icon stacks). There is no third state.
 * Engage is write-ahead: the vault is serialized and
 * flushed (SwapStore) BEFORE any icon is placed, so a
 * crash can never leave icons in a hotbar with the real
 * items only in memory. Every failure direction is
 * "player keeps their items, feature turns off."
 *
 * Restore triggers (design R1-R10) all land in
 * {@link #restoreNow}: toggle off, class lost (sweep),
 * death (its own path - the real items drop), logout
 * (restored before the quit completes, so the saved
 * player.dat holds real items, never icons), plugin
 * disable, module reload, gamemode change to creative /
 * spectator, the Magic-wand yield, and any exception in
 * the leg. Server crash is covered by the persisted
 * vault + the join recovery in {@link #handleJoin}.
 */
public final class SwapManager {

    private final BedrockAbilitiesModule module;
    private final Logger log;
    private final SwapStore store;
    private final NamespacedKey iconKey;
    private volatile SwapSettings settings;

    private final Map<UUID, SwapMachine> machines = new ConcurrentHashMap<>();
    private final Map<UUID, SwapVault<ItemStack>> vaults = new ConcurrentHashMap<>();
    private final Map<UUID, String> renderSignatures = new ConcurrentHashMap<>();
    private final Set<UUID> deathNotePending = ConcurrentHashMap.newKeySet();
    private BukkitTask sweepTask;

    SwapManager(BedrockAbilitiesModule module, SwapSettings settings) {
        this.module = module;
        this.log = module.logger();
        this.settings = settings;
        this.store = new SwapStore(
                new File(module.plugin().getDataFolder(), "bedrock-abilities-swap.yml"),
                log);
        this.iconKey = new NamespacedKey(module.plugin(), SwapSlots.ICON_PDC_KEY);
    }

    SwapSettings settings() {
        return settings;
    }

    void startSweep() {
        stopSweep();
        sweepTask = Bukkit.getScheduler().runTaskTimer(module.plugin(),
                this::sweepAll, settings.refreshTicks(), settings.refreshTicks());
    }

    void stopSweep() {
        if (sweepTask != null) {
            sweepTask.cancel();
            sweepTask = null;
        }
    }

    // ------------------------------------------------------------ state

    public boolean isSwapped(Player player) {
        SwapMachine machine = machines.get(player.getUniqueId());
        return machine != null && machine.isSwapped();
    }

    /** The player's persisted swap preference (default OFF). */
    public boolean preferenceOn(Player player) {
        return store.preference(player.getUniqueId());
    }

    private SwapMachine machine(Player player) {
        return machines.computeIfAbsent(player.getUniqueId(), id -> new SwapMachine());
    }

    // ------------------------------------------------------------ icons

    /** True when the stack carries the module's icon marker (PDC only). */
    public boolean isIcon(ItemStack stack) {
        return iconSlotValue(stack) != null;
    }

    /** The marker value on an icon stack ("signature" / ...), or null. */
    public String iconSlotValue(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) {
            return null;
        }
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) {
            return null;
        }
        return meta.getPersistentDataContainer().get(iconKey, PersistentDataType.STRING);
    }

    private ItemStack buildIcon(SlotView view) {
        IconRenderer.IconSpec spec = IconRenderer.render(view);
        Material material = Material.matchMaterial(spec.materialName());
        if (material == null) {
            material = Material.PAPER;
        }
        ItemStack icon = new ItemStack(material, 1);
        ItemMeta meta = icon.getItemMeta();
        if (meta != null) {
            meta.displayName(TextUtil.component(spec.displayName()));
            List<Component> lore = new ArrayList<>();
            for (String line : spec.lore()) {
                lore.add(TextUtil.component(line));
            }
            meta.lore(lore);
            meta.addItemFlags(ItemFlag.values());
            meta.getPersistentDataContainer().set(iconKey,
                    PersistentDataType.STRING, SwapSlots.markerValue(view.slot()));
            icon.setItemMeta(meta);
        }
        return icon;
    }

    private void placeIcons(Player player, ClassView view) {
        PlayerInventory inv = player.getInventory();
        for (int i = 0; i < SwapSlots.SLOT_COUNT; i++) {
            inv.setItem(i, buildIcon(view.slot(SwapSlots.slotAt(i))));
        }
        renderSignatures.put(player.getUniqueId(), signature(view));
    }

    private static String signature(ClassView view) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < SwapSlots.SLOT_COUNT; i++) {
            SlotView sv = view.slot(SwapSlots.slotAt(i));
            out.append(sv.present()).append('|')
                    .append(sv.abilityName()).append('|')
                    .append(sv.cost()).append('|')
                    .append(sv.affordable()).append(';');
        }
        return out.toString();
    }

    // ----------------------------------------------------------- engage

    /** The /abilities swap toggle: engage when off, restore when on. */
    public void toggleSwap(Player player) {
        if (isSwapped(player)) {
            SwapMachine.Outcome outcome = machine(player).disengage();
            if (outcome.action() == SwapMachine.Action.RESTORE) {
                store.setPreference(player.getUniqueId(), false);
                restoreNow(player, "Hotbar swap off - your items are back.");
            }
            return;
        }
        engage(player);
    }

    /** An explicit set: /abilities swap on|off, or the form's toggle row. */
    public void setSwap(Player player, boolean on) {
        if (on) {
            if (!isSwapped(player)) {
                engage(player);
            }
        } else if (isSwapped(player)) {
            toggleSwap(player);
        } else {
            store.setPreference(player.getUniqueId(), false);
        }
    }

    private void engage(Player player) {
        SwapMachine machine = machine(player);
        SwapMachine.EngageCheck check = engageCheck(player);
        SwapMachine.Outcome outcome = machine.engage(check);
        if (outcome.action() == SwapMachine.Action.REFUSE) {
            player.sendMessage(SwapMachine.refusalLine(outcome.check()));
            return;
        }
        if (outcome.action() != SwapMachine.Action.ENGAGE) {
            return;
        }
        // Write-ahead: build the vault from deep clones,
        // persist + flush it, and only then place icons.
        PlayerInventory inv = player.getInventory();
        SwapVault<ItemStack> vault = new SwapVault<>();
        vault.store(cloneOrNull(inv.getItem(0)), cloneOrNull(inv.getItem(1)),
                cloneOrNull(inv.getItem(2)), Bukkit.getCurrentTick());
        if (!store.saveVault(player.getUniqueId(), vault)) {
            machine.reset();
            log.warning("bedrock-abilities: hotbar swap engage aborted for "
                    + player.getName() + " - the vault could not be persisted; "
                    + "no icon was placed.");
            player.sendMessage("Hotbar swap could not turn on just now - your items were not touched.");
            return;
        }
        vaults.put(player.getUniqueId(), vault);
        store.setPreference(player.getUniqueId(), true);
        // Engaging closes any open chord window silently -
        // the hotbar the player is now reading has changed
        // meaning, so a queued gesture must not fire into it.
        module.yieldGestureToSwap(player);
        try {
            ClassView view = module.gateway().classView(player);
            placeIcons(player, view);
            String cue = IconRenderer.engageCue(view);
            if (cue != null) {
                player.sendActionBar(TextUtil.component(cue));
            }
        } catch (Throwable t) {
            // Engage failed mid-placement: fail toward NORMAL.
            log.warning("bedrock-abilities: hotbar swap engage failed for "
                    + player.getName() + " (" + t + ") - restoring.");
            restoreNow(player, "Hotbar swap could not turn on - your items are back.");
        }
    }

    private SwapMachine.EngageCheck engageCheck(Player player) {
        if (!settings.enabled()) {
            return SwapMachine.EngageCheck.LEG_OFF;
        }
        AcsGateway gateway = module.gateway();
        if (gateway == null || !gateway.moduleReady()) {
            return SwapMachine.EngageCheck.NO_CLASS;
        }
        if (player.isDead() || DownedCheck.isDowned(player)) {
            return SwapMachine.EngageCheck.DEAD_OR_DOWNED;
        }
        GameMode mode = player.getGameMode();
        if (mode == GameMode.CREATIVE || mode == GameMode.SPECTATOR) {
            return SwapMachine.EngageCheck.WRONG_GAMEMODE;
        }
        if (!gateway.classView(player).hasClass()) {
            return SwapMachine.EngageCheck.NO_CLASS;
        }
        // v37: a Magic wand in slots 1-3 refuses the engage.
        // The vault is a data file; ExcelMagicGate's wand-loss
        // net discovers wands from the live inventory only, so
        // a vaulted bound wand reads as silently deleted and
        // the net re-issues a duplicate from the mage record
        // (the v36 self-test defect). The swap never vaults a
        // wand - the player moves it to slots 4-9, which the
        // swap never touches, and engages normally. The check
        // is WandCheck.isWand (any Magic wand, bound or not):
        // the same identity test as the I13 yield, and it also
        // keeps Magic's wand-activation inventory takeover
        // away from the vault.
        PlayerInventory inv = player.getInventory();
        for (int i = 0; i < SwapSlots.SLOT_COUNT; i++) {
            if (WandCheck.isWand(inv.getItem(i))) {
                return SwapMachine.EngageCheck.WAND_IN_SWAP_SLOTS;
            }
        }
        if (!vaults.containsKey(player.getUniqueId())
                && store.hasVault(player.getUniqueId())) {
            return SwapMachine.EngageCheck.STUCK_VAULT;
        }
        return SwapMachine.EngageCheck.OK;
    }

    // ---------------------------------------------------------- restore

    /**
     * The one restore every exit path runs: the vault's
     * stacks (clones) go back into slots 1-3, overflow goes
     * to the main inventory (dropping at the player's feet
     * only if it is completely full), the persisted record
     * is deleted, and the player is told - silent inventory
     * changes are how players conclude items were stolen.
     */
    public void restoreNow(Player player, String message) {
        UUID id = player.getUniqueId();
        SwapVault<ItemStack> vault = vaults.remove(id);
        renderSignatures.remove(id);
        SwapMachine machine = machines.get(id);
        if (machine != null) {
            machine.reset();
        }
        if (vault == null) {
            // Nothing held: still scrub any stray icons from
            // slots 1-3 is NOT done here - a NORMAL player's
            // slots are their own. Only the record cleanup.
            store.deleteVault(id);
            return;
        }
        SwapVault.RestorePlan<ItemStack> plan = vault.planRestore();
        PlayerInventory inv = player.getInventory();
        for (int i = 0; i < SwapSlots.SLOT_COUNT; i++) {
            ItemStack stack = plan.slotStacks().get(i);
            inv.setItem(i, stack == null ? null : stack.clone());
        }
        giveOverflow(player, plan.overflowStacks());
        store.deleteVault(id);
        if (message != null && player.isOnline()) {
            player.sendMessage(message);
        }
    }

    private void giveOverflow(Player player, List<ItemStack> stacks) {
        for (ItemStack stack : stacks) {
            if (stack == null || stack.getType().isAir()) {
                continue;
            }
            Map<Integer, ItemStack> leftover =
                    player.getInventory().addItem(stack.clone());
            for (ItemStack rest : leftover.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), rest);
            }
        }
    }

    /** Disable / reload: restore every online swapped player, drop state. */
    public void restoreAll(String message) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (isSwapped(player)) {
                try {
                    restoreNow(player, message);
                } catch (Throwable t) {
                    log.warning("bedrock-abilities: restore-all failed for "
                            + player.getName() + " (" + t + "); the persisted "
                            + "vault still holds their items for join recovery.");
                }
            }
        }
        machines.clear();
        renderSignatures.clear();
    }

    // ------------------------------------------------------------- fire

    /**
     * A click routed by the listener: attack (or use, when
     * the config allows it) with an ability slot in hand.
     * Returns true when the swap consumed the input - the
     * listener cancels the event either way it fires,
     * because the held stack is an icon, not a weapon: the
     * player must never land a 1-damage punch with a
     * picture of an ability.
     */
    public boolean fireInput(Player player, boolean attack) {
        if (DownedCheck.isDowned(player)) {
            // Incapacitated players do not cast; ExcelDowned
            // owns the downed state's input rules and the
            // swap simply never fires from inside it.
            return false;
        }
        int held = player.getInventory().getHeldItemSlot();
        SwapMachine.Outcome outcome = attack
                ? machine(player).fireAttack(held)
                : machine(player).fireUse(held);
        if (outcome.action() != SwapMachine.Action.FIRE) {
            return false;
        }
        // Precedence (design section 7): a swap fire closes
        // any open chord window without firing it.
        module.yieldGestureToSwap(player);
        BridgeSlot slot = outcome.slot();
        SlotView view = module.gateway() == null
                ? SlotView.absent(slot) : module.gateway().classView(player).slot(slot);
        if (!view.present()) {
            // The faithful translation of the form's absent
            // slot ("nothing learned yet"): EM resolved no
            // ability there, so there is nothing to fire.
            player.sendMessage(slot.displayName() + ": nothing learned yet");
            return true;
        }
        module.fireAbility(player, slot, GuideStyle.SWAP);
        // A successful cast can change affordability; the
        // sweep re-renders on its next pass regardless.
        return true;
    }

    // ------------------------------------------------------------ death

    /**
     * PlayerDeathEvent (design R3): the drops are rewritten
     * so what drops is exactly what would have dropped had
     * the player never swapped - every icon removed, the
     * vault's real stacks added. With keepInventory the
     * vault is kept and restored on respawn instead. Either
     * way the preference turns OFF: after a death the player
     * re-toggles deliberately.
     */
    public void handleDeath(Player player, List<ItemStack> drops, boolean keepInventory) {
        UUID id = player.getUniqueId();
        SwapMachine.Outcome outcome = machine(player).death(keepInventory);
        if (outcome.action() == SwapMachine.Action.NONE) {
            return;
        }
        drops.removeIf(this::isIcon);
        SwapVault<ItemStack> vault = vaults.get(id);
        if (outcome.action() == SwapMachine.Action.RESTORE_TO_DROPS) {
            if (vault != null) {
                SwapVault.RestorePlan<ItemStack> plan = vault.planRestore();
                for (ItemStack stack : plan.slotStacks()) {
                    if (stack != null && !stack.getType().isAir()) {
                        drops.add(stack.clone());
                    }
                }
                for (ItemStack stack : plan.overflowStacks()) {
                    if (stack != null && !stack.getType().isAir()) {
                        drops.add(stack.clone());
                    }
                }
            }
            vaults.remove(id);
            renderSignatures.remove(id);
            store.deleteVault(id);
            store.setPreference(id, false);
            deathNotePending.add(id);
        }
        // KEEP_THROUGH_DEATH: the vault stays; respawn restores.
        if (keepInventory) {
            store.setPreference(id, false);
            deathNotePending.add(id);
        }
    }

    /** PlayerRespawnEvent: the keepInventory death branch lands here. */
    public void handleRespawn(Player player) {
        UUID id = player.getUniqueId();
        SwapMachine.Outcome outcome = machine(player).respawn();
        if (outcome.action() == SwapMachine.Action.RESTORE) {
            restoreNow(player, null);
        }
        if (deathNotePending.remove(id)) {
            player.sendMessage("Hotbar swap is off after a death - /abilities swap turns it back on.");
        }
    }

    // -------------------------------------------------------- join/quit

    /**
     * PlayerQuitEvent (R4/R10): restore BEFORE the quit
     * completes, so the player.dat the server saves holds
     * the real items, never icons. Then drop session state.
     */
    public void handleQuit(Player player) {
        if (isSwapped(player)) {
            restoreNow(player, null);
        }
        machines.remove(player.getUniqueId());
        renderSignatures.remove(player.getUniqueId());
    }

    /**
     * PlayerJoinEvent (design L1), in order:
     * 1. A persisted vault record means a crash (or a quit
     *    that outran its restore): restore from it - the
     *    stored stacks go over slots 1-3, overflow into the
     *    inventory - and delete the record. Idempotent
     *    after a clean disengage.
     * 2. Icon sweep: any stack anywhere in the inventory
     *    carrying the icon marker is deleted on sight. A
     *    NORMAL player holds no icons; icons are display
     *    objects with zero item value.
     * 3. A persisted ON preference re-engages shortly
     *    after join, once recovery has run.
     */
    public void handleJoin(Player player) {
        UUID id = player.getUniqueId();
        try {
            if (store.hasVault(id)) {
                SwapVault<ItemStack> vault = store.loadVault(id);
                if (vault != null) {
                    SwapVault.RestorePlan<ItemStack> plan = vault.planRestore();
                    PlayerInventory inv = player.getInventory();
                    for (int i = 0; i < SwapSlots.SLOT_COUNT; i++) {
                        ItemStack stack = plan.slotStacks().get(i);
                        inv.setItem(i, stack == null ? null : stack.clone());
                    }
                    giveOverflow(player, plan.overflowStacks());
                }
                store.deleteVault(id);
            }
        } catch (Throwable t) {
            log.warning("bedrock-abilities: join recovery for " + player.getName()
                    + " failed (" + t + "); the vault record was left in place.");
        }
        sweepIcons(player);
        if (settings.enabled() && store.preference(id)) {
            Bukkit.getScheduler().runTaskLater(module.plugin(), () -> {
                if (player.isOnline() && !isSwapped(player)
                        && store.preference(player.getUniqueId())) {
                    engage(player);
                }
            }, 5L);
        }
    }

    /** Deletes every icon stack in the player's whole inventory. */
    private void sweepIcons(Player player) {
        PlayerInventory inv = player.getInventory();
        for (int i = 0; i < inv.getSize(); i++) {
            if (isIcon(inv.getItem(i))) {
                inv.setItem(i, null);
            }
        }
        if (isIcon(inv.getItemInOffHand())) {
            inv.setItemInOffHand(null);
        }
        ItemStack[] armor = inv.getArmorContents();
        boolean changed = false;
        for (int i = 0; i < armor.length; i++) {
            if (isIcon(armor[i])) {
                armor[i] = null;
                changed = true;
            }
        }
        if (changed) {
            inv.setArmorContents(armor);
        }
    }

    // ------------------------------------------------------------ sweep

    private void sweepAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (isSwapped(player)) {
                try {
                    sweepPlayer(player);
                } catch (Throwable t) {
                    // R8: any exception in the leg fails toward NORMAL.
                    log.warning("bedrock-abilities: swap sweep failed for "
                            + player.getName() + " (" + t + ") - restoring.");
                    restoreNow(player, "Hotbar swap turned off - your items are back.");
                }
            }
        }
    }

    private void sweepPlayer(Player player) {
        // I13 yield: a Magic wand in hand disengages the swap
        // first - two inventory-owning systems never run at once.
        if (WandCheck.isWand(player.getInventory().getItemInMainHand())) {
            restoreNow(player, "Hotbar swap off - your items are back.");
            return;
        }
        AcsGateway gateway = module.gateway();
        if (gateway == null) {
            restoreNow(player, "Hotbar swap off - your items are back.");
            return;
        }
        ClassView view = gateway.classView(player);
        if (!view.hasClass()) {
            // R2: the class is gone (forgotten / changed to none).
            restoreNow(player, "Hotbar swap off - your class changed, so your items are back.");
            return;
        }
        repairSlots(player, view);
        String sig = signature(view);
        if (!sig.equals(renderSignatures.get(player.getUniqueId()))) {
            placeIcons(player, view);
        }
    }

    /**
     * The I7 repair, shared by the sweep and inventory
     * close: slots 1-3 must hold exactly the three icons.
     * A non-icon real stack found in an icon slot (an
     * intruder - impossible behind the click seals, but
     * this is the belt to those suspenders, and the answer
     * to another plugin writing the slots) is moved to the
     * vault's overflow - real items are never deleted by a
     * repair - and the icon is re-placed. A vanished icon
     * is simply re-placed. Every repair is debug-logged
     * through the module's debug flag.
     */
    public void repairSlots(Player player, ClassView view) {
        PlayerInventory inv = player.getInventory();
        SwapVault<ItemStack> vault = vaults.get(player.getUniqueId());
        boolean repaired = false;
        for (int i = 0; i < SwapSlots.SLOT_COUNT; i++) {
            ItemStack current = inv.getItem(i);
            String expected = SwapSlots.markerValue(SwapSlots.slotAt(i));
            if (expected.equals(iconSlotValue(current))) {
                continue;
            }
            if (current != null && !current.getType().isAir() && !isIcon(current)) {
                if (vault != null) {
                    vault.addOverflow(current.clone());
                    store.saveVault(player.getUniqueId(), vault);
                } else {
                    // No vault (should not happen): the stack is
                    // the player's own; leave it where it is.
                    continue;
                }
            }
            inv.setItem(i, buildIcon(view.slot(SwapSlots.slotAt(i))));
            repaired = true;
        }
        if (repaired && module.debugLogFires()) {
            log.info("bedrock-abilities: swap sweep repaired slots 1-3 for "
                    + player.getName() + ".");
        }
    }

    /** A fresh class view for repairs triggered outside the sweep. */
    public ClassView currentView(Player player) {
        AcsGateway gateway = module.gateway();
        return gateway == null ? ClassView.noClass() : gateway.classView(player);
    }

    private static ItemStack cloneOrNull(ItemStack stack) {
        return stack == null || stack.getType().isAir() ? null : stack.clone();
    }

    /** Debug surface for the status line: how many players are swapped. */
    public int swappedCount() {
        int count = 0;
        for (SwapMachine machine : machines.values()) {
            if (machine.isSwapped()) {
                count++;
            }
        }
        return count;
    }

    /** Per-player state word for the status surface. */
    public String stateWord(Player player) {
        if (!settings.enabled()) {
            return "off on this server";
        }
        if (isSwapped(player)) {
            return "on";
        }
        return preferenceOn(player) ? "on (engages on join)" : "off";
    }
}
