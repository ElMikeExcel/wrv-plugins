import java.nio.file.Files;
import java.nio.file.Path;

/** plugin.yml / config.yml identity guards (house pattern). */
public final class PluginYmlGuardTest {
    public static void run() throws Exception {
        System.out.println("PluginYmlGuardTest:");
        String yml = Files.readString(Path.of("plugin.yml"));
        Check.ok(yml.contains("name: ExcelTDGuard"), "plugin name is ExcelTDGuard");
        Check.ok(yml.contains("main: com.winkreyes.exceltdguard.ExcelTDGuard"), "main class pin");
        Check.ok(yml.contains("version: 0.1.1"), "version pin 0.1.1");
        Check.ok(yml.contains("softdepend: [EternalTD]"), "softdepend on EternalTD (loads after it, idles without it)");
        Check.ok(yml.contains("exceltdguard:"), "admin command declared");
        Check.ok(yml.contains("exceltdguard.admin:"), "admin permission declared");
        Check.ok(yml.contains("exceltdguard.keepflight:"), "keepflight permission declared");
        Check.ok(!yml.lines().anyMatch(l -> l.startsWith("depend:")), "no hard depend (must enable harmlessly without EternalTD)");
        // YAML safety (0.1.1 rig catch): a ": " inside a plain-scalar
        // value breaks plugin.yml parsing ("Invalid plugin.yml",
        // mirror Boot A) - the description once carried "0.1.1: ...".
        // Every description value must contain no colon-space.
        Check.ok(yml.lines().filter(l -> l.trim().startsWith("description:"))
                .noneMatch(l -> l.substring(l.indexOf("description:") + "description:".length()).contains(": ")),
                "no description value contains ': ' (YAML plain-scalar safety)");

        String cfg = Files.readString(Path.of("config.yml"));
        Check.ok(cfg.contains("etd_spawn"), "default config carries the hub world");
        Check.ok(cfg.contains("etd_"), "default config carries the prefix rule");
        Check.ok(cfg.contains("sweep-period-ticks: 100"), "default config sweep pin");
        Check.ok(cfg.contains("snapshot-max-age-days: 30"), "default config max-age pin");
        Check.ok(cfg.contains("entry-flight-guard-max-ticks: 200"), "default config entry guard window pin");
    }
}
