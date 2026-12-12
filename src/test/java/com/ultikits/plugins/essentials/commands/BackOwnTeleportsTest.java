package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.utils.CancelTeleports;
import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.config.SpawnConfig;
import com.ultikits.plugins.essentials.service.OwnTeleports;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.text.Messages;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(value = UltiEssentials.class, config = {
        @ConfigOverride(module = UltiEssentials.class, entity = SpawnConfig.class,
                key = "spawn.location.world", value = "back_world"),
        @ConfigOverride(module = UltiEssentials.class, entity = SpawnConfig.class,
                key = "spawn.location.x", value = "0.5"),
        @ConfigOverride(module = UltiEssentials.class, entity = SpawnConfig.class,
                key = "spawn.location.y", value = "70"),
        @ConfigOverride(module = UltiEssentials.class, entity = SpawnConfig.class,
                key = "spawn.location.z", value = "0.5")
})
class BackOwnTeleportsTest {
    @Autowired
    private Messages messages;

    @Autowired
    private EssentialsConfig config;

    @Autowired
    private BackCommand command;

    private PlayerMock player;
    private World world;
    private Location spawnPoint;

    @BeforeEach
    void setUp(ServerMock server) {
        world = server.getWorld("back_world");
        if (world == null) {
            world = server.addSimpleWorld("back_world");
        }
        spawnPoint = new Location(world, 0.5, 70, 0.5);
        player = server.addPlayer("Wanderer");
        player.setLocale(Locale.ENGLISH);
        var framework = server.getPluginManager().getPlugin("UltiTools");
        player.addAttachment(framework, "ultiessentials.back", true);
        player.addAttachment(framework, "ultiessentials.spawn.teleport", true);
        assertThat(player.teleport(new Location(world, 100.5, 64, 200.5))).isTrue();
        drain();
    }

    @AfterEach
    void disconnectPlayer() {
        player.disconnect();
    }

    @Test
    void spawnThenBackReturnsToTheOrigin() {
        Location origin = player.getLocation();

        run("spawn");
        assertThat(player.getLocation()).isEqualTo(spawnPoint);
        drain();
        run("back");

        assertThat(player.getLocation()).isEqualTo(origin);
        assertReply("essentials.back.success");
    }

    @Test
    void backTwiceReturnsToTheSpawnPoint() {
        Location origin = player.getLocation();
        run("spawn");

        run("back");
        assertThat(player.getLocation()).isEqualTo(origin);
        run("back");

        assertThat(player.getLocation()).isEqualTo(spawnPoint);
    }

    @ParameterizedTest
    @EnumSource(value = PlayerTeleportEvent.TeleportCause.class, names = {"PLUGIN", "COMMAND", "ENDER_PEARL"})
    void foreignTeleportDoesNotSetABackLocation(PlayerTeleportEvent.TeleportCause cause) {
        var destination = new Location(world, 900.5, 64, 900.5);
        assertThat(player.teleport(destination, cause)).isTrue();

        run("back");

        assertReply("essentials.back.no_location");
        assertThat(player.getLocation()).isEqualTo(destination);
    }

    @Test
    void disconnectClearsTheRecordedDestinationAndForeignTeleportDoesNotRestoreIt(ServerMock server) {
        run("spawn");
        assertThat(player.getLocation()).isEqualTo(spawnPoint);
        assertThat(player.disconnect()).isTrue();
        assertThat(player.reconnect()).isTrue();
        player.addAttachment(server.getPluginManager().getPlugin("UltiTools"), "ultiessentials.back", true);
        assertThat(player.hasPermission("ultiessentials.back")).isTrue();
        var destination = new Location(world, 5.5, 64, 5.5);
        assertThat(player.teleport(destination, PlayerTeleportEvent.TeleportCause.PLUGIN)).isTrue();
        drain();

        run("back");

        assertReply("essentials.back.no_location");
        assertThat(player.getLocation()).isEqualTo(destination);
    }

    @Test
    void disabledBackDoesNotRecordAnOwnTeleport() {
        config.setBackEnabled(false);
        try {
            run("spawn");
            assertThat(player.getLocation()).isEqualTo(spawnPoint);
            drain();

            run("back");

            assertReply("essentials.error.feature_disabled");
            assertThat(player.getLocation()).isEqualTo(spawnPoint);
        } finally {
            config.setBackEnabled(true);
        }

        run("back");

        assertReply("essentials.back.no_location");
        assertThat(player.getLocation()).isEqualTo(spawnPoint);
    }

    @Test
    void cancelledOwnTeleportDoesNotOverwriteARecordedOrigin(ServerMock server) {
        Location origin = player.getLocation();
        run("spawn");
        assertThat(player.getLocation()).isEqualTo(spawnPoint);
        var marked = new AtomicBoolean();
        Listener cancellation = new Listener() {
            @EventHandler(priority = EventPriority.HIGHEST)
            public void cancel(PlayerTeleportEvent event) {
                if (event.getPlayer() == player) {
                    marked.set(OwnTeleports.isInProgress(player));
                    event.setCancelled(true);
                }
            }
        };
        server.getPluginManager().registerEvents(cancellation, server.getPluginManager().getPlugin("UltiTools"));
        try {
            assertThat(OwnTeleports.teleport(player, new Location(world, 20.5, 80, 20.5))).isFalse();
        } finally {
            HandlerList.unregisterAll(cancellation);
        }
        assertThat(marked).isTrue();
        assertThat(player.getLocation()).isEqualTo(spawnPoint);

        run("back");

        assertThat(player.getLocation()).isEqualTo(origin);
    }

    @Test
    void explicitlyRemovingTheRecordPreventsASecondTeleport() {
        run("spawn");
        assertThat(player.getLocation()).isEqualTo(spawnPoint);
        drain();

        BackCommand.removePlayer(player.getUniqueId());
        run("back");

        assertReply("essentials.back.no_location");
        assertThat(player.getLocation()).isEqualTo(spawnPoint);
    }

    @Test
    void helpRendersUsageForThePlayer() {
        command.handleHelp(player);

        assertReply("essentials.help.back");
    }

    private void run(String line) {
        assertThat(player.performCommand(line)).isTrue();
    }

    private void assertReply(String key) {
        new MessageAssertions(messages).assertMessage(player, messages.key(key));
    }

    private void drain() {
        while (player.nextComponentMessage() != null) {
        }
    }

    @Test
    void rejectedBackReportsFailure() {
        run("spawn");
        drain();
        try (var ignored = new CancelTeleports()) {
            run("back");
        }
        assertReply("essentials.teleport.failed");
    }
}
