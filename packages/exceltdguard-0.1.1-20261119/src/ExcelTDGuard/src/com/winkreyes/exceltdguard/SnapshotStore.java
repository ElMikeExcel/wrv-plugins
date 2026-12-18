package com.winkreyes.exceltdguard;

import com.winkreyes.exceltdguard.core.Snapshot;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

/**
 * Snapshot custody: an in-memory ConcurrentHashMap mirrored to
 * plugins/ExcelTDGuard/snapshots.yml, saved synchronously on every
 * mutation (SCOPE.md section 4 - family-server scale, a handful of
 * entries at most). Persistence is what makes the disconnect and
 * server-restart paths restore at next join.
 */
final class SnapshotStore {

    private final File file;
    private final Logger log;
    private final ConcurrentHashMap<UUID, Snapshot> map = new ConcurrentHashMap<>();

    SnapshotStore(File dataFolder, Logger log) {
        this.file = new File(dataFolder, "snapshots.yml");
        this.log = log;
    }

    synchronized void load() {
        map.clear();
        if (!file.exists()) return;
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection players = yml.getConfigurationSection("players");
        if (players == null) return;
        for (String key : players.getKeys(false)) {
            try {
                UUID id = UUID.fromString(key);
                ConfigurationSection e = players.getConfigurationSection(key);
                if (e == null) continue;
                Snapshot s = Snapshot.fromMap(e.getValues(false));
                if (s != null) map.put(id, s);
            } catch (IllegalArgumentException ex) {
                log.warning("ExcelTDGuard: skipping snapshots.yml entry with bad UUID '" + key + "'");
            }
        }
    }

    /** Purge entries older than the configured max age; returns the count removed. */
    synchronized int purgeStale(long nowMs, int maxAgeDays) {
        int before = map.size();
        map.values().removeIf(s -> s.isStale(nowMs, maxAgeDays));
        int removed = before - map.size();
        if (removed > 0) save();
        return removed;
    }

    boolean has(UUID id) { return map.containsKey(id); }

    Snapshot get(UUID id) { return map.get(id); }

    int size() { return map.size(); }

    Map<UUID, Snapshot> view() { return Map.copyOf(map); }

    /** Put only if absent (idempotent entry, SCOPE section 5.5). Returns true if stored. */
    synchronized boolean putIfAbsent(UUID id, Snapshot s) {
        if (map.putIfAbsent(id, s) != null) return false;
        save();
        return true;
    }

    synchronized void put(UUID id, Snapshot s) {
        map.put(id, s);
        save();
    }

    /** Remove and return the snapshot (one-shot restore, SCOPE section 5.2). */
    synchronized Snapshot take(UUID id) {
        Snapshot s = map.remove(id);
        if (s != null) save();
        return s;
    }

    synchronized boolean clear(UUID id) {
        if (map.remove(id) == null) return false;
        save();
        return true;
    }

    synchronized void save() {
        YamlConfiguration yml = new YamlConfiguration();
        ConfigurationSection players = yml.createSection("players");
        for (Map.Entry<UUID, Snapshot> e : map.entrySet()) {
            ConfigurationSection entry = players.createSection(e.getKey().toString());
            for (Map.Entry<String, Object> f : e.getValue().toMap().entrySet()) {
                entry.set(f.getKey(), f.getValue());
            }
        }
        try {
            file.getParentFile().mkdirs();
            yml.save(file);
        } catch (IOException ex) {
            log.warning("ExcelTDGuard: failed to save snapshots.yml (" + ex + ")");
        }
    }
}
