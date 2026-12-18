package dev.jackxtop.blisswisps.listener;

import dev.jackxtop.blisswisps.BlissWispsPlugin;
import dev.jackxtop.blisswisps.compat.BlissGemsHook;
import dev.jackxtop.blisswisps.wisp.WispManager;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

/**
 * Lifecycle and chat integration.
 *
 * @author JackXtop
 */
public final class WispListener implements Listener {

    private final BlissWispsPlugin plugin;
    private final WispManager manager;

    public WispListener(BlissWispsPlugin plugin, WispManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    /**
     * Wisp speech replaces chat entirely for players in a form. The event is
     * async, so the actual action-bar work is handed to the main thread.
     */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        if (!plugin.config().speech.enabled) {
            return;
        }
        Player player = event.getPlayer();
        if (!manager.hasWisp(player.getUniqueId())) {
            return;
        }
        String message = PlainTextComponentSerializer.plainText().serialize(event.message());
        event.setCancelled(true);
        Bukkit.getScheduler().runTask(plugin, () -> manager.speak(player, message));
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        manager.handleJoin(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        manager.removeByPlayer(event.getPlayer().getUniqueId(), false);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        manager.removeByPlayer(event.getEntity().getUniqueId(), true);
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTask(plugin, () -> manager.handleRespawn(player));
    }

    @EventHandler
    public void onChangedWorld(PlayerChangedWorldEvent event) {
        manager.handleWorldChange(event.getPlayer());
    }

    /**
     * Stops {@code /bliss wisp} from creating a second visible wisp while a
     * BlissWisps form is active. No BlissGems state is touched.
     */
    @EventHandler(ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        if (!plugin.config().blockBlissGemsWispCommand || !BlissGemsHook.isWispCommand(event.getMessage())) {
            return;
        }
        if (!manager.hasWisp(event.getPlayer().getUniqueId())) {
            return;
        }
        event.setCancelled(true);
        event.getPlayer().sendMessage(Component.text(
                "Turn off your BlissWisps form with /bwisp off before using the BlissGems wisp command.",
                NamedTextColor.RED
        ));
    }
}
