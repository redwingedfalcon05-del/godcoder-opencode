package dev.jackxtop.blisswisps.util;

/**
 * Small math helpers shared by the wisp renderers.
 *
 * @author JackXtop
 */
public final class MathUtil {

    private MathUtil() {
    }

    public static double clamp(double value, double min, double max) {
        return value < min ? min : Math.min(value, max);
    }

    public static double smoothstep(double value) {
        double x = clamp(value, 0.0, 1.0);
        return x * x * (3.0 - 2.0 * x);
    }

    /**
     * Moves an angle toward a target along the shortest arc.
     *
     * @param current current angle in radians
     * @param target  target angle in radians
     * @param step    maximum movement in radians
     * @return the new angle
     */
    public static double approachAngle(double current, double target, double step) {
        double delta = Math.atan2(Math.sin(target - current), Math.cos(target - current));
        if (Math.abs(delta) <= step) {
            return target;
        }
        return current + Math.copySign(step, delta);
    }

    public static double secondsToRadiansPerTick(double seconds) {
        double safe = Math.max(0.05, seconds);
        return (Math.PI * 2.0) / (20.0 * safe);
    }
}
