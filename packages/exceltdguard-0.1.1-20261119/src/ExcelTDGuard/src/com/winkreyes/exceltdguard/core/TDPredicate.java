package com.winkreyes.exceltdguard.core;

import java.util.Set;

/**
 * The isTD predicate (SCOPE.md section 3d, as amended by the TD
 * world-name probe, PROBE-RESULT.md sections 4.6 and 5.3).
 *
 * A world is TD when its Bukkit name OR its key string matches:
 * an exact entry, or a prefix entry. The probe proved session worlds
 * are dynamic clones named {@code <level worldName>_<index>}
 * (etd_tutorial_0, etd_focus_0, ...), so an exact-only set can never
 * enumerate them; the shipped defaults therefore carry the prefix
 * rule {@code etd_} for names and {@code minecraft:etd_} for keys,
 * which covers the hub (etd_spawn) and every clone of every level
 * at any index, including levels added later.
 *
 * The boot scratch world eternaltd_blueprint_conversion does NOT
 * match: it starts with eternaltd_, not etd_ - and no player can
 * ever be inside it. That exclusion is pinned by test.
 *
 * Pure JVM: inputs are plain strings so the suites run server-free.
 * Null name/key never matches.
 */
public final class TDPredicate {

    private final Set<String> names;
    private final Set<String> namePrefixes;
    private final Set<String> keys;
    private final Set<String> keyPrefixes;

    public TDPredicate(Set<String> names, Set<String> namePrefixes,
                       Set<String> keys, Set<String> keyPrefixes) {
        this.names = names == null ? Set.of() : Set.copyOf(names);
        this.namePrefixes = namePrefixes == null ? Set.of() : Set.copyOf(namePrefixes);
        this.keys = keys == null ? Set.of() : Set.copyOf(keys);
        this.keyPrefixes = keyPrefixes == null ? Set.of() : Set.copyOf(keyPrefixes);
    }

    public boolean isTD(String worldName, String worldKey) {
        if (worldName != null) {
            if (names.contains(worldName)) return true;
            for (String p : namePrefixes) {
                if (!p.isEmpty() && worldName.startsWith(p)) return true;
            }
        }
        if (worldKey != null) {
            if (keys.contains(worldKey)) return true;
            for (String p : keyPrefixes) {
                if (!p.isEmpty() && worldKey.startsWith(p)) return true;
            }
        }
        return false;
    }

    /**
     * The hub is a TD world matched by EXACT name/key only (the
     * shipped exact set holds only etd_spawn). A session clone
     * (etd_&lt;base&gt;_&lt;index&gt;) matches by prefix, never exactly,
     * so exact-match is exactly the hub / session split.
     */
    public boolean isHubWorld(String worldName, String worldKey) {
        if (worldName != null && names.contains(worldName)) return true;
        return worldKey != null && keys.contains(worldKey);
    }

    /**
     * A session-clone world: TD by the predicate but not the hub.
     * This is the 0.1.1 session boundary: clone -&gt; hub is a session
     * end (restore), hub -&gt; clone is a session start (snapshot if
     * none held + entry flight guard).
     */
    public boolean isSessionWorld(String worldName, String worldKey) {
        return isTD(worldName, worldKey) && !isHubWorld(worldName, worldKey);
    }

    public Set<String> names() { return names; }
    public Set<String> namePrefixes() { return namePrefixes; }
    public Set<String> keys() { return keys; }
    public Set<String> keyPrefixes() { return keyPrefixes; }
}
