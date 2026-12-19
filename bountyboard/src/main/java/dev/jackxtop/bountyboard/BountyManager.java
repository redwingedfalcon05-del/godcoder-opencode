package dev.jackxtop.bountyboard;

import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.IntSupplier;
import java.util.logging.Logger;

/**
 * Owns all bounty state and YAML persistence.
 */
public final class BountyManager {
    private final IntSupplier minimumBounty;
    private final IntSupplier maximumBounty;
    private final Logger logger;
    private final Map<UUID, BountyEntry> bounties = new LinkedHashMap<>();
    private final File dataFile;

    public BountyManager(BountyBoardPlugin plugin) {
        this(new File(plugin.getDataFolder(), "data.yml"), plugin.getLogger(), plugin::minimumBounty, plugin::maximumBounty);
    }

    public BountyManager(File dataFile, Logger logger, IntSupplier minimumBounty, IntSupplier maximumBounty) {
        this.dataFile = Objects.requireNonNull(dataFile, "dataFile");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.minimumBounty = Objects.requireNonNull(minimumBounty, "minimumBounty");
        this.maximumBounty = Objects.requireNonNull(maximumBounty, "maximumBounty");
    }

    public void load() {
        bounties.clear();
        if (!dataFile.exists()) {
            return;
        }
        YamlConfiguration data = YamlConfiguration.loadConfiguration(dataFile);
        ConfigurationSection root = data.getConfigurationSection("bounties");
        if (root == null) {
            return;
        }
        for (String rawId : root.getKeys(false)) {
            UUID targetId;
            try {
                targetId = UUID.fromString(rawId);
            } catch (IllegalArgumentException ex) {
                logger.warning("Skipping invalid bounty UUID in data.yml: " + rawId);
                continue;
            }
            ConfigurationSection section = root.getConfigurationSection(rawId);
            if (section == null) {
                continue;
            }
            String name = section.getString("name", "Unknown");
            int amount = section.getInt("amount", 0);
            if (name == null || name.isBlank() || amount <= 0) {
                logger.warning("Skipping invalid bounty entry for " + rawId);
                continue;
            }
            bounties.put(targetId, new BountyEntry(targetId, name, amount));
        }
        logger.info("Loaded " + bounties.size() + " active bounties.");
    }

    public void save() {
        YamlConfiguration data = new YamlConfiguration();
        for (BountyEntry entry : bounties.values()) {
            String path = "bounties." + entry.targetId();
            data.set(path + ".name", entry.targetName());
            data.set(path + ".amount", entry.amount());
        }
        try {
            File parent = dataFile.getParentFile();
            if (parent != null && !parent.exists() && !parent.mkdirs()) {
                logger.warning("Could not create plugin data folder.");
            }
            data.save(dataFile);
        } catch (IOException ex) {
            logger.severe("Could not save data.yml: " + ex.getMessage());
        }
    }

    public BountyEntry getBounty(UUID targetId) {
        return bounties.get(targetId);
    }

    public BountyEntry getBounty(String targetName) {
        for (BountyEntry entry : bounties.values()) {
            if (entry.targetName().equalsIgnoreCase(targetName)) {
                return entry;
            }
        }
        return null;
    }

    public int size() {
        return bounties.size();
    }

    public long totalAmount() {
        long total = 0L;
        for (BountyEntry entry : bounties.values()) {
            total += entry.amount();
        }
        return total;
    }

    /**
     * Adds a bounty after validating the buyer's XP levels and the configured caps.
     */
    public PlaceResult placeBounty(Player buyer, OfflinePlayer target, String targetName, int amount) {
        int min = minimumBounty.getAsInt();
        int max = maximumBounty.getAsInt();
        if (amount < min || amount > max) {
            return PlaceResult.error("invalid-amount");
        }
        if (target.getUniqueId().equals(buyer.getUniqueId())) {
            return PlaceResult.error("self-bounty");
        }
        BountyEntry existing = bounties.get(target.getUniqueId());
        int current = existing == null ? 0 : existing.amount();
        long combined = (long) current + amount;
        if (combined > max) {
            return PlaceResult.error("max-bounty-exceeded", Map.of("max", Integer.toString(max)));
        }
        if (buyer.getLevel() < amount) {
            return PlaceResult.error("not-enough-levels", Map.of("amount", Integer.toString(amount)));
        }
        buyer.setLevel(buyer.getLevel() - amount);
        String displayName = targetName == null || targetName.isBlank() ? "Unknown" : targetName;
        BountyEntry updated = new BountyEntry(target.getUniqueId(), displayName, (int) combined);
        bounties.put(target.getUniqueId(), updated);
        save();
        return PlaceResult.success(updated);
    }

    /**
     * Removes and returns the victim's bounty for the killer to claim.
     */
    public BountyEntry claimBounty(Player killer, Player victim) {
        BountyEntry entry = bounties.remove(victim.getUniqueId());
        if (entry == null) {
            return null;
        }
        killer.giveExpLevels(entry.amount());
        save();
        return entry;
    }

    public BountyEntry removeBounty(UUID targetId) {
        BountyEntry removed = bounties.remove(targetId);
        if (removed != null) {
            save();
        }
        return removed;
    }

    public List<BountyEntry> topBounties() {
        List<BountyEntry> list = new ArrayList<>(bounties.values());
        list.sort(Comparator.comparingInt(BountyEntry::amount).reversed()
                .thenComparing(BountyEntry::targetName, String.CASE_INSENSITIVE_ORDER));
        return list;
    }

    public List<String> knownNames() {
        List<String> names = new ArrayList<>();
        for (BountyEntry entry : bounties.values()) {
            if (Objects.nonNull(entry.targetName()) && !names.contains(entry.targetName())) {
                names.add(entry.targetName());
            }
        }
        names.sort(String.CASE_INSENSITIVE_ORDER);
        return names;
    }

    public record PlaceResult(BountyEntry entry, String errorKey, Map<String, String> placeholders) {
        public static PlaceResult success(BountyEntry entry) {
            return new PlaceResult(entry, null, Map.of());
        }

        public static PlaceResult error(String errorKey) {
            return new PlaceResult(null, errorKey, Map.of());
        }

        public static PlaceResult error(String errorKey, Map<String, String> placeholders) {
            return new PlaceResult(null, errorKey, placeholders == null ? Map.of() : Map.copyOf(placeholders));
        }

        public boolean ok() {
            return entry != null && errorKey == null;
        }
    }
}
