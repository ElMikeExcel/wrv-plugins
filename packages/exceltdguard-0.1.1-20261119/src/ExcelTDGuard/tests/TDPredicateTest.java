import com.winkreyes.exceltdguard.core.TDGuardSettings;
import com.winkreyes.exceltdguard.core.TDPredicate;

import java.util.Set;

/**
 * Predicate pins from the TD world-name probe (PROBE-RESULT.md):
 * hub etd_spawn, session clones etd_<base>_<index>, and the scratch
 * world eternaltd_blueprint_conversion must NOT match.
 */
public final class TDPredicateTest {
    public static void run() {
        System.out.println("TDPredicateTest:");
        TDPredicate p = TDGuardSettings.defaults().predicate();

        Check.ok(p.isTD("etd_spawn", "minecraft:etd_spawn"), "hub matches by name and key");
        Check.ok(p.isTD("etd_spawn", null), "hub matches by name alone");
        Check.ok(p.isTD(null, "minecraft:etd_spawn"), "hub matches by key alone");
        Check.ok(p.isTD("etd_tutorial_0", "minecraft:etd_tutorial_0"), "tutorial clone _0 matches");
        Check.ok(p.isTD("etd_focus_0", "minecraft:etd_focus_0"), "focus clone _0 matches");
        Check.ok(p.isTD("etd_focus_1", "minecraft:etd_focus_1"), "second concurrent clone _1 matches by prefix");
        Check.ok(p.isTD("etd_lotus_target_7", null), "any level at any index matches by prefix");
        Check.ok(p.isTD("etd_newfuturelevel_0", null), "future level matches by prefix");

        Check.ok(!p.isTD("world", "minecraft:overworld"), "overworld is not TD");
        Check.ok(!p.isTD("world_nether", "minecraft:the_nether"), "nether is not TD");
        Check.ok(!p.isTD("eternaltd_blueprint_conversion", "minecraft:eternaltd_blueprint_conversion"),
                "boot scratch world does NOT match (eternaltd_ != etd_)");
        Check.ok(!p.isTD(null, null), "null/null never matches");
        Check.ok(!p.isTD("", ""), "empty strings never match");

        TDPredicate exactOnly = new TDPredicate(Set.of("etd_spawn"), Set.of(),
                Set.of("minecraft:etd_spawn"), Set.of());
        Check.ok(exactOnly.isTD("etd_spawn", null), "exact-only set still matches the hub");
        Check.ok(!exactOnly.isTD("etd_focus_0", null), "exact-only set misses clones (why the prefix rule ships)");

        TDPredicate empty = new TDPredicate(Set.of(), Set.of(), Set.of(), Set.of());
        Check.ok(!empty.isTD("etd_spawn", "minecraft:etd_spawn"), "empty predicate matches nothing (plugin idles without EternalTD)");
    }
}
