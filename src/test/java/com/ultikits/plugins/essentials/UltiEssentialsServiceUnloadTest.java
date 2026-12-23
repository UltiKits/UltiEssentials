package com.ultikits.plugins.essentials;

import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.service.NamePrefixService;
import com.ultikits.plugins.essentials.service.ScheduledCommandService;
import com.ultikits.plugins.essentials.service.ScoreboardService;
import com.ultikits.plugins.essentials.service.TeleportService;
import com.ultikits.plugins.essentials.service.TpaService;
import com.ultikits.plugins.essentials.utils.EssentialsTestHelper;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.context.SimpleContainer;
import com.ultikits.ultitools.scheduling.TaskHandle;
import com.ultikits.ultitools.scheduling.TaskState;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import com.ultikits.ultitools.testkit.time.TestTime;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Scoreboard;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@UltiToolsTest(value = UltiEssentials.class, config = {
        @ConfigOverride(module = UltiEssentials.class, entity = EssentialsConfig.class,
                key = "features.nameprefix.enabled", value = "true"),
        @ConfigOverride(module = UltiEssentials.class, entity = EssentialsConfig.class,
                key = "features.nameprefix.prefix-format", value = "'[Probe] '"),
        @ConfigOverride(module = UltiEssentials.class, entity = EssentialsConfig.class,
                key = "features.scoreboard.enabled", value = "true"),
        @ConfigOverride(module = UltiEssentials.class, entity = EssentialsConfig.class,
                key = "features.scoreboard.auto-enable", value = "false"),
        @ConfigOverride(module = UltiEssentials.class, entity = EssentialsConfig.class,
                key = "features.scheduled-commands.enabled", value = "true"),
        @ConfigOverride(module = UltiEssentials.class, entity = EssentialsConfig.class,
                key = "features.scheduled-commands.commands", value = "['1:unloadprobe']"),
        @ConfigOverride(module = UltiEssentials.class, entity = EssentialsConfig.class,
                key = "features.tpa.timeout", value = "5")
})
@Timeout(30)
class UltiEssentialsServiceUnloadTest {
    @Autowired
    private UltiEssentials module;
    @Autowired
    private ScheduledCommandService scheduled;
    @Autowired
    private ScoreboardService scoreboards;
    @Autowired
    private NamePrefixService prefixes;
    @Autowired
    private TeleportService teleports;
    @Autowired
    private TpaService requests;

    private ServerMock server;
    private SimpleContainer originalContext;
    private PlayerMock player;
    private PlayerMock target;
    private Scoreboard mainScoreboard;
    private Location origin;
    private Location destination;
    private Command probe;
    private final List<String> dispatches = new ArrayList<>();

    @BeforeEach
    void startWork(ServerMock server) {
        this.server = server;
        originalContext = (SimpleContainer) module.getBeanRegistry();
        if (server.getWorlds().isEmpty()) {
            server.addSimpleWorld("unload_test");
        }
        player = server.addPlayer("Steve");
        target = server.addPlayer("Target");
        mainScoreboard = server.getScoreboardManager().getMainScoreboard();
        origin = player.getLocation();
        destination = origin.clone().add(10, 0, 10);
        scoreboards.enableScoreboard(player);
        prefixes.updatePlayer(player);
        teleports.teleport(player, destination, 5, false);
        assertThat(requests.sendTpaRequest(player, target)).isEqualTo(TpaService.TpaResult.SENT);
        dispatches.clear();
        probe = new Command("unloadprobe") {
            @Override
            public boolean execute(CommandSender sender, String label, String[] arguments) {
                dispatches.add(label);
                return true;
            }
        };
        assertThat(server.getCommandMap().register("probe", probe)).isTrue();

        assertThat(scoreboards.isEnabled(player)).isTrue();
        assertThat(player.getScoreboard()).isNotSameAs(mainScoreboard);
        assertThat(player.getScoreboard().getObjective(DisplaySlot.SIDEBAR)).isNotNull();
        assertThat(mainScoreboard.getEntryTeam(player.getName())).isNotNull();
        assertThat(teleports.isTeleporting(player.getUniqueId())).isTrue();
        assertThat(requests.getRequest(target.getUniqueId())).isNotNull();
    }

    @AfterEach
    void restore() {
        module.setContext(originalContext);
        module.onUnregister();
        player.disconnect();
        target.disconnect();
        var commands = server.getCommandMap();
        commands.getKnownCommands().remove("unloadprobe");
        commands.getKnownCommands().remove("probe:unloadprobe");
        module.reloadSelf();
    }

    @Test
    void unloadCancelsAllRepeatingTasksAndDoesNotRestartThem() throws Exception {
        var handles = List.of(scheduledTask(), updateTask(scoreboards), updateTask(prefixes), warmup());
        assertThat(handles).allSatisfy(handle -> {
            assertThat(handle.isRepeating()).isTrue();
            assertThat(handle.state()).isEqualTo(TaskState.SCHEDULED);
        });
        var time = new TestTime(server);
        time.advanceTicks(19);
        assertThat(dispatches).isEmpty();
        time.advanceTicks(1);
        assertThat(dispatches).containsExactly("unloadprobe");

        module.onUnregister();

        assertThat(handles).allSatisfy(handle -> assertThat(handle.state()).isEqualTo(TaskState.CANCELLED));
        assertThat(reflected(scheduled, "tasks", List.class)).isEmpty();
        assertThat(updateTask(scoreboards)).isNull();
        assertThat(updateTask(prefixes)).isNull();
        time.advanceTicks(200);
        assertThat(dispatches).containsExactly("unloadprobe");
        assertThat(player.getLocation()).isEqualTo(origin).isNotEqualTo(destination);
        assertThat(player.getScoreboard()).isSameAs(mainScoreboard);
        assertThat(scoreboards.isEnabled(player)).isFalse();
        assertThat(mainScoreboard.getEntryTeam(player.getName())).isNull();
    }

    @Test
    void unloadClearsWarmupLocationsAndCancelsPendingTeleportRequestExpiry() throws Exception {
        TaskHandle expiration = (TaskHandle) reflected(requests, "timeoutTasks", Map.class).get(target.getUniqueId());
        assertThat(expiration.state()).isEqualTo(TaskState.SCHEDULED);
        assertThat(reflected(teleports, "teleportStartLocations", Map.class)).containsKey(player.getUniqueId());

        module.onUnregister();

        assertThat(teleports.isTeleporting(player.getUniqueId())).isFalse();
        assertThat(reflected(teleports, "pendingTeleports", Map.class)).isEmpty();
        assertThat(reflected(teleports, "teleportStartLocations", Map.class)).isEmpty();
        assertThat(requests.getRequest(target.getUniqueId())).isNull();
        assertThat(expiration.state()).isEqualTo(TaskState.CANCELLED);
    }

    @Test
    void throwingServicesDoNotStopTheRestAndPreserveTheFirstFailure() throws Exception {
        var scheduleHandle = scheduledTask();
        var warmupHandle = warmup();
        var scoreboardFailure = new IllegalStateException("scoreboard boom");
        var prefixFailure = new IllegalStateException("name prefix boom");
        var brokenScoreboard = new ScoreboardService() {
            @Override
            public void shutdown() { throw scoreboardFailure; }
        };
        var brokenPrefix = new NamePrefixService() {
            @Override
            public void shutdown() { throw prefixFailure; }
        };
        var context = new SimpleContainer();
        context.registerType(ScheduledCommandService.class, scheduled);
        context.registerType(ScoreboardService.class, brokenScoreboard);
        context.registerType(NamePrefixService.class, brokenPrefix);
        context.registerType(TeleportService.class, teleports);
        context.registerType(TpaService.class, requests);
        module.setContext(context);

        assertThatThrownBy(module::onUnregister).isSameAs(scoreboardFailure)
                .satisfies(thrown -> assertThat(thrown.getSuppressed()).containsExactly(prefixFailure));
        assertThat(scheduleHandle.state()).isEqualTo(TaskState.CANCELLED);
        assertThat(warmupHandle.state()).isEqualTo(TaskState.CANCELLED);
        assertThat(requests.getRequest(target.getUniqueId())).isNull();
    }

    @Test
    void missingServiceIsReportedAndTheOtherTasksStillStop() throws Exception {
        var reachable = List.of(scheduledTask(), updateTask(scoreboards), updateTask(prefixes));
        var unreachable = warmup();
        var context = new SimpleContainer();
        context.registerType(ScheduledCommandService.class, scheduled);
        context.registerType(ScoreboardService.class, scoreboards);
        context.registerType(NamePrefixService.class, prefixes);
        context.registerType(TpaService.class, requests);
        module.setContext(context);

        assertThatThrownBy(module::onUnregister).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("TeleportService").hasMessageContaining("still running");
        assertThat(reachable).allSatisfy(handle -> assertThat(handle.state()).isEqualTo(TaskState.CANCELLED));
        assertThat(unreachable.state()).isEqualTo(TaskState.SCHEDULED);
        assertThat(requests.getRequest(target.getUniqueId())).isNull();
    }

    @Test
    void everyMissingServiceIsReportedInOrder() {
        module.setContext(new SimpleContainer());

        assertThatThrownBy(module::onUnregister).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ScheduledCommandService")
                .satisfies(thrown -> assertThat(thrown.getSuppressed()).satisfiesExactly(
                        failure -> assertThat(failure).hasMessageContaining("ScoreboardService"),
                        failure -> assertThat(failure).hasMessageContaining("NamePrefixService"),
                        failure -> assertThat(failure).hasMessageContaining("TeleportService"),
                        failure -> assertThat(failure).hasMessageContaining("TpaService")));
    }

    @Test
    void moduleWithoutAContainerUnloadsQuietly() {
        assertThatCode(new UltiEssentials()::onUnregister).doesNotThrowAnyException();
    }

    private TaskHandle scheduledTask() throws Exception {
        List<?> tasks = reflected(scheduled, "tasks", List.class);
        assertThat(tasks).hasSize(1);
        return (TaskHandle) tasks.getFirst();
    }

    private TaskHandle warmup() throws Exception {
        return (TaskHandle) reflected(teleports, "pendingTeleports", Map.class).get(player.getUniqueId());
    }

    private static TaskHandle updateTask(Object service) throws Exception {
        return reflected(service, "updateTask", TaskHandle.class);
    }

    private static <Value> Value reflected(Object owner, String name, Class<Value> type) throws Exception {
        return type.cast(EssentialsTestHelper.getField(owner, name));
    }
}
