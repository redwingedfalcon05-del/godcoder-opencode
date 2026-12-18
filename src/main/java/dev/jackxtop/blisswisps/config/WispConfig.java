package dev.jackxtop.blisswisps.config;

import org.bukkit.Color;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Immutable snapshot of config.yml.
 *
 * @author JackXtop
 */
public final class WispConfig {

    public final boolean enabled;
    public final double viewRadius;
    public final double anchorHeight;
    public final boolean labelEnabled;
    public final double labelHeight;
    public final LabelText labelText;
    public final boolean hidePlayer;
    public final BillboardTarget billboardTarget;
    public final double fixedYaw;
    public final boolean detectBlissGemsMorph;
    public final boolean blockBlissGemsWispCommand;
    public final int maxParticlesPerTick;
    public final int globalMaxParticlesPerTick;
    public final Balance balance;
    public final Manifestation manifestation;
    public final Speech speech;

    private WispConfig(
            boolean enabled,
            double viewRadius,
            double anchorHeight,
            boolean labelEnabled,
            double labelHeight,
            LabelText labelText,
            boolean hidePlayer,
            BillboardTarget billboardTarget,
            double fixedYaw,
            boolean detectBlissGemsMorph,
            boolean blockBlissGemsWispCommand,
            int maxParticlesPerTick,
            int globalMaxParticlesPerTick,
            Balance balance,
            Manifestation manifestation,
            Speech speech
    ) {
        this.enabled = enabled;
        this.viewRadius = Math.max(0.0, viewRadius);
        this.anchorHeight = anchorHeight;
        this.labelEnabled = labelEnabled;
        this.labelHeight = labelHeight;
        this.labelText = labelText;
        this.hidePlayer = hidePlayer;
        this.billboardTarget = billboardTarget;
        this.fixedYaw = fixedYaw;
        this.detectBlissGemsMorph = detectBlissGemsMorph;
        this.blockBlissGemsWispCommand = blockBlissGemsWispCommand;
        this.maxParticlesPerTick = Math.max(1, maxParticlesPerTick);
        this.globalMaxParticlesPerTick = Math.max(1, globalMaxParticlesPerTick);
        this.balance = balance;
        this.manifestation = manifestation;
        this.speech = speech;
    }

    public static WispConfig load(FileConfiguration config) {
        ConfigurationSection label = config.getConfigurationSection("label");
        ConfigurationSection balance = config.getConfigurationSection("balance");
        ConfigurationSection manifestation = config.getConfigurationSection("manifestation");
        ConfigurationSection speech = config.getConfigurationSection("speech");

        return new WispConfig(
                config.getBoolean("enabled", true),
                config.getDouble("view-radius", 48.0),
                config.getDouble("anchor-height", 2.9),
                label == null || label.getBoolean("enabled", true),
                label == null ? 2.2 : label.getDouble("height", 2.2),
                label == null ? LabelText.FORM : LabelText.parse(label.getString("text", "form")),
                config.getBoolean("hide-player", true),
                BillboardTarget.parse(config.getString("billboard-target", "NEAREST_VIEWER")),
                config.getDouble("fixed-yaw", 0.0),
                config.getBoolean("detect-blissgems-morph", true),
                config.getBoolean("block-blissgems-wisp-command", true),
                config.getInt("max-particles-per-tick", 72),
                config.getInt("global-max-particles-per-tick", 600),
                Balance.load(balance),
                Manifestation.load(manifestation),
                Speech.load(speech)
        );
    }

    public enum BillboardTarget {
        NEAREST_VIEWER,
        OWNER,
        FIXED;

        public static BillboardTarget parse(String value) {
            if (value == null) {
                return NEAREST_VIEWER;
            }
            try {
                return valueOf(value.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException exception) {
                return NEAREST_VIEWER;
            }
        }
    }

    public enum LabelText {
        FORM,
        PLAYER,
        BOTH;

        public static LabelText parse(String value) {
            if (value == null) {
                return FORM;
            }
            try {
                return valueOf(value.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException exception) {
                return FORM;
            }
        }
    }

    public enum SpeechStyle {
        TYPEWRITER,
        SOLID,
        GRADIENT;

        public static SpeechStyle parse(String value) {
            if (value == null) {
                return TYPEWRITER;
            }
            try {
                return valueOf(value.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException exception) {
                return TYPEWRITER;
            }
        }
    }

    public static final class Balance {
        public final boolean enabled;
        public final int entryTicks;
        public final int petals;
        public final double radius;
        public final double idleSpinSeconds;
        public final double moveSpinSeconds;
        public final int stillTicksForSoul;
        public final double stillSpeed;
        public final double moveEnterSpeed;
        public final double moveExitSpeed;
        public final Color dustColor;

        private Balance(
                boolean enabled,
                int entryTicks,
                int petals,
                double radius,
                double idleSpinSeconds,
                double moveSpinSeconds,
                int stillTicksForSoul,
                double stillSpeed,
                double moveEnterSpeed,
                double moveExitSpeed,
                Color dustColor
        ) {
            this.enabled = enabled;
            this.entryTicks = Math.max(1, entryTicks);
            int safePetals = Math.max(2, petals);
            if ((safePetals & 1) == 1) {
                safePetals++;
            }
            this.petals = safePetals;
            this.radius = Math.max(0.1, radius);
            this.idleSpinSeconds = Math.max(0.1, idleSpinSeconds);
            this.moveSpinSeconds = Math.max(0.1, moveSpinSeconds);
            this.stillTicksForSoul = Math.max(0, stillTicksForSoul);
            this.stillSpeed = Math.max(0.0, stillSpeed);
            this.moveEnterSpeed = Math.max(0.0, moveEnterSpeed);
            this.moveExitSpeed = Math.max(0.0, moveExitSpeed);
            this.dustColor = dustColor;
        }

        private static Balance load(ConfigurationSection section) {
            if (section == null) {
                section = emptySection();
            }
            return new Balance(
                    section.getBoolean("enabled", true),
                    section.getInt("entry-ticks", 60),
                    section.getInt("petals", 6),
                    section.getDouble("radius", 1.76),
                    section.getDouble("idle-spin-seconds", 16.0),
                    section.getDouble("move-spin-seconds", 8.0),
                    section.getInt("still-ticks-for-soul", 40),
                    section.getDouble("still-speed", 0.01),
                    section.getDouble("move-enter-speed", 0.075),
                    section.getDouble("move-exit-speed", 0.020),
                    parseColor(section.getString("dust-color", "#F5F5F5"), Color.fromRGB(245, 245, 245))
            );
        }
    }

    public static final class Manifestation {
        public final boolean enabled;
        public final int entryTicks;
        public final int arms;
        public final double radius;
        public final double spinSeconds;
        public final Color darkColor;
        public final double moteRadius;
        public final List<Color> motePalette;

        private Manifestation(
                boolean enabled,
                int entryTicks,
                int arms,
                double radius,
                double spinSeconds,
                Color darkColor,
                double moteRadius,
                List<Color> motePalette
        ) {
            this.enabled = enabled;
            this.entryTicks = Math.max(1, entryTicks);
            this.arms = Math.max(1, arms);
            this.radius = Math.max(0.1, radius);
            this.spinSeconds = Math.max(0.1, spinSeconds);
            this.darkColor = darkColor;
            this.moteRadius = Math.max(0.1, moteRadius);
            this.motePalette = motePalette.isEmpty()
                    ? List.of(Color.fromRGB(150, 60, 220), Color.fromRGB(170, 150, 220), Color.fromRGB(90, 130, 210))
                    : List.copyOf(motePalette);
        }

        private static Manifestation load(ConfigurationSection section) {
            if (section == null) {
                section = emptySection();
            }
            List<Color> palette = new ArrayList<>();
            for (String value : section.getStringList("mote-palette")) {
                palette.add(parseColor(value, Color.fromRGB(150, 60, 220)));
            }
            return new Manifestation(
                    section.getBoolean("enabled", true),
                    section.getInt("entry-ticks", 40),
                    section.getInt("arms", 8),
                    section.getDouble("radius", 1.55),
                    section.getDouble("spin-seconds", 22.0),
                    parseColor(section.getString("dark-color", "#0C1A22"), Color.fromRGB(12, 26, 34)),
                    section.getDouble("mote-radius", 2.35),
                    palette
            );
        }
    }

    public static final class Speech {
        public final boolean enabled;
        public final double radius;
        public final SpeechStyle style;
        public final Color color;
        public final Color gradientFrom;
        public final Color gradientTo;
        public final String prefix;
        public final int charsPerTick;
        public final int holdTicks;
        public final int blinkPeriodTicks;
        public final int minIntervalTicks;
        public final int maxLength;
        public final boolean includeOwner;

        private Speech(
                boolean enabled,
                double radius,
                SpeechStyle style,
                Color color,
                Color gradientFrom,
                Color gradientTo,
                String prefix,
                int charsPerTick,
                int holdTicks,
                int blinkPeriodTicks,
                int minIntervalTicks,
                int maxLength,
                boolean includeOwner
        ) {
            this.enabled = enabled;
            this.radius = Math.max(0.0, radius);
            this.style = style;
            this.color = color;
            this.gradientFrom = gradientFrom;
            this.gradientTo = gradientTo;
            this.prefix = prefix == null ? "" : prefix;
            this.charsPerTick = Math.max(1, charsPerTick);
            this.holdTicks = Math.max(0, holdTicks);
            this.blinkPeriodTicks = Math.max(1, blinkPeriodTicks);
            this.minIntervalTicks = Math.max(0, minIntervalTicks);
            this.maxLength = Math.max(8, maxLength);
            this.includeOwner = includeOwner;
        }

        private static Speech load(ConfigurationSection section) {
            if (section == null) {
                section = emptySection();
            }
            return new Speech(
                    section.getBoolean("enabled", true),
                    section.getDouble("radius", 32.0),
                    SpeechStyle.parse(section.getString("style", "typewriter")),
                    parseColor(section.getString("color", "#D9D9D9"), Color.fromRGB(217, 217, 217)),
                    parseColor(section.getString("gradient-from", "#8FD8D2"), Color.fromRGB(143, 216, 210)),
                    parseColor(section.getString("gradient-to", "#FFFFFF"), Color.fromRGB(255, 255, 255)),
                    section.getString("prefix", ""),
                    section.getInt("chars-per-tick", 1),
                    section.getInt("hold-ticks", 40),
                    section.getInt("blink-period-ticks", 20),
                    section.getInt("min-interval-ticks", 10),
                    section.getInt("max-length", 256),
                    section.getBoolean("include-owner", true)
            );
        }
    }

    /**
     * Parses #RRGGBB or "r,g,b". Returns the fallback for anything invalid.
     */
    public static Color parseColor(String value, Color fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        String trimmed = value.trim();
        try {
            if (trimmed.startsWith("#")) {
                trimmed = trimmed.substring(1);
            }
            if (trimmed.contains(",")) {
                String[] parts = trimmed.split(",");
                if (parts.length != 3) {
                    return fallback;
                }
                int red = clampColor(Integer.parseInt(parts[0].trim()));
                int green = clampColor(Integer.parseInt(parts[1].trim()));
                int blue = clampColor(Integer.parseInt(parts[2].trim()));
                return Color.fromRGB(red, green, blue);
            }
            if (trimmed.length() == 6) {
                return Color.fromRGB(Integer.parseInt(trimmed, 16));
            }
        } catch (NumberFormatException ignored) {
            // Fall through to the fallback.
        }
        return fallback;
    }

    private static int clampColor(int value) {
        return Math.max(0, Math.min(255, value));
    }

    private static ConfigurationSection emptySection() {
        return new org.bukkit.configuration.MemoryConfiguration();
    }
}
