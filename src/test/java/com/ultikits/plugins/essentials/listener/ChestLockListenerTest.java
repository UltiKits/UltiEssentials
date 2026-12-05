package com.ultikits.plugins.essentials.listener;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.entity.ChestLockData;
import com.ultikits.plugins.essentials.service.ChestLockService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.testkit.time.TestTime;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import org.bukkit.ExplosionResult;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Container;
import org.bukkit.event.Event;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(value = UltiEssentials.class, config = @ConfigOverride(module = UltiEssentials.class,
        entity = EssentialsConfig.class, key = "features.chestlock.enabled", value = "true"))
class ChestLockListenerTest {
    @Autowired private UltiEssentials module;
    @Autowired private EssentialsConfig config;
    @Autowired private ChestLockService locks;
    @Autowired private Messages messages;

    private ServerMock server;
    private PlayerMock owner;
    private PlayerMock stranger;
    private Block locked;
    private Block unlocked;
    private Block piston;
    private ChestLockData originalLock;
    private int nextPosition;

    @BeforeEach
    void setUp(ServerMock server) {
        this.server = server;
        config.setChestLockEnabled(true);
        owner = server.addPlayer();
        stranger = server.addPlayer();
        stranger.setLocale(Locale.SIMPLIFIED_CHINESE);
        while (stranger.nextComponentMessage() != null) {
        }
        locked = place(Material.CHEST);
        unlocked = place(Material.CHEST);
        piston = place(Material.STICKY_PISTON);
        assertThat(locks.lockBlock(locked, owner)).isEqualTo(ChestLockService.LockResult.SUCCESS);
        originalLock = locks.getLock(locked.getLocation());
        assertThat(originalLock).isNotNull();
    }

    @AfterEach
    void cleanUp() {
        config.setChestLockEnabled(true);
        if (locks.getLock(locked.getLocation()) != null) {
            assertThat(locks.unlockBlock(locked, owner)).isEqualTo(ChestLockService.UnlockResult.SUCCESS);
        }
        owner.disconnect();
        stranger.disconnect();
    }

    @ParameterizedTest
    @CsvSource({"LEFT_CLICK_BLOCK, essentials.lock.refusal_break", "RIGHT_CLICK_BLOCK, essentials.lock.refusal_open"})
    void refusesStrangersWithTheWordingForTheirAction(Action action, String key) {
        var event = interact(stranger, action, locked);

        assertThat(event.useInteractedBlock()).isEqualTo(Event.Result.DENY);
        new MessageAssertions(messages).assertMessage(stranger, messages.key(key), Arg.string("owner", owner.getName()));
    }

    @Test
    void ownerMayOpenTheirChest() {
        assertThat(interact(owner, Action.RIGHT_CLICK_BLOCK, locked).useInteractedBlock())
                .isNotEqualTo(Event.Result.DENY);
    }

    @Test
    void doesNotRefuseEmptyAirUnlockedChestOrNonContainerBlock() {
        var air = new PlayerInteractEvent(stranger, Action.RIGHT_CLICK_AIR, null, null, BlockFace.UP,
                EquipmentSlot.HAND);
        var initial = air.useInteractedBlock();
        server.getPluginManager().callEvent(air);
        assertThat(air.useInteractedBlock()).isEqualTo(initial);
        assertThat(interact(stranger, Action.RIGHT_CLICK_BLOCK, unlocked).useInteractedBlock())
                .isNotEqualTo(Event.Result.DENY);
        assertThat(interact(stranger, Action.RIGHT_CLICK_BLOCK, piston).useInteractedBlock())
                .isNotEqualTo(Event.Result.DENY);
        assertThat(stranger.nextComponentMessage()).isNull();
    }

    @Test
    void blocksStrangersButDoesNotPoliceAnUnlockedChest() {
        assertThat(stranger.breakBlock(locked)).isFalse();
        assertThat(locked.getType()).isEqualTo(Material.CHEST);
        assertThat(locks.getLock(locked.getLocation())).isSameAs(originalLock);
        new MessageAssertions(messages).assertMessage(stranger, messages.key("essentials.lock.refusal_break"),
                Arg.string("owner", owner.getName()));
        assertThat(stranger.breakBlock(unlocked)).isTrue();
        assertThat(unlocked.getType()).isEqualTo(Material.AIR);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void ownerAndAdministratorCanBreakAndRemoveThePersistedLock(boolean administrator) {
        PlayerMock breaker = administrator ? stranger : owner;
        if (administrator) {
            breaker.addAttachment(server.getPluginManager().getPlugin("UltiTools"), "ultiessentials.lock.admin", true);
        }

        assertThat(breaker.breakBlock(locked)).isTrue();
        assertThat(locked.getType()).isEqualTo(Material.AIR);
        new TestTime(server).advanceTicks(1);

        assertThat(locks.getLock(locked.getLocation())).isNull();
        assertThat(module.getDataOperator(ChestLockData.class).getById(originalLock.getId())).isNull();
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void bothExplosionTypesSpareOnlyLockedBlocksWhenEnabled(boolean enabled) {
        config.setChestLockEnabled(enabled);
        var entityTargets = new ArrayList<>(List.of(locked, unlocked));
        var blockTargets = new ArrayList<>(entityTargets);
        server.getPluginManager().callEvent(new EntityExplodeEvent(stranger, piston.getLocation(), entityTargets,
                1, ExplosionResult.DESTROY));
        server.getPluginManager().callEvent(new BlockExplodeEvent(piston, piston.getState(), blockTargets,
                1, ExplosionResult.DESTROY));

        var expected = enabled ? List.of(unlocked) : List.of(locked, unlocked);
        assertThat(entityTargets).containsExactlyElementsOf(expected);
        assertThat(blockTargets).containsExactlyElementsOf(expected);
    }

    @ParameterizedTest
    @CsvSource({"true, true, true", "true, false, false", "false, true, false"})
    void pistonsCannotPushOrPullLockedChestsWhenEnabled(boolean enabled, boolean useLocked, boolean refused) {
        config.setChestLockEnabled(enabled);
        var targets = List.of(useLocked ? locked : unlocked);
        var extend = new BlockPistonExtendEvent(piston, targets, BlockFace.EAST);
        var retract = new BlockPistonRetractEvent(piston, targets, BlockFace.EAST);
        server.getPluginManager().callEvent(extend);
        server.getPluginManager().callEvent(retract);

        assertThat(extend.isCancelled()).isEqualTo(refused);
        assertThat(retract.isCancelled()).isEqualTo(refused);
    }

    @ParameterizedTest
    @CsvSource({"true, true, true", "true, false, false", "false, true, false"})
    void hopperTransferIsRefusedOnlyWhenDrainingAnEnabledLock(boolean enabled, boolean useLocked, boolean refused) {
        config.setChestLockEnabled(enabled);
        var protectedInventory = ((Container) locked.getState()).getInventory();
        var ordinaryInventory = ((Container) unlocked.getState()).getInventory();
        var move = new InventoryMoveItemEvent(useLocked ? protectedInventory : ordinaryInventory,
                new ItemStack(Material.DIAMOND), useLocked ? ordinaryInventory : protectedInventory, false);
        server.getPluginManager().callEvent(move);

        assertThat(move.isCancelled()).isEqualTo(refused);
    }

    @Test
    void disabledFeatureDoesNotPoliceOpeningOrBreaking() {
        config.setChestLockEnabled(false);

        assertThat(interact(stranger, Action.RIGHT_CLICK_BLOCK, locked).useInteractedBlock())
                .isNotEqualTo(Event.Result.DENY);
        assertThat(stranger.breakBlock(locked)).isTrue();
        new TestTime(server).advanceTicks(1);
        assertThat(locked.getType()).isEqualTo(Material.AIR);
        assertThat(locks.getLock(locked.getLocation())).isSameAs(originalLock);
        assertThat(stranger.nextComponentMessage()).isNull();
        locked.setType(Material.CHEST);
    }

    private PlayerInteractEvent interact(PlayerMock actor, Action action, Block target) {
        var event = new PlayerInteractEvent(actor, action, null, target, BlockFace.UP, EquipmentSlot.HAND);
        server.getPluginManager().callEvent(event);
        return event;
    }

    private Block place(Material type) {
        Block block = owner.getWorld().getBlockAt(++nextPosition, 70, 0);
        block.setType(type);
        return block;
    }
}
