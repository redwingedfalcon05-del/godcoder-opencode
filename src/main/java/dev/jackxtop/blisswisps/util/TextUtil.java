package dev.jackxtop.blisswisps.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Color;

/**
 * Adventure text helpers for action-bar wisp speech.
 *
 * @author JackXtop
 */
public final class TextUtil {

    private TextUtil() {
    }

    public static TextColor textColor(Color color) {
        return TextColor.color(color.getRed(), color.getGreen(), color.getBlue());
    }

    public static Component solid(String text, Color color) {
        return Component.text(text, textColor(color));
    }

    /**
     * Builds a per-character gradient. The interpolation always uses the full
     * message length so the visible prefix does not change colour while typing.
     *
     * @param text        full message
     * @param from        start colour
     * @param to          end colour
     * @param totalLength number of characters used for interpolation
     * @param visible     number of characters to render
     * @return the coloured component
     */
    public static Component gradient(String text, Color from, Color to, int totalLength, int visible) {
        int end = Math.max(0, Math.min(visible, text.length()));
        if (end > 0 && end < text.length() && Character.isHighSurrogate(text.charAt(end - 1))) {
            end--;
        }
        int denominator = Math.max(1, totalLength - 1);
        Component result = Component.empty();
        for (int i = 0; i < end; i++) {
            char character = text.charAt(i);
            if (Character.isHighSurrogate(character) && i + 1 < text.length()) {
                String pair = text.substring(i, i + 2);
                result = result.append(Component.text(pair, interpolate(from, to, i, denominator)));
                i++;
                continue;
            }
            result = result.append(Component.text(String.valueOf(character), interpolate(from, to, i, denominator)));
        }
        return result;
    }

    public static Component gradient(String text, Color from, Color to) {
        return gradient(text, from, to, text.length(), text.length());
    }

    private static TextColor interpolate(Color from, Color to, int index, int denominator) {
        double fraction = denominator <= 0 ? 0.0 : (double) index / denominator;
        int red = (int) Math.round(from.getRed() + (to.getRed() - from.getRed()) * fraction);
        int green = (int) Math.round(from.getGreen() + (to.getGreen() - from.getGreen()) * fraction);
        int blue = (int) Math.round(from.getBlue() + (to.getBlue() - from.getBlue()) * fraction);
        return TextColor.color(red, green, blue);
    }
}
