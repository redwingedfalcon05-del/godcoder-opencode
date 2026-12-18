package dev.jackxtop.blisswisps.wisp;

import org.bukkit.Location;
import org.bukkit.util.Vector;

/**
 * Local billboard-plane geometry shared by both renderers.
 *
 * The plane is defined by:
 *   u = ( cos(face), 0,  sin(face) )
 *   v = ( 0,        1,  0        )
 *   w = (-sin(face), 0,  cos(face) )
 *
 * @author JackXtop
 */
public final class WispGeometry {

    private WispGeometry() {
    }

    public static Vector offset(double x, double y, double z, double face) {
        double cos = Math.cos(face);
        double sin = Math.sin(face);
        return new Vector(cos * x - sin * z, y, sin * x + cos * z);
    }

    public static double targetFace(Location anchor, Location viewer) {
        double dx = viewer.getX() - anchor.getX();
        double dz = viewer.getZ() - anchor.getZ();
        if (Math.abs(dx) < 1.0E-6 && Math.abs(dz) < 1.0E-6) {
            return 0.0;
        }
        return Math.atan2(-dx, dz);
    }
}
