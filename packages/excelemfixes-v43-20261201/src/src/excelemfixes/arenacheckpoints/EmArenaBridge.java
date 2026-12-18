package excelemfixes.arenacheckpoints;

import com.magmaguy.elitemobs.api.ArenaCompleteEvent;
import com.magmaguy.elitemobs.api.ArenaStartEvent;
import com.magmaguy.elitemobs.api.PlayerJoinArenaEvent;
import com.magmaguy.elitemobs.config.customarenas.CustomArenasConfigFields;
import com.magmaguy.elitemobs.instanced.arena.ArenaInstance;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * All EliteMobs-touching code for the arena-checkpoints
 * module. This class is only loaded when EliteMobs is
 * present (the module checks first), so its EM imports
 * never resolve against a server without EliteMobs.
 *
 * HOW THE HOOK WORKS (read from the live EliteMobs 10.9.17
 * jar's bytecode — full findings in RESEARCH.md in the
 * build folder):
 *  - ArenaInstance.startMatch() clears its roundDamage map,
 *    fires ArenaStartEvent SYNCHRONOUSLY, then calls its
 *    private nextWave(), which increments currentWave and
 *    pays the wave-keyed rewards for the wave just finished
 *    out of roundDamage. Setting the private currentWave
 *    field to (start - 1) inside the ArenaStartEvent
 *    handler therefore makes the first wave fought exactly
 *    the chosen start wave, and the rewards call at that
 *    first nextWave() runs on an EMPTY damage map — skipped
 *    waves pay nothing by construction, with no suppression
 *    code of ours anywhere near the payout path.
 *  - There is no wave-change event and no wave setter in
 *    the EliteMobs API, so reach (for unlocks) is observed:
 *    a poll over ArenaInstance.getArenaInstances() reads
 *    getCurrentWave() + getParticipants(); ArenaCompleteEvent
 *    additionally records a full clear.
 *  - The reflective write is probed once here; if the field
 *    is ever missing/renamed in a future EliteMobs version,
 *    the bridge reports the seam unavailable and the module
 *    idles — matches start at wave 1 exactly as stock.
 */
public final class EmArenaBridge implements Listener {

    private final ArenaCheckpointsModule module;
    private final Field currentWaveField;
    /** Per-instance picks: instance -> player UUID -> chosen start wave. */
    private final Map<ArenaInstance, Map<UUID, Integer>> selections = new IdentityHashMap<>();
    /** Instances whose match has started (picker closed). */
    private final Set<ArenaInstance> started = new HashSet<>();

    public EmArenaBridge(ArenaCheckpointsModule module) {
        this.module = module;
        Field f = null;
        try {
            f = ArenaInstance.class.getDeclaredField("currentWave");
            f.setAccessible(true);
        } catch (NoSuchFieldException | SecurityException e) {
            f = null;
        }
        this.currentWaveField = f;
    }

    /** True when the reflective currentWave seam is usable. */
    public boolean seamAvailable() {
        return currentWaveField != null;
    }

    // ------------------------------------------------ arena facts

    public static String arenaKey(ArenaInstance instance) {
        CustomArenasConfigFields fields = instance.getCustomArenasConfigFields();
        return fields == null ? null : fields.getFilename();
    }

    public static String arenaName(ArenaInstance instance) {
        CustomArenasConfigFields fields = instance.getCustomArenasConfigFields();
        return fields == null || fields.getArenaName() == null
                ? "Arena" : fields.getArenaName();
    }

    public static List<Integer> checkpointsOf(ArenaInstance instance,
                                              ArenaCheckpointSettings settings) {
        CustomArenasConfigFields fields = instance.getCustomArenasConfigFields();
        if (fields == null) return List.of();
        return CheckpointMath.checkpoints(fields.getIntermissionWaves(),
                fields.getWaveCount(), settings.checkpointInterval());
    }

    /** Pure snapshot of an arena's checkpoint facts. */
    public record ArenaFacts(String key, String name, List<Integer> checkpoints) {}

    /** Facts for the arena the player is currently in, or null. */
    public ArenaFacts factsOf(Player player) {
        ArenaInstance instance = instanceOf(player);
        if (instance == null) return null;
        return new ArenaFacts(arenaKey(instance), arenaName(instance),
                checkpointsOf(instance, module.settings()));
    }

    public boolean hasStarted(Player player) {
        ArenaInstance instance = instanceOf(player);
        return instance != null && hasStarted(instance);
    }

    public void select(Player player, int wave) {
        ArenaInstance instance = instanceOf(player);
        if (instance != null) select(instance, player.getUniqueId(), wave);
    }

    public int selectionOf(Player player) {
        ArenaInstance instance = instanceOf(player);
        return instance == null ? 1 : selectionOf(instance, player.getUniqueId());
    }

    /** The instance the player is currently in, or null. */
    public ArenaInstance instanceOf(Player player) {
        try {
            for (ArenaInstance instance : ArenaInstance.getArenaInstances().values()) {
                if (instance.getParticipants().contains(player)
                        || instance.getPlayers().contains(player)) {
                    return instance;
                }
            }
        } catch (RuntimeException ignored) {
            // EliteMobs mid-shutdown / mid-reload: treat as not in an arena.
        }
        return null;
    }

    public boolean hasStarted(ArenaInstance instance) {
        return started.contains(instance)
                || (instance != null && instance.getCurrentWave() > 0);
    }

    // ------------------------------------------------ selections

    public void select(ArenaInstance instance, UUID player, int wave) {
        selections.computeIfAbsent(instance, k -> new HashMap<>()).put(player, wave);
    }

    public int selectionOf(ArenaInstance instance, UUID player) {
        Map<UUID, Integer> picks = selections.get(instance);
        return picks == null ? 1 : picks.getOrDefault(player, 1);
    }

    // ------------------------------------------------ events

    @EventHandler
    public void onJoin(PlayerJoinArenaEvent event) {
        Player player = event.getPlayer();
        ArenaInstance instance = event.getArenaInstance();
        if (player == null || instance == null || hasStarted(instance)) return;
        List<Integer> checkpoints = checkpointsOf(instance, module.settings());
        int reach = module.book().reach(player.getUniqueId(), arenaKey(instance));
        if (CheckpointMath.highestUnlocked(reach, checkpoints) == 0) return;
        int delay = module.settings().pickerDelayTicks();
        Bukkit.getScheduler().runTaskLater(module.plugin(), () -> {
            if (player.isOnline() && !hasStarted(instance)
                    && instanceOf(player) == instance) {
                module.openPicker(player);
            }
        }, Math.max(0, delay));
    }

    @EventHandler
    public void onStart(ArenaStartEvent event) {
        ArenaInstance instance = event.getArenaInstance();
        if (instance == null) return;
        started.add(instance);
        if (!seamAvailable()) return;
        List<Integer> checkpoints = checkpointsOf(instance, module.settings());
        if (checkpoints.isEmpty()) return;
        String key = arenaKey(instance);
        List<Integer> capped = new java.util.ArrayList<>();
        for (UUID id : instance.getStartingParticipantIds()) {
            int reach = module.book().reach(id, key);
            capped.add(CheckpointMath.cappedPick(selectionOf(instance, id), reach, checkpoints));
        }
        int start = CheckpointMath.groupStartWave(capped);
        if (start <= 1) return;
        try {
            currentWaveField.setInt(instance, start - 1);
        } catch (IllegalAccessException | RuntimeException e) {
            module.logSeamFailure(e);
            return;
        }
        String line = "Starting at Wave " + start
                + " — earlier waves skipped; skipped waves pay no rewards.";
        for (Player p : instance.getParticipants()) {
            p.sendMessage("§6[Arena] §f" + line);
        }
        module.logger().info("[arena-checkpoints] " + arenaName(instance)
                + " match starting at wave " + start + " (checkpoint start).");
    }

    @EventHandler
    public void onComplete(ArenaCompleteEvent event) {
        ArenaInstance instance = event.getArenaInstance();
        if (instance == null) return;
        CustomArenasConfigFields fields = instance.getCustomArenasConfigFields();
        if (fields != null) {
            String key = fields.getFilename();
            for (Player p : instance.getParticipants()) {
                module.recordReach(p.getUniqueId(), key, fields.getWaveCount());
            }
        }
        selections.remove(instance);
        started.remove(instance);
    }

    // ------------------------------------------------ reach poll

    /** One poll pass: record the wave every live instance is on. */
    public void pollReach() {
        try {
            for (ArenaInstance instance : ArenaInstance.getArenaInstances().values()) {
                int wave = instance.getCurrentWave();
                if (wave <= 0) continue;
                String key = arenaKey(instance);
                if (key == null) continue;
                for (Player p : instance.getParticipants()) {
                    module.recordReach(p.getUniqueId(), key, wave);
                }
            }
        } catch (RuntimeException ignored) {
            // EliteMobs mid-shutdown / mid-reload: skip this pass.
        }
    }

    /** Forget per-instance state for instances that no longer exist. */
    public void prune() {
        try {
            Set<ArenaInstance> live = new HashSet<>(ArenaInstance.getArenaInstances().values());
            selections.keySet().removeIf(i -> !live.contains(i));
            started.removeIf(i -> !live.contains(i));
        } catch (RuntimeException ignored) {
            // skip
        }
    }
}
