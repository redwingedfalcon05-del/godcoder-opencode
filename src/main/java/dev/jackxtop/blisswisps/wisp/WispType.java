package dev.jackxtop.blisswisps.wisp;

import org.bukkit.Color;

import java.util.Locale;

/**
 * Wisp forms supported by BlissWisps v1.
 *
 * @author JackXtop
 */
public enum WispType {

    BALANCE("Balance", Color.fromRGB(0xE8E8E8), new BalanceAnimator()),
    MANIFESTATION("Manifestation", Color.fromRGB(0xC9A7FF), new ManifestationAnimator());

    private final String title;
    private final Color labelColor;
    private final WispAnimator animator;

    WispType(String title, Color labelColor, WispAnimator animator) {
        this.title = title;
        this.labelColor = labelColor;
        this.animator = animator;
    }

    public String title() {
        return title;
    }

    public Color labelColor() {
        return labelColor;
    }

    /**
     * Animators are stateless, so a single instance per form is shared. The
     * per-player clock lives in {@link WispInstance}.
     *
     * @return the shared animator
     */
    public WispAnimator createAnimator() {
        return animator;
    }

    public static WispType parse(String value) {
        if (value == null) {
            return null;
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }
}
