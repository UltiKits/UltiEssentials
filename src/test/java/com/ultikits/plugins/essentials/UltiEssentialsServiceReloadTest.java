package com.ultikits.plugins.essentials;

import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.service.NamePrefixService;
import com.ultikits.plugins.essentials.service.ScheduledCommandService;
import com.ultikits.plugins.essentials.service.ScoreboardService;
import com.ultikits.plugins.essentials.utils.EssentialsTestHelper;
import com.ultikits.ultitools.abstracts.ReloadReport;
import com.ultikits.ultitools.abstracts.UltiToolsPlugin;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.context.SimpleContainer;
import com.ultikits.ultitools.scheduling.TaskHandle;
import com.ultikits.ultitools.scheduling.TaskState;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import com.ultikits.ultitools.testkit.time.TestTime;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(value = UltiEssentials.class, config = {
        @ConfigOverride(module = UltiEssentials.class, entity = EssentialsConfig.class,
                key = "features.nameprefix.enabled", value = "false"),
        @ConfigOverride(module = UltiEssentials.class, entity = EssentialsConfig.class,
                key = "features.scoreboard.enabled", value = "false"),
        @ConfigOverride(module = UltiEssentials.class, entity = EssentialsConfig.class,
                key = "features.scheduled-commands.enabled", value = "false")
})
@Timeout(30)
class UltiEssentialsServiceReloadTest {
    private static final String PREFIX = "features.nameprefix.";
    private static final String SIDEBAR = "features.scoreboard.";
    private static final String SCHEDULE = "features.scheduled-commands.";

    @Autowired
    private UltiEssentials module;
    @Autowired
    private EssentialsConfig config;
    @Autowired
    private NamePrefixService prefixes;
    @Autowired
    private ScoreboardService scoreboards;
    @Autowired
    private ScheduledCommandService scheduled;

    private ServerMock server;
    private SimpleContainer originalContext;
    private Path settings;
    private String original;
    private TestTime time;
    private Scoreboard main;
    private PlayerMock player;
    private Command probe;
    private final List<String> dispatches = new ArrayList<>();
    private final List<LogRecord> logs = new ArrayList<>();
    private final List<Logger> observedLoggers = new ArrayList<>();
    private final Handler logCapture = new Handler() {
        @Override
        public void publish(LogRecord record) { logs.add(record); }

        @Override
        public void flush() { }

        @Override
        public void close() { }
    };

    @BeforeEach
    void setUp(ServerMock server) throws Exception {
        this.server = server;
        time = new TestTime(server);
        originalContext = (SimpleContainer) module.getBeanRegistry();
        settings = Path.of(module.getResourceFolderPath(), "config", "essentials.yml");
        original = Files.readString(settings);
        var framework = (JavaPlugin) server.getPluginManager().getPlugin("UltiTools");
        framework.getConfig().set("fallback-language", "en");
        if (server.getWorlds().isEmpty()) {
            server.addSimpleWorld("reload_test");
        }
        player = server.addPlayer("Steve");
        main = server.getScoreboardManager().getMainScoreboard();
        dispatches.clear();
        logs.clear();
        probe = new Command("reloadprobe") {
            @Override
            public boolean execute(CommandSender sender, String label, String[] arguments) {
                dispatches.add(String.join(" ", arguments));
                return true;
            }
        };
        assertThat(server.getCommandMap().register("probe", probe)).isTrue();
        for (var logger : List.of(server.getLogger(), framework.getLogger(), Logger.getLogger(UltiToolsPlugin.class.getName()))) {
            if (!observedLoggers.contains(logger)) {
                observedLoggers.add(logger);
                logger.addHandler(logCapture);
            }
        }
    }

    @AfterEach
    void restore() throws Exception {
        observedLoggers.forEach(logger -> logger.removeHandler(logCapture));
        observedLoggers.clear();
        module.setContext(originalContext);
        player.disconnect();
        var commands = server.getCommandMap();
        commands.getKnownCommands().remove("reloadprobe");
        commands.getKnownCommands().remove("probe:reloadprobe");
        Files.writeString(settings, original);
        module.reloadSelf();
    }

    @Test
    void reloadStartsAndStopsThePrefixTaskAndClearsTheTeam() throws Exception {
        assertThat(config.isNamePrefixEnabled()).isFalse();
        assertThat(task(prefixes)).isNull();
        reload(Map.of(PREFIX + "enabled", true, PREFIX + "update-interval", 5, PREFIX + "prefix-format", "[P] "));
        assertThat(config.isNamePrefixEnabled()).isTrue();
        var live = task(prefixes);
        assertThat(live.state()).isEqualTo(TaskState.SCHEDULED);
        time.advanceTicks(19);
        assertThat(main.getEntryTeam(player.getName())).isNull();
        time.advanceTicks(1);
        assertThat(main.getEntryTeam(player.getName()).getEntries()).containsExactly(player.getName());

        reload(Map.of(PREFIX + "enabled", false));
        assertThat(live.state()).isEqualTo(TaskState.CANCELLED);
        assertThat(task(prefixes)).isNull();
        time.advanceTicks(100);
        assertThat(main.getEntryTeam(player.getName())).isNull();
    }

    @Test
    void listChangeCancelsOldScheduleAndRunsReplacementAtItsNewInterval() throws Exception {
        reload(Map.of(SCHEDULE + "enabled", true, SCHEDULE + "commands", List.of("4:reloadprobe old")));
        var old = scheduledTasks().getFirst();
        reload(Map.of(SCHEDULE + "commands", List.of("3:reloadprobe new")));
        assertThat(old.state()).isEqualTo(TaskState.CANCELLED);
        assertThat(scheduledTasks()).hasSize(1).doesNotContain(old);
        time.advanceTicks(59);
        assertThat(dispatches).isEmpty();
        time.advanceTicks(1);
        assertThat(dispatches).containsExactly("new");
        time.advanceTicks(20);
        assertThat(dispatches).containsExactly("new");
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void enablingScoreboardStartsTaskAndRespectsAutoEnable(boolean autoEnable) throws Exception {
        assertThat(task(scoreboards)).isNull();
        assertThat(player.getScoreboard()).isSameAs(main);
        reload(Map.of(SIDEBAR + "enabled", true, SIDEBAR + "auto-enable", autoEnable, SIDEBAR + "update-interval", 2));
        assertThat(task(scoreboards).state()).isEqualTo(TaskState.SCHEDULED);
        assertThat(scoreboards.isEnabled(player)).isEqualTo(autoEnable);
        if (autoEnable) {
            assertThat(sidebar(player)).isNotNull();
        } else {
            assertThat(player.getScoreboard()).isSameAs(main);
        }
    }

    @Test
    void changedSidebarIntervalCancelsOldTaskAndRefreshesAtNewCadence() throws Exception {
        reload(Map.of(SIDEBAR + "enabled", true, SIDEBAR + "auto-enable", true, SIDEBAR + "update-interval", 1,
                SIDEBAR + "lines", List.of("Level %player_level%")));
        var old = task(scoreboards);
        reload(Map.of(SIDEBAR + "update-interval", 3));
        assertThat(old.state()).isEqualTo(TaskState.CANCELLED);
        assertThat(task(scoreboards)).isNotSameAs(old);
        time.advanceTicks(20);
        assertThat(sidebar(player).getScore("Level 0").isScoreSet()).isTrue();
        player.setLevel(2);
        time.advanceTicks(59);
        assertThat(sidebar(player).getScore("Level 2").isScoreSet()).isFalse();
        time.advanceTicks(1);
        assertThat(sidebar(player).getScore("Level 2").isScoreSet()).isTrue();
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void explicitSidebarChoiceSurvivesUnrelatedReload(boolean shown) throws Exception {
        reload(Map.of(SIDEBAR + "enabled", true, SIDEBAR + "auto-enable", !shown));
        assertThat(scoreboards.isEnabled(player)).isEqualTo(!shown);
        assertThat(scoreboards.toggleScoreboard(player)).isEqualTo(shown);
        reload(Map.of(PREFIX + "update-interval", 6));
        assertThat(scoreboards.isEnabled(player)).isEqualTo(shown);
        if (shown) {
            assertThat(sidebar(player)).isNotNull();
        } else {
            assertThat(player.getScoreboard()).isSameAs(main);
        }
    }

    @Test
    void disablingAutoEnableDoesNotRemoveAnExistingSidebar() throws Exception {
        reload(Map.of(SIDEBAR + "enabled", true, SIDEBAR + "auto-enable", true));
        assertThat(sidebar(player)).isNotNull();
        reload(Map.of(SIDEBAR + "auto-enable", false));
        assertThat(scoreboards.isEnabled(player)).isTrue();
        assertThat(sidebar(player)).isNotNull();
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void scoreboardOffByCommandOrReloadReturnsPlayerToTheMainTeam(boolean byReload) throws Exception {
        reload(Map.of(SIDEBAR + "enabled", true, SIDEBAR + "auto-enable", true, PREFIX + "enabled", true));
        var sidebarTask = task(scoreboards);
        var prefixTask = task(prefixes);
        prefixes.updatePlayer(player);
        assertThat(sidebar(player)).isNotNull();
        if (byReload) {
            reload(Map.of(SIDEBAR + "enabled", false));
            assertThat(sidebarTask.state()).isEqualTo(TaskState.CANCELLED);
            assertThat(prefixTask.state()).isEqualTo(TaskState.CANCELLED);
            assertThat(task(scoreboards)).isNull();
            assertThat(task(prefixes)).isNotSameAs(prefixTask);
            time.advanceTicks(20);
        } else {
            player.setOp(true);
            assertThat(player.performCommand("scoreboard off")).isTrue();
        }
        assertThat(scoreboards.isEnabled(player)).isFalse();
        assertThat(player.getScoreboard()).isSameAs(main);
        assertThat(main.getEntryTeam(player.getName()).getEntries()).containsExactly(player.getName());
    }

    @Test
    void disablingScheduledCommandsCancelsEveryTaskWithoutDispatchingAny() throws Exception {
        reload(Map.of(SCHEDULE + "enabled", true, SCHEDULE + "commands", List.of("1:reloadprobe one", "2:reloadprobe two")));
        var old = scheduledTasks();
        assertThat(old).hasSize(2);
        reload(Map.of(SCHEDULE + "enabled", false));
        assertThat(old).allSatisfy(handle -> assertThat(handle.state()).isEqualTo(TaskState.CANCELLED));
        assertThat(scheduledTasks()).isEmpty();
        time.advanceTicks(40);
        assertThat(dispatches).isEmpty();
    }

    @Test
    void threeReloadsLeaveExactlyOneLiveTaskPerServiceAndOneTeamEntry() throws Exception {
        reload(Map.of(PREFIX + "enabled", true, SIDEBAR + "enabled", true, SIDEBAR + "auto-enable", true,
                SCHEDULE + "enabled", true, SCHEDULE + "commands", List.of("1:reloadprobe once")));
        prefixes.updatePlayer(player);
        var team = main.getEntryTeam(player.getName());
        assertThat(team).isNotNull();
        var prior = new ArrayList<TaskHandle>();
        for (int reloadIndex = 0; reloadIndex < 3; reloadIndex++) {
            prior.add(task(prefixes));
            prior.add(task(scoreboards));
            prior.add(scheduledTasks().getFirst());
            assertThat(reload(Map.of()).isPartial()).isFalse();
        }
        assertThat(prior).doesNotHaveDuplicates()
                .allSatisfy(handle -> assertThat(handle.state()).isEqualTo(TaskState.CANCELLED));
        assertThat(scheduledTasks()).hasSize(1);
        for (var current : List.of(task(prefixes), task(scoreboards), scheduledTasks().getFirst())) {
            assertThat(current.state()).isEqualTo(TaskState.SCHEDULED);
            assertThat(prior).doesNotContain(current);
        }
        time.advanceTicks(20);
        assertThat(main.getEntryTeam(player.getName())).isSameAs(team);
        assertThat(team.getEntries()).containsExactly(player.getName());
        assertThat(sidebar(player)).isNotNull();
        assertThat(dispatches).containsExactly("once");
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void throwingServiceIsLoggedAndOtherServicesStillReload(boolean scoreboardThrows) throws Exception {
        var boom = new IllegalStateException("boom");
        var brokenScoreboard = new ScoreboardService() {
            @Override
            public void reload() { throw boom; }
        };
        var brokenSchedule = new ScheduledCommandService() {
            @Override
            public void reload() { throw boom; }
        };
        module.setContext(services(scoreboardThrows ? scheduled : brokenSchedule, scoreboardThrows ? brokenScoreboard : scoreboards));
        var failedService = scoreboardThrows ? "ScoreboardService" : "ScheduledCommandService";

        ReloadReport report = reload(Map.of(PREFIX + "enabled", true, SIDEBAR + "enabled", true,
                SIDEBAR + "auto-enable", true, SCHEDULE + "enabled", true,
                SCHEDULE + "commands", List.of("1:reloadprobe ready")));

        assertThat(report.isPartial()).isTrue();
        assertThat(report.getPartialReasons()).singleElement().asString().contains(failedService, "boom");
        assertThat(logs).anyMatch(record -> record.getMessage().contains(failedService)
                && (record.getThrown() == boom || record.getMessage().contains("boom")));
        assertThat(logs).extracting(LogRecord::getMessage)
                .anyMatch(line -> line.contains("reloaded partially") && line.contains(failedService))
                .noneMatch(line -> line.endsWith("' reloaded."));
        time.advanceTicks(20);
        assertThat(main.getEntryTeam(player.getName())).isNotNull();
        if (scoreboardThrows) {
            assertThat(dispatches).containsExactly("ready");
        } else {
            assertThat(sidebar(player)).isNotNull();
        }
    }

    @Test
    void missingScoreboardIsReportedToConsoleAndDoesNotStopThePrefixTask() throws Exception {
        module.setContext(services(scheduled, null));
        write(Map.of(PREFIX + "enabled", true, SIDEBAR + "enabled", true));
        var console = server.getConsoleSender();
        while (console.nextComponentMessage() != null) { }
        assertThat(server.dispatchCommand(console, "ul reload UltiEssentials")).isTrue();
        assertThat(logs).anySatisfy(record -> {
            assertThat(record.getLevel()).isEqualTo(Level.WARNING);
            assertThat(record.getMessage()).contains("UltiEssentials reloaded partially", "ScoreboardService");
        }).noneMatch(record -> record.getMessage().endsWith("' reloaded."));
        assertThat(console.nextComponentMessage()).isNull();
        assertThat(task(scoreboards)).isNull();
        time.advanceTicks(20);
        assertThat(main.getEntryTeam(player.getName())).isNotNull();
    }

    @Test
    void failedSidebarRebuildDoesNotPreventTheNextPlayerFromBeingRestored() throws Exception {
        reload(Map.of(SIDEBAR + "enabled", true, SIDEBAR + "auto-enable", false));
        var throwFromWorld = new boolean[]{false};
        var first = new PlayerMock(server, "FailingViewer") {
            @Override
            public WorldMock getWorld() {
                if (throwFromWorld[0]) {
                    throw new IllegalStateException("world unavailable");
                }
                return super.getWorld();
            }
        };
        server.addPlayer(first);
        scoreboards.enableScoreboard(first);
        scoreboards.enableScoreboard(player);
        throwFromWorld[0] = true;
        var failureLog = org.mockito.Mockito.mock(org.slf4j.Logger.class);
        Object originalLog = EssentialsTestHelper.getField(scoreboards, "failureLog");
        EssentialsTestHelper.setField(scoreboards, "failureLog", failureLog);
        try {
            assertThat(reload(Map.of(SIDEBAR + "title", "%player_world%")).isPartial()).isFalse();
            org.mockito.Mockito.verify(failureLog).error(org.mockito.ArgumentMatchers.contains("FailingViewer"),
                    org.mockito.ArgumentMatchers.isA(IllegalStateException.class));
            assertThat(scoreboards.isEnabled(first)).isTrue();
            assertThat(scoreboards.isEnabled(player)).isTrue();
            assertThat(sidebar(player)).isNotNull();
        } finally {
            EssentialsTestHelper.setField(scoreboards, "failureLog", originalLog);
            throwFromWorld[0] = false;
            first.disconnect();
        }
    }

    private SimpleContainer services(ScheduledCommandService schedule, ScoreboardService sidebar) {
        var context = new SimpleContainer();
        context.registerType(EssentialsConfig.class, config);
        context.registerType(ScheduledCommandService.class, schedule);
        if (sidebar != null) {
            context.registerType(ScoreboardService.class, sidebar);
        }
        context.registerType(NamePrefixService.class, prefixes);
        return context;
    }

    private ReloadReport reload(Map<String, Object> updates) throws Exception {
        write(updates);
        return module.reloadWithReport();
    }

    private void write(Map<String, Object> updates) throws Exception {
        var yaml = YamlConfiguration.loadConfiguration(settings.toFile());
        updates.forEach(yaml::set);
        yaml.save(settings.toFile());
        logs.clear();
    }

    private static Objective sidebar(PlayerMock target) {
        return Objects.requireNonNull(target.getScoreboard().getObjective(DisplaySlot.SIDEBAR));
    }

    private static TaskHandle task(Object service) throws Exception {
        return (TaskHandle) EssentialsTestHelper.getField(service, "updateTask");
    }

    private List<TaskHandle> scheduledTasks() throws Exception {
        List<?> handles = (List<?>) EssentialsTestHelper.getField(scheduled, "tasks");
        return handles.stream().map(TaskHandle.class::cast).toList();
    }
}
