package dev.jackxtop.blisswisps.compat;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;

import java.util.Locale;
import java.util.Set;

/**
 * Best-effort interoperability with BlissGems.
 *
 * <p>BlissGems exposes no public wisp API, so this class only uses observable
 * behaviour: a morph puts a {@code Balance}/{@code Manifestation}/{@code Prophet}
 * TextDisplay near the player, and the command is {@code /bliss wisp} (aliases
 * {@code /gems} and {@code /bg}). Nothing in BlissGems is modified.</p>
 *
 * @author JackXtop
 */
public final class BlissGemsHook {

    public static final String LABEL_TAG = "blisswisps-label";

    private static final String PLUGIN_NAME = "BlissGems";
    private static final Set<String> WISP_TITLES = Set.of("balance", "manifestation", "prophet");

    private BlissGemsHook() {
    }

    public static boolean isAvailable() {
        return Bukkit.getPluginManager().isPluginEnabled(PLUGIN_NAME);
    }

    /**
     * Looks for a foreign wisp nameplate around the player. Our own labels carry
     * a scoreboard tag, so a reload or a form swap cannot detect itself.
     *
     * @param player player about to receive a form
     * @return true when a BlissGems-style nameplate is already present
     */
    public static boolean hasForeignNameplate(Player player) {
        if (!isAvailable()) {
            return false;
        }
        String name = player.getName().toLowerCase(Locale.ROOT);
        for (Entity entity : player.getNearbyEntities(3.0, 4.0, 3.0)) {
            if (!(entity instanceof TextDisplay display)) {
                continue;
            }
            if (display.getScoreboardTags().contains(LABEL_TAG)) {
                continue;
            }
            String plain = PlainTextComponentSerializer.plainText().serialize(display.text())
                    .toLowerCase(Locale.ROOT)
                    .trim();
            if (plain.contains(name) || WISP_TITLES.contains(plain)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Checks whether a raw command is the BlissGems wisp command.
     *
     * @param raw raw command including the leading slash
     * @return true for {@code /bliss wisp}, {@code /gems wisp} or {@code /bg wisp}
     */
    public static boolean isWispCommand(String raw) {
        if (raw == null || raw.length() < 2 || raw.charAt(0) != '/') {
            return false;
        }
        String[] parts = raw.substring(1).trim().split("\\s+");
        if (parts.length < 2) {
            return false;
        }
        String command = parts[0].toLowerCase(Locale.ROOT);
        if (!command.equals("bliss") && !command.equals("gems") && !command.equals("bg")) {
            return false;
        }
        return parts[1].equalsIgnoreCase("wisp");
    }
}
