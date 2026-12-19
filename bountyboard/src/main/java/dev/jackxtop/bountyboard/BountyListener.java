package dev.jackxtop.bountyboard;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

import java.util.Map;

/**
 * Claims active bounties when a wanted player is killed by another player.
 */
public final class BountyListener implements Listener {
    private final BountyBoardPlugin plugin;

    public BountyListener(BountyBoardPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        Player killer = victim.getKiller();
        if (killer == null || killer.getUniqueId().equals(victim.getUniqueId())) {
            return;
        }
        BountyEntry claimed = plugin.getBountyManager().claimBounty(killer, victim);
        if (claimed == null) {
            return;
        }
        Map<String, String> values = Map.of(
                "killer", killer.getName(),
                "player", claimed.targetName(),
                "amount", Integer.toString(claimed.amount())
        );
        killer.sendMessage(plugin.component("messages.claimed", NamedTextColor.GREEN, values));
        if (plugin.broadcastClaims()) {
            Component broadcast = plugin.component("messages.claimed-broadcast", NamedTextColor.GOLD, values);
            for (Player online : plugin.getServer().getOnlinePlayers()) {
                if (!online.getUniqueId().equals(killer.getUniqueId())) {
                    online.sendMessage(broadcast);
                }
            }
            plugin.getLogger().info(plugin.message("messages.claimed-broadcast", values));
        }
        killer.playSound(killer.getLocation(), org.bukkit.Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);
    }
}
