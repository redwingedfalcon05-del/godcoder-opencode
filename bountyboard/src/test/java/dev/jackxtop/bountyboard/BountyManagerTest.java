package dev.jackxtop.bountyboard;

import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class BountyManagerTest {
    private static final Logger LOGGER = Logger.getLogger("BountyManagerTest");

    @TempDir
    Path tempDir;

    private BountyManager manager(int min, int max) {
        return new BountyManager(new File(tempDir.toFile(), "data.yml"), LOGGER, () -> min, () -> max);
    }

    @Test
    void placingBountyDeductsLevelsAndStacks() {
        BountyManager manager = manager(1, 1000);
        AtomicInteger buyerLevel = new AtomicInteger(100);
        Player buyer = player(UUID.randomUUID(), "Buyer", buyerLevel);
        OfflinePlayer target = offlinePlayer(UUID.randomUUID(), "Target");

        BountyManager.PlaceResult first = manager.placeBounty(buyer, target, "Target", 40);
        assertTrue(first.ok());
        assertEquals(40, first.entry().amount());
        assertEquals(60, buyerLevel.get());

        BountyManager.PlaceResult second = manager.placeBounty(buyer, target, "Target", 25);
        assertTrue(second.ok());
        assertEquals(65, second.entry().amount());
        assertEquals(35, buyerLevel.get());
        assertEquals(1, manager.size());
        assertEquals(65, manager.getBounty(target.getUniqueId()).amount());
    }

    @Test
    void placingBountyRejectsInvalidRequests() {
        BountyManager manager = manager(10, 100);
        AtomicInteger buyerLevel = new AtomicInteger(50);
        Player buyer = player(UUID.randomUUID(), "Buyer", buyerLevel);
        OfflinePlayer target = offlinePlayer(UUID.randomUUID(), "Target");

        BountyManager.PlaceResult tooSmall = manager.placeBounty(buyer, target, "Target", 5);
        assertEquals("invalid-amount", tooSmall.errorKey());
        BountyManager.PlaceResult tooLarge = manager.placeBounty(buyer, target, "Target", 101);
        assertEquals("invalid-amount", tooLarge.errorKey());
        BountyManager.PlaceResult self = manager.placeBounty(buyer, offlinePlayer(buyer.getUniqueId(), "Buyer"), "Buyer", 20);
        assertEquals("self-bounty", self.errorKey());
        AtomicInteger poorLevel = new AtomicInteger(15);
        Player poorBuyer = player(UUID.randomUUID(), "Poor", poorLevel);
        BountyManager.PlaceResult poor = manager.placeBounty(poorBuyer, target, "Target", 20);
        assertEquals("not-enough-levels", poor.errorKey());
        assertEquals(15, poorLevel.get());
        assertEquals(50, buyerLevel.get());

        buyerLevel.set(100);
        assertTrue(manager.placeBounty(buyer, target, "Target", 60).ok());
        BountyManager.PlaceResult overCap = manager.placeBounty(buyer, target, "Target", 41);
        assertEquals("max-bounty-exceeded", overCap.errorKey());
        assertEquals(60, manager.getBounty(target.getUniqueId()).amount());
        assertFalse(manager.placeBounty(buyer, target, "Target", 0).ok());
    }

    @Test
    void persistedBountiesReloadAndClaimsPayKiller() {
        BountyManager first = manager(1, 1000);
        AtomicInteger buyerLevel = new AtomicInteger(80);
        Player buyer = player(UUID.randomUUID(), "Buyer", buyerLevel);
        OfflinePlayer victim = offlinePlayer(UUID.randomUUID(), "Victim");
        assertTrue(first.placeBounty(buyer, victim, "Victim", 45).ok());

        BountyManager reloaded = manager(1, 1000);
        reloaded.load();
        assertEquals(1, reloaded.size());
        assertEquals(45, reloaded.getBounty("victim").amount());

        AtomicInteger killerLevel = new AtomicInteger(5);
        Player killer = player(UUID.randomUUID(), "Killer", killerLevel);
        Player victimPlayer = player(victim.getUniqueId(), "Victim", new AtomicInteger(0));
        BountyEntry claimed = reloaded.claimBounty(killer, victimPlayer);
        assertNotNull(claimed);
        assertEquals(45, claimed.amount());
        assertEquals(50, killerLevel.get());
        assertEquals(0, reloaded.size());
        assertNull(reloaded.claimBounty(killer, victimPlayer));

        BountyManager afterClaim = manager(1, 1000);
        afterClaim.load();
        assertEquals(0, afterClaim.size());
    }

    @Test
    void topListSortsAndRemovePersists() {
        BountyManager manager = manager(1, 1000);
        Player buyer = player(UUID.randomUUID(), "Buyer", new AtomicInteger(1000));
        OfflinePlayer alex = offlinePlayer(UUID.randomUUID(), "Alex");
        OfflinePlayer steve = offlinePlayer(UUID.randomUUID(), "Steve");
        OfflinePlayer zoe = offlinePlayer(UUID.randomUUID(), "Zoe");
        assertTrue(manager.placeBounty(buyer, alex, "Alex", 25).ok());
        assertTrue(manager.placeBounty(buyer, steve, "Steve", 75).ok());
        assertTrue(manager.placeBounty(buyer, zoe, "Zoe", 50).ok());

        List<BountyEntry> top = manager.topBounties();
        assertEquals(List.of("Steve", "Zoe", "Alex"), top.stream().map(BountyEntry::targetName).toList());
        assertEquals(150L, manager.totalAmount());

        BountyEntry removed = manager.removeBounty(zoe.getUniqueId());
        assertNotNull(removed);
        assertEquals(50, removed.amount());
        assertEquals(2, manager.size());
        assertEquals(List.of("Steve", "Alex"), manager.knownNames().stream()
                .sorted((left, right) -> manager.getBounty(right).amount() - manager.getBounty(left).amount())
                .toList());

        BountyManager reloaded = manager(1, 1000);
        reloaded.load();
        assertEquals(2, reloaded.size());
        assertNull(reloaded.getBounty("Zoe"));
        assertFalse(reloaded.topBounties().isEmpty());
    }

    @Test
    void loadedDataSkipsMalformedEntries() throws Exception {
        java.nio.file.Files.writeString(new File(tempDir.toFile(), "data.yml").toPath(), """
                bounties:
                  not-a-uuid:
                    name: Bad
                    amount: 10
                  11111111-1111-1111-1111-111111111111:
                    name: Good
                    amount: 30
                  22222222-2222-2222-2222-222222222222:
                    name: Zero
                    amount: 0
                """);
        BountyManager manager = manager(1, 1000);
        manager.load();
        assertEquals(1, manager.size());
        assertEquals("Good", manager.getBounty("good").targetName());
    }

    private static Player player(UUID id, String name, AtomicInteger level) {
        return (Player) Proxy.newProxyInstance(
                BountyManagerTest.class.getClassLoader(),
                new Class<?>[]{Player.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getUniqueId" -> id;
                    case "getName" -> name;
                    case "getLevel" -> level.get();
                    case "setLevel" -> {
                        level.set((Integer) args[0]);
                        yield null;
                    }
                    case "giveExpLevels" -> {
                        level.addAndGet((Integer) args[0]);
                        yield null;
                    }
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "toString" -> "FakePlayer[" + name + "]";
                    default -> defaultValue(method.getReturnType());
                });
    }

    private static OfflinePlayer offlinePlayer(UUID id, String name) {
        return (OfflinePlayer) Proxy.newProxyInstance(
                BountyManagerTest.class.getClassLoader(),
                new Class<?>[]{OfflinePlayer.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getUniqueId" -> id;
                    case "getName" -> name;
                    case "hasPlayedBefore" -> true;
                    case "isOnline" -> false;
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "toString" -> "FakeOfflinePlayer[" + name + "]";
                    default -> defaultValue(method.getReturnType());
                });
    }

    private static Object defaultValue(Class<?> type) {
        if (type == boolean.class) return false;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == double.class) return 0.0d;
        if (type == float.class) return 0.0f;
        if (type == short.class) return (short) 0;
        if (type == byte.class) return (byte) 0;
        if (type == char.class) return '\0';
        return null;
    }
}
