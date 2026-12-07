package excelemfixes.bedrockabilities;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Persistence for the per-player gesture toggles
 * (ExcelEMFixes v36, bedrock-abilities): one YAML file in
 * the plugin data folder (bedrock-abilities-gesture-prefs.yml),
 * following the pack's SwapStore / caster-xp-sharing.yml
 * precedent.
 *
 * Shape: players.<uuid>.chord / .hold / .sigil booleans.
 * An ABSENT key means the shipped default (on), so the
 * file only ever records players who changed something,
 * and a player who toggles everything back on is
 * indistinguishable from a player who never touched the
 * settings - both read GesturePrefs.DEFAULTS. There is no
 * migration: a v35 data folder simply has no such file
 * yet, and every player starts at the defaults, which are
 * the v34/v35 behavior.
 *
 * Main-thread only, like everything else in the module.
 * Every failure is logged and reported as the defaults /
 * a false - never thrown into a command or event handler:
 * a prefs file that cannot be read must never cost a
 * player their abilities.
 */
public final class GesturePrefsStore {

    private final File file;
    private final Logger log;

    GesturePrefsStore(File file, Logger log) {
        this.file = file;
        this.log = log;
    }

    /** The player's persisted choices (DEFAULTS when nothing is recorded). */
    public GesturePrefs prefs(UUID player) {
        YamlConfiguration yaml = load();
        if (yaml == null) {
            return GesturePrefs.DEFAULTS;
        }
        String base = "players." + player;
        if (!yaml.isConfigurationSection(base)) {
            return GesturePrefs.DEFAULTS;
        }
        return new GesturePrefs(
                yaml.getBoolean(base + ".chord", true),
                yaml.getBoolean(base + ".hold", true),
                yaml.getBoolean(base + ".sigil", true));
    }

    /**
     * Persists one leg of a player's choices. Returns false
     * when the write failed (the caller tells the player the
     * setting could not be saved; nothing else changes).
     */
    public boolean set(UUID player, GesturePrefs.Leg leg, boolean on) {
        YamlConfiguration yaml = load();
        if (yaml == null) {
            return false;
        }
        yaml.set("players." + player + "." + leg.key(), on);
        return save(yaml);
    }

    /**
     * The player's last-used ability input style
     * (ExcelEMFixes v39, guide-text leg): recorded by the
     * fire path after each successful cast through one of
     * the module's own inputs, read back by the guide-text
     * resolver as "the style they actually play". Stored as
     * players.<uuid>.last-input next to the gesture toggles.
     * An absent or unreadable key means never recorded
     * (null) - the resolver falls through to its next rule.
     */
    public GuideStyle lastInput(UUID player) {
        YamlConfiguration yaml = load();
        if (yaml == null) {
            return null;
        }
        return GuideStyle.fromKey(
                yaml.getString("players." + player + ".last-input"));
    }

    /**
     * Records the last-used input style. Returns false when
     * the write failed; the caller treats that as "not
     * recorded" and says nothing to the player (a cast is
     * never blocked by its own bookkeeping).
     */
    public boolean setLastInput(UUID player, GuideStyle style) {
        if (style == null || style == GuideStyle.STOCK) {
            return false;
        }
        YamlConfiguration yaml = load();
        if (yaml == null) {
            return false;
        }
        yaml.set("players." + player + ".last-input", style.key());
        return save(yaml);
    }

    // ------------------------------------------------------------- io

    private YamlConfiguration load() {
        try {
            return YamlConfiguration.loadConfiguration(file);
        } catch (Throwable t) {
            log.warning("bedrock-abilities: gesture prefs could not be read ("
                    + t + ").");
            return null;
        }
    }

    private boolean save(YamlConfiguration yaml) {
        try {
            File parent = file.getParentFile();
            if (parent != null) {
                parent.mkdirs();
            }
            yaml.save(file);
            return true;
        } catch (IOException | RuntimeException e) {
            log.warning("bedrock-abilities: gesture prefs could not be written ("
                    + e + ").");
            return false;
        }
    }
}
