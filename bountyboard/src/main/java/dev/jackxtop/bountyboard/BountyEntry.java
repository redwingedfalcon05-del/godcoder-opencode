package dev.jackxtop.bountyboard;

import java.util.UUID;

/**
 * Immutable snapshot of an active bounty on a single player.
 */
public record BountyEntry(UUID targetId, String targetName, int amount) {
}
