import com.winkreyes.excellogingrace.BuildInfo;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/** Guards the plugin.yml / BuildInfo contract the mirror rig and the
 * install packet rely on (name, version, main, api-version, command,
 * permission, fingerprint). */
public final class PluginYmlGuardTest {
    public static void run() throws Exception {
        System.out.println("PluginYmlGuardTest:");
        String yml;
        try (InputStream in = PluginYmlGuardTest.class.getResourceAsStream("/plugin.yml")) {
            if (in == null) {
                Check.ok(false, "plugin.yml present on classpath");
                return;
            }
            yml = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        Check.ok(yml.contains("name: ExcelLoginGrace"), "pluginYml: name ExcelLoginGrace");
        Check.ok(yml.contains("version: 1.0.0"), "pluginYml: version 1.0.0");
        Check.ok(yml.contains("main: com.winkreyes.excellogingrace.ExcelLoginGrace"),
                "pluginYml: main class");
        Check.ok(yml.contains("api-version: \"1.21\""), "pluginYml: api-version 1.21");
        Check.ok(yml.contains("logingrace:"), "pluginYml: /logingrace command");
        Check.ok(yml.contains("excelgrace.admin:"), "pluginYml: excelgrace.admin permission");
        Check.ok(yml.contains("default: op"), "pluginYml: admin permission defaults op");
        Check.eq("1.0.0", BuildInfo.VERSION, "buildInfoVersionMatchesPluginYml");
        Check.ok(BuildInfo.FINGERPRINT.startsWith("EXC-GRACE-1.0.0-WRV-20261119-01-"),
                "buildInfoFingerprintShape");
        Check.eq(38, BuildInfo.FINGERPRINT.length(), "buildInfoFingerprintLength");
    }
}
