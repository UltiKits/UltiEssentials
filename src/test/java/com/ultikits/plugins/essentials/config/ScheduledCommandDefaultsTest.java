package com.ultikits.plugins.essentials.config;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.service.ScheduledCommandService;
import com.ultikits.plugins.essentials.utils.EssentialsTestHelper;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.scheduling.Scheduler;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import com.ultikits.ultitools.testkit.time.TestTime;
import com.ultikits.ultitools.text.Messages;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.ServerMock;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(value = UltiEssentials.class, config = @ConfigOverride(module = UltiEssentials.class,
        entity = EssentialsConfig.class, key = "features.scheduled-commands.enabled", value = "true"))
class ScheduledCommandDefaultsTest {

    private static final String COMMANDS = "features.scheduled-commands.commands";
    private static final long FIRST_INTERVAL = 300 * 20L;

    @Autowired
    private UltiEssentials module;
    @Autowired
    private Scheduler scheduler;
    @Autowired
    private Messages messages;

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            zh | say Server is online! | broadcast &cReminder: follow server rules!
            en | say 服务器已上线! | broadcast &c提醒: 请遵守服务器规则!
            """)
    void anExistingFileKeepsTheEarlierExample(String fallback, String first, String second,
                                             ServerMock server) throws Exception {
        List<String> original = List.of("300:" + first, "600:" + second);
        Path path = configFile().toPath();
        String before = Files.readString(path);
        try {
            var yaml = YamlConfiguration.loadConfiguration(configFile());
            yaml.set(COMMANDS, original);
            yaml.save(configFile());
            assertScheduledCommands(server, fallback, first, second);
            assertThat(storedCommands()).containsExactlyElementsOf(original);
        } finally {
            Files.writeString(path, before);
        }
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            en | say Server is online! | say Reminder: follow server rules!
            zh | say 服务器已上线! | say 提醒: 请遵守服务器规则!
            """)
    void aNewInstallShipsSayOnly(String fallback, String first, String second,
                                 ServerMock server) {
        List<String> original = storedCommands();
        assertThat(original).containsExactly("300:say Server is online!", "600:say Reminder: follow server rules!");

        assertScheduledCommands(server, fallback, first, second);

        assertThat(storedCommands()).containsExactlyElementsOf(original);
    }

    @Test
    void aRunningTaskKeepsItsOwnCommandWhenTheListChanges(ServerMock server) throws Exception {
        var config = new EssentialsConfig();
        config.setScheduledCommandsEnabled(true);
        var service = new ScheduledCommandService();
        EssentialsTestHelper.setField(service, "config", config);
        EssentialsTestHelper.setField(service, "scheduler", scheduler);
        EssentialsTestHelper.setField(service, "messages", messages);
        var commands = server.getCommandMap();
        List<String> calls = new ArrayList<>();
        var probe = new Command("scheduleprobe") {
            @Override
            public boolean execute(CommandSender sender, String label, String[] args) {
                assertThat(sender).isSameAs(server.getConsoleSender());
                calls.add(String.join(" ", args));
                return true;
            }
        };
        assertThat(commands.register("probe", probe)).isTrue();
        try {
            config.setScheduledCommands(new ArrayList<>(List.of("60:scheduleprobe original", "86400:scheduleprobe daily")));
            service.startTasks();
            config.setScheduledCommands(new ArrayList<>(List.of("86400:scheduleprobe daily")));

            var time = new TestTime(server);
            time.advanceTicks(60 * 20 - 1);
            assertThat(calls).isEmpty();
            time.advanceTicks(1);
            assertThat(calls).containsExactly("original");
        } finally {
            commands.getKnownCommands().remove("scheduleprobe", probe);
            commands.getKnownCommands().remove("probe:scheduleprobe", probe);
            service.shutdown();
        }
    }

    private void assertScheduledCommands(ServerMock server, String fallback, String first, String second) {
        var time = new TestTime(server);
        var framework = (JavaPlugin) server.getPluginManager().getPlugin("UltiTools");
        Objects.requireNonNull(framework).getConfig().set("language", "auto");
        framework.getConfig().set("fallback-language", fallback);
        List<String> calls = new ArrayList<>();
        var commandMap = server.getCommandMap();
        var probes = List.of("say", "broadcast").stream().<Command>map(name -> new Command(name) {
            @Override
            public boolean execute(CommandSender sender, String label, String[] args) {
                assertThat(sender).isSameAs(server.getConsoleSender());
                calls.add(getName() + " " + String.join(" ", args));
                return true;
            }
        }).toList();
        try {
            for (Command probe : probes) {
                assertThat(commandMap.register("probe", probe)).as(probe.getName()).isTrue();
            }
            assertThat(server.dispatchCommand(server.getConsoleSender(), "ul reload UltiEssentials")).isTrue();

            time.advanceTicks(FIRST_INTERVAL - 1);
            assertThat(calls).isEmpty();
            time.advanceTicks(1);
            assertThat(calls).containsExactly(first);
            time.advanceTicks(FIRST_INTERVAL - 1);
            assertThat(calls).containsExactly(first);
            time.advanceTicks(1);
            assertThat(calls).containsExactlyInAnyOrder(first, first, second);
        } finally {
            for (Command probe : probes) {
                for (String label : List.of(probe.getName(), "probe:" + probe.getName())) {
                    if (commandMap.getCommand(label) == probe) {
                        commandMap.getKnownCommands().remove(label);
                    }
                }
            }
        }
    }

    private List<String> storedCommands() {
        return YamlConfiguration.loadConfiguration(configFile()).getStringList(COMMANDS);
    }

    private File configFile() {
        return Path.of(module.getResourceFolderPath(), "config", "essentials.yml").toFile();
    }
}
