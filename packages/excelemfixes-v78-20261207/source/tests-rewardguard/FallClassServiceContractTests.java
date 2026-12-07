package excelemfixes.rewardguard;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import java.util.UUID;
import org.bukkit.entity.LivingEntity;

/**
 * P-MAKERSMARK-FALLCLASS-20261204 contract + chain proof (Dec 4, 2026).
 *
 * ExcelMakersMark binds the fall-classification API reflectively:
 * a Plugin object whose class carries public isFallSoftened(
 * LivingEntity): boolean and farmFallDamagePercent(): int. Before
 * the v59 fold that object was the standalone ExcelRewardGuard
 * plugin; the fold retired it and MakersMark's lookup failed at
 * every boot (milestone fall classification UNAVAILABLE). From v64
 * the ExcelEMFixes main class carries the same two methods as
 * delegates to the folded reward-guard module.
 *
 * This suite pins (A) the reflective contract on BOTH classes -
 * the pack main class (what MakersMark now binds) and the module
 * (what the delegates call) - (B) the functional chain at module
 * level: a real FallDamageTracker behind RewardGuardModule.
 * isFallSoftened resolves softened / not-softened / at-threshold
 * exactly as the standalone did, and (C) the delegate wiring: the
 * pack main class declares its private rewardGuardService()
 * hand-off returning the module type.
 *
 * Run against the FULL pack build (the pack main class is not part
 * of the reward-guard subset compile): see the r1538 lane record
 * for the exact command.
 */
public final class FallClassServiceContractTests {
    private static int assertions;
    private static void check(boolean condition) { assertions++; if (!condition) throw new AssertionError("check " + assertions); }

    private static LivingEntity entity(UUID id) {
        return (LivingEntity) Proxy.newProxyInstance(
            FallClassServiceContractTests.class.getClassLoader(),
            new Class<?>[] {LivingEntity.class},
            (proxy, method, args) -> {
                if (method.getName().equals("getUniqueId")) return id;
                Class<?> rt = method.getReturnType();
                if (rt == boolean.class) return false;
                if (rt == int.class) return 0;
                if (rt == long.class) return 0L;
                if (rt == double.class) return 0.0;
                return null;
            });
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        f.set(target, value);
    }

    public static void main(String[] args) throws Exception {
        // (A) The reflective contract MakersMark binds, on both classes.
        Class<?> pack = Class.forName("excelemfixes.ExcelEMFixes");
        Method packFall = pack.getMethod("isFallSoftened", LivingEntity.class);
        check(Modifier.isPublic(packFall.getModifiers()));
        check(packFall.getReturnType() == boolean.class);
        Method packThreshold = pack.getMethod("farmFallDamagePercent");
        check(Modifier.isPublic(packThreshold.getModifiers()));
        check(packThreshold.getReturnType() == int.class);

        Method moduleFall = RewardGuardModule.class.getMethod("isFallSoftened", LivingEntity.class);
        check(Modifier.isPublic(moduleFall.getModifiers()));
        check(moduleFall.getReturnType() == boolean.class);
        Method moduleThreshold = RewardGuardModule.class.getMethod("farmFallDamagePercent");
        check(Modifier.isPublic(moduleThreshold.getModifiers()));
        check(moduleThreshold.getReturnType() == int.class);

        // (C) Delegate wiring: the pack's private hand-off returns the module.
        Method handOff = pack.getDeclaredMethod("rewardGuardService");
        check(handOff.getReturnType() == RewardGuardModule.class);

        // (B) Functional chain: tracker -> module classification.
        RewardGuardModule module = new RewardGuardModule();
        FallDamageTracker tracker = new FallDamageTracker();
        setField(module, "fallTracker", tracker);
        setField(module, "farmFallDamagePercent", 50);
        check(module.farmFallDamagePercent() == 50);

        UUID softened = UUID.randomUUID();
        tracker.recordFall(softened, 60.0, 100.0);   // 60% >= 50%
        check(module.isFallSoftened(entity(softened)));

        UUID atThreshold = UUID.randomUUID();
        tracker.recordFall(atThreshold, 50.0, 100.0); // exactly at threshold counts
        check(module.isFallSoftened(entity(atThreshold)));

        UUID below = UUID.randomUUID();
        tracker.recordFall(below, 49.0, 100.0);
        check(!module.isFallSoftened(entity(below)));

        UUID untracked = UUID.randomUUID();
        check(!module.isFallSoftened(entity(untracked)));

        // Cumulative-after-healing rule rides the same path (two falls sum).
        UUID cumulative = UUID.randomUUID();
        tracker.recordFall(cumulative, 30.0, 100.0);
        check(!module.isFallSoftened(entity(cumulative)));
        tracker.recordFall(cumulative, 25.0, 100.0); // 55% total
        check(module.isFallSoftened(entity(cumulative)));

        System.out.println("FallClassServiceContractTests: " + assertions + " assertions PASS");
    }
}
