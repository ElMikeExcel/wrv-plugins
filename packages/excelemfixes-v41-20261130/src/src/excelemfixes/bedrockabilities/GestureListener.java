package excelemfixes.bedrockabilities;

import excelemfixes.shared.TextUtil;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.inventory.EquipmentSlot;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import org.bukkit.inventory.ItemStack;

/**
 * The Bukkit seam of the v2 gesture input layer: translates a
 * Bedrock player's real input events into edges for that
 * player's {@link GestureMachine} (and the sigil mapping), and
 * fires what the machine decides through the module's existing
 * gateway path ({@link BedrockAbilitiesModule#fireAbility} -
 * the exact method the /abilities form's tap handler ends at,
 * so gesture fires and form fires are indistinguishable to
 * EliteMobs, including its costs, cooldowns and refusals).
 *
 * INPUT SOURCES (each measured by the Nov 28, 2026 probe,
 * the input probe (~/workspace/bedrock-abilities-v2-design-20261128/PROBE.md)):
 *  - sneak press/release: PlayerToggleSneakEvent.
 *  - attack: PlayerInteractEvent LEFT_CLICK_AIR / _BLOCK, and
 *    EntityDamageByEntityEvent with the player as damager (a
 *    swing that lands on a mob produces the damage event, not
 *    an interact event - EliteMobs' own Java router listens to
 *    both for the same reason). One physical swing produces at
 *    most one of the two, and the machine's one-fire-per-window
 *    rule makes a stray double-report harmless.
 *  - use: PlayerInteractEvent RIGHT_CLICK_AIR / _BLOCK, main
 *    hand only (the off-hand report of the same click is
 *    dropped by the EquipmentSlot check).
 *
 * A click the machine (or the sigil mapping) consumes is
 * cancelled as an interact event, so the reinterpreted click
 * does not also break or place a block; a landed damage event
 * is NOT cancelled - the swing was real, exactly the trade
 * EliteMobs' own F-key layer makes. The sigil leg is the one
 * exception: the sigil is not a weapon, so a sigil "attack"
 * that lands on an entity is cancelled and replaced by the
 * cast - with the sigil held, a click means "cast", never
 * "hit" (that unambiguity is the item's whole point).
 *
 * Bedrock-only: Java players never get a machine and none of
 * their events are touched. The Bedrock verdict is computed
 * once per player per session through the module's existing
 * reflection detection (BridgeForms) and cached here; it
 * cannot change mid-session.
 *
 * Per-player toggles (v36): the settings consulted for an
 * event are the acting player's EFFECTIVE settings - their
 * own GesturePrefs merged over the server's settings by the
 * module (server AND player per leg) - so a player who
 * turned a leg off for themselves gets no fires from it,
 * while the server's toggles remain the master switches.
 *
 * The sigil identification is injected as a plain predicate so
 * this class never names an ExcelItems type; the module builds
 * the predicate from SigilItems only after confirming
 * ExcelItems is present, and passes a never-true predicate
 * when the sigil leg is off or ExcelItems is absent.
 */
public final class GestureListener implements Listener {

    private final BedrockAbilitiesModule module;
    private final Predicate<ItemStack> sigilCheck;
    private final java.util.function.Function<UUID, GestureSettings> effectiveFor;
    private final Map<UUID, GestureMachine> machines = new ConcurrentHashMap<>();
    private final Map<UUID, Boolean> bedrockCache = new ConcurrentHashMap<>();
    private volatile GestureSettings settings;

    GestureListener(BedrockAbilitiesModule module, GestureSettings settings,
                    Predicate<ItemStack> sigilCheck,
                    java.util.function.Function<UUID, GestureSettings> effectiveFor) {
        this.module = module;
        this.settings = settings;
        this.sigilCheck = sigilCheck;
        this.effectiveFor = effectiveFor;
    }

    /**
     * The settings one player's inputs run under (v36): the
     * server's settings merged with the player's own toggles
     * (GesturePrefs - server AND player per leg), supplied
     * by the module per event so a toggle lands on the very
     * next input.
     */
    private GestureSettings effective(Player player) {
        return effectiveFor.apply(player.getUniqueId());
    }

    /** Swaps the live settings (module reload) and drops all machine state. */
    void updateSettings(GestureSettings newSettings) {
        this.settings = newSettings;
        machines.clear();
    }

    void clearState() {
        machines.clear();
        bedrockCache.clear();
    }

    /**
     * Drops one player's gesture state (the hotbar swap's
     * precedence claim, v35): engaging the swap, or firing
     * through it, closes any open chord window without
     * firing it - a queued gesture must never fire a slot
     * the player is now reading as a hotbar icon.
     */
    void dropState(java.util.UUID playerId) {
        machines.remove(playerId);
    }

    @EventHandler
    public void onToggleSneak(PlayerToggleSneakEvent event) {
        GestureSettings current = settings;
        if (!current.anyGesture()) {
            return;
        }
        Player player = event.getPlayer();
        if (!isBedrock(player)) {
            return;
        }
        GestureSettings mine = effective(player);
        if (!mine.anyGesture()) {
            return;
        }
        GestureMachine machine = machine(player);
        long now = System.currentTimeMillis();
        if (event.isSneaking()) {
            GestureMachine.Outcome outcome = machine.sneakPress(now, mine);
            if (outcome.windowOpened()) {
                showCue(player, mine);
            }
            if (outcome.fired() != null) {
                module.fireAbility(player, outcome.fired(),
                        GuideStyle.CHORD);
            }
        } else {
            machine.sneakRelease(now);
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return; // the same click's off-hand report is not a second input
        }
        Action action = event.getAction();
        boolean attack = action == Action.LEFT_CLICK_AIR || action == Action.LEFT_CLICK_BLOCK;
        boolean use = action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK;
        if (!attack && !use) {
            return;
        }
        Player player = event.getPlayer();
        if (!isBedrock(player)) {
            return;
        }
        GestureSettings current = effective(player);

        // Sigil first: the held item IS the mode, so it takes
        // precedence over both gesture legs.
        if (current.sigilEnabled()
                && sigilCheck.test(player.getInventory().getItemInMainHand())) {
            event.setCancelled(true);
            module.fireAbility(player,
                    GestureMachine.sigilSlot(attack, player.isSneaking()),
                    GuideStyle.SIGIL);
            return;
        }
        if (!current.anyGesture()) {
            return;
        }
        GestureMachine machine = machine(player);
        long now = System.currentTimeMillis();
        // v39 guide-text: which leg fired decides the style
        // stamp. The window state is read BEFORE the machine
        // consumes it: open window = the chord fired it,
        // closed (the fire then came from the hold) = hold.
        boolean chordWindow = machine.windowOpen(now, current);
        GestureMachine.Outcome outcome = attack
                ? machine.attack(now, current) : machine.use(now, current);
        if (outcome.fired() != null) {
            event.setCancelled(true);
            module.fireAbility(player, outcome.fired(),
                    chordWindow ? GuideStyle.CHORD : GuideStyle.HOLD);
        }
    }

    @EventHandler
    public void onDamageByEntity(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) {
            return;
        }
        if (!isBedrock(player)) {
            return;
        }
        GestureSettings current = effective(player);

        // Sigil held: the click meant "cast", never "hit" -
        // cancel the damage and fire the mapped slot instead.
        if (current.sigilEnabled()
                && sigilCheck.test(player.getInventory().getItemInMainHand())) {
            event.setCancelled(true);
            module.fireAbility(player,
                    GestureMachine.sigilSlot(true, player.isSneaking()),
                    GuideStyle.SIGIL);
            return;
        }
        if (!current.anyGesture()) {
            return;
        }
        GestureMachine machine = machine(player);
        long now = System.currentTimeMillis();
        boolean chordWindow = machine.windowOpen(now, current);
        GestureMachine.Outcome outcome = machine.attack(now, current);
        if (outcome.fired() != null) {
            module.fireAbility(player, outcome.fired(),
                    chordWindow ? GuideStyle.CHORD : GuideStyle.HOLD);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        machines.remove(event.getPlayer().getUniqueId());
        bedrockCache.remove(event.getPlayer().getUniqueId());
    }

    private GestureMachine machine(Player player) {
        return machines.computeIfAbsent(player.getUniqueId(),
                id -> new GestureMachine());
    }

    private boolean isBedrock(Player player) {
        return bedrockCache.computeIfAbsent(player.getUniqueId(),
                id -> BridgeForms.isBedrockPlayer(player));
    }

    /** The window-open action-bar cue, with live ability names from the gateway. */
    private void showCue(Player player, GestureSettings current) {
        AcsGateway gateway = module.gateway();
        if (gateway == null) {
            return;
        }
        String line = GestureCue.line(gateway.classView(player),
                current.thirdTapUtility());
        if (line != null) {
            player.sendActionBar(TextUtil.component(line));
        }
    }
}
