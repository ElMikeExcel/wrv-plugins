import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import org.bukkit.plugin.PluginDescriptionFile;
import org.yaml.snakeyaml.Yaml;

/**
 * Regression check added Dec 8, 2026 after the v6 candidate failed
 * boot-verify in failsafe run 20261208-2322: its plugin.yml carried an
 * unquoted multi-line plain-scalar description, and the paragraph
 * appended after the permissions block at 1-space indent parsed as a
 * new block mapping (SnakeYAML: expected <block end>, but found
 * '<block mapping start>' at line 17), so Paper threw
 * InvalidDescriptionException and the plugin never loaded.
 *
 * This suite parses src/plugin.yml two ways:
 *  1. Raw SnakeYAML (the parser Paper uses under the hood).
 *  2. Bukkit's PluginDescriptionFile — the exact class Paper calls
 *     when loading a plugin jar, which throws
 *     InvalidDescriptionException on a malformed description.
 * Either failing fails the whole suite.
 */
public final class PluginYmlParseTest {
    public static void run() throws Exception {
        System.out.println("PluginYmlParseTest:");
        Path yml = Path.of("src/plugin.yml");
        Check.ok(Files.exists(yml), "src/plugin.yml exists");

        Map<String, Object> doc;
        try (InputStream in = new FileInputStream(yml.toFile())) {
            doc = new Yaml().load(in);
        }
        Check.ok(doc != null, "SnakeYAML parses plugin.yml without error");
        Check.eq("ExcelTestMode", String.valueOf(doc.get("name")), "name is ExcelTestMode");
        Check.eq("v6", String.valueOf(doc.get("version")), "version is v6");
        Check.eq("exceltestmode.ExcelTestMode", String.valueOf(doc.get("main")), "main class matches");
        Object desc = doc.get("description");
        Check.ok(desc instanceof String && ((String) desc).length() > 500,
                "description parses as one long string");
        Check.ok(desc instanceof String && ((String) desc).contains("Combat Mode (v6"),
                "description contains the v6 Combat Mode paragraph (not a stray mapping)");
        Check.ok(doc.containsKey("commands"), "commands block present after description");
        Check.ok(doc.containsKey("permissions"), "permissions block present after description");

        try (InputStream in = new FileInputStream(yml.toFile())) {
            PluginDescriptionFile pdf = new PluginDescriptionFile(in);
            Check.eq("ExcelTestMode", pdf.getName(), "PluginDescriptionFile name");
            Check.eq("v6", pdf.getVersion(), "PluginDescriptionFile version");
            Check.ok(pdf.getDescription() != null && pdf.getDescription().contains("Combat Mode (v6"),
                    "PluginDescriptionFile description carries the v6 paragraph");
        }
    }
}
