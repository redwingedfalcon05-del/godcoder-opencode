package dev.jackxtop.blisswisps.wisp;

import org.bukkit.Color;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * Counts and sends the particles for one wisp for one tick.
 *
 * <p>The receiver list keeps packets local to nearby players. The particle
 * source is intentionally {@code null}: Paper hides particles whose source is a
 * player the receiver cannot see, which would make the whole wisp invisible
 * while the owner is morph-hidden.</p>
 *
 * @author JackXtop
 */
public final class ParticleSink {

    private final World world;
    private final List<Player> viewers;
    private final int max;
    private int used;

    public ParticleSink(World world, List<Player> viewers, int max) {
        this.world = world;
        this.viewers = viewers;
        this.max = Math.max(1, max);
    }

    public boolean hasRoom(int amount) {
        return used + amount <= max;
    }

    public int used() {
        return used;
    }

    public int remaining() {
        return Math.max(0, max - used);
    }

    public void endRod(double x, double y, double z) {
        spawn(Particle.END_ROD, null, x, y, z);
    }

    public void soul(double x, double y, double z) {
        spawn(Particle.SCULK_SOUL, null, x, y, z);
    }

    public void soulParticle(double x, double y, double z) {
        spawn(Particle.SOUL, null, x, y, z);
    }

    public void dust(Color color, float size, double x, double y, double z) {
        spawn(Particle.DUST, new Particle.DustOptions(color, size), x, y, z);
    }

    public <T> void spawn(Particle particle, T data, double x, double y, double z) {
        if (used >= max || viewers.isEmpty()) {
            return;
        }
        used++;
        world.spawnParticle(
                particle,
                viewers,
                null,
                x,
                y,
                z,
                1,
                0.0,
                0.0,
                0.0,
                0.0,
                data,
                true
        );
    }
}
