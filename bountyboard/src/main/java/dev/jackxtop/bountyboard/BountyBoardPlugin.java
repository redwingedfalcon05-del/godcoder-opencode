package dev.jackxtop.bountyboard;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * BountyBoard - a self-contained Paper bounty system using XP levels.
 */
public final class BountyBoardPlugin extends JavaPlugin {
    private BountyManager bountyManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        if (!getDataFolder().exists() && !getDataFolder().mkdirs()) {
            getLogger().warning("Could not create the plugin data folder.");
        }
        bountyManager = new BountyManager(this);
        bountyManager.load();

        PluginCommand command = getCommand("bounty");
        if (command == null) {
            getLogger().severe("Command 'bounty' is missing from plugin.yml; disabling BountyBoard.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        BountyCommand executor = new BountyCommand(this);
        command.setExecutor(executor);
        command.setTabCompleter(executor);
        getServer().getPluginManager().registerEvents(new BountyListener(this), this);
        getLogger().info("BountyBoard enabled with " + bountyManager.size() + " active bounties.");
    }

    @Override
    public void onDisable() {
        if (bountyManager != null) {
            bountyManager.save();
        }
    }

    public BountyManager getBountyManager() {
        return bountyManager;
    }

    public int minimumBounty() {
        return Math.max(1, getConfig().getInt("minimum-bounty", 1));
    }

    public int maximumBounty() {
        return Math.max(minimumBounty(), getConfig().getInt("maximum-bounty", 1000));
    }

    public boolean broadcastClaims() {
        return getConfig().getBoolean("broadcast-claims", true);
    }

    public void reloadPlugin() {
        reloadConfig();
        if (bountyManager != null) {
            bountyManager.load();
        }
    }

    public String rawMessage(String path) {
        return getConfig().getString("messages." + path, path);
    }

    public String prefix() {
        return getConfig().getString("messages.prefix", "[BountyBoard] ");
    }

    public String render(String template, Map<String, String> placeholders) {
        String out = template == null ? "" : template;
        if (placeholders != null) {
            for (Map.Entry<String, String> entry : placeholders.entrySet()) {
                out = out.replace("{" + entry.getKey() + "}", entry.getValue() == null ? "" : entry.getValue());
            }
        }
        return out;
    }

    public String message(String path, Map<String, String> placeholders) {
        return render(rawMessage(path), placeholders);
    }

    public Component component(String path, NamedTextColor color, Map<String, String> placeholders) {
        String text = prefix() + message(path, placeholders);
        return Component.text(text).color(color);
    }

    public void send(CommandSender sender, String path, NamedTextColor color, Map<String, String> placeholders) {
        sender.sendMessage(component(path, color, placeholders));
    }

    public void sendRaw(CommandSender sender, String text, NamedTextColor color) {
        sender.sendMessage(Component.text(text).color(color));
    }

    public List<String> helpLines(CommandSender sender) {
        List<String> configured = getConfig().getStringList("messages.help");
        List<String> lines = new ArrayList<>();
        for (String line : configured) {
            String lower = line == null ? "" : line.toLowerCase(Locale.ROOT);
            if (lower.contains("(admin)") && !sender.hasPermission("bountyboard.admin")) {
                continue;
            }
            lines.add(line);
        }
        return lines;
    }
}
