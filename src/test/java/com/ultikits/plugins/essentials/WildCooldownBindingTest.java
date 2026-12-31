package com.ultikits.plugins.essentials;

import com.ultikits.plugins.essentials.commands.WildCommand;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.annotations.command.CmdCD;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.testkit.time.TestTime;
import com.ultikits.ultitools.text.Messages;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(value = UltiEssentials.class, config = @ConfigOverride(module = UltiEssentials.class,
        entity = EssentialsConfig.class, key = "features.wild.enabled", value = "false"))
class WildCooldownBindingTest {
    private static final String COOLDOWN = "features.wild.cooldown";
    private static final String MAX_RANGE = "features.wild.max-range";
    private static final Pattern COOLDOWN_REPLY =
            Pattern.compile("§cFrequent operations, please try again in (\\d+) seconds");

    @Autowired
    private UltiEssentials module;

    @Autowired
    private EssentialsConfig config;

    @Autowired
    private Messages messages;

    private Path file;
    private String originalContents;

    @BeforeEach
    void rememberConfig(ServerMock server) throws IOException {
        file = Path.of(module.getResourceFolderPath(), "config", "essentials.yml");
        originalContents = Files.readString(file);
        if (server.getWorlds().isEmpty()) {
            server.addSimpleWorld("wild_binding");
        }
    }

    @AfterEach
    void restoreConfigAndDisconnect(ServerMock server) throws IOException {
        List.copyOf(server.getOnlinePlayers()).stream().map(PlayerMock.class::cast).forEach(PlayerMock::disconnect);
        if (!Files.readString(file).equals(originalContents)) {
            Files.writeString(file, originalContents);
            reload(server);
        }
    }

    @Test
    void startupFillsAnUnsetKeyAndUsesTheSixtySecondDefault(ServerMock server) {
        assertThat(YamlConfiguration.loadConfiguration(file.toFile()).getInt(COOLDOWN, -1)).isEqualTo(60);
        assertCooldown(server, 60);
    }

    @Test
    void missingKeyOnReloadUsesTheDefaultWithoutWritingIt(ServerMock server) throws IOException {
        edit(server, 5);
        assertCooldown(server, 5);

        edit(server, null);

        assertThat(YamlConfiguration.loadConfiguration(file.toFile()).contains(COOLDOWN)).isFalse();
        assertCooldown(server, 60);
    }

    @ParameterizedTest
    @ValueSource(ints = {5, 7200})
    void configuredCooldownAppliesWithoutTheOldCeiling(int seconds, ServerMock server) throws IOException {
        edit(server, seconds);
        assertCooldown(server, seconds);
    }

    @Test
    void reloadedValueAppliesToNewAttemptsButKeepsTheExistingDeadline(ServerMock server) throws IOException {
        edit(server, 60);
        PlayerMock existing = player(server);
        reachesHandler(existing);

        edit(server, 5);

        assertThat(remaining(existing)).isBetween(6, 61);
        assertCooldown(server, 5);
    }

    @Test
    void zeroDisablesNewCooldownsButKeepsAnExistingDeadline(ServerMock server) throws IOException {
        edit(server, 60);
        PlayerMock existing = player(server);
        reachesHandler(existing);

        edit(server, 0);

        assertThat(remaining(existing)).isBetween(1, 61);
        PlayerMock fresh = player(server);
        reachesHandler(fresh);
        reachesHandler(fresh);
    }

    @Test
    void invalidReloadKeepsEffectiveCooldownButAppliesTheOtherChangedKeys(ServerMock server) throws IOException {
        edit(server, 5);
        assertCooldown(server, 5);

        var yaml = YamlConfiguration.loadConfiguration(file.toFile());
        yaml.set(COOLDOWN, -3);
        yaml.set(MAX_RANGE, 20000);
        yaml.set("features.scheduled-commands.enabled", true);
        yaml.set("features.scheduled-commands.commands", List.of("1:wildreloadprobe reloaded"));
        yaml.save(file.toFile());

        var calls = new ArrayList<String>();
        var commandMap = server.getCommandMap();
        var probe = new Command("wildreloadprobe") {
            @Override
            public boolean execute(CommandSender sender, String label, String[] args) {
                assertThat(sender).isSameAs(server.getConsoleSender());
                calls.add(String.join(" ", args));
                return true;
            }
        };
        assertThat(commandMap.register("probe", probe)).isTrue();
        try {
            var report = module.reloadWithReport();

            assertThat(report.isPartial()).isTrue();
            assertThat(report.getPartialReasons()).singleElement().asString()
                    .contains(COOLDOWN, "-3", "5s is kept");
            assertThat(config.getWildMaxRange()).isEqualTo(20000);
            assertCooldown(server, 5);
            var time = new TestTime(server);
            time.advanceTicks(19);
            assertThat(calls).isEmpty();
            time.advanceTicks(1);
            assertThat(calls).containsExactly("reloaded");
        } finally {
            for (String label : List.of("wildreloadprobe", "probe:wildreloadprobe")) {
                if (commandMap.getCommand(label) == probe) {
                    commandMap.getKnownCommands().remove(label);
                }
            }
        }
    }

    @Test
    void wildIsBoundWithoutALiteralAndModuleDeclaresApi71500() throws Exception {
        CmdCD cooldown = WildCommand.class.getMethod("wildTeleport", Player.class).getAnnotation(CmdCD.class);
        assertThat(cooldown).isNotNull();
        assertThat(cooldown.config()).isEqualTo(EssentialsConfig.class);
        assertThat(cooldown.key()).isEqualTo(COOLDOWN);
        assertThat(cooldown.value()).isZero();
        try (var input = WildCooldownBindingTest.class.getResourceAsStream("/plugin.yml")) {
            assertThat(input).isNotNull();
            var yaml = YamlConfiguration.loadConfiguration(new InputStreamReader(input, StandardCharsets.UTF_8));
            assertThat(yaml.getInt("api-version")).isEqualTo(71500);
        }
    }

    private void edit(ServerMock server, Integer seconds) throws IOException {
        var yaml = YamlConfiguration.loadConfiguration(file.toFile());
        yaml.set(COOLDOWN, seconds);
        yaml.save(file.toFile());
        reload(server);
    }

    private void reload(ServerMock server) {
        assertThat(server.dispatchCommand(server.getConsoleSender(), "ul reload UltiEssentials")).isTrue();
    }

    private void assertCooldown(ServerMock server, int seconds) {
        PlayerMock player = player(server);
        reachesHandler(player);
        assertThat(remaining(player)).isBetween(seconds, seconds + 1);
    }

    private PlayerMock player(ServerMock server) {
        PlayerMock player = server.addPlayer();
        player.setLocale(Locale.ENGLISH);
        player.addAttachment(server.getPluginManager().getPlugin("UltiTools"), "ultiessentials.wild", true);
        while (player.nextComponentMessage() != null) {
        }
        return player;
    }

    private void reachesHandler(PlayerMock player) {
        assertThat(player.performCommand("wild")).isTrue();
        new MessageAssertions(messages).assertMessage(player, messages.key("essentials.error.feature_disabled"));
    }

    private int remaining(PlayerMock player) {
        assertThat(player.performCommand("wild")).isTrue();
        var message = player.nextMessage();
        assertThat(message).matches(COOLDOWN_REPLY);
        var matches = COOLDOWN_REPLY.matcher(message);
        assertThat(matches.matches()).isTrue();
        return Integer.parseInt(matches.group(1));
    }
}
