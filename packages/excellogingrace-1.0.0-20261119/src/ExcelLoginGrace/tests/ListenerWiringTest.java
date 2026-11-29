import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/** Source pins for the Bukkit listener wiring (house pattern: a
 * prose description of a file's contents is not verification, so
 * the wiring the spec depends on is asserted against the source
 * text itself). Run from the tree root (run-tests.sh does that). */
public final class ListenerWiringTest {
    public static void run() throws Exception {
        System.out.println("ListenerWiringTest:");
        Path src = Paths.get("src/com/winkreyes/excellogingrace/ExcelLoginGrace.java");
        String code = new String(Files.readAllBytes(src), StandardCharsets.UTF_8);

        Check.ok(code.contains("public void onJoin(PlayerJoinEvent event)"),
                "wiring: PlayerJoinEvent handler present");
        Check.ok(code.contains("state.grant(player.getUniqueId(), System.currentTimeMillis())"),
                "wiring: join grants grace");
        Check.ok(code.contains("public void onDamage(EntityDamageEvent event)"),
                "wiring: EntityDamageEvent handler present");
        Check.ok(code.contains("event.setCancelled(true)"),
                "wiring: graced damage is cancelled");
        Check.ok(code.contains("EventPriority.HIGHEST, ignoreCancelled = true"),
                "wiring: damage handler is HIGHEST + ignoreCancelled");
        Check.ok(code.contains("state.damageBlocked(victim.getUniqueId()"),
                "wiring: damage block consults GraceState");
        Check.ok(code.contains("public void onDamageByEntity(EntityDamageByEntityEvent event)"),
                "wiring: EntityDamageByEntityEvent handler present");
        Check.ok(code.contains("state.onAttack(attacker.getUniqueId()"),
                "wiring: outgoing attack ends grace");
        Check.ok(code.contains("public void onShootBow(EntityShootBowEvent event)"),
                "wiring: bow shot ends grace");
        Check.ok(code.contains("getShooter()"),
                "wiring: projectile shooter resolved to attacker");
        Check.ok(code.contains("public void onMove(PlayerMoveEvent event)"),
                "wiring: PlayerMoveEvent handler present");
        Check.ok(code.contains("getBlockX() == event.getTo().getBlockX()"),
                "wiring: move handler compares block coords (look-only kept)");
        Check.ok(code.contains("public void onQuit(PlayerQuitEvent event)"),
                "wiring: PlayerQuitEvent purges grace");
        Check.ok(code.contains("state.clear(event.getPlayer().getUniqueId())"),
                "wiring: quit clears the entry");
        Check.ok(!code.contains("PlayerRespawnEvent"),
                "wiring: NO respawn grant (login-only per D132)");
        Check.ok(!code.contains("PlayerTeleportEvent"),
                "wiring: NO teleport end (server-directed movement kept)");
        Check.ok(code.contains("runTaskTimer(this, () ->"),
                "wiring: 1-second expiry sweep scheduled");
        Check.ok(code.contains("purgeExpired(now)"),
                "wiring: sweep purges expired entries");
    }
}
