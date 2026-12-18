package excelemfixes.shareddungeonloot;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.scheduler.BukkitTask;

/**
 * The vote-table seam.
 *
 * <p>EliteMobs exposes no public API to cancel a Need/Greed vote once an
 * item entered {@code SharedLootTable}: {@code getLoot()} returns a copy,
 * there is no remove/close method, and {@code EliteMobDeathEvent} is not
 * cancellable. The only way to stop a vote distributing is the table's own
 * private {@code closeWithoutDistribution()} (verified present in the live
 * EliteMobs 10.9.10 jar). This class is the single place that touches
 * EliteMobs internals by reflection, and it is fail-safe by construction:
 * if any member fails to resolve, or any suppression step fails
 * verification, {@link #suppress} returns false and the caller must stand
 * down WITHOUT delivering anything, so the stock vote proceeds and no loot
 * is ever duplicated or destroyed.
 *
 * <p>TWO REGISTRIES (v78 root cause, CFR-verified against 10.9.10):
 * {@code SharedLootTable} keeps {@code sharedLootTables}
 * (HashMap&lt;EliteEntity, table&gt;, public getter) AND
 * {@code partyLootTables} (Map&lt;UUID partyId, table&gt;, NO public
 * getter). Party-routed loot ({@code SharedLootTable.addPartyLoot} —
 * the path boss-loot entries without a {@code difficultyid} take) only
 * ever lands in {@code partyLootTables}, so the v77 lookup in the shared
 * registry could never observe a party vote table. {@link #findTable}
 * therefore searches both registries, matching via
 * {@link SharedLootCore#pickVoteTable}: by the table's own
 * {@code eliteEntity} UUID first, then by its {@code partyId}.
 *
 * <p>Verified member names (javap + CFR over the pinned 10.9.10 jar):
 * class {@code com.magmaguy.elitemobs.items.customloottable.SharedLootTable},
 * method {@code closeWithoutDistribution()}, instance fields
 * {@code participants} ({@code LinkedHashMap<UUID, Player>}),
 * {@code distributionTask}, {@code closed}, {@code loot},
 * {@code eliteEntity}, {@code partyId}; static fields
 * {@code sharedLootTables}, {@code partyLootTables}. Note that
 * {@code closeWithoutDistribution()} in 10.9.10 does NOT remove the table
 * from either registry (only {@code distribute()} does, via its private
 * {@code removeFromRegistry()}), so suppression verification always
 * expects the forced path below to perform the registry removal.
 */
public final class VoteTableSeam {

    public static final String TABLE_CLASS =
            "com.magmaguy.elitemobs.items.customloottable.SharedLootTable";

    private Method closeMethod;
    private Field participantsField;
    private Field distributionTaskField;
    private Field closedField;
    private Field lootField;
    private Field eliteEntityField;
    private Field partyIdField;
    private Field partyRegistryField;
    private boolean resolved;
    private boolean partyRegistryBound;
    private String detail = "not resolved yet";

    /** Resolve against the real EliteMobs class. False = seam unavailable. */
    public boolean resolve() {
        return resolve(TABLE_CLASS);
    }

    /** Same, against an arbitrary class name (used by the negative test). */
    public boolean resolve(String className) {
        resolved = false;
        partyRegistryBound = false;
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
            eliteEntityField = tableClass.getDeclaredField("eliteEntity");
            eliteEntityField.setAccessible(true);
            partyIdField = tableClass.getDeclaredField("partyId");
            partyIdField.setAccessible(true);
            // The party registry is the v78 addition. If it alone fails
            // to bind, the seam still resolves for the shared registry
            // (v77 behaviour), reported via partyRegistryBound(); a party
            // table's suppression then cannot verify (see
            // verifySuppressed), so nothing is delivered on a
            // half-bound seam.
            try {
                partyRegistryField = tableClass.getDeclaredField("partyLootTables");
                partyRegistryField.setAccessible(true);
                partyRegistryBound = true;
            } catch (Exception e) {
                partyRegistryField = null;
                partyRegistryBound = false;
            }
            resolved = true;
            detail = "OK: closeWithoutDistribution + participants/distributionTask/closed/loot"
                    + "/eliteEntity/partyId bound on " + className
                    + "; partyLootTables bound=" + partyRegistryBound;
            return true;
        } catch (Exception e) {
            detail = "FAIL: " + e.getClass().getSimpleName() + ": " + e.getMessage();
            return false;
        }
    }

    public boolean isResolved() {
        return resolved;
    }

    /** True when the party registry (v78) also bound. */
    public boolean partyRegistryBound() {
        return partyRegistryBound;
    }

    public String detail() {
        return detail;
    }

    /**
     * Find this kill's vote table across BOTH EliteMobs registries.
     *
     * @param eliteEntity the dead boss's EliteEntity (identity key for
     *                    the shared registry, UUID source for matching)
     * @param eliteUuid   the dead boss's EliteMobs UUID
     * @param partyId     the kill party's id, or null if unreadable
     * @return the table, or null when no registered table matches
     */
    public Object findTable(Object eliteEntity, UUID eliteUuid, UUID partyId) {
        if (!resolved || eliteEntity == null || eliteUuid == null) {
            return null;
        }
        try {
            // Fast path: the shared registry's own identity lookup.
            Map<?, ?> shared = sharedRegistry();
            if (shared != null) {
                Object direct = shared.get(eliteEntity);
                if (direct != null) {
                    return direct;
                }
            }
            // Full scan of both registries, matched by the pure core:
            // elite UUID first (either registry), then party id (a party
            // table created by an earlier kill of the same party still
            // holds this kill's loot, but its eliteEntity is that
            // earlier boss).
            List<Object> tables = new ArrayList<>();
            List<SharedLootCore.VoteTableCandidate> candidates = new ArrayList<>();
            collect(shared, tables, candidates);
            collect(partyRegistry(), tables, candidates);
            int picked = SharedLootCore.pickVoteTable(candidates, eliteUuid, partyId);
            return picked < 0 ? null : tables.get(picked);
        } catch (Exception e) {
            return null;
        }
    }

    private void collect(Map<?, ?> registry, List<Object> tables,
                         List<SharedLootCore.VoteTableCandidate> candidates) {
        if (registry == null) {
            return;
        }
        for (Object table : registry.values()) {
            if (table == null) {
                continue;
            }
            candidates.add(new SharedLootCore.VoteTableCandidate(
                    tables.size(), readEliteUuid(table), readPartyId(table)));
            tables.add(table);
        }
    }

    /** The EliteMobs UUID of the boss a table was created for, or null. */
    public UUID readEliteUuid(Object table) {
        if (!resolved || table == null) {
            return null;
        }
        try {
            Object elite = eliteEntityField.get(table);
            if (elite == null) {
                return null;
            }
            Object uuid = elite.getClass().getMethod("getEliteUUID").invoke(elite);
            return uuid instanceof UUID u ? u : null;
        } catch (Exception e) {
            return null;
        }
    }

    /** The party id a table is registered under, or null for shared tables. */
    public UUID readPartyId(Object table) {
        if (!resolved || table == null) {
            return null;
        }
        try {
            Object id = partyIdField.get(table);
            return id instanceof UUID u ? u : null;
        } catch (Exception e) {
            return null;
        }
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
     * must be out of BOTH registries. If the primary close call does not
     * verify, a forced path (cancel task, clear entries, mark closed,
     * remove from both registries) runs and is verified the same way.
     * Any failure returns false: the caller must then stand down without
     * delivering.
     */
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
            // drop the table from BOTH registries (closeWithoutDistribution
            // removes it from neither in 10.9.10).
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
            removeFromRegistries(table, eliteEntity);
            return verifySuppressed(table, eliteEntity);
        } catch (Exception e) {
            return false;
        }
    }

    private void removeFromRegistries(Object table, Object eliteEntity) {
        try {
            Map<?, ?> shared = sharedRegistry();
            if (shared != null) {
                shared.remove(eliteEntity);
            }
        } catch (Exception ignored) {
        }
        try {
            Map<?, ?> party = partyRegistry();
            if (party != null) {
                UUID partyId = readPartyId(table);
                if (partyId != null) {
                    party.remove(partyId);
                }
                // Belt and braces: a table keyed differently still goes.
                party.values().removeIf(t -> t == table);
            }
        } catch (Exception ignored) {
        }
    }

    private boolean verifySuppressed(Object table, Object eliteEntity) {
        try {
            boolean closed = closedField.getBoolean(table);
            Object task = distributionTaskField.get(table);
            boolean taskGone = task == null
                    || !(task instanceof BukkitTask bukkitTask) || bukkitTask.isCancelled();
            Map<?, ?> shared = sharedRegistry();
            boolean outOfShared = shared == null
                    || (!shared.containsKey(eliteEntity) && !shared.containsValue(table));
            boolean outOfParty;
            Map<?, ?> party = partyRegistry();
            if (party == null) {
                // Unbound party registry: only verifiable when the table
                // is not a party table at all.
                outOfParty = readPartyId(table) == null;
            } else {
                outOfParty = !party.containsValue(table);
            }
            return closed && taskGone && outOfShared && outOfParty;
        } catch (Exception e) {
            return false;
        }
    }

    /** The shared registry, via EliteMobs' own public getter. */
    private static Map<?, ?> sharedRegistry() {
        try {
            return com.magmaguy.elitemobs.items.customloottable.SharedLootTable.getSharedLootTables();
        } catch (Exception e) {
            return null;
        }
    }

    /** The party registry, via the reflected static field (no public getter exists). */
    private Map<?, ?> partyRegistry() {
        if (partyRegistryField == null) {
            return null;
        }
        try {
            Object raw = partyRegistryField.get(null);
            return raw instanceof Map<?, ?> map ? map : null;
        } catch (Exception e) {
            return null;
        }
    }
}
