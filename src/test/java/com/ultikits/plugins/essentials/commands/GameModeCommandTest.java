package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.utils.EssentialsTestHelper;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import org.bukkit.GameMode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(UltiEssentials.class)
class GameModeCommandTest {
    @Autowired
    private EssentialsConfig config;
    @Autowired
    private Messages messages;
    private PlayerMock sender;
    private PlayerMock target;

    @BeforeEach
    void join(ServerMock server) {
        config.setGamemodeEnabled(true);
        sender = HealCommandTest.player(server, "GameModeSender");
        target = HealCommandTest.player(server, "GameModeTarget");
    }

    @AfterEach
    void quit() {
        sender.disconnect();
        target.disconnect();
        config.setGamemodeEnabled(true);
    }

    @ParameterizedTest
    @CsvSource({"0, SURVIVAL", "s, SURVIVAL", "survival, SURVIVAL", "1, CREATIVE", "c, CREATIVE",
            "creative, CREATIVE", "2, ADVENTURE", "a, ADVENTURE", "adventure, ADVENTURE",
            "3, SPECTATOR", "sp, SPECTATOR", "spectator, SPECTATOR"})
    void acceptsNumbersShortNamesAndFullNames(String argument, GameMode mode) {
        sender.setGameMode(mode == GameMode.SURVIVAL ? GameMode.CREATIVE : GameMode.SURVIVAL);

        run("gm " + argument, "essentials.gamemode.changed", Arg.string("mode", mode.name()));

        assertThat(sender.getGameMode()).isEqualTo(mode);
    }

    @Test
    void onlyChangesTheTargetAndRepliesToBothPlayers() {
        sender.setGameMode(GameMode.ADVENTURE);
        target.setGameMode(GameMode.SURVIVAL);
        var mode = Arg.string("mode", "CREATIVE");

        run("gm c " + target.getName(), "essentials.gamemode.changed_other", Arg.string("player", target.getName()), mode);

        assertThat(sender.getGameMode()).isEqualTo(GameMode.ADVENTURE);
        assertThat(target.getGameMode()).isEqualTo(GameMode.CREATIVE);
        assertMessage(target, "essentials.gamemode.changed_target", mode);
    }

    @Test
    void rejectsAMissingTargetWithoutChangingTheSender() {
        sender.setGameMode(GameMode.SURVIVAL);

        run("gm c NoSuchPlayer", "essentials.error.player_not_found_or_offline");

        assertThat(sender.getGameMode()).isEqualTo(GameMode.SURVIVAL);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void rejectsAnInvalidModeWithoutChangingEitherPlayer(boolean targetOther) {
        sender.setGameMode(GameMode.SURVIVAL);
        target.setGameMode(GameMode.ADVENTURE);

        run("gm invalid" + (targetOther ? " " + target.getName() : ""),
                targetOther ? "essentials.gamemode.invalid" : "essentials.gamemode.invalid_with_options");

        assertThat(sender.getGameMode()).isEqualTo(GameMode.SURVIVAL);
        assertThat(target.getGameMode()).isEqualTo(GameMode.ADVENTURE);
        assertThat(target.nextComponentMessage()).isNull();
    }

    @ParameterizedTest
    @CsvSource({"gms, SURVIVAL", "gmc, CREATIVE", "gma, ADVENTURE", "gmsp, SPECTATOR"})
    void runsTheModuleShortcutRatherThanAVanillaAlias(String label, GameMode mode) {
        sender.setGameMode(mode == GameMode.SURVIVAL ? GameMode.CREATIVE : GameMode.SURVIVAL);

        run(label, "essentials.gamemode.changed_" + mode.name().toLowerCase(java.util.Locale.ROOT));

        assertThat(sender.getGameMode()).isEqualTo(mode);
    }

    @ParameterizedTest
    @ValueSource(strings = {"gm c", "gm c GameModeTarget", "gms", "gmc", "gma", "gmsp"})
    void disablingGameModeBlocksAllMappings(String command) {
        config.setGamemodeEnabled(false);
        sender.setGameMode(GameMode.ADVENTURE);
        target.setGameMode(GameMode.SURVIVAL);

        run(command, "essentials.error.feature_disabled");

        assertThat(sender.getGameMode()).isEqualTo(GameMode.ADVENTURE);
        assertThat(target.getGameMode()).isEqualTo(GameMode.SURVIVAL);
        assertThat(target.nextComponentMessage()).isNull();
    }

    @Test
    void eachCommandDescribesItsOwnUsage() throws Exception {
        Map<String, BaseEssentialsCommand> commands = Map.of("gamemode", new GameModeCommand(config),
                "gms", new GmSurvivalCommand(config), "gmc", new GmCreativeCommand(config),
                "gma", new GmAdventureCommand(config), "gmsp", new GmSpectatorCommand(config));
        for (var entry : commands.entrySet()) {
            EssentialsTestHelper.setField(entry.getValue(), "messages", messages);
            entry.getValue().handleHelp(sender);
            assertMessage(sender, "essentials.help." + entry.getKey());
        }
    }

    private void run(String command, String key, Arg... args) {
        assertThat(sender.performCommand(command)).isTrue();
        assertMessage(sender, key, args);
    }

    private void assertMessage(PlayerMock recipient, String key, Arg... args) {
        new MessageAssertions(messages).assertMessage(recipient, messages.key(key), args);
        assertThat(recipient.nextComponentMessage()).isNull();
    }
}
