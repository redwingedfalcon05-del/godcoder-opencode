package dev.jackxtop.blisswisps.wisp;

import dev.jackxtop.blisswisps.config.WispConfig;
import dev.jackxtop.blisswisps.util.MathUtil;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.util.Vector;

/**
 * Manifestation: an eight-armed dark spiral, a rising teal soul veil, and a
 * counter-rotating ring of coloured motes.
 *
 * @author JackXtop
 */
public final class ManifestationAnimator implements WispAnimator {

    private static final int SAMPLES_PER_ARM = 10;

    @Override
    public void render(RenderContext context) {
        WispConfig.Manifestation config = context.config().manifestation;
        if (context.phase() == WispPhase.ENTER) {
            renderEnter(context, config);
        } else {
            renderLoop(context, config);
        }
    }

    private void renderEnter(RenderContext context, WispConfig.Manifestation config) {
        Location anchor = context.anchor();
        double face = context.face();
        int age = context.age();
        ParticleSink sink = context.sink();
        Color dark = config.darkColor;

        double denominator = Math.max(1.0, config.entryTicks - 1.0);
        double p = MathUtil.smoothstep(age / denominator);
        double spin = age * 0.012;
        double maxRadius = Math.max(0.22, config.radius);

        for (int arm = 0; arm < config.arms; arm++) {
            for (int j = 0; j < SAMPLES_PER_ARM; j++) {
                if ((arm * SAMPLES_PER_ARM + j) % 2 != age % 2) {
                    continue;
                }
                double q = j / (double) (SAMPLES_PER_ARM - 1);
                double d = (2.60 - (2.60 - maxRadius) * p) + 0.15 * q;
                double theta = spin + arm * (Math.PI * 2.0 / config.arms) + d * 1.35;
                double x = Math.cos(theta) * d;
                double y = Math.sin(theta) * d;
                double z = 0.16 * Math.sin(3.0 * theta + age * 0.05) * p;
                float size = (float) (0.50 + 1.25 * p);
                spawnDust(sink, anchor, face, x, y, z, dark, size);
            }
        }

        for (int k = 0; k < 2; k++) {
            double radius = 0.25 + 0.08 * Math.sin(age * 0.30 + k * Math.PI);
            double theta = spin + k * Math.PI;
            Vector offset = WispGeometry.offset(Math.cos(theta) * radius, Math.sin(theta) * radius, 0.0, face);
            sink.soul(anchor.getX() + offset.getX(), anchor.getY() + offset.getY(), anchor.getZ() + offset.getZ());
        }

        if (age == config.entryTicks - 1) {
            int endRods = Math.min(20, sink.remaining());
            for (int i = 0; i < endRods; i++) {
                double angle = (Math.PI * 2.0) * i / Math.max(1, endRods);
                Vector offset = WispGeometry.offset(Math.cos(angle) * 0.40, Math.sin(angle) * 0.40, 0.0, face);
                sink.endRod(anchor.getX() + offset.getX(), anchor.getY() + offset.getY(), anchor.getZ() + offset.getZ());
            }
            int souls = Math.min(8, sink.remaining());
            for (int i = 0; i < souls; i++) {
                double angle = (Math.PI * 2.0) * i / Math.max(1, souls);
                Vector offset = WispGeometry.offset(Math.cos(angle) * 0.70, Math.sin(angle) * 0.70, 0.0, face);
                sink.soul(anchor.getX() + offset.getX(), anchor.getY() + offset.getY(), anchor.getZ() + offset.getZ());
            }
            anchor.getWorld().playSound(anchor, Sound.BLOCK_BEACON_POWER_SELECT, SoundCategory.PLAYERS, 3.0f, 0.7f);
            anchor.getWorld().playSound(anchor, Sound.BLOCK_AMETHYST_BLOCK_RESONATE, SoundCategory.PLAYERS, 3.0f, 0.5f);
        }
    }

    private void renderLoop(RenderContext context, WispConfig.Manifestation config) {
        Location anchor = context.anchor();
        double face = context.face();
        int age = context.age();
        ParticleSink sink = context.sink();
        Color dark = config.darkColor;

        double spin = age * MathUtil.secondsToRadiansPerTick(config.spinSeconds);
        double breath = 1.0 + 0.03 * Math.sin(Math.PI * 2.0 * age / 80.0);
        double maxRadius = Math.max(0.22, config.radius);

        for (int arm = 0; arm < config.arms; arm++) {
            for (int j = 0; j < SAMPLES_PER_ARM; j++) {
                if ((arm * SAMPLES_PER_ARM + j) % 2 != age % 2) {
                    continue;
                }
                double q = j / (double) (SAMPLES_PER_ARM - 1);
                double d = (0.22 + (maxRadius - 0.22) * Math.pow(q, 1.15)) * breath;
                double theta = spin
                        + arm * (Math.PI * 2.0 / config.arms)
                        + d * 1.35
                        + 0.07 * Math.sin(age * 0.11 + arm * 0.80 + q * 2.60);
                double x = Math.cos(theta) * d;
                double y = Math.sin(theta) * d + 0.06 * Math.sin(age * 0.09 + arm);
                double z = 0.16 * Math.sin(3.0 * theta + age * 0.05);
                float size = Math.max(0.5f, 1.75f - 0.08f * j);
                spawnDust(sink, anchor, face, x, y, z, dark, size);
            }
        }

        for (int k = 0; k < 12; k++) {
            double rise = (age * 0.008 + k / 12.0) % 1.0;
            double radius = 0.25 + 0.45 * rise;
            double theta = -spin * 1.7 + k * (Math.PI / 6.0);
            double x = Math.cos(theta) * radius;
            double y = -0.60 + 1.60 * rise;
            double z = Math.sin(theta) * radius;
            Vector offset = WispGeometry.offset(x, y, z, face);
            sink.soul(anchor.getX() + offset.getX(), anchor.getY() + offset.getY(), anchor.getZ() + offset.getZ());
        }

        for (int k = 0; k < 12; k++) {
            double theta = -age * 0.030 + k * (Math.PI / 6.0);
            double x = Math.cos(theta) * config.moteRadius;
            double y = 0.25 * Math.sin(age * 0.05 + k * 0.70);
            double z = 0.20 * Math.cos(age * 0.04 + k * 0.90);
            Color color = config.motePalette.get(Math.floorMod(k + Math.floorDiv(age, 23), config.motePalette.size()));
            spawnDust(sink, anchor, face, x, y, z, color, 1.25f);
        }

        if (age % 4 == 0) {
            sink.soulParticle(anchor.getX(), anchor.getY() + 0.15 * Math.sin(age * 0.08), anchor.getZ());
        }
    }

    private static void spawnDust(
            ParticleSink sink,
            Location anchor,
            double face,
            double x,
            double y,
            double z,
            Color color,
            float size
    ) {
        Vector offset = WispGeometry.offset(x, y, z, face);
        sink.dust(color, size, anchor.getX() + offset.getX(), anchor.getY() + offset.getY(), anchor.getZ() + offset.getZ());
    }
}
