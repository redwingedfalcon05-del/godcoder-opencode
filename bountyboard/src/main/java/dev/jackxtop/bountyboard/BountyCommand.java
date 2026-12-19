package dev.jackxtop.bountyboard;

import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Handles /bounty and its aliases.
 */
public final class BountyCommand implements TabExecutor {
    private static final List<String> SUBCOMMANDS = List.of("help", "list", "top", "place", "info", "remove", "reload");
    private static final List<String> AMOUNT_HINTS = List.of("10", "25", "50", "100", "250", "500");

    private final BountyBoardPlugin plugin;

    public BountyCommand(BountyBoardPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "help" -> sendHelp(sender);
            case "list" -> handleList(sender, args);
            case "top" -> handleList(sender, args);
            case "place", "set", "add" -> handlePlace(sender, args);
            case "info" -> handleInfo(sender, args);
            case "remove" -> handleRemove(sender, args);
            case "reload" -> handleReload(sender);
            default -> plugin.send(sender, "unknown-subcommand", net.kyori.adventure.text.format.NamedTextColor.RED, Map.of("subcommand", args[0]));
        }
        return true;
    }

    private void sendHelp(CommandSender sender) {
        if (!sender.hasPermission("bountyboard.use")) {
            plugin.send(sender, "no-permission", net.kyori.adventure.text.format.NamedTextColor.RED, Map.of());
            return;
        }
        plugin.sendRaw(sender, plugin.rawMessage("help-header"), net.kyori.adventure.text.format.NamedTextColor.GOLD);
        for (String line : plugin.helpLines(sender)) {
            plugin.sendRaw(sender, line, net.kyori.adventure.text.format.NamedTextColor.YELLOW);
        }
    }

    private void handleList(CommandSender sender, String[] args) {
        if (!sender.hasPermission("bountyboard.use")) {
            plugin.send(sender, "no-permission", net.kyori.adventure.text.format.NamedTextColor.RED, Map.of());
            return;
        }
        List<BountyEntry> entries = plugin.getBountyManager().topBounties();
        if (entries.isEmpty()) {
            plugin.send(sender, "empty-list", net.kyori.adventure.text.format.NamedTextColor.GRAY, Map.of());
            return;
        }
        int pageSize = Math.max(1, plugin.getConfig().getInt("page-size", 8));
        int pages = Math.max(1, (entries.size() + pageSize - 1) / pageSize);
        int page = 1;
        if (args.length >= 2) {
            try {
                page = Integer.parseInt(args[1]);
            } catch (NumberFormatException ex) {
                plugin.send(sender, "invalid-page", net.kyori.adventure.text.format.NamedTextColor.RED, Map.of("pages", Integer.toString(pages)));
                return;
            }
        }
        if (page < 1 || page > pages) {
            plugin.send(sender, "invalid-page", net.kyori.adventure.text.format.NamedTextColor.RED, Map.of("pages", Integer.toString(pages)));
            return;
        }
        Map<String, String> header = Map.of(
                "page", Integer.toString(page),
                "pages", Integer.toString(pages),
                "total", Long.toString(plugin.getBountyManager().totalAmount())
        );
        plugin.send(sender, "list-header", net.kyori.adventure.text.format.NamedTextColor.GOLD, header);
        int start = (page - 1) * pageSize;
        int end = Math.min(start + pageSize, entries.size());
        for (int i = start; i < end; i++) {
            BountyEntry entry = entries.get(i);
            Map<String, String> values = Map.of(
                    "rank", Integer.toString(i + 1),
                    "player", entry.targetName(),
                    "amount", Integer.toString(entry.amount())
            );
            plugin.send(sender, "list-entry", net.kyori.adventure.text.format.NamedTextColor.YELLOW, values);
        }
        if (page < pages) {
            plugin.send(sender, "list-footer", net.kyori.adventure.text.format.NamedTextColor.GRAY, Map.of("next", Integer.toString(page + 1)));
        }
    }

    private void handlePlace(CommandSender sender, String[] args) {
        if (!(sender instanceof Player buyer)) {
            plugin.send(sender, "player-only", net.kyori.adventure.text.format.NamedTextColor.RED, Map.of());
            return;
        }
        if (!buyer.hasPermission("bountyboard.place")) {
            plugin.send(sender, "no-permission", net.kyori.adventure.text.format.NamedTextColor.RED, Map.of());
            return;
        }
        if (args.length < 3) {
            plugin.send(sender, "usage-place", net.kyori.adventure.text.format.NamedTextColor.RED, Map.of(
                    "min", Integer.toString(plugin.minimumBounty()),
                    "max", Integer.toString(plugin.maximumBounty())));
            return;
        }
        String targetName = args[1];
        int amount;
        try {
            amount = Integer.parseInt(args[2]);
        } catch (NumberFormatException ex) {
            plugin.send(sender, "invalid-amount", net.kyori.adventure.text.format.NamedTextColor.RED, Map.of(
                    "min", Integer.toString(plugin.minimumBounty()),
                    "max", Integer.toString(plugin.maximumBounty())));
            return;
        }
        OfflinePlayer target = resolveTarget(targetName);
        if (target == null) {
            plugin.send(sender, "target-not-found", net.kyori.adventure.text.format.NamedTextColor.RED, Map.of("player", targetName));
            return;
        }
        String displayName = target.getName() == null || target.getName().isBlank() ? targetName : target.getName();
        BountyManager.PlaceResult result = plugin.getBountyManager().placeBounty(buyer, target, displayName, amount);
        if (!result.ok()) {
            Map<String, String> placeholders = new LinkedHashMap<>(result.placeholders());
            placeholders.putIfAbsent("min", Integer.toString(plugin.minimumBounty()));
            placeholders.putIfAbsent("max", Integer.toString(plugin.maximumBounty()));
            placeholders.putIfAbsent("amount", Integer.toString(amount));
            plugin.send(sender, result.errorKey(), net.kyori.adventure.text.format.NamedTextColor.RED, placeholders);
            return;
        }
        BountyEntry entry = result.entry();
        Map<String, String> values = Map.of(
                "player", entry.targetName(),
                "amount", Integer.toString(amount),
                "total", Integer.toString(entry.amount())
        );
        plugin.send(sender, "placed", net.kyori.adventure.text.format.NamedTextColor.GREEN, values);
        if (plugin.broadcastClaims()) {
            net.kyori.adventure.text.Component broadcast =
                    plugin.component("messages.placed-broadcast", net.kyori.adventure.text.format.NamedTextColor.GOLD, values);
            for (Player online : plugin.getServer().getOnlinePlayers()) {
                if (!online.getUniqueId().equals(buyer.getUniqueId())) {
                    online.sendMessage(broadcast);
                }
            }
        }
    }

    private void handleInfo(CommandSender sender, String[] args) {
        if (!sender.hasPermission("bountyboard.use")) {
            plugin.send(sender, "no-permission", net.kyori.adventure.text.format.NamedTextColor.RED, Map.of());
            return;
        }
        if (args.length < 2) {
            plugin.send(sender, "usage-info", net.kyori.adventure.text.format.NamedTextColor.RED, Map.of());
            return;
        }
        String targetName = args[1];
        BountyEntry entry = plugin.getBountyManager().getBounty(targetName);
        Player online = plugin.getServer().getPlayerExact(targetName);
        if (entry == null && online != null) {
            entry = plugin.getBountyManager().getBounty(online.getUniqueId());
            targetName = online.getName();
        }
        if (entry == null) {
            plugin.send(sender, "no-bounty", net.kyori.adventure.text.format.NamedTextColor.GRAY, Map.of("player", targetName));
            return;
        }
        plugin.send(sender, "info", net.kyori.adventure.text.format.NamedTextColor.YELLOW, Map.of(
                "player", entry.targetName(),
                "amount", Integer.toString(entry.amount())));
    }

    private void handleRemove(CommandSender sender, String[] args) {
        if (!sender.hasPermission("bountyboard.admin")) {
            plugin.send(sender, "no-permission", net.kyori.adventure.text.format.NamedTextColor.RED, Map.of());
            return;
        }
        if (args.length < 2) {
            plugin.send(sender, "usage-remove", net.kyori.adventure.text.format.NamedTextColor.RED, Map.of());
            return;
        }
        String targetName = args[1];
        BountyEntry entry = plugin.getBountyManager().getBounty(targetName);
        Player online = plugin.getServer().getPlayerExact(targetName);
        if (entry == null && online != null) {
            entry = plugin.getBountyManager().getBounty(online.getUniqueId());
        }
        if (entry == null) {
            plugin.send(sender, "no-bounty", net.kyori.adventure.text.format.NamedTextColor.GRAY, Map.of("player", targetName));
            return;
        }
        BountyEntry removed = plugin.getBountyManager().removeBounty(entry.targetId());
        plugin.send(sender, "removed", net.kyori.adventure.text.format.NamedTextColor.GREEN, Map.of(
                "player", entry.targetName(),
                "amount", Integer.toString(removed == null ? entry.amount() : removed.amount())));
    }

    private void handleReload(CommandSender sender) {
        if (!sender.hasPermission("bountyboard.admin")) {
            plugin.send(sender, "no-permission", net.kyori.adventure.text.format.NamedTextColor.RED, Map.of());
            return;
        }
        plugin.reloadPlugin();
        plugin.send(sender, "reloaded", net.kyori.adventure.text.format.NamedTextColor.GREEN, Map.of(
                "count", Integer.toString(plugin.getBountyManager().size())));
    }

    private OfflinePlayer resolveTarget(String name) {
        Player online = plugin.getServer().getPlayerExact(name);
        if (online != null) {
            return online;
        }
        OfflinePlayer offline = plugin.getServer().getOfflinePlayer(name);
        if (offline.hasPlayedBefore() || offline.isOnline()) {
            return offline;
        }
        return null;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 0) {
            return List.of();
        }
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            List<String> out = new ArrayList<>();
            for (String sub : SUBCOMMANDS) {
                if (!sub.startsWith(prefix)) {
                    continue;
                }
                if ((sub.equals("remove") || sub.equals("reload")) && !sender.hasPermission("bountyboard.admin")) {
                    continue;
                }
                if (sub.equals("place") && !sender.hasPermission("bountyboard.place")) {
                    continue;
                }
                out.add(sub);
            }
            return out;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (args.length == 2 && (sub.equals("place") || sub.equals("info") || sub.equals("remove"))) {
            String prefix = args[1].toLowerCase(Locale.ROOT);
            List<String> names = new ArrayList<>(plugin.getBountyManager().knownNames());
            for (Player player : plugin.getServer().getOnlinePlayers()) {
                if (!names.contains(player.getName())) {
                    names.add(player.getName());
                }
            }
            names.removeIf(name -> !name.toLowerCase(Locale.ROOT).startsWith(prefix));
            names.sort(String.CASE_INSENSITIVE_ORDER);
            return names;
        }
        if (args.length == 3 && sub.equals("place")) {
            String prefix = args[2].toLowerCase(Locale.ROOT);
            return AMOUNT_HINTS.stream().filter(a -> a.startsWith(prefix)).toList();
        }
        return List.of();
    }
}
