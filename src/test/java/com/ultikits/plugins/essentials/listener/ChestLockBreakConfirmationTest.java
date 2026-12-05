package com.ultikits.plugins.essentials.listener;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.entity.ChestLockData;
import com.ultikits.plugins.essentials.service.ChestLockService;
import com.ultikits.ultitools.abstracts.UltiToolsPlugin;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import com.ultikits.ultitools.testkit.time.TestTime;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.block.DoubleChest;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.Inventory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

@UltiToolsTest(value = UltiEssentials.class, config = {
        @ConfigOverride(module = UltiEssentials.class, entity = EssentialsConfig.class,
                key = "features.chestlock.enabled", value = "true")
})
class ChestLockBreakConfirmationTest {
    @Autowired
    private ChestLockService locks;

    @Autowired
    private UltiToolsPlugin module;

    @Test
    void lateCancellationKeepsTheOriginalLockInStorageAndCache(ServerMock server) {
        PlayerMock owner = server.addPlayer();
        Block block = placeChest(owner, 0);
        ChestLockData original = lock(block, owner);
        Listener veto = new Listener() {
            @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
            public void cancel(BlockBreakEvent event) {
                event.setCancelled(true);
            }
        };
        server.getPluginManager().registerEvents(veto, server.getPluginManager().getPlugin("UltiTools"));
        try {
            assertThat(owner.breakBlock(block)).isFalse();
            new TestTime(server).advanceTicks(1);

            assertThat(block.getType()).isEqualTo(Material.CHEST);
            assertRetained(block, original);
        } finally {
            HandlerList.unregisterAll(veto);
        }
    }

    @Test
    void anUncancelledEventWithoutAWorldChangeDoesNotDeleteTheLock(ServerMock server) {
        PlayerMock owner = server.addPlayer();
        Block block = placeChest(owner, 5);
        ChestLockData original = lock(block, owner);

        BlockBreakEvent event = new BlockBreakEvent(block, owner);
        server.getPluginManager().callEvent(event);
        assertThat(event.isCancelled()).isFalse();
        new TestTime(server).advanceTicks(1);

        assertThat(block.getType()).isEqualTo(Material.CHEST);
        assertRetained(block, original);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void confirmedBreakRemovesOnlyItsOwnRecord(boolean doubleChest, ServerMock server) {
        PlayerMock owner = server.addPlayer();
        Block block = placeChest(owner, doubleChest ? 15 : 10);
        Block other = doubleChest ? placeChest(owner, 16) : null;
        if (doubleChest) {
            block = linkChestHalves(block, other);
        }
        ChestLockData original = lock(block, owner);
        ChestLockData neighbour = doubleChest ? locks.getLock(other.getLocation()) : null;
        if (doubleChest) {
            assertThat(neighbour).isNotNull();
            assertThat(locks.locksProtecting(block)).containsExactlyInAnyOrder(original, neighbour);
            assertRetained(other, neighbour);
        }

        assertThat(owner.breakBlock(block)).isTrue();
        assertThat(block.getType()).isEqualTo(Material.AIR);
        assertRetained(block, original);
        new TestTime(server).advanceTicks(1);

        assertThat(module.getDataOperator(ChestLockData.class).getById(original.getId())).isNull();
        assertThat(locks.getLock(block.getLocation())).isNull();
        if (doubleChest) {
            assertThat(other.getType()).isEqualTo(Material.CHEST);
            assertRetained(other, neighbour);
        }
    }

    private static Block placeChest(PlayerMock owner, int x) {
        Block block = owner.getWorld().getBlockAt(x, 70, 0);
        block.setType(Material.CHEST);
        return block;
    }

    private ChestLockData lock(Block block, PlayerMock owner) {
        assertThat(locks.lockBlock(block, owner)).isEqualTo(ChestLockService.LockResult.SUCCESS);
        ChestLockData original = locks.getLock(block.getLocation());
        assertThat(original).isNotNull();
        assertRetained(block, original);
        return original;
    }

    private void assertRetained(Block block, ChestLockData original) {
        assertThat(module.getDataOperator(ChestLockData.class).getById(original.getId()))
                .as("the original SQLite record at %s", block.getLocation())
                .usingRecursiveComparison().isEqualTo(original);
        assertThat(locks.getLock(block.getLocation())).isSameAs(original);
    }

    private static Block linkChestHalves(Block block, Block other) {
        Block paired = spy(block);
        Chest left = mock(Chest.class);
        Chest right = mock(Chest.class);
        Inventory inventory = mock(Inventory.class);
        DoubleChest holder = mock(DoubleChest.class);
        when(left.getLocation()).thenReturn(block.getLocation());
        when(right.getLocation()).thenReturn(other.getLocation());
        when(left.getInventory()).thenReturn(inventory);
        when(inventory.getHolder()).thenReturn(holder);
        when(holder.getLeftSide()).thenReturn(left);
        when(holder.getRightSide()).thenReturn(right);
        doReturn(left).when(paired).getState();
        return paired;
    }
}
