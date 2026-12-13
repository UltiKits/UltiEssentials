package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.utils.CancelTeleports;
import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.config.LobbyConfig;
import com.ultikits.plugins.essentials.config.SpawnConfig;
import com.ultikits.plugins.essentials.utils.EssentialsTestHelper;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.config.ConfigWriteRefusedException;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import org.bukkit.Location;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.spy;

@UltiToolsTest(value = UltiEssentials.class, config = @ConfigOverride(module = UltiEssentials.class,
        entity = EssentialsConfig.class, key = "features.spawn.enabled", value = "true"))
class SpawnLobbyCommandsTest {
    @Autowired
    private UltiEssentials module;
    @Autowired
    private EssentialsConfig config;
    @Autowired
    private SpawnConfig spawn;
    @Autowired
    private LobbyConfig lobby;
    @Autowired
    private Messages messages;
    private PlayerMock player;
    private Location destination;
    private Location previousSpawn;
    private Location previousLobby;

    @BeforeEach
    void setUp(ServerMock server) {
        player = server.addPlayer();
        player.setOp(true);
        player.setLocale(Locale.SIMPLIFIED_CHINESE);
        destination = new Location(player.getWorld(), 12, 78, -30, 90, 10);
        previousSpawn = spawn.getSpawnLocation();
        previousLobby = lobby.getLobbyLocation();
        config.setSpawnEnabled(true);
        config.setLobbyEnabled(true);
        while (player.nextComponentMessage() != null) { }
    }

    @AfterEach
    void tearDown() {
        player.disconnect();
        spawn.setSpawnLocation(previousSpawn);
        lobby.setLobbyLocation(previousLobby);
        module.reloadSelf();
    }

    @ParameterizedTest
    @CsvSource({"spawn, spawn", "lobby, lobby", "hub, lobby"})
    void teleportsToTheConfiguredLocation(String label, String section) {
        spawn.setSpawnLocation(destination);
        lobby.setLobbyLocation(destination);

        assertThat(player.performCommand(label)).isTrue();

        assertReply("essentials." + section + ".success");
        assertThat(player.getLocation()).isEqualTo(destination);
    }

    @ParameterizedTest
    @ValueSource(strings = {"spawn", "lobby"})
    void rejectsAnUnloadedWorldWithoutMovingThePlayer(String label) {
        spawn.setWorld("unloaded_world");
        lobby.setWorld("unloaded_world");
        var before = player.getLocation();

        assertThat(player.performCommand(label)).isTrue();

        assertReply("essentials." + label + ".world_not_found");
        assertThat(player.getLocation()).isEqualTo(before);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void disabledFeatureDoesNotTeleportOrWriteToDisk(boolean useSpawn) throws IOException {
        var name = useSpawn ? "spawn" : "lobby";
        config.setSpawnEnabled(!useSpawn);
        config.setLobbyEnabled(useSpawn);
        var before = player.getLocation();
        var path = java.nio.file.Path.of(module.getResourceFolderPath(), "config", name + ".yml");
        var bytes = java.nio.file.Files.readAllBytes(path);

        assertThat(player.performCommand(name)).isTrue();
        assertReply("essentials.error.feature_disabled");
        assertThat(player.performCommand("set" + name)).isTrue();
        assertReply("essentials.error.feature_disabled");

        assertThat(player.getLocation()).isEqualTo(before);
        assertThat(java.nio.file.Files.readAllBytes(path)).isEqualTo(bytes);
        assertThat(spawn.getSpawnLocation()).isEqualTo(previousSpawn);
        assertThat(lobby.getLobbyLocation()).isEqualTo(previousLobby);
    }

    @ParameterizedTest
    @CsvSource({"spawn, false", "spawn, true", "lobby, false", "lobby, true"})
    void failedWriteRestoresThePreviousLocationAndLogsTheReason(String section, boolean refused) throws Exception {
        var reason = refused ? "the file cannot be read or parsed" : "write error";
        IOException failure = refused ? new ConfigWriteRefusedException("config/" + section + ".yml", reason)
                : new IOException(reason);
        var records = new ArrayList<LogRecord>();
        var capture = new Handler() {
            @Override public void publish(LogRecord record) { records.add(record); }
            @Override public void flush() { }
            @Override public void close() { }
        };
        var logger = ((org.bukkit.plugin.java.JavaPlugin) player.getServer().getPluginManager().getPlugin("UltiTools")).getLogger();
        var before = destination.clone().add(4, 3, 2);
        logger.addHandler(capture);
        try {
            if (section.equals("spawn")) {
                var copy = spy(spawn);
                copy.setSpawnLocation(before);
                doThrow(failure).when(copy).saveOperatorChange(any(String[].class));
                var command = new SetSpawnCommand(config, copy);
                wire(command);
                command.setSpawn(player);
                assertThat(copy.getSpawnLocation()).isEqualTo(before);
            } else {
                var copy = spy(lobby);
                copy.setLobbyLocation(before);
                doThrow(failure).when(copy).saveOperatorChange(any(String[].class));
                var command = new SetLobbyCommand(config, copy);
                wire(command);
                command.setLobby(player);
                assertThat(copy.getLobbyLocation()).isEqualTo(before);
            }
            if (refused) {
                assertReply("essentials." + section + ".not_saved", Arg.string("reason", reason));
            } else {
                assertReply("essentials." + section + ".save_failed");
            }
            assertThat(records).filteredOn(record -> record.getLevel() == Level.WARNING
                    && record.getMessage().contains("/set" + section) && record.getMessage().contains(reason)).hasSize(1);
        } finally {
            logger.removeHandler(capture);
        }
    }

    @Test
    void helpShowsTheUsageForAllFourCommands() throws Exception {
        List<BaseEssentialsCommand> commands = List.of(new SpawnCommand(config, spawn), new SetSpawnCommand(config, spawn),
                new LobbyCommand(config, lobby), new SetLobbyCommand(config, lobby));
        List<String> labels = List.of("spawn", "setspawn", "lobby", "setlobby");
        for (int index = 0; index < commands.size(); index++) {
            var command = commands.get(index);
            wire(command);
            command.handleHelp(player);
            assertReply("essentials.help." + labels.get(index));
        }
    }

    private void wire(BaseEssentialsCommand command) throws Exception {
        EssentialsTestHelper.setField(command, "plugin", module);
        EssentialsTestHelper.setField(command, "messages", messages);
    }

    private void assertReply(String key, Arg... args) {
        new MessageAssertions(messages).assertMessage(player, messages.key(key), args);
        assertThat(player.nextComponentMessage()).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"spawn", "lobby"})
    void rejectedTeleportReportsFailure(String label) {
        spawn.setSpawnLocation(destination);
        lobby.setLobbyLocation(destination);
        try (var ignored = new CancelTeleports()) {
            assertThat(player.performCommand(label)).isTrue();
        }
        assertReply("essentials.teleport.failed");
    }
}
