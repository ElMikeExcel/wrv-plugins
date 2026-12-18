package excelemfixes.bedrockabilities;

import org.bukkit.entity.Player;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.logging.Logger;

/**
 * The guide-text leg's live state (ExcelEMFixes v39): for
 * each player, the resolved input style (GuideStyleResolver
 * over the module's live state) plus the fire stamps the
 * fire paths leave just before a cast.
 *
 * THREADING: resolution happens on the MAIN thread, at the
 * moments the inputs can change - join, a fire stamp, a
 * swap toggle, a gesture-pref toggle, a reload - and the
 * result is cached in a concurrent map. The packet handler
 * (GuideTextBridge) only READS the cache on the channel's
 * event loop: no Bukkit state, no file IO, no store reads
 * off the main thread. The prefs store stays main-thread
 * only, as its own contract requires.
 *
 * The cache entry also carries the player's effective
 * sigil-enabled flag, which the HOLD style's Mobility
 * wording depends on. The one input read live at rewrite
 * time is the server's thirdTapUtility mapping (an
 * immutable settings record the module swaps wholesale on
 * reload - a plain reference read).
 *
 * A player whose cached style is STOCK gets no handler at
 * all: their pipeline is never touched, so their tutorial
 * text stays byte-identical trivially. The runtime installs
 * the handler lazily when a player's style first becomes
 * non-stock (join with a recorded input, a first fire
 * stamp, a swap toggle).
 */
public final class GuideTextRuntime implements GuideTextBridge.Rewriter {

    /** How long a fire stamp speaks for the cast in flight. */
    static final long STAMP_TTL_MS = 10_000L;

    /** The module's live state, gathered on the main thread. */
    public interface Inputs {
        boolean bedrock(Player player);

        boolean swapOn(Player player);

        /** The player's effective gesture settings (never null). */
        GestureSettings effective(Player player);

        /** The persisted last-used style, or null. */
        GuideStyle lastInput(UUID playerId);

        /** Persists the last-used style after a successful cast. */
        void persistLastInput(UUID playerId, GuideStyle style);
    }

    private record Stamp(GuideStyle style, long atMs) {}

    private record Entry(GuideStyle style, boolean sigilEnabled) {}

    private final Inputs inputs;
    private final BooleanSupplier thirdTapUtility;
    private final Logger log;
    private final ConcurrentHashMap<UUID, Stamp> stamps =
            new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, Entry> entries =
            new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, Boolean> installed =
            new ConcurrentHashMap<>();

    public GuideTextRuntime(Inputs inputs,
                            BooleanSupplier thirdTapUtility,
                            Logger log) {
        this.inputs = inputs;
        this.thirdTapUtility = thirdTapUtility;
        this.log = log;
    }

    // ------------------------------------------------------ lifecycle

    /** Join: resolve the standing style; install when non-stock. */
    public void onJoin(Player player) {
        recompute(player);
        ensureInstalled(player);
    }

    /** Quit: drop state; the listener removes the handler. */
    public void onQuit(UUID playerId) {
        stamps.remove(playerId);
        entries.remove(playerId);
        installed.remove(playerId);
    }

    /** Removes every installed handler (module disable / reload). */
    public void shutdown(Iterable<? extends Player> online) {
        for (Player player : online) {
            GuideTextBridge.remove(player);
        }
        stamps.clear();
        entries.clear();
        installed.clear();
    }

    // ------------------------------------------------------ fire path

    /**
     * Called by the module's fire path AFTER the arbiter
     * accepts and BEFORE the gateway call, so the stamp is
     * in place when EliteMobs prints the tutorial lines
     * inside useAbility. Also refreshes the resolved style
     * (rule 1 speaks for the whole block) and makes sure
     * the handler is installed.
     */
    public void noteFire(Player player, GuideStyle style) {
        if (player == null || style == null
                || style == GuideStyle.STOCK) {
            return;
        }
        stamps.put(player.getUniqueId(),
                new Stamp(style, System.currentTimeMillis()));
        recompute(player);
        ensureInstalled(player);
    }

    /**
     * Called after a cast the gateway reports successful:
     * the style becomes the player's persisted last-used
     * input (resolver rule 2).
     */
    public void noteCastSuccess(Player player, GuideStyle style) {
        if (player == null || style == null
                || style == GuideStyle.STOCK) {
            return;
        }
        try {
            inputs.persistLastInput(player.getUniqueId(), style);
        } catch (Throwable t) {
            log.warning("bedrock-abilities: guide-text last-input "
                    + "could not be saved (" + t + ").");
        }
        recompute(player);
    }

    /** A toggle changed (swap, gesture prefs): re-resolve. */
    public void refresh(Player player) {
        recompute(player);
        ensureInstalled(player);
    }

    // ------------------------------------------------------ resolution

    private void recompute(Player player) {
        UUID id = player.getUniqueId();
        GestureSettings eff = inputs.effective(player);
        Stamp stamp = stamps.get(id);
        boolean fresh = stamp != null
                && System.currentTimeMillis() - stamp.atMs() <= STAMP_TTL_MS;
        GuideStyle lastInput = inputs.lastInput(id);
        boolean lastInputEnabled = lastInputEnabled(lastInput, player, eff);
        GuideStyle style = GuideStyleResolver.resolve(
                new GuideStyleResolver.Inputs(
                        fresh ? stamp.style() : null, fresh,
                        lastInput, lastInputEnabled,
                        inputs.swapOn(player),
                        inputs.bedrock(player),
                        eff.chordEnabled(), eff.holdEnabled(),
                        eff.sigilEnabled()));
        entries.put(id, new Entry(style, eff.sigilEnabled()));
    }

    private boolean lastInputEnabled(GuideStyle style, Player player,
                                     GestureSettings eff) {
        if (style == null) {
            return false;
        }
        return switch (style) {
            case CHORD -> eff.chordEnabled();
            case HOLD -> eff.holdEnabled();
            case SIGIL -> eff.sigilEnabled();
            case MENU -> true;
            // A swap style only speaks while the swap is on;
            // resolver rule 3 owns that case.
            case SWAP -> inputs.swapOn(player);
            case STOCK -> false;
        };
    }

    private void ensureInstalled(Player player) {
        Entry entry = entries.get(player.getUniqueId());
        if (entry == null || entry.style() == GuideStyle.STOCK) {
            return;
        }
        if (installed.putIfAbsent(player.getUniqueId(),
                Boolean.TRUE) != null) {
            return;
        }
        if (!GuideTextBridge.install(player, this)) {
            installed.remove(player.getUniqueId());
        }
    }

    // ------------------------------------------------------ the rewrite

    /**
     * GuideTextBridge.Rewriter: the styled legacy line for
     * a tutorial packet's plain text, or null to pass the
     * packet through untouched. Runs on the channel's event
     * loop; reads only the concurrent cache.
     */
    @Override
    public String rewrite(UUID playerId, String plainText) {
        GuideText.Line line = GuideText.match(plainText);
        if (line == null) {
            return null;
        }
        Entry entry = entries.get(playerId);
        if (entry == null) {
            return null;
        }
        return GuideText.styled(line, entry.style(),
                thirdTapUtility.getAsBoolean(), entry.sigilEnabled());
    }

    /** The player's currently resolved style (status surface). */
    public GuideStyle styleOf(UUID playerId) {
        Entry entry = entries.get(playerId);
        return entry == null ? GuideStyle.STOCK : entry.style();
    }

    /** Test seam: the stamp/caches without a server. */
    Function<UUID, GuideStyle> styleLookup() {
        return this::styleOf;
    }
}
