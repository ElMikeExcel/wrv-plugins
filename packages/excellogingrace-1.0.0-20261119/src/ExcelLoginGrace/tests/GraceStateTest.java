import com.winkreyes.excellogingrace.GraceState;
import java.util.UUID;

/** Pure-JVM tests for the D132 grace state machine. Times are fake
 * (grant at t=1000) so every boundary is exact, no sleeping. */
public final class GraceStateTest {

    private static final UUID A = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID B = UUID.fromString("22222222-2222-2222-2222-222222222222");

    public static void run() {
        System.out.println("GraceStateTest:");
        grantThenGraced();
        notGracedWithoutGrant();
        expiredAfterDuration();
        boundaryExactlyAtExpiryNotGraced();
        moveWithBlockChangeEnds();
        moveWithoutBlockChangeKeeps();
        attackEnds();
        attackWhenNotGracedIsNoOp();
        quitClears();
        rejoinResetsTimer();
        damageBlockedWhileGraced();
        damagePassesAfterEnd();
        otherPlayerUnaffected();
        purgeExpiredRemovesOnlyExpired();
        endGraceReturnsPriorState();
        customDurationRespected();
        moveAfterExpiryIsNoOp();
        remainingCountsDown();
    }

    private static GraceState state() {
        return new GraceState(10_000L);
    }

    private static void grantThenGraced() {
        GraceState s = state();
        s.grant(A, 1000L);
        Check.ok(s.isGraced(A, 1000L), "grantThenGraced: graced at grant instant");
        Check.ok(s.isGraced(A, 5000L), "grantThenGraced: graced mid-window");
    }

    private static void notGracedWithoutGrant() {
        Check.ok(!state().isGraced(A, 1000L), "notGracedWithoutGrant");
    }

    private static void expiredAfterDuration() {
        GraceState s = state();
        s.grant(A, 1000L);
        Check.ok(s.isGraced(A, 10_999L), "expiredAfterDuration: graced at +9999ms");
        Check.ok(!s.isGraced(A, 11_000L), "expiredAfterDuration: not graced at +10000ms");
        Check.ok(!s.isGraced(A, 60_000L), "expiredAfterDuration: not graced long after");
    }

    private static void boundaryExactlyAtExpiryNotGraced() {
        GraceState s = state();
        s.grant(A, 1000L);
        Check.ok(!s.isGraced(A, 11_000L), "boundaryExactlyAtExpiryNotGraced (half-open)");
    }

    private static void moveWithBlockChangeEnds() {
        GraceState s = state();
        s.grant(A, 1000L);
        Check.ok(s.onMove(A, 2000L, true), "moveWithBlockChangeEnds: ends grace");
        Check.ok(!s.isGraced(A, 2000L), "moveWithBlockChangeEnds: no longer graced");
    }

    private static void moveWithoutBlockChangeKeeps() {
        GraceState s = state();
        s.grant(A, 1000L);
        Check.ok(!s.onMove(A, 2000L, false), "moveWithoutBlockChangeKeeps: look-only ends nothing");
        Check.ok(s.isGraced(A, 2000L), "moveWithoutBlockChangeKeeps: still graced");
    }

    private static void attackEnds() {
        GraceState s = state();
        s.grant(A, 1000L);
        Check.ok(s.onAttack(A, 2000L), "attackEnds: ends grace");
        Check.ok(!s.isGraced(A, 2000L), "attackEnds: no longer graced");
    }

    private static void attackWhenNotGracedIsNoOp() {
        Check.ok(!state().onAttack(A, 2000L), "attackWhenNotGracedIsNoOp");
    }

    private static void quitClears() {
        GraceState s = state();
        s.grant(A, 1000L);
        Check.ok(s.clear(A), "quitClears: entry existed");
        Check.ok(!s.isGraced(A, 2000L), "quitClears: no longer graced");
        Check.ok(!s.clear(A), "quitClears: second clear is a no-op");
    }

    private static void rejoinResetsTimer() {
        GraceState s = state();
        s.grant(A, 1000L);
        s.grant(A, 9000L); // rejoin at +8s restarts the window
        Check.ok(s.isGraced(A, 18_999L), "rejoinResetsTimer: graced at old-expiry +7999ms");
        Check.ok(!s.isGraced(A, 19_000L), "rejoinResetsTimer: expired at new expiry");
    }

    private static void damageBlockedWhileGraced() {
        GraceState s = state();
        s.grant(A, 1000L);
        Check.ok(s.damageBlocked(A, 5000L), "damageBlockedWhileGraced");
    }

    private static void damagePassesAfterEnd() {
        GraceState s = state();
        s.grant(A, 1000L);
        s.onAttack(A, 2000L);
        Check.ok(!s.damageBlocked(A, 2001L), "damagePassesAfterEnd: attack ended grace, damage applies");
        GraceState s2 = state();
        s2.grant(A, 1000L);
        Check.ok(!s2.damageBlocked(A, 11_000L), "damagePassesAfterEnd: expiry ends protection");
    }

    private static void otherPlayerUnaffected() {
        GraceState s = state();
        s.grant(A, 1000L);
        Check.ok(!s.isGraced(B, 2000L), "otherPlayerUnaffected: B never granted");
        Check.ok(!s.damageBlocked(B, 2000L), "otherPlayerUnaffected: B takes damage");
        Check.ok(s.isGraced(A, 2000L), "otherPlayerUnaffected: A still graced");
    }

    private static void purgeExpiredRemovesOnlyExpired() {
        GraceState s = state();
        s.grant(A, 1000L);
        s.grant(B, 9000L);
        Check.eq(1, s.purgeExpired(11_000L), "purgeExpiredRemovesOnlyExpired: 1 purged");
        Check.ok(!s.isGraced(A, 11_000L), "purgeExpiredRemovesOnlyExpired: A gone");
        Check.ok(s.isGraced(B, 11_000L), "purgeExpiredRemovesOnlyExpired: B kept");
        Check.eq(1, s.size(), "purgeExpiredRemovesOnlyExpired: size 1");
    }

    private static void endGraceReturnsPriorState() {
        GraceState s = state();
        Check.ok(!s.endGrace(A), "endGraceReturnsPriorState: false when never graced");
        s.grant(A, 1000L);
        Check.ok(s.endGrace(A), "endGraceReturnsPriorState: true when graced");
        Check.ok(!s.isGraced(A, 2000L), "endGraceReturnsPriorState: gone after end");
    }

    private static void customDurationRespected() {
        GraceState s = new GraceState(5_000L);
        s.grant(A, 1000L);
        Check.ok(s.isGraced(A, 5999L), "customDurationRespected: graced at +4999ms");
        Check.ok(!s.isGraced(A, 6000L), "customDurationRespected: expired at +5000ms");
    }

    private static void moveAfterExpiryIsNoOp() {
        GraceState s = state();
        s.grant(A, 1000L);
        Check.ok(!s.onMove(A, 12_000L, true), "moveAfterExpiryIsNoOp: returns false past expiry");
    }

    private static void remainingCountsDown() {
        GraceState s = state();
        s.grant(A, 1000L);
        Check.eq(9000L, s.millisRemaining(A, 2000L), "remainingCountsDown: 9000ms left at +1s");
        Check.eq(0L, s.millisRemaining(B, 2000L), "remainingCountsDown: 0 for ungraced player");
        Check.eq(0L, s.millisRemaining(A, 11_000L), "remainingCountsDown: 0 after expiry");
    }
}
