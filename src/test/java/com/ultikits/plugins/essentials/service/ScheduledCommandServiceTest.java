package com.ultikits.plugins.essentials.service;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.ultitools.UltiTools;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import com.ultikits.ultitools.testkit.time.TestTime;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(value = UltiEssentials.class, config = @ConfigOverride(module = UltiEssentials.class,
        entity = EssentialsConfig.class, key = "features.scheduled-commands.enabled", value = "false"))
class ScheduledCommandServiceTest {
    @Autowired
    private ScheduledCommandService service;

    @Autowired
    private EssentialsConfig config;

    private final List<String> commands = new ArrayList<>();
    private Command probe;
    private TestTime time;
    private List<String> defaultCommands;

    @BeforeEach
    void registerConsoleProbe(ServerMock server) {
        defaultCommands = config.getScheduledCommands();
        time = new TestTime(server);
        probe = new Command("scheduleprobe") {
            @Override
            public boolean execute(CommandSender sender, String label, String[] arguments) {
                assertThat(sender).isSameAs(server.getConsoleSender());
                commands.add(String.join(" ", arguments));
                return true;
            }
        };
        assertThat(server.getCommandMap().register("probe", probe)).isTrue();
    }

    @AfterEach
    void cleanUp(ServerMock server) {
        service.shutdown();
        config.setScheduledCommandsEnabled(false);
        config.setScheduledCommands(defaultCommands);
        var commandMap = server.getCommandMap();
        for (String label : List.of("scheduleprobe", "probe:scheduleprobe")) {
            if (commandMap.getCommand(label) == probe) {
                commandMap.getKnownCommands().remove(label);
            }
        }
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {"300:say Hello World! | 300", "60:say Hello: World: Test | 60"})
    void parsesPositiveIntervalsWithoutSplittingCommandColons(String entry, int seconds) {
        assertThat(ScheduledCommandService.parseEntry(entry)).containsExactly(seconds);
    }

    @ParameterizedTest
    @ValueSource(strings = {"invalid", "-5:say Hello", "0:say Hello", "abc:say Hello", ":say Hello"})
    void refusesMissingOrInvalidIntervals(String entry) {
        assertThat(ScheduledCommandService.parseEntry(entry)).isNull();
    }

    @Test
    void disabledSchedulingDispatchesNothingEvenAfterReload() {
        config.setScheduledCommands(List.of("1:scheduleprobe never"));
        service.startTasks();
        time.advanceTicks(20);
        service.reload();
        time.advanceTicks(40);

        assertThat(commands).isEmpty();
    }

    @Test
    void runsOnlyValidEntriesAtTheirOwnIntervalsAndReportsMalformedEntries(ServerMock server) {
        var framework = (UltiTools) server.getPluginManager().getPlugin("UltiTools");
        framework.getConfig().set("fallback-language", "en");
        var log = (Logger) LogManager.getLogger(ScheduledCommandService.class);
        Level previousLevel = log.getLevel();
        List<String> records = new ArrayList<>();
        var capture = new AbstractAppender("schedule-test", null, null, false, Property.EMPTY_ARRAY) {
            @Override
            public void append(LogEvent event) {
                records.add(event.getLevel() + " " + event.getMessage().getFormattedMessage());
            }
        };
        capture.start();
        log.addAppender(capture);
        log.setLevel(Level.INFO);
        try {
            config.setScheduledCommandsEnabled(true);
            config.setScheduledCommands(List.of("1:scheduleprobe hello: world", "broken", ":scheduleprobe missing",
                    "-5:scheduleprobe negative", "0:scheduleprobe zero", "abc:scheduleprobe invalid",
                    "3:", "3:   ", "2:scheduleprobe second"));
            service.startTasks();
        } finally {
            log.setLevel(previousLevel);
            log.removeAppender(capture);
            capture.stop();
        }

        assertThat(records).containsExactly(
                "INFO Scheduled command (every 1s): scheduleprobe hello: world",
                "WARN Invalid scheduled command entry (missing interval): broken",
                "WARN Invalid scheduled command entry (missing interval): :scheduleprobe missing",
                "WARN Interval must be positive in scheduled command entry: -5:scheduleprobe negative",
                "WARN Interval must be positive in scheduled command entry: 0:scheduleprobe zero",
                "WARN Invalid interval in scheduled command entry: abc:scheduleprobe invalid",
                "WARN Empty command in scheduled command entry: 3:",
                "WARN Empty command in scheduled command entry: 3:   ",
                "INFO Scheduled command (every 2s): scheduleprobe second");
        time.advanceTicks(19);
        assertThat(commands).isEmpty();
        time.advanceTicks(1);
        assertThat(commands).containsExactly("hello: world");
        time.advanceTicks(19);
        assertThat(commands).containsExactly("hello: world");
        time.advanceTicks(1);
        assertThat(commands).containsExactlyInAnyOrder("hello: world", "hello: world", "second");
    }

    @Test
    void reloadCancelsOldSchedulesAndShutdownStopsTheReplacement() {
        config.setScheduledCommandsEnabled(true);
        config.setScheduledCommands(List.of("1:scheduleprobe old-first", "2:scheduleprobe old-second"));
        service.startTasks();
        time.advanceTicks(20);
        assertThat(commands).containsExactly("old-first");

        config.setScheduledCommands(List.of("3:scheduleprobe replacement"));
        service.reload();

        time.advanceTicks(59);
        assertThat(commands).containsExactly("old-first");
        time.advanceTicks(1);
        assertThat(commands).containsExactly("old-first", "replacement");

        service.shutdown();
        service.shutdown();
        time.advanceTicks(120);
        assertThat(commands).containsExactly("old-first", "replacement");
    }
}
