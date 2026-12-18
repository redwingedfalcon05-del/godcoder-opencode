package dev.jackxtop.blisswisps.command;

import dev.jackxtop.blisswisps.BlissWispsPlugin;
import dev.jackxtop.blisswisps.wisp.WispManager;
import dev.jackxtop.blisswisps.wisp.WispType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * {@code /bwisp} command: apply a form, remove a form or reload the config.
 *
 * <p>Self-service uses {@code blisswisps.use}; targeting another player and
 * reloading use {@code blisswisps.admin}.</p>
 *
 * @author JackXtop
 */
public final class BwispCommand implements CommandExecutor, TabCompleter {

    private static final List<String> FORMS = List.of("balance", "manifestation", "off", "reload");

    private final BlissWispsPlugin plugin;
    private final WispManager manager;

    public BwispCommand(BlissWispsPlugin plugin, WispManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    @Override
    public boolean onCommand(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String label,
            @NotNull String[] args
    ) {
        if (args.length == 0) {
            sendUsage(sender, label);
            return true;
        }

        String subcommand = args[0].toLowerCase(Locale.ROOT);
        if (subcommand.equals("reload")) {
            return reload(sender);
        }
        if (subcommand.equals("off") || subcommand.equals("stop") || subcommand.equals("leave")) {
            return remove(sender, args);
        }

        WispType type = WispType.parse(subcommand);
        if (type == null) {
            sendUsage(sender, label);
            return true;
        }
        return apply(sender, args, type);
    }

    private boolean reload(CommandSender sender) {
        if (!sender.hasPermission("blisswisps.admin")) {
            sender.sendMessage(Component.text("You do not have permission to reload BlissWisps.", NamedTextColor.RED));
            return true;
        }
        plugin.reloadPlugin();
        sender.sendMessage(Component.text("BlissWisps configuration reloaded.", NamedTextColor.GREEN));
        return true;
    }

    private boolean remove(CommandSender sender, String[] args) {
        if (!sender.hasPermission("blisswisps.use")) {
            sender.sendMessage(Component.text("You do not have permission to use BlissWisps.", NamedTextColor.RED));
            return true;
        }

        Player target = resolveTarget(sender, args, 1);
        if (target == null) {
            return true;
        }
        if (!target.equals(sender) && !sender.hasPermission("blisswisps.admin")) {
            sender.sendMessage(Component.text("You do not have permission to change another player's form.", NamedTextColor.RED));
            return true;
        }

        boolean removed = manager.removeByPlayer(target.getUniqueId(), true);
        if (target.equals(sender)) {
            target.sendMessage(removed
                    ? Component.text("Your wisp form has been dismissed.", NamedTextColor.GRAY)
                    : Component.text("You are not wearing a wisp form.", NamedTextColor.GRAY));
        } else {
            sender.sendMessage(removed
                    ? Component.text("Removed " + target.getName() + "'s wisp form.", NamedTextColor.GREEN)
                    : Component.text(target.getName() + " is not wearing a wisp form.", NamedTextColor.GRAY));
            target.sendMessage(removed
                    ? Component.text("Your wisp form has been dismissed.", NamedTextColor.GRAY)
                    : Component.text("You are not wearing a wisp form.", NamedTextColor.GRAY));
        }
        return true;
    }

    private boolean apply(CommandSender sender, String[] args, WispType type) {
        if (!sender.hasPermission("blisswisps.use")) {
            sender.sendMessage(Component.text("You do not have permission to use BlissWisps.", NamedTextColor.RED));
            return true;
        }

        Player target = resolveTarget(sender, args, 1);
        if (target == null) {
            return true;
        }
        if (!target.equals(sender) && !sender.hasPermission("blisswisps.admin")) {
            sender.sendMessage(Component.text("You do not have permission to change another player's form.", NamedTextColor.RED));
            return true;
        }

        WispManager.ApplyResult result = manager.apply(target, type);
        switch (result) {
            case OK -> {
                if (target.equals(sender)) {
                    target.sendMessage(Component.text(
                            "Your " + type.title() + " wisp form is now active. Use /bwisp off to leave it.",
                            NamedTextColor.GRAY
                    ));
                } else {
                    sender.sendMessage(Component.text(
                            "Applied the " + type.title() + " form to " + target.getName() + ".",
                            NamedTextColor.GREEN
                    ));
                    target.sendMessage(Component.text(
                            "Your " + type.title() + " wisp form is now active. Use /bwisp off to leave it.",
                            NamedTextColor.GRAY
                    ));
                }
            }
            case ALREADY -> sender.sendMessage(Component.text(
                    (target.equals(sender) ? "You already wear" : target.getName() + " already wears")
                            + " the " + type.title() + " form.",
                    NamedTextColor.GRAY
            ));
            case DISABLED -> sender.sendMessage(Component.text(
                    "BlissWisps is disabled in config.yml.",
                    NamedTextColor.RED
            ));
            case FORM_DISABLED -> sender.sendMessage(Component.text(
                    "The " + type.title() + " form is disabled in config.yml.",
                    NamedTextColor.RED
            ));
            case BLISSGEMS_ACTIVE -> sender.sendMessage(Component.text(
                    "A BlissGems wisp nameplate is already active here. Turn it off first.",
                    NamedTextColor.RED
            ));
        }
        return true;
    }

    private Player resolveTarget(CommandSender sender, String[] args, int index) {
        if (args.length > index) {
            Player target = Bukkit.getPlayerExact(args[index]);
            if (target == null) {
                sender.sendMessage(Component.text("Player not found: " + args[index], NamedTextColor.RED));
            }
            return target;
        }
        if (sender instanceof Player player) {
            return player;
        }
        sender.sendMessage(Component.text("Specify a player when running this from the console.", NamedTextColor.RED));
        return null;
    }

    private void sendUsage(CommandSender sender, String label) {
        sender.sendMessage(Component.text(
                "Usage: /" + label + " <balance|manifestation|off> [player]",
                NamedTextColor.GRAY
        ));
        sender.sendMessage(Component.text(
                "       /" + label + " reload",
                NamedTextColor.DARK_GRAY
        ));
        if (sender instanceof Player player) {
            WispType active = manager.activeType(player.getUniqueId());
            if (active != null) {
                sender.sendMessage(Component.text("Current form: " + active.title(), NamedTextColor.DARK_GRAY));
            }
        }
    }

    @Override
    public @Nullable List<String> onTabComplete(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String alias,
            @NotNull String[] args
    ) {
        if (args.length == 1) {
            return filter(FORMS, args[0]);
        }
        if (args.length == 2 && sender.hasPermission("blisswisps.admin")) {
            List<String> names = new ArrayList<>();
            for (Player player : Bukkit.getOnlinePlayers()) {
                names.add(player.getName());
            }
            return filter(names, args[1]);
        }
        return List.of();
    }

    private static List<String> filter(List<String> values, String prefix) {
        String lower = prefix.toLowerCase(Locale.ROOT);
        List<String> matches = new ArrayList<>();
        for (String value : values) {
            if (value.toLowerCase(Locale.ROOT).startsWith(lower)) {
                matches.add(value);
            }
        }
        return matches;
    }
}
