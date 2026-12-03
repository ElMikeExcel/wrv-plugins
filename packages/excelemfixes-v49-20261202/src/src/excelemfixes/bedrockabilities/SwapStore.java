package excelemfixes.bedrockabilities;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * The hotbar swap's persistence (ExcelEMFixes v35,
 * bedrock-abilities): per-player vault records and swap
 * preferences in one YAML file in the plugin data folder
 * (bedrock-abilities-swap.yml), following the pack's
 * caster-xp-sharing.yml precedent.
 *
 * The vault record is the crash-safety half of the
 * design: engaging is write-ahead - the record is
 * serialized and flushed BEFORE any icon is placed, so
 * there is no moment where icons exist in a hotbar but
 * the real items exist only in memory. The record is
 * deleted only after a restore has written the stacks
 * back; a stale record whose contents already match the
 * hotbar is a no-op for the join recovery because restore
 * is idempotent.
 *
 * ItemStacks ride Bukkit's own configuration
 * serialization (they are ConfigurationSerializable), so
 * what comes back is byte-faithful: material, amount and
 * full meta. An empty slot is stored as an absent key and
 * reads back as null - the same empties, no phantoms.
 *
 * Main-thread only, like everything else in the leg.
 * Every failure is logged and reported to the caller as a
 * false / null - never thrown into an event handler.
 */
public final class SwapStore {

    /** The persisted format's version, stamped on every vault record. */
    static final int FORMAT_VERSION = 1;

    private final File file;
    private final Logger log;

    SwapStore(File file, Logger log) {
        this.file = file;
        this.log = log;
    }

    // ------------------------------------------------------------ vaults

    /** True when a persisted vault record exists for the player. */
    public boolean hasVault(UUID player) {
        YamlConfiguration yaml = load();
        return yaml != null && yaml.isConfigurationSection("vaults." + player);
    }

    /**
     * Writes the vault record and flushes it to disk.
     * Returns false on any failure - the caller MUST treat
     * that as "engage aborted, no icon was placed."
     */
    public boolean saveVault(UUID player, SwapVault<ItemStack> vault) {
        YamlConfiguration yaml = load();
        if (yaml == null) {
            return false;
        }
        String base = "vaults." + player;
        yaml.set(base + ".version", vault.formatVersion());
        yaml.set(base + ".engaged-at", vault.engagedAtTick());
        List<ItemStack> originals = vault.originals();
        for (int i = 0; i < SwapSlots.SLOT_COUNT; i++) {
            ItemStack stack = i < originals.size() ? originals.get(i) : null;
            // A null value clears the key: an empty slot is an
            // absent key, and reads back as null.
            yaml.set(base + ".originals." + i, stack);
        }
        yaml.set(base + ".overflow", vault.overflow());
        return save(yaml);
    }

    /** Loads a persisted vault, or null when none exists / it cannot be read. */
    public SwapVault<ItemStack> loadVault(UUID player) {
        YamlConfiguration yaml = load();
        if (yaml == null || !yaml.isConfigurationSection("vaults." + player)) {
            return null;
        }
        try {
            String base = "vaults." + player;
            List<ItemStack> originals = new ArrayList<>(SwapSlots.SLOT_COUNT);
            for (int i = 0; i < SwapSlots.SLOT_COUNT; i++) {
                originals.add(yaml.getItemStack(base + ".originals." + i));
            }
            List<ItemStack> overflow = new ArrayList<>();
            List<?> raw = yaml.getList(base + ".overflow");
            if (raw != null) {
                for (Object entry : raw) {
                    if (entry instanceof ItemStack stack) {
                        overflow.add(stack);
                    }
                }
            }
            SwapVault<ItemStack> vault = new SwapVault<>();
            vault.load(originals, overflow,
                    yaml.getLong(base + ".engaged-at", 0L),
                    yaml.getInt(base + ".version", FORMAT_VERSION));
            return vault;
        } catch (Throwable t) {
            log.warning("bedrock-abilities: swap vault record for " + player
                    + " could not be read (" + t + ") - leaving it in place.");
            return null;
        }
    }

    /** Deletes a vault record (after a restore has written the stacks back). */
    public void deleteVault(UUID player) {
        YamlConfiguration yaml = load();
        if (yaml == null) {
            return;
        }
        yaml.set("vaults." + player, null);
        save(yaml);
    }

    // ------------------------------------------------------- preferences

    /** The player's persisted swap preference (default OFF). */
    public boolean preference(UUID player) {
        YamlConfiguration yaml = load();
        return yaml != null && yaml.getBoolean("preferences." + player, false);
    }

    /** Persists the player's swap preference. */
    public void setPreference(UUID player, boolean on) {
        YamlConfiguration yaml = load();
        if (yaml == null) {
            return;
        }
        yaml.set("preferences." + player, on);
        save(yaml);
    }

    // ------------------------------------------------------------- io

    private YamlConfiguration load() {
        try {
            return YamlConfiguration.loadConfiguration(file);
        } catch (Throwable t) {
            log.warning("bedrock-abilities: swap store could not be read ("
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
            log.warning("bedrock-abilities: swap store could not be written ("
                    + e + ").");
            return false;
        }
    }
}
