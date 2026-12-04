package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.entity.ChestLockData;
import com.ultikits.plugins.essentials.service.ChestLockService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(value = UltiEssentials.class, config = @ConfigOverride(module = UltiEssentials.class,
        entity = EssentialsConfig.class, key = "features.chestlock.enabled", value = "true"))
class LockCommandsTest {
    @Autowired private UltiEssentials module;
    @Autowired private EssentialsConfig config;
    @Autowired private ChestLockService locks;
    @Autowired private LockCommand lockCommand;
    @Autowired private UnlockCommand unlockCommand;
    @Autowired private Messages messages;

    private TargetingPlayer owner;
    private TargetingPlayer stranger;
    private Block chest;

    @BeforeEach
    void join(ServerMock server) {
        owner = join(server, "LockOwner");
        stranger = join(server, "Stranger");
        chest = owner.getWorld().getBlockAt(10, 75, 30);
        chest.setType(Material.CHEST);
        owner.target = chest;
        stranger.target = chest;
    }

    @AfterEach
    void cleanUp() {
        config.setChestLockEnabled(true);
        if (locks.getLock(chest.getLocation()) != null) {
            assertThat(locks.unlockBlock(chest, owner)).isEqualTo(ChestLockService.UnlockResult.SUCCESS);
        }
        owner.disconnect();
        stranger.disconnect();
    }

    @Test
    void ownerCanLockAndUnlockAndInfoReadsTheStoredRecord() {
        run(owner, "lock");
        expect(owner, "essentials.lock.locked");
        var row = locks.getLock(chest.getLocation());
        assertThat(row.getOwnerUuid()).isEqualTo(owner.getUniqueId().toString());
        assertThat(module.getDataOperator(ChestLockData.class).getById(row.getId())).isEqualTo(row);
        run(owner, "lock");
        expect(owner, "essentials.lock.already_yours");

        run(stranger, "unlock info");
        expect(stranger, "essentials.unlock.info_header");
        expect(stranger, "essentials.unlock.info_owner", Arg.string("owner", owner.getName()));
        expect(stranger, "essentials.unlock.info_location", Arg.string("world", chest.getWorld().getName()),
                Arg.number("x", 10), Arg.number("y", 75), Arg.number("z", 30));

        run(owner, "unlock");
        expect(owner, "essentials.unlock.unlocked");
        assertThat(module.getDataOperator(ChestLockData.class).getById(row.getId())).isNull();
        assertThat(locks.getLock(chest.getLocation())).isNull();
        run(owner, "unlock");
        expect(owner, "essentials.unlock.not_locked");
        run(owner, "unlock info");
        expect(owner, "essentials.unlock.info_not_locked");
    }

    @Test
    void aStrangerCannotClaimOrUnlockAnOwnedChest() {
        assertThat(locks.lockBlock(chest, owner)).isEqualTo(ChestLockService.LockResult.SUCCESS);
        var row = locks.getLock(chest.getLocation());

        run(stranger, "lock");
        expect(stranger, "essentials.lock.locked_by_other");
        run(stranger, "unlock");
        expect(stranger, "essentials.unlock.not_owner");

        assertThat(locks.getLock(chest.getLocation())).isSameAs(row);
        assertThat(module.getDataOperator(ChestLockData.class).getById(row.getId())).isEqualTo(row);
    }

    @ParameterizedTest
    @ValueSource(strings = {"lock", "unlock", "unlock info"})
    void anEmptyRayCannotChangeAnyLock(String command) {
        owner.target = null;

        run(owner, command);

        expect(owner, "essentials.lock.look_at_container");
        assertThat(module.getDataOperator(ChestLockData.class).getAll()).isEmpty();
    }

    @Test
    void nonContainersAndADisabledFeatureCannotBeLocked() {
        Block stone = chest.getRelative(1, 0, 0);
        stone.setType(Material.STONE);
        owner.target = stone;
        run(owner, "lock");
        expect(owner, "essentials.lock.not_lockable");

        owner.target = chest;
        config.setChestLockEnabled(false);
        run(owner, "lock");
        expect(owner, "essentials.lock.disabled");
        assertThat(module.getDataOperator(ChestLockData.class).getAll()).isEmpty();
    }

    @Test
    void bothHelpViewsExplainTheirCommands() {
        lockCommand.handleHelp(owner);
        unlockCommand.handleHelp(owner);

        for (String suffix : List.of("lock.usage", "lock", "unlock.usage", "unlock", "unlock.info")) {
            expect(owner, "essentials.help." + suffix);
        }
        assertThat(owner.nextComponentMessage()).isNull();
    }

    private static TargetingPlayer join(ServerMock server, String name) {
        var player = new TargetingPlayer(server, name);
        server.addPlayer(player);
        player.setLocale(Locale.ENGLISH);
        player.addAttachment(server.getPluginManager().getPlugin("UltiTools"), "ultiessentials.lock", true);
        while (player.nextComponentMessage() != null) {
        }
        return player;
    }

    private void run(PlayerMock player, String command) {
        assertThat(player.performCommand(command)).isTrue();
    }

    private void expect(PlayerMock player, String key, Arg... args) {
        new MessageAssertions(messages).assertMessage(player, messages.key(key), args);
    }

    private static final class TargetingPlayer extends PlayerMock {
        private Block target;

        private TargetingPlayer(ServerMock server, String name) {
            super(server, name);
        }

        @Override
        public Block getTargetBlockExact(int maxDistance) {
            assertThat(maxDistance).isEqualTo(5);
            return target;
        }
    }
}
