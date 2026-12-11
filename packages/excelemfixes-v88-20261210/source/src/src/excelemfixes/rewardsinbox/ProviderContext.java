package excelemfixes.rewardsinbox;

import excelemfixes.FixModule;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.logging.Logger;

/** What the inbox hands a provider when it is built. */
public interface ProviderContext {

    JavaPlugin plugin();

    Logger logger();

    /** Another ENABLED module of this pack by id, or null (looked
     *  up at call time, so module order and reloads never matter). */
    FixModule module(String id);

    /** The server's plugins folder (sibling plugins' data). */
    File pluginsFolder();
}
