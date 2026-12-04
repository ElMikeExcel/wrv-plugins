package excelemfixes.shareddungeonloot;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.yaml.snakeyaml.Yaml;

/**
 * Guards the MODULE's shipped surface in the pack: parses the pack
 * plugin.yml + config.yml with SnakeYAML (the same parser Paper
 * uses) and asserts (1) plugin.yml is the pack's (name/version/main)
 * and declares the kept excelshareddungeonloot.admin permission
 * node, and (2) config.yml carries the modules.shared-dungeon-loot
 * section with enabled + debug. Adapted from the standalone's
 * PluginYmlTestMain at the v58 fold: same assertion COUNT (2) -
 * the standalone asserted its own plugin.yml name/version/main/
 * sharedloot command and its root enabled/debug keys; the module
 * has no plugin.yml or root config of its own, so the same two
 * checks now pin the pack files the module actually ships in.
 * Run via ./run-tests-shareddungeonloot.sh from the tree root.
 */
public final class PluginYmlTestMain {

    public static void main(String[] args) throws Exception {
        int passed = 0;
        int total = 0;
        Yaml yaml = new Yaml();

        total++;
        Map<?, ?> plugin;
        try (InputStream in = Files.newInputStream(Path.of("src/plugin.yml"))) {
            plugin = yaml.load(in);
        }
        if (plugin != null
                && "ExcelEMFixes".equals(plugin.get("name"))
                && "v61".equals(String.valueOf(plugin.get("version")))
                && "excelemfixes.ExcelEMFixes".equals(plugin.get("main"))
                && plugin.get("permissions") instanceof Map<?, ?> perms
                && perms.containsKey("excelshareddungeonloot.admin")) {
            passed++;
            System.out.println("  PASS plugin.yml parses; pack name/version/main + excelshareddungeonloot.admin node present");
        } else {
            System.out.println("  FAIL plugin.yml missing required fields: " + plugin);
        }

        total++;
        Map<?, ?> config;
        try (InputStream in = Files.newInputStream(Path.of("src/config.yml"))) {
            config = yaml.load(in);
        }
        Object modules = config == null ? null : config.get("modules");
        Object section = modules instanceof Map<?, ?> m ? m.get("shared-dungeon-loot") : null;
        if (section instanceof Map<?, ?> sec
                && Boolean.TRUE.equals(sec.get("enabled"))
                && sec.containsKey("debug")) {
            passed++;
            System.out.println("  PASS config.yml parses; modules.shared-dungeon-loot enabled/debug present");
        } else {
            System.out.println("  FAIL config.yml missing module section keys: " + config);
        }

        System.out.println("PluginYmlTestMain: PASS " + passed + "/" + total);
        if (passed != total) {
            System.exit(1);
        }
    }
}
