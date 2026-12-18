package dev.jackxtop.blisswisps;

import dev.jackxtop.blisswisps.command.BwispCommand;
import dev.jackxtop.blisswisps.config.WispConfig;
import dev.jackxtop.blisswisps.listener.WispListener;
import dev.jackxtop.blisswisps.wisp.WispManager;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * BlissWisps entry point.
 *
 * <p>This plugin renders its own Balance and Manifestation forms. It does not
 * read, replace or redistribute BlissGems code; the only integration points are
 * Bukkit events and observable behaviour.</p>
 *
 * @author JackXtop
 */
public final class BlissWispsPlugin extends JavaPlugin {

    private WispConfig config;
    private WispManager manager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        config = WispConfig.load(getConfig());
        manager = new WispManager(this, config);

        PluginCommand command = getCommand("bwisp");
        if (command == null) {
            getLogger().severe("Command 'bwisp' is missing from plugin.yml; disabling.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        BwispCommand executor = new BwispCommand(this, manager);
        command.setExecutor(executor);
        command.setTabCompleter(executor);

        getServer().getPluginManager().registerEvents(new WispListener(this, manager), this);
        manager.start();

        getLogger().info("BlissWisps enabled for Paper/Purpur 1.21.11.");
    }

    @Override
    public void onDisable() {
        if (manager != null) {
            manager.shutdown();
            manager = null;
        }
        getLogger().info("BlissWisps disabled; all forms and labels removed.");
    }

    /**
     * Re-reads config.yml and applies the new snapshot without restarting the
     * server. Forms whose type became disabled are removed.
     */
    public void reloadPlugin() {
        reloadConfig();
        config = WispConfig.load(getConfig());
        manager.reload(config);
    }

    public WispManager manager() {
        return manager;
    }

    public WispConfig config() {
        return config;
    }
}
