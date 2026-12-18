package dev.jackxtop.blisswisps.wisp;

import dev.jackxtop.blisswisps.config.WispConfig;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/**
 * Everything a renderer needs for one tick.
 *
 * @author JackXtop
 */
public record RenderContext(
        Player player,
        Location anchor,
        double face,
        double t,
        int age,
        WispPhase phase,
        int stateAge,
        double speed,
        double dirX,
        double dirZ,
        int stillTicks,
        double bob,
        WispConfig config,
        ParticleSink sink
) {
}
