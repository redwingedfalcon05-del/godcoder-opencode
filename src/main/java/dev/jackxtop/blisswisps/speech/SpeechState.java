package dev.jackxtop.blisswisps.speech;

import dev.jackxtop.blisswisps.config.WispConfig;
import dev.jackxtop.blisswisps.util.TextUtil;
import net.kyori.adventure.text.Component;

/**
 * One active wisp utterance.
 *
 * <p>The state is a pure function of the current server tick: the visible
 * character count, the hold phase and the blink phase are all derived from
 * {@code startTick}. Nothing needs to be scheduled per character, so a queued
 * speech cannot keep a task alive after the player leaves.</p>
 *
 * @author JackXtop
 */
public final class SpeechState {

    private final String text;
    private final long startTick;
    private final WispConfig.Speech settings;
    private final int fullOffset;
    private final int holdEndOffset;
    private final int clearOffset;

    public SpeechState(String text, long startTick, WispConfig.Speech settings) {
        this.text = text;
        this.startTick = startTick;
        this.settings = settings;
        if (settings.style == WispConfig.SpeechStyle.TYPEWRITER) {
            this.fullOffset = Math.max(0, text.length() - 1) * settings.charsPerTick;
        } else {
            this.fullOffset = 0;
        }
        this.holdEndOffset = fullOffset + settings.holdTicks;
        this.clearOffset = holdEndOffset + settings.blinkPeriodTicks * 2;
    }

    public long startTick() {
        return startTick;
    }

    public String text() {
        return text;
    }

    public boolean isFinished(long tick) {
        return tick - startTick >= clearOffset;
    }

    /**
     * Builds the action-bar component for this tick.
     *
     * @param tick current server tick
     * @return the frame to display; an empty component means "blink off"
     */
    public Frame frame(long tick) {
        long elapsed = Math.max(0L, tick - startTick);
        int length = text.length();

        int visible;
        if (settings.style == WispConfig.SpeechStyle.TYPEWRITER) {
            visible = (int) Math.min(length, elapsed / settings.charsPerTick + 1L);
        } else {
            visible = length;
        }
        if (visible > 0 && visible < length && Character.isHighSurrogate(text.charAt(visible - 1))) {
            visible--;
        }

        boolean blinkOff = false;
        if (elapsed >= holdEndOffset) {
            long blinkElapsed = elapsed - holdEndOffset;
            blinkOff = (blinkElapsed / settings.blinkPeriodTicks) % 2L == 1L;
        }

        String key = visible + ":" + (blinkOff ? "0" : "1");
        if (blinkOff) {
            return new Frame(Component.empty(), key);
        }

        Component body;
        if (settings.style == WispConfig.SpeechStyle.GRADIENT) {
            body = TextUtil.gradient(text, settings.gradientFrom, settings.gradientTo, length, visible);
        } else {
            body = TextUtil.solid(text.substring(0, visible), settings.color);
        }

        Component prefix = settings.prefix.isEmpty()
                ? Component.empty()
                : TextUtil.solid(settings.prefix, settings.color);
        return new Frame(prefix.append(body), key);
    }

    /**
     * One rendered frame plus a key that lets the caller avoid sending an
     * identical action-bar packet twice.
     */
    public record Frame(Component component, String key) {
    }
}
