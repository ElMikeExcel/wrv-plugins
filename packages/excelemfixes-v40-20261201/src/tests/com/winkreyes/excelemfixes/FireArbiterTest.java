import excelemfixes.bedrockabilities.FireArbiter;

import java.util.UUID;

/**
 * The fire arbiter (ExcelEMFixes v35, bedrock-abilities):
 * one accepted fire per player per tick, per-player
 * isolation, and the clear paths.
 */
public final class FireArbiterTest {

    public static void run() {
        System.out.println("== FireArbiterTest ==");
        arbiter();
    }

    private static void arbiter() {
        FireArbiter arbiter = new FireArbiter();
        UUID one = UUID.randomUUID();
        UUID two = UUID.randomUUID();
        Check.ok(arbiter.accept(one, 100L), "the first fire at a tick is accepted");
        Check.ok(!arbiter.accept(one, 100L),
                "a second fire in the same tick is dropped");
        Check.ok(arbiter.accept(one, 101L), "the next tick accepts again");
        Check.ok(arbiter.accept(two, 101L), "players are isolated");
        Check.ok(!arbiter.accept(two, 101L), "the second player is arbitrated too");
        arbiter.clear(one);
        Check.ok(arbiter.accept(one, 101L),
                "a cleared player can fire at the same tick (fresh session)");
        arbiter.clearAll();
        Check.ok(arbiter.accept(two, 101L), "clearAll resets everyone");
    }
}
