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
 * build folder; the seam fix is FIX-SEAMLEAK-RECORD.md):
 *  - ArenaInstance.startMatch() clears its roundDamage map,
 *    fires ArenaStartEvent SYNCHRONOUSLY, then calls its
 *    private nextWave(), which increments currentWave,
 *    sends that wave's arena message, and calls
 *    doRewards() — whose per-player lambda pays
 *    arenaReward(player, currentWave - 1), the wave just
 *    finished — then SCHEDULES spawnBosses() after
 *    delayBetweenWaves seconds; spawnBosses() reads
 *    currentWave when it runs, not when it is scheduled.
 *  - v43 wrote currentWave = start - 1 inside the
 *    ArenaStartEvent handler, assuming doRewards() on an
 *    empty damage map pays nobody. WRONG for a solo match
 *    (proven live Dec 1, 2026): doRewards() only applies
 *    its 10%-contributor gate when total damage > 0 AND
 *    the match has more than one player, so the solo
 *    reward lambda skips the gate and the first nextWave()
 *    paid the seam wave (start - 1) in full before any
 *    combat (a Wave-10 start paid Wave 9's 40 Dollars).
 *  - v44 therefore lets the stock first nextWave() run
 *    untouched — it enters wave 1 and pays wave 0, exactly
 *    what a normal start pays — and repositions
 *    currentWave to the start wave ONE TICK later, while
 *    the match is still in its pre-spawn cooldown
 *    (CheckpointMath.repositionWave is the pure decision).
 *    The delayed spawn then spawns the checkpoint wave,
 *    and clearing it pays that wave's own full table when
 *    the next wave is entered. Skipped waves — the seam
 *    wave included — are never entered, never spawned and
 *    never paid; there is still no suppression code
 *    anywhere near the payout path.
 *  - Known cosmetic deltas of a checkpoint start (only):
 *    the wave-1 arena message is sent by the stock first
 *    nextWave() before the reposition (the checkpoint
 *    wave's own message is re-sent by the reposition, so
 *    players see both), and the first spawn uses the
 *    single — not intermission-doubled — delay, because
 *    the doubling is decided inside that first nextWave().
 *    The wave title is unaffected: it is rendered at spawn
 *    time with the then-current wave.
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
    /** Optional: the per-wave arena messages, for re-sending the checkpoint wave's own line after a reposition. */
    private final Field waveMessageField;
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
        Field wm = null;
        try {
            wm = ArenaInstance.class.getDeclaredField("waveMessage");
            wm.setAccessible(true);
        } catch (NoSuchFieldException | SecurityException e) {
            wm = null;
        }
        this.waveMessageField = wm;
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
        // v44 seam fix: do NOT write the counter here. The
        // stock first nextWave() — which runs synchronously
        // right after this event returns — must enter wave 1
        // and pay wave 0 (a normal start's payout). The
        // reposition lands one tick later, before the
        // delayed spawn task reads the counter.
        final int startWave = start;
        Bukkit.getScheduler().runTaskLater(module.plugin(),
                () -> applyCheckpointStart(instance, startWave), 1L);
    }

    /**
     * The deferred reposition (see the class comment): set
     * currentWave to the checkpoint wave while the match is
     * still in its pre-spawn cooldown, so the delayed spawn
     * spawns that wave and its clear pays its own table.
     * Any state other than the stock first wave in cooldown
     * aborts to plain stock behavior — never a half-applied
     * seam.
     */
    private void applyCheckpointStart(ArenaInstance instance, int start) {
        int target;
        try {
            // ArenaState is a private enum in EliteMobs —
            // compare by name (COOLDOWN = started, pre-spawn).
            if (!"COOLDOWN".equals(String.valueOf(instance.getArenaState()))) return;
            target = CheckpointMath.repositionWave(instance.getCurrentWave(), start);
            if (target < 0) return;
            currentWaveField.setInt(instance, target);
        } catch (IllegalAccessException | RuntimeException e) {
            module.logSeamFailure(e);
            return;
        }
        // The stock first nextWave() already sent wave 1's
        // arena message; re-send the checkpoint wave's own
        // line (stock sends it verbatim from this same map)
        // so the fought wave keeps its announcer line.
        String waveLine = waveMessageOf(instance, target);
        String line = "Starting at Wave " + start
                + " — earlier waves skipped; skipped waves pay no rewards.";
        for (Player p : instance.getParticipants()) {
            if (waveLine != null) p.sendMessage(waveLine);
            p.sendMessage("§6[Arena] §f" + line);
        }
        module.logger().info("[arena-checkpoints] " + arenaName(instance)
                + " match starting at wave " + start + " (checkpoint start).");
    }

    /** The arena's own message for a wave, or null (field optional — cosmetic only). */
    private String waveMessageOf(ArenaInstance instance, int wave) {
        if (waveMessageField == null) return null;
        try {
            Object map = waveMessageField.get(instance);
            if (map instanceof Map<?, ?> messages) {
                Object line = messages.get(wave);
                return line instanceof String s ? s : null;
            }
        } catch (IllegalAccessException | RuntimeException ignored) {
            // cosmetic only — never block the reposition on it
        }
        return null;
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
