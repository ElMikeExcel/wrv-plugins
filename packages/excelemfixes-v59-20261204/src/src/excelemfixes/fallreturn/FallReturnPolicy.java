package excelemfixes.fallreturn;

/**
 * Fall-return policy — the pure decisions of the fall-return
 * module (v41). No Bukkit, no EliteMobs: the bridge feeds
 * primitives, this class decides, the bridge acts. Kept pure so
 * the whole state machine is plain-JVM testable, like the leash
 * module's policies.
 *
 * THE RULE: an elite in combat that is far below the point
 * EliteMobs placed it, and stays there — not navigating, with no
 * player close enough to be fighting it where it stands — has
 * fallen out of its arena and is returned to that placement
 * point. The full reasoning lives in DESIGN.md
 * (bloodtemple-fallreturn-20261130) and in the config comments;
 * the short version: a boss whose own powers break the floor
 * under it (the Blood Temple fireball softlock, Nov 30, 2026)
 * must not be able to bury itself and stall the fight.
 */
public final class FallReturnPolicy {

    private FallReturnPolicy() {}

    /** Immutable module settings (built from config by the module). */
    public static final class Settings {
        public final double yDropThreshold;
        public final long sustainMillis;
        public final double driftAllowance;
        public final double playerNearRadius;
        public final long cooldownMillis;
        public final int maxReturnsPerFight;
        public final long fightResetMillis;
        public final double voidMargin;

        public Settings(double yDropThreshold, long sustainMillis, double driftAllowance,
                        double playerNearRadius, long cooldownMillis, int maxReturnsPerFight,
                        long fightResetMillis, double voidMargin) {
            this.yDropThreshold = yDropThreshold;
            this.sustainMillis = sustainMillis;
            this.driftAllowance = driftAllowance;
            this.playerNearRadius = playerNearRadius;
            this.cooldownMillis = cooldownMillis;
            this.maxReturnsPerFight = maxReturnsPerFight;
            this.fightResetMillis = fightResetMillis;
            this.voidMargin = voidMargin;
        }
    }

    /** One poll's worth of facts about one elite, from the bridge. */
    public static final class Input {
        /** Basics: alive, same world as anchor, not a flying kind,
         *  not owner-excluded, world in scope. */
        public final boolean eligible;
        /** EM in combat, or damagers present, or a target set. */
        public final boolean inCombat;
        /** anchorY - bodyY >= the configured threshold. */
        public final boolean below;
        /** In the void band (only meaningful when below). */
        public final boolean voidBand;
        /** A player is within player-near-radius (3D) of the body. */
        public final boolean anyPlayerNear;
        public final double x;
        public final double z;

        public Input(boolean eligible, boolean inCombat, boolean below, boolean voidBand,
                     boolean anyPlayerNear, double x, double z) {
            this.eligible = eligible;
            this.inCombat = inCombat;
            this.below = below;
            this.voidBand = voidBand;
            this.anyPlayerNear = anyPlayerNear;
            this.x = x;
            this.z = z;
        }
    }

    public enum Action { NONE, RETURN }

    /** True when the body is at least {@code threshold} below the anchor. */
    public static boolean isBelow(double anchorY, double bodyY, double threshold) {
        return anchorY - bodyY >= threshold;
    }

    /** True when the body is inside the void band at the world's floor. */
    public static boolean inVoidBand(double bodyY, double worldMinY, double margin) {
        return bodyY <= worldMinY + margin;
    }

    /** Horizontal distance between two points. */
    public static double drift(double x1, double z1, double x2, double z2) {
        double dx = x2 - x1;
        double dz = z2 - z1;
        return Math.sqrt(dx * dx + dz * dz);
    }

    /**
     * Per-elite state across polls: the below-window, the
     * per-fight return counter, and the post-return cooldown.
     * One tracker per tracked elite; the bridge drops it when
     * EliteMobs stops tracking the elite or it dies.
     */
    public static final class Tracker {
        private long belowSinceMillis = -1;
        private double windowX;
        private double windowZ;
        private int returnsUsed;
        private long cooldownUntilMillis;
        private long outOfCombatSinceMillis = -1;
        private boolean capLogged;

        public Action poll(Input in, Settings s, long nowMillis) {
            if (!in.eligible || !in.inCombat) {
                resetWindow();
                noteOutOfCombat(s, nowMillis);
                return Action.NONE;
            }
            outOfCombatSinceMillis = -1;
            if (nowMillis < cooldownUntilMillis) {
                resetWindow();
                return Action.NONE;
            }
            if (returnsUsed >= s.maxReturnsPerFight) return Action.NONE;
            if (!in.below) {
                resetWindow();
                return Action.NONE;
            }
            // The void band needs no sustain window: nothing
            // legitimately fights from there, and waiting only
            // lets the fall finish.
            if (in.voidBand) return Action.RETURN;
            if (belowSinceMillis < 0) {
                startWindow(in, nowMillis);
                return Action.NONE;
            }
            if (drift(windowX, windowZ, in.x, in.z) > s.driftAllowance) {
                // It is moving horizontally — navigating, not
                // stranded. Restart the window where it is now.
                startWindow(in, nowMillis);
                return Action.NONE;
            }
            // Players right there means the fight is reachable
            // where it stands (a lower floor they followed it
            // to). Hold; the window keeps aging and fires only
            // if the boss is still stranded after they leave.
            if (in.anyPlayerNear) return Action.NONE;
            if (nowMillis - belowSinceMillis >= s.sustainMillis) return Action.RETURN;
            return Action.NONE;
        }

        /** The bridge executed a return: count it, cool down, re-arm. */
        public void onReturned(Settings s, long nowMillis) {
            returnsUsed++;
            cooldownUntilMillis = nowMillis + s.cooldownMillis;
            resetWindow();
        }

        private void noteOutOfCombat(Settings s, long nowMillis) {
            if (outOfCombatSinceMillis < 0) {
                outOfCombatSinceMillis = nowMillis;
                return;
            }
            if (nowMillis - outOfCombatSinceMillis >= s.fightResetMillis) {
                // A fresh fight: the per-fight budget resets.
                returnsUsed = 0;
                cooldownUntilMillis = 0;
                capLogged = false;
                outOfCombatSinceMillis = nowMillis;
            }
        }

        private void startWindow(Input in, long nowMillis) {
            belowSinceMillis = nowMillis;
            windowX = in.x;
            windowZ = in.z;
        }

        private void resetWindow() {
            belowSinceMillis = -1;
        }

        public int returnsUsed() {
            return returnsUsed;
        }

        public boolean isCapped(Settings s) {
            return returnsUsed >= s.maxReturnsPerFight;
        }

        public boolean capLogged() {
            return capLogged;
        }

        public void markCapLogged() {
            capLogged = true;
        }
    }
}
