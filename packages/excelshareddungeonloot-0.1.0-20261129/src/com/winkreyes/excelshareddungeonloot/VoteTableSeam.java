package com.winkreyes.excelshareddungeonloot;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import org.bukkit.scheduler.BukkitTask;

/**
 * The vote-suppression seam.
 *
 * <p>EliteMobs exposes no public API to cancel a Need/Greed vote once an
 * item entered {@code SharedLootTable}: {@code getLoot()} returns a copy,
 * there is no remove/close method, and {@code EliteMobDeathEvent} is not
 * cancellable. The only way to stop a vote distributing is the table's own
 * private {@code closeWithoutDistribution()} (verified present in the live
 * EliteMobs 10.9.10 jar and in 10.9.12). This class is the single place
 * that touches EliteMobs internals by reflection, and it is fail-safe by
 * construction: if any member fails to resolve, or any suppression step
 * fails verification, {@link #suppress} returns false and the caller must
 * stand down WITHOUT delivering anything, so the stock vote proceeds and
 * no loot is ever duplicated or destroyed.
 *
 * <p>Verified member names (javap over both jars, see DESIGN.md):
 * class {@code com.magmaguy.elitemobs.items.customloottable.SharedLootTable},
 * method {@code closeWithoutDistribution()}, fields {@code participants}
 * ({@code LinkedHashMap<UUID, Player>}), {@code distributionTask},
 * {@code closed}, {@code loot}.
 */
public final class VoteTableSeam {

    public static final String TABLE_CLASS =
            "com.magmaguy.elitemobs.items.customloottable.SharedLootTable";

    private Method closeMethod;
    private Field participantsField;
    private Field distributionTaskField;
    private Field closedField;
    private Field lootField;
    private boolean resolved;
    private String detail = "not resolved yet";

    /** Resolve against the real EliteMobs class. False = seam unavailable. */
    public boolean resolve() {
        return resolve(TABLE_CLASS);
    }

    /** Same, against an arbitrary class name (used by the negative test). */
    public boolean resolve(String className) {
        resolved = false;
        try {
            Class<?> tableClass = Class.forName(className);
            closeMethod = tableClass.getDeclaredMethod("closeWithoutDistribution");
            closeMethod.setAccessible(true);
            participantsField = tableClass.getDeclaredField("participants");
            participantsField.setAccessible(true);
            distributionTaskField = tableClass.getDeclaredField("distributionTask");
            distributionTaskField.setAccessible(true);
            closedField = tableClass.getDeclaredField("closed");
            closedField.setAccessible(true);
            lootField = tableClass.getDeclaredField("loot");
            lootField.setAccessible(true);
            resolved = true;
            detail = "OK: closeWithoutDistribution + participants/distributionTask/closed/loot bound on "
                    + className;
            return true;
        } catch (Exception e) {
            detail = "FAIL: " + e.getClass().getSimpleName() + ": " + e.getMessage();
            return false;
        }
    }

    public boolean isResolved() {
        return resolved;
    }

    public String detail() {
        return detail;
    }

    /**
     * The vote participants EliteMobs itself recorded for this table:
     * the authoritative set the vote would have distributed among.
     * Empty set on any failure (caller falls back to its own snapshot).
     */
    @SuppressWarnings("unchecked")
    public Set<UUID> readParticipantIds(Object table) {
        LinkedHashSet<UUID> ids = new LinkedHashSet<>();
        if (!resolved || table == null) {
            return ids;
        }
        try {
            Object raw = participantsField.get(table);
            if (raw instanceof LinkedHashMap<?, ?> map) {
                for (Object key : map.keySet()) {
                    if (key instanceof UUID uuid) {
                        ids.add(uuid);
                    }
                }
            }
        } catch (Exception ignored) {
            // Fall through with whatever was collected (possibly empty).
        }
        return ids;
    }

    /**
     * Suppress the vote for one table. Verifies the result: the table must
     * report closed, its distribution task must be gone/cancelled, and it
     * must be out of the public registry. If the primary close call does
     * not verify, a forced path (cancel task, clear entries, mark closed,
     * remove from registry) runs and is verified the same way. Any failure
     * returns false: the caller must then stand down without delivering.
     */
    @SuppressWarnings("unchecked")
    public boolean suppress(Object table, Object eliteEntity) {
        if (!resolved || table == null || eliteEntity == null) {
            return false;
        }
        try {
            try {
                closeMethod.invoke(table);
            } catch (Exception primaryFailed) {
                // Fall through to the forced path below.
            }
            if (verifySuppressed(table, eliteEntity)) {
                return true;
            }
            // Forced path: cancel the task, clear the entries, mark closed,
            // drop the table from the public registry.
            try {
                Object task = distributionTaskField.get(table);
                if (task instanceof BukkitTask bukkitTask) {
                    bukkitTask.cancel();
                }
            } catch (Exception ignored) {
            }
            try {
                Object loot = lootField.get(table);
                if (loot instanceof java.util.List<?> list) {
                    list.clear();
                }
            } catch (Exception ignored) {
            }
            try {
                closedField.setBoolean(table, true);
            } catch (Exception ignored) {
            }
            try {
                java.util.Map<?, ?> registry = registry();
                if (registry != null) {
                    registry.remove(eliteEntity);
                }
            } catch (Exception ignored) {
            }
            return verifySuppressed(table, eliteEntity);
        } catch (Exception e) {
            return false;
        }
    }

    private boolean verifySuppressed(Object table, Object eliteEntity) {
        try {
            boolean closed = closedField.getBoolean(table);
            Object task = distributionTaskField.get(table);
            boolean taskGone = task == null
                    || !(task instanceof BukkitTask bukkitTask) || bukkitTask.isCancelled();
            java.util.Map<?, ?> registry = registry();
            boolean removed = registry == null || !registry.containsKey(eliteEntity);
            return closed && taskGone && removed;
        } catch (Exception e) {
            return false;
        }
    }

    /** The public registry, via EliteMobs' own public getter. */
    private static java.util.Map<?, ?> registry() {
        try {
            return com.magmaguy.elitemobs.items.customloottable.SharedLootTable.getSharedLootTables();
        } catch (Exception e) {
            return null;
        }
    }
}
