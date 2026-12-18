package com.winkreyes.excelatlas;

import org.bukkit.ChunkSnapshot;
import org.bukkit.Material;

/**
 * Read-only view of ONE chunk's blocks, the only thing terrain
 * sampling is allowed to read (ExcelAtlas v1 async fix).
 *
 * Sampling never touches a live World or Chunk: a view is backed
 * by an immutable ChunkSnapshot taken after Paper's async chunk
 * loader delivered the chunk, so reads are safe on any thread and
 * can never fall into a synchronous chunk load. Coordinates are
 * chunk-local (0..15 on x/z, world y).
 */
public interface ChunkView {

    /** Highest non-air block y at this local column (ChunkSnapshot semantics). */
    int highestBlockYAt(int localX, int localZ);

    /** Block material at this local position. */
    Material blockTypeAt(int localX, int y, int localZ);

    /** ChunkView over a Paper ChunkSnapshot (immutable, async-safe). */
    final class SnapshotChunkView implements ChunkView {

        private final ChunkSnapshot snapshot;

        public SnapshotChunkView(ChunkSnapshot snapshot) {
            this.snapshot = snapshot;
        }

        @Override
        public int highestBlockYAt(int localX, int localZ) {
            return snapshot.getHighestBlockYAt(localX, localZ);
        }

        @Override
        public Material blockTypeAt(int localX, int y, int localZ) {
            return snapshot.getBlockType(localX, y, localZ);
        }
    }
}
