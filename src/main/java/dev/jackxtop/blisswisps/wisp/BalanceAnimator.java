package dev.jackxtop.blisswisps.wisp;

import dev.jackxtop.blisswisps.config.WispConfig;
import dev.jackxtop.blisswisps.util.MathUtil;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.util.Vector;

/**
 * Balance: a six-petal soul rose with a falling-spark entry, a stationary
 * soul overlay, and a tilted, trailing moving form.
 *
 * @author JackXtop
 */
public final class BalanceAnimator implements WispAnimator {

    private static final int SAMPLES = 90;

    @Override
    public void render(RenderContext context) {
        WispConfig.Balance config = context.config().balance;
        double lobes = config.petals / 2.0;
        switch (context.phase()) {
            case ENTER -> renderEnter(context, config, lobes);
            case MOVE -> renderMove(context, config, lobes);
            case IDLE, LOOP -> renderIdle(context, config, lobes);
            default -> renderIdle(context, config, lobes);
        }
    }

    private void renderEnter(RenderContext context, WispConfig.Balance config, double lobes) {
        Location anchor = context.anchor();
        double face = context.face();
        int age = context.age();
        ParticleSink sink = context.sink();
        Color dust = config.dustColor;

        if (age < 20) {
            double q = age / 19.0;
            double y = 12.0 * (1.0 - q) * (1.0 - q);
            sink.endRod(anchor.getX(), anchor.getY() + y, anchor.getZ());
            if (Math.random() < 0.60) {
                sink.endRod(anchor.getX(), anchor.getY() + y + 0.18, anchor.getZ());
            }
            if (Math.random() < 0.60) {
                sink.endRod(anchor.getX(), anchor.getY() + y + 0.38, anchor.getZ());
            }
            for (int k = 0; k < 3; k++) {
                double angle = age * 0.35 + k * (Math.PI * 2.0 / 3.0);
                Vector offset = WispGeometry.offset(Math.cos(angle) * 0.28, -0.10, Math.sin(angle) * 0.28, face);
                sink.soul(anchor.getX() + offset.getX(), anchor.getY() + offset.getY(), anchor.getZ() + offset.getZ());
            }
            return;
        }

        if (age == 20) {
            anchor.getWorld().playSound(anchor, Sound.BLOCK_BEACON_AMBIENT, SoundCategory.PLAYERS, 3.0f, 0.6f);
        }

        int denominator = Math.max(1, config.entryTicks - 21);
        double p = MathUtil.smoothstep((age - 20) / (double) denominator);
        double turn = age * 0.010;

        for (int i = 0; i < SAMPLES; i++) {
            if (i % 3 != age % 3) {
                continue;
            }
            double theta = (Math.PI * 2.0) * i / SAMPLES + turn;
            double radius = config.radius * Math.abs(Math.sin(lobes * theta));
            double targetX = Math.cos(theta) * radius;
            double targetY = Math.sin(theta) * radius;
            double startX = 0.12 * Math.cos(theta);
            double startY = -2.60 + 0.35 * Math.sin(lobes * theta);
            double x = startX + (targetX - startX) * p;
            double y = startY + (targetY - startY) * p;
            double z = 0.05 * Math.sin(lobes * theta + age * 0.07) * p;
            spawn(sink, anchor, face, x, y, z, null, 0.0, i % 4 == 0, dust);
        }

        if (p > 0.75) {
            for (int tip = 0; tip < config.petals; tip++) {
                double theta = (Math.PI * 0.5 + tip * Math.PI) / lobes + turn;
                double x = Math.cos(theta) * config.radius;
                double y = Math.sin(theta) * config.radius;
                double z = 0.05 * Math.sin(lobes * theta + age * 0.07) * p;
                spawn(sink, anchor, face, x, y, z, null, 0.0, false, dust);
            }
        }

        if (age == 56) {
            anchor.getWorld().playSound(anchor, Sound.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 2.0f, 0.8f);
        }

        if (age == config.entryTicks - 1) {
            int endRods = Math.min(24, sink.remaining());
            for (int i = 0; i < endRods; i++) {
                double angle = (Math.PI * 2.0) * i / Math.max(1, endRods);
                Vector offset = WispGeometry.offset(Math.cos(angle) * 0.40, Math.sin(angle) * 0.40, 0.0, face);
                sink.endRod(anchor.getX() + offset.getX(), anchor.getY() + offset.getY(), anchor.getZ() + offset.getZ());
            }
            int souls = Math.min(8, sink.remaining());
            for (int i = 0; i < souls; i++) {
                double angle = (Math.PI * 2.0) * i / Math.max(1, souls);
                Vector offset = WispGeometry.offset(Math.cos(angle) * 0.55, Math.sin(angle) * 0.55, 0.0, face);
                sink.soul(anchor.getX() + offset.getX(), anchor.getY() + offset.getY(), anchor.getZ() + offset.getZ());
            }
            anchor.getWorld().playSound(anchor, Sound.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 1.4f, 1.2f);
        }
    }

    private void renderIdle(RenderContext context, WispConfig.Balance config, double lobes) {
        Location anchor = context.anchor();
        double face = context.face();
        double bob = context.bob();
        double turn = context.age() * MathUtil.secondsToRadiansPerTick(config.idleSpinSeconds);
        ParticleSink sink = context.sink();
        Color dust = config.dustColor;

        for (int i = 0; i < SAMPLES; i++) {
            if (i % 2 != context.age() % 2) {
                continue;
            }
            double theta = (Math.PI * 2.0) * i / SAMPLES + turn;
            double radius = config.radius * Math.abs(Math.sin(lobes * theta));
            double x = Math.cos(theta) * radius;
            double y = Math.sin(theta) * radius + bob;
            double z = 0.05 * Math.sin(lobes * theta + context.age() * 0.07);
            spawn(sink, anchor, face, x, y, z, null, 0.0, i % 4 == 0, dust);
        }

        for (int tip = 0; tip < config.petals; tip++) {
            double theta = (Math.PI * 0.5 + tip * Math.PI) / lobes + turn;
            double x = Math.cos(theta) * config.radius;
            double y = Math.sin(theta) * config.radius + bob;
            double z = 0.05 * Math.sin(lobes * theta + context.age() * 0.07);
            spawn(sink, anchor, face, x, y, z, null, 0.0, false, dust);
        }

        sink.soul(anchor.getX(), anchor.getY() + bob, anchor.getZ());

        if (context.stillTicks() >= config.stillTicksForSoul) {
            int souls = Math.min(12, sink.remaining());
            for (int n = 0; n < souls; n++) {
                int arm = n / 2;
                int sub = n % 2;
                double s = (context.age() * 0.020 + arm * 0.17 + sub * 0.50) % 1.0;
                double theta = arm * (Math.PI / 3.0) + s * (Math.PI / 3.0) + turn;
                double radius = config.radius * Math.abs(Math.sin(lobes * theta));
                double y = -1.20 + 2.40 * s + bob;
                Vector offset = WispGeometry.offset(Math.cos(theta) * radius, y, 0.0, face);
                sink.soul(anchor.getX() + offset.getX(), anchor.getY() + offset.getY(), anchor.getZ() + offset.getZ());
            }
            if (context.age() % 5 == 0) {
                sink.soulParticle(anchor.getX(), anchor.getY() + bob - 0.2, anchor.getZ());
            }
        }
    }

    private void renderMove(RenderContext context, WispConfig.Balance config, double lobes) {
        Location anchor = context.anchor();
        double face = context.face();
        double bob = context.bob();
        int age = context.age();
        double turn = age * MathUtil.secondsToRadiansPerTick(config.moveSpinSeconds);
        ParticleSink sink = context.sink();
        Color dust = config.dustColor;

        Vector direction = new Vector(context.dirX(), 0.0, context.dirZ());
        Vector tiltAxis = null;
        double tilt = 0.0;
        if (direction.lengthSquared() > 1.0E-6) {
            direction.normalize();
            tiltAxis = new Vector(direction.getZ(), 0.0, -direction.getX()).normalize();
            tilt = Math.min(Math.toRadians(28.0), context.speed() * Math.toRadians(140.0));
        }

        for (int i = 0; i < SAMPLES; i++) {
            if ((i + age) % 5 >= 2) {
                continue;
            }
            double theta = (Math.PI * 2.0) * i / SAMPLES + turn;
            double radius = config.radius * Math.abs(Math.sin(lobes * theta));
            double x = Math.cos(theta) * radius;
            double y = Math.sin(theta) * radius + bob;
            double z = 0.05 * Math.sin(lobes * theta + age * 0.07);
            spawn(sink, anchor, face, x, y, z, tiltAxis, tilt, i % 4 == 0, dust);
        }

        for (int tip = 0; tip < config.petals; tip++) {
            double theta = (Math.PI * 0.5 + tip * Math.PI) / lobes + turn;
            double x = Math.cos(theta) * config.radius;
            double y = Math.sin(theta) * config.radius + bob;
            double z = 0.05 * Math.sin(lobes * theta + age * 0.07);
            spawn(sink, anchor, face, x, y, z, tiltAxis, tilt, false, dust);
        }

        if (direction.lengthSquared() > 1.0E-6) {
            for (int k = 0; k < 12; k++) {
                double back = 0.12 + k * 0.09;
                double x = 0.12 * Math.sin(age * 0.35 - k * 0.90);
                double y = 0.10 * Math.sin(age * 0.20 - k * 0.50);
                Vector offset = WispGeometry.offset(x, y, 0.0, face);
                double wx = anchor.getX() + offset.getX() - direction.getX() * back;
                double wy = anchor.getY() + offset.getY();
                double wz = anchor.getZ() + offset.getZ() - direction.getZ() * back;
                float size = 1.2f * (1.0f - k / 12.0f) + 0.30f;
                sink.dust(dust, size, wx, wy, wz);
            }
        }

        if (context.stateAge() < 6) {
            int fadeSouls = Math.max(0, 6 - context.stateAge());
            for (int n = 0; n < fadeSouls; n++) {
                double theta = n * (Math.PI * 2.0 / Math.max(1, fadeSouls)) + turn;
                double radius = config.radius * Math.abs(Math.sin(lobes * theta));
                Vector offset = WispGeometry.offset(Math.cos(theta) * radius, Math.sin(theta) * radius + bob, 0.0, face);
                sink.soul(anchor.getX() + offset.getX(), anchor.getY() + offset.getY(), anchor.getZ() + offset.getZ());
            }
        }
    }

    private static void spawn(
            ParticleSink sink,
            Location anchor,
            double face,
            double x,
            double y,
            double z,
            Vector tiltAxis,
            double tilt,
            boolean dust,
            Color color
    ) {
        Vector offset = WispGeometry.offset(x, y, z, face);
        if (tiltAxis != null) {
            offset = offset.rotateAroundAxis(tiltAxis, tilt);
        }
        double wx = anchor.getX() + offset.getX();
        double wy = anchor.getY() + offset.getY();
        double wz = anchor.getZ() + offset.getZ();
        if (dust) {
            sink.dust(color, 0.9f, wx, wy, wz);
        } else {
            sink.endRod(wx, wy, wz);
        }
    }
}
