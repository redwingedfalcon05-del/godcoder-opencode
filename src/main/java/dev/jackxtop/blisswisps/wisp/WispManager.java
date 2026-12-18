package dev.jackxtop.blisswisps.wisp;

import dev.jackxtop.blisswisps.BlissWispsPlugin;
import dev.jackxtop.blisswisps.compat.BlissGemsHook;
import dev.jackxtop.blisswisps.config.WispConfig;
import dev.jackxtop.blisswisps.speech.SpeechState;
import dev.jackxtop.blisswisps.util.TextUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Owns every active wisp form and the single per-tick render task.
 *
 * <p>Rendering is deliberately centralised: one task walks all forms, shares a
 * server-wide particle budget, refreshes viewer lists every ten ticks and
 * updates labels before the animator runs. Removing a form always restores
 * visibility and deletes its label.</p>
 *
 * @author JackXtop
 */
public final class WispManager {

    private static final String LABEL_TAG = BlissGemsHook.LABEL_TAG;

    private final BlissWispsPlugin plugin;
    private final Map<UUID, WispInstance> wisps = new ConcurrentHashMap<>();

    private volatile WispConfig config;
    private BukkitTask task;
    private long tick;

    public WispManager(BlissWispsPlugin plugin, WispConfig config) {
        this.plugin = plugin;
        this.config = config;
    }

    public WispConfig config() {
        return config;
    }

    public boolean hasWisp(UUID playerId) {
        return wisps.containsKey(playerId);
    }

    public WispType activeType(UUID playerId) {
        WispInstance instance = wisps.get(playerId);
        return instance == null ? null : instance.type();
    }

    public void start() {
        sweepLabels();
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::runTick, 1L, 1L);
    }

    public void shutdown() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        for (WispInstance instance : new ArrayList<>(wisps.values())) {
            removeInstance(instance, true);
        }
        wisps.clear();
        sweepLabels();
    }

    /**
     * Applies a form to a player, replacing any current form.
     *
     * @param player target
     * @param type   requested form
     * @return outcome for the command layer
     */
    public ApplyResult apply(Player player, WispType type) {
        WispConfig current = config;
        if (!current.enabled) {
            return ApplyResult.DISABLED;
        }
        if (!isFormEnabled(current, type)) {
            return ApplyResult.FORM_DISABLED;
        }
        if (current.detectBlissGemsMorph && BlissGemsHook.hasForeignNameplate(player)) {
            return ApplyResult.BLISSGEMS_ACTIVE;
        }

        WispInstance existing = wisps.get(player.getUniqueId());
        if (existing != null) {
            if (existing.type() == type) {
                return ApplyResult.ALREADY;
            }
            removeInstance(existing, false);
        }

        WispInstance instance = new WispInstance(player, type);
        wisps.put(player.getUniqueId(), instance);

        if (current.hidePlayer) {
            hideFromOthers(player);
            instance.hidden(true);
        }
        if (current.labelEnabled) {
            instance.label(createLabel(instance, player, current));
        }
        return ApplyResult.OK;
    }

    /**
     * Removes a player's form.
     *
     * @param playerId owner id
     * @param restore  true to show the player again
     * @return true if a form existed
     */
    public boolean removeByPlayer(UUID playerId, boolean restore) {
        WispInstance instance = wisps.get(playerId);
        if (instance == null) {
            return false;
        }
        removeInstance(instance, restore);
        return true;
    }

    public void speak(Player player, String message) {
        WispConfig current = config;
        if (!current.speech.enabled) {
            return;
        }
        WispInstance instance = wisps.get(player.getUniqueId());
        if (instance == null || !player.isOnline()) {
            return;
        }
        String text = sanitise(message, current.speech.maxLength);
        if (text.isEmpty()) {
            return;
        }
        instance.requestSpeech(text, current.speech, tick);
    }

    public void handleJoin(Player joining) {
        if (!config.hidePlayer) {
            return;
        }
        for (WispInstance instance : wisps.values()) {
            if (!instance.hidden()) {
                continue;
            }
            Player owner = Bukkit.getPlayer(instance.playerId());
            if (owner != null && !owner.equals(joining)) {
                joining.hidePlayer(plugin, owner);
            }
        }
    }

    public void handleRespawn(Player player) {
        WispInstance instance = wisps.get(player.getUniqueId());
        if (instance == null) {
            return;
        }
        if (config.hidePlayer) {
            hideFromOthers(player);
            instance.hidden(true);
        } else if (instance.hidden()) {
            showToAll(player);
            instance.hidden(false);
        }
    }

    public void handleWorldChange(Player player) {
        handleRespawn(player);
    }

    public void reload(WispConfig next) {
        this.config = next;
        sweepLabels();
        for (WispInstance instance : wisps.values()) {
            instance.label(null);
        }

        if (!next.enabled) {
            for (WispInstance instance : new ArrayList<>(wisps.values())) {
                removeInstance(instance, true);
            }
            return;
        }

        for (WispInstance instance : new ArrayList<>(wisps.values())) {
            Player owner = Bukkit.getPlayer(instance.playerId());
            if (owner == null || !owner.isOnline()) {
                removeInstance(instance, false);
                continue;
            }
            if (!isFormEnabled(next, instance.type())) {
                removeInstance(instance, true);
                continue;
            }
            reconcileVisibility(instance, owner, next);
            if (next.labelEnabled) {
                instance.label(createLabel(instance, owner, next));
            }
        }
    }

    private void runTick() {
        WispConfig current = config;
        if (!current.enabled) {
            return;
        }
        tick++;

        List<WispInstance> snapshot = new ArrayList<>(wisps.values());
        int total = snapshot.size();
        int globalRemaining = current.globalMaxParticlesPerTick;

        for (int index = 0; index < total; index++) {
            WispInstance instance = snapshot.get(index);
            Player owner = Bukkit.getPlayer(instance.playerId());
            if (owner == null || !owner.isOnline() || owner.isDead()) {
                removeInstance(instance, true);
                continue;
            }

            try {
                instance.sample(owner);
                instance.updatePhase(current);

                Location anchor = owner.getLocation().add(0.0, current.anchorHeight, 0.0);
                instance.refreshViewers(owner, current, tick);
                instance.updateFace(owner, anchor, current, tick);
                updateLabel(instance, owner, current, tick);

                int share = globalRemaining / Math.max(1, total - index);
                int budget = Math.min(current.maxParticlesPerTick, Math.max(0, share));
                if (budget > 0 && !instance.viewers().isEmpty()) {
                    ParticleSink sink = new ParticleSink(
                            owner.getWorld(),
                            instance.viewers(),
                            budget
                    );
                    RenderContext context = new RenderContext(
                            owner,
                            anchor,
                            instance.face(),
                            instance.age() / 20.0,
                            instance.age(),
                            instance.phase(),
                            instance.stateAge(),
                            instance.speed(),
                            instance.dirX(),
                            instance.dirZ(),
                            instance.stillTicks(),
                            instance.bob(),
                            current,
                            sink
                    );
                    instance.animator().render(context);
                    globalRemaining -= sink.used();
                }

                tickSpeech(instance, owner, current);
                instance.advance();
            } catch (RuntimeException exception) {
                plugin.getLogger().log(
                        Level.WARNING,
                        "Removing wisp for " + owner.getName() + " after a render error",
                        exception
                );
                removeInstance(instance, true);
            }
        }
    }

    private void updateLabel(WispInstance instance, Player owner, WispConfig current, long now) {
        if (!current.labelEnabled) {
            removeLabel(instance);
            return;
        }
        TextDisplay label = instance.label();
        if (label == null || !label.isValid()) {
            removeLabel(instance);
            instance.label(createLabel(instance, owner, current));
            return;
        }
        if (now % 2 == 0) {
            label.teleport(owner.getLocation().add(0.0, current.labelHeight, 0.0));
        }
    }

    private TextDisplay createLabel(WispInstance instance, Player owner, WispConfig current) {
        Location location = owner.getLocation().add(0.0, current.labelHeight, 0.0);
        TextDisplay display = owner.getWorld().spawn(location, TextDisplay.class, entity -> {
            Color color = instance.type().labelColor();
            TextColor textColor = TextUtil.textColor(color);
            Component text = switch (current.labelText) {
                case PLAYER -> Component.text(owner.getName(), textColor);
                case BOTH -> Component.text(owner.getName() + " ", textColor)
                        .append(Component.text(instance.type().title(), textColor));
                case FORM -> Component.text(instance.type().title(), textColor);
            };
            entity.text(text.decorate(TextDecoration.BOLD));
            entity.setBillboard(Display.Billboard.CENTER);
            entity.setAlignment(TextDisplay.TextAlignment.CENTER);
            entity.setSeeThrough(true);
            entity.setShadowed(true);
            entity.setDefaultBackground(false);
            entity.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            entity.setLineWidth(200);
            entity.setViewRange(1.0f);
            entity.setTeleportDuration(2);
            entity.setPersistent(false);
            entity.setInvulnerable(true);
            entity.setSilent(true);
            entity.setGravity(false);
            entity.addScoreboardTag(LABEL_TAG);
        });
        return display != null && display.isValid() ? display : null;
    }

    private void removeLabel(WispInstance instance) {
        TextDisplay label = instance.label();
        if (label != null) {
            label.remove();
            instance.label(null);
        }
    }

    private void tickSpeech(WispInstance instance, Player owner, WispConfig current) {
        if (!current.speech.enabled) {
            if (instance.speech() != null) {
                clearSpeech(instance, owner);
            }
            return;
        }

        instance.startPendingSpeech(current.speech, tick);
        SpeechState state = instance.speech();
        if (state == null) {
            return;
        }
        if (state.isFinished(tick)) {
            clearSpeech(instance, owner);
            return;
        }

        SpeechState.Frame frame = state.frame(tick);
        boolean changed = !frame.key().equals(instance.sentSpeechKey());
        boolean refresh = tick % 10 == 0;
        if (!changed && !refresh) {
            return;
        }
        instance.sentSpeechKey(frame.key());
        for (Player viewer : speechViewers(owner, current.speech)) {
            viewer.sendActionBar(frame.component());
        }
    }

    private void clearSpeech(WispInstance instance, Player owner) {
        boolean hadSpeech = instance.speech() != null;
        instance.clearSpeech();
        if (!hadSpeech || owner == null || !owner.isOnline()) {
            return;
        }
        for (Player viewer : speechViewers(owner, config.speech)) {
            viewer.sendActionBar(Component.empty());
        }
    }

    private List<Player> speechViewers(Player owner, WispConfig.Speech speech) {
        List<Player> recipients = new ArrayList<>();
        double radius = speech.radius;
        double radiusSquared = radius * radius;
        Location origin = owner.getLocation();
        for (Player candidate : owner.getWorld().getPlayers()) {
            if (!candidate.isOnline()) {
                continue;
            }
            if (!speech.includeOwner && candidate.equals(owner)) {
                continue;
            }
            if (radius > 0.0 && candidate.getLocation().distanceSquared(origin) > radiusSquared) {
                continue;
            }
            recipients.add(candidate);
        }
        return recipients;
    }

    private void removeInstance(WispInstance instance, boolean restoreVisibility) {
        if (!wisps.remove(instance.playerId(), instance)) {
            return;
        }
        Player owner = Bukkit.getPlayer(instance.playerId());
        clearSpeech(instance, owner);
        removeLabel(instance);
        if (restoreVisibility && instance.hidden() && owner != null && owner.isOnline()) {
            showToAll(owner);
        }
    }

    private void hideFromOthers(Player owner) {
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (!viewer.equals(owner)) {
                viewer.hidePlayer(plugin, owner);
            }
        }
    }

    private void showToAll(Player owner) {
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (!viewer.equals(owner)) {
                viewer.showPlayer(plugin, owner);
            }
        }
    }

    private void reconcileVisibility(WispInstance instance, Player owner, WispConfig next) {
        if (next.hidePlayer) {
            hideFromOthers(owner);
            instance.hidden(true);
        } else if (instance.hidden()) {
            showToAll(owner);
            instance.hidden(false);
        }
    }

    private static boolean isFormEnabled(WispConfig config, WispType type) {
        return type == WispType.BALANCE ? config.balance.enabled : config.manifestation.enabled;
    }

    private static String sanitise(String raw, int maxLength) {
        String text = raw == null ? "" : raw.replace('\n', ' ').replace('\r', ' ').trim();
        if (text.codePointCount(0, text.length()) <= maxLength) {
            return text;
        }
        int end = text.offsetByCodePoints(0, maxLength - 1);
        return text.substring(0, end) + "\u2026";
    }

    private void sweepLabels() {
        for (World world : Bukkit.getWorlds()) {
            for (TextDisplay display : world.getEntitiesByClass(TextDisplay.class)) {
                if (display.getScoreboardTags().contains(LABEL_TAG)) {
                    display.remove();
                }
            }
        }
    }

    public enum ApplyResult {
        OK,
        ALREADY,
        DISABLED,
        FORM_DISABLED,
        BLISSGEMS_ACTIVE
    }
}
