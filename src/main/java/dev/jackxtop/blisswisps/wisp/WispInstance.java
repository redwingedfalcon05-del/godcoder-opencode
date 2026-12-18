package dev.jackxtop.blisswisps.wisp;

import dev.jackxtop.blisswisps.config.WispConfig;
import dev.jackxtop.blisswisps.speech.SpeechState;
import dev.jackxtop.blisswisps.util.MathUtil;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Mutable state for one player's wisp form.
 *
 * <p>All mutation happens on the main server thread. The map that holds these
 * instances is concurrent only so the async chat listener can do a safe
 * read-only "does this player have a wisp" check.</p>
 *
 * @author JackXtop
 */
public final class WispInstance {

    private static final int SPEED_SAMPLES = 10;
    private static final double TELEPORT_DISTANCE = 3.0;

    private final UUID playerId;
    private final WispType type;
    private final WispAnimator animator;

    private final double[] sampleX = new double[SPEED_SAMPLES];
    private final double[] sampleZ = new double[SPEED_SAMPLES];
    private int sampleHead;
    private int sampleCount;
    private double lastX;
    private double lastZ;

    private int age;
    private WispPhase phase = WispPhase.ENTER;
    private int stateAge;

    private double speed;
    private double dirX;
    private double dirZ;
    private int stillTicks;
    private int fastTicks;
    private int slowTicks;

    private double face;
    private double faceTarget;
    private long faceTick = Long.MIN_VALUE;

    private List<Player> viewers = List.of();
    private long viewerTick = Long.MIN_VALUE;

    private TextDisplay label;
    private boolean hidden;

    private SpeechState speech;
    private String sentSpeechKey;
    private String pendingSpeech;
    private long pendingSpeechAt;

    public WispInstance(Player player, WispType type) {
        this.playerId = player.getUniqueId();
        this.type = type;
        this.animator = type.createAnimator();
        Location location = player.getLocation();
        this.lastX = location.getX();
        this.lastZ = location.getZ();
        this.face = Math.toRadians(location.getYaw());
        this.faceTarget = face;
        pushSample(lastX, lastZ);
    }

    public UUID playerId() {
        return playerId;
    }

    public WispType type() {
        return type;
    }

    public WispAnimator animator() {
        return animator;
    }

    public int age() {
        return age;
    }

    public WispPhase phase() {
        return phase;
    }

    public int stateAge() {
        return stateAge;
    }

    public double speed() {
        return speed;
    }

    public double dirX() {
        return dirX;
    }

    public double dirZ() {
        return dirZ;
    }

    public int stillTicks() {
        return stillTicks;
    }

    public double face() {
        return face;
    }

    public List<Player> viewers() {
        return viewers;
    }

    public TextDisplay label() {
        return label;
    }

    public void label(TextDisplay label) {
        this.label = label;
    }

    public boolean hidden() {
        return hidden;
    }

    public void hidden(boolean hidden) {
        this.hidden = hidden;
    }

    public SpeechState speech() {
        return speech;
    }

    public String sentSpeechKey() {
        return sentSpeechKey;
    }

    public void sentSpeechKey(String sentSpeechKey) {
        this.sentSpeechKey = sentSpeechKey;
    }

    /**
     * Samples the player's horizontal movement and keeps a ten-tick window for
     * the speed estimate. Large jumps are treated as teleports rather than
     * movement so the form does not flip into MOVE for one tick.
     *
     * @param player the owner, guaranteed online
     */
    public void sample(Player player) {
        Location location = player.getLocation();
        double x = location.getX();
        double z = location.getZ();
        double dx = x - lastX;
        double dz = z - lastZ;
        double distance = Math.hypot(dx, dz);

        if (distance > TELEPORT_DISTANCE) {
            sampleHead = 0;
            sampleCount = 0;
            speed = 0.0;
            dirX = 0.0;
            dirZ = 0.0;
        } else if (distance > 1.0E-4) {
            double nextX = dirX * 0.55 + (dx / distance) * 0.45;
            double nextZ = dirZ * 0.55 + (dz / distance) * 0.45;
            double length = Math.hypot(nextX, nextZ);
            if (length > 1.0E-4) {
                dirX = nextX / length;
                dirZ = nextZ / length;
            }
        }

        lastX = x;
        lastZ = z;
        pushSample(x, z);

        if (sampleCount >= 2) {
            int oldest = Math.floorMod(sampleHead - (sampleCount - 1), SPEED_SAMPLES);
            speed = Math.hypot(x - sampleX[oldest], z - sampleZ[oldest]) / (sampleCount - 1);
        } else {
            speed = 0.0;
        }
    }

    private void pushSample(double x, double z) {
        sampleHead = Math.floorMod(sampleHead + 1, SPEED_SAMPLES);
        sampleX[sampleHead] = x;
        sampleZ[sampleHead] = z;
        if (sampleCount < SPEED_SAMPLES) {
            sampleCount++;
        }
    }

    /**
     * Applies the state machine. Manifestation has no move-specific state, so
     * only Balance ever enters {@link WispPhase#MOVE}.
     *
     * @param config current config snapshot
     */
    public void updatePhase(WispConfig config) {
        WispConfig.Balance balance = config.balance;
        int entryTicks = type == WispType.BALANCE
                ? balance.entryTicks
                : config.manifestation.entryTicks;

        fastTicks = speed > balance.moveEnterSpeed ? fastTicks + 1 : 0;
        slowTicks = speed < balance.moveExitSpeed ? slowTicks + 1 : 0;
        stillTicks = speed < balance.stillSpeed ? stillTicks + 1 : 0;

        if (phase == WispPhase.ENTER) {
            if (age >= entryTicks) {
                transition(WispPhase.IDLE);
            }
        } else if (phase == WispPhase.IDLE) {
            if (type == WispType.BALANCE && fastTicks >= 4) {
                transition(WispPhase.MOVE);
            }
        } else if (phase == WispPhase.MOVE && slowTicks >= 6) {
            transition(WispPhase.IDLE);
        }
    }

    private void transition(WispPhase next) {
        phase = next;
        stateAge = 0;
    }

    /**
     * Refreshes the viewer cache at most every ten ticks.
     *
     * @param owner  wisp owner
     * @param config current config snapshot
     * @param tick   current server tick
     */
    public void refreshViewers(Player owner, WispConfig config, long tick) {
        if (viewerTick != Long.MIN_VALUE && tick - viewerTick < 10) {
            return;
        }
        viewerTick = tick;

        Location anchor = owner.getLocation().add(0.0, config.anchorHeight, 0.0);
        double radius = config.viewRadius;
        double radiusSquared = radius * radius;
        List<Player> next = new ArrayList<>();
        for (Player candidate : owner.getWorld().getPlayers()) {
            if (!candidate.isOnline()) {
                continue;
            }
            if (radius <= 0.0
                    || candidate.getLocation().distanceSquared(anchor) <= radiusSquared) {
                next.add(candidate);
            }
        }
        viewers = next;
    }

    /**
     * Recomputes the billboard target every five ticks and approaches it by at
     * most twelve degrees per tick.
     *
     * @param owner  wisp owner
     * @param anchor wisp centre
     * @param config current config snapshot
     * @param tick   current server tick
     */
    public void updateFace(Player owner, Location anchor, WispConfig config, long tick) {
        if (faceTick == Long.MIN_VALUE || tick - faceTick >= 5) {
            faceTarget = resolveFace(owner, anchor, config);
            faceTick = tick;
        }
        face = MathUtil.approachAngle(face, faceTarget, Math.toRadians(12.0));
    }

    private double resolveFace(Player owner, Location anchor, WispConfig config) {
        return switch (config.billboardTarget) {
            case FIXED -> Math.toRadians(config.fixedYaw);
            case OWNER -> Math.toRadians(owner.getLocation().getYaw());
            case NEAREST_VIEWER -> nearestViewerFace(owner, anchor);
        };
    }

    private double nearestViewerFace(Player owner, Location anchor) {
        Player nearest = null;
        double best = Double.MAX_VALUE;
        for (Player candidate : viewers) {
            if (candidate.equals(owner)) {
                continue;
            }
            double distance = candidate.getLocation().distanceSquared(anchor);
            if (distance < best) {
                best = distance;
                nearest = candidate;
            }
        }
        if (nearest == null) {
            nearest = owner;
        }
        Location viewerLocation = nearest.getLocation();
        double dx = viewerLocation.getX() - anchor.getX();
        double dz = viewerLocation.getZ() - anchor.getZ();
        if (dx * dx + dz * dz < 0.01) {
            return Math.toRadians(viewerLocation.getYaw());
        }
        return WispGeometry.targetFace(anchor, viewerLocation);
    }

    /**
     * A three-second breathing offset shared by both forms.
     *
     * @return vertical offset in blocks
     */
    public double bob() {
        return 0.04 * Math.sin(Math.PI * 2.0 * age / 60.0);
    }

    /**
     * Queues speech, replacing any older pending line. If the current line has
     * only just started, the new line waits for the configured minimum interval
     * instead of being dropped.
     *
     * @param text     sanitised message
     * @param settings current speech config
     * @param tick     current server tick
     */
    public void requestSpeech(String text, WispConfig.Speech settings, long tick) {
        if (speech != null && tick - speech.startTick() < settings.minIntervalTicks) {
            pendingSpeech = text;
            pendingSpeechAt = speech.startTick() + settings.minIntervalTicks;
            return;
        }
        startSpeech(text, settings, tick);
    }

    /**
     * Starts a deferred line once the minimum interval has elapsed.
     *
     * @param settings current speech config
     * @param tick     current server tick
     */
    public void startPendingSpeech(WispConfig.Speech settings, long tick) {
        if (pendingSpeech == null || tick < pendingSpeechAt) {
            return;
        }
        String text = pendingSpeech;
        pendingSpeech = null;
        startSpeech(text, settings, tick);
    }

    private void startSpeech(String text, WispConfig.Speech settings, long tick) {
        speech = new SpeechState(text, tick, settings);
        sentSpeechKey = null;
    }

    public void clearSpeech() {
        speech = null;
        sentSpeechKey = null;
        pendingSpeech = null;
    }

    /**
     * Advances the animation clock after a frame has been rendered.
     */
    public void advance() {
        age++;
        stateAge++;
    }
}
