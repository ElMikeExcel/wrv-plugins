import excelemfixes.mount.core.MessageThrottle;
import excelemfixes.mount.core.MountWorldMessages;
import excelemfixes.mount.core.WorldRules;

import java.util.List;
import java.util.UUID;

/**
 * The mount overworld rule (ExcelEMFixes v38, Part 2): the
 * block decision with the overworld on the blocked list, the
 * message selection, and the explanation throttle.
 *
 * The rule (Mike, Nov 29, 2026): the main overworld is blocked
 * for mounts; every other world stays allowed. The staged WRV
 * config expresses it as blocked-names += "world" — these
 * tests pin what that means: "world" blocked, "world_nether"
 * NOT blocked (name-exact), em_primis allowed, the pre-existing
 * blocks (em_id_ prefix, guild) untouched. The messaging tests
 * pin that only the configured overworld names get the
 * Overworld explanation, and that the throttle shows it once
 * per window per player per kind.
 */
public final class MountWorldMessagesTest {

    private static final List<String> PREFIXES = List.of("em_id_");
    private static final List<String> NAMES =
            List.of("em_adventurers_guild", "world");
    private static final List<String> OVERWORLD = List.of("world");

    public static void run() {
        System.out.println("== MountWorldMessagesTest ==");
        blockDecisions();
        messageSelection();
        throttle();
        messageTexts();
    }

    private static void blockDecisions() {
        Check.ok(WorldRules.isBlocked("world", PREFIXES, NAMES),
                "the overworld is blocked once 'world' is on the list");
        Check.ok(!WorldRules.isBlocked("world_nether", PREFIXES, NAMES),
                "world_nether stays allowed (name-exact, not a prefix)");
        Check.ok(!WorldRules.isBlocked("world_the_end", PREFIXES, NAMES),
                "world_the_end stays allowed");
        Check.ok(!WorldRules.isBlocked("em_primis", PREFIXES, NAMES),
                "em_primis stays allowed - the EliteMobs home world");
        Check.ok(!WorldRules.isBlocked("em_adventurers_guild_hall",
                        PREFIXES, NAMES),
                "a guild-named lookalike is not name-blocked");
        Check.ok(WorldRules.isBlocked("em_adventurers_guild", PREFIXES, NAMES),
                "the guild stays blocked, as before");
        Check.ok(WorldRules.isBlocked("em_id_12345", PREFIXES, NAMES),
                "instanced worlds stay blocked by prefix, as before");
        Check.ok(WorldRules.isBlocked(null, PREFIXES, NAMES),
                "a null world name fails closed, as before");
    }

    private static void messageSelection() {
        Check.ok(MountWorldMessages.isOverworld("world", OVERWORLD),
                "the overworld gets the Overworld explanation");
        Check.ok(!MountWorldMessages.isOverworld("world_nether", OVERWORLD),
                "world_nether is not 'the overworld' for messaging");
        Check.ok(!MountWorldMessages.isOverworld("em_adventurers_guild",
                        OVERWORLD),
                "the guild keeps the generic refusal (not an overworld)");
        Check.ok(!MountWorldMessages.isOverworld("em_id_12345", OVERWORLD),
                "instances keep the generic refusal");
        Check.ok(!MountWorldMessages.isOverworld(null, OVERWORLD),
                "null world = no Overworld explanation");
        Check.ok(!MountWorldMessages.isOverworld("world", List.of()),
                "no configured overworld names = no Overworld explanation");
        Check.ok(!MountWorldMessages.isOverworld("world", null),
                "null overworld list = no Overworld explanation");
    }

    private static void throttle() {
        MessageThrottle throttle = new MessageThrottle();
        UUID player = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        long t0 = 500_000L;

        Check.ok(throttle.tryAcquire(player,
                        MessageThrottle.Kind.SUMMON_REFUSAL, t0),
                "first refusal explanation is shown");
        Check.ok(!throttle.tryAcquire(player,
                        MessageThrottle.Kind.SUMMON_REFUSAL, t0 + 100L),
                "click-spam 100 ms later is suppressed");
        Check.ok(!throttle.tryAcquire(player,
                        MessageThrottle.Kind.SUMMON_REFUSAL,
                        t0 + MessageThrottle.WINDOW_MILLIS - 1),
                "still suppressed at the window edge");
        Check.ok(throttle.tryAcquire(player,
                        MessageThrottle.Kind.SUMMON_REFUSAL,
                        t0 + MessageThrottle.WINDOW_MILLIS),
                "shown again once the window passes");
        Check.ok(throttle.tryAcquire(player,
                        MessageThrottle.Kind.ENTRY_DISMISSAL, t0 + 100L),
                "the dismissal kind has its own window");
        Check.ok(throttle.tryAcquire(other,
                        MessageThrottle.Kind.SUMMON_REFUSAL, t0 + 100L),
                "another player has their own window");
        throttle.forget(player);
        Check.ok(throttle.tryAcquire(player,
                        MessageThrottle.Kind.SUMMON_REFUSAL, t0 + 200L),
                "forget (quit) resets the player's window");
    }

    private static void messageTexts() {
        // Mike's required content, pinned: what happened + where
        // mounts DO work (refusal), what happened (dismissal).
        Check.ok(MountWorldMessages.SUMMON_REFUSAL.contains("Overworld")
                        && MountWorldMessages.SUMMON_REFUSAL
                                .contains("EliteMobs worlds"),
                "refusal names the Overworld and where mounts work");
        Check.ok(MountWorldMessages.ENTRY_DISMISSAL.contains("dismissed")
                        && MountWorldMessages.ENTRY_DISMISSAL
                                .contains("Overworld"),
                "dismissal says the mount was dismissed, and why");
    }
}
