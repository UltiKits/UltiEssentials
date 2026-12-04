package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.service.ScoreboardService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.text.Messages;
import net.kyori.adventure.text.Component;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Scoreboard;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(value = UltiEssentials.class, config = @ConfigOverride(module = UltiEssentials.class,
        entity = EssentialsConfig.class, key = "features.scoreboard.auto-enable", value = "false"))
class ScoreboardCommandTest {
    @Autowired
    private ScoreboardService scoreboards;
    @Autowired
    private ScoreboardCommand command;
    @Autowired
    private Messages messages;
    private PlayerMock player;
    private Scoreboard main;

    @BeforeEach
    void setUp(ServerMock server) {
        main = server.getScoreboardManager().getMainScoreboard();
        player = server.addPlayer();
        player.setOp(true);
        player.setLocale(Locale.SIMPLIFIED_CHINESE);
        while (player.nextComponentMessage() != null) { }
        assertThat(player.getScoreboard()).isSameAs(main);
    }

    @AfterEach
    void quit() {
        player.disconnect();
    }

    @Test
    void togglesTheSidebarOnAndOff() {
        dispatch("scoreboard", "enabled");
        assertThat(player.getScoreboard().getObjective(DisplaySlot.SIDEBAR)).isNotNull();
        assertThat(scoreboards.isEnabled(player)).isTrue();

        dispatch("scoreboard", "disabled");
        assertThat(player.getScoreboard()).isSameAs(main);
        assertThat(scoreboards.isEnabled(player)).isFalse();
    }

    @Test
    void explicitEnableKeepsTheSameBoardWhenAlreadyOn() {
        dispatch("scoreboard on", "enabled");
        Scoreboard active = player.getScoreboard();
        assertThat(active).isNotSameAs(main);
        assertThat(active.getObjective(DisplaySlot.SIDEBAR)).isNotNull();

        dispatch("scoreboard on", "already_enabled");
        assertThat(player.getScoreboard()).isSameAs(active);
        assertThat(scoreboards.isEnabled(player)).isTrue();
    }

    @Test
    void explicitDisableRemembersTheChoiceEvenWhenAlreadyOff() {
        dispatch("scoreboard off", "already_disabled");
        assertThat(scoreboards.hasDeclined(player)).isTrue();
        assertThat(player.getScoreboard()).isSameAs(main);

        dispatch("scoreboard on", "enabled");
        assertThat(scoreboards.hasDeclined(player)).isFalse();
        dispatch("scoreboard off", "disabled");
        assertThat(scoreboards.hasDeclined(player)).isTrue();
        assertThat(player.getScoreboard()).isSameAs(main);
    }

    @ParameterizedTest
    @ValueSource(strings = {"scoreboard on", "scoreboard"})
    void anotherPluginsSidebarRemainsAndTheReplyExplainsTheWait(String commandLine, ServerMock server) {
        Scoreboard occupied = server.getScoreboardManager().getNewScoreboard();
        occupied.registerNewObjective("external", Criteria.DUMMY, Component.text("External"))
                .setDisplaySlot(DisplaySlot.SIDEBAR);
        player.setScoreboard(occupied);

        dispatch(commandLine, "enabled_occupied");
        assertThat(scoreboards.isEnabled(player)).isTrue();
        assertThat(player.getScoreboard()).isSameAs(occupied);
        dispatch("scoreboard on", "enabled_occupied");
        assertThat(player.getScoreboard()).isSameAs(occupied);
    }

    @Test
    void helpSendsUsageAndExplanation() {
        command.handleHelp(player);

        var assertions = new MessageAssertions(messages);
        assertions.assertMessage(player, messages.key("essentials.help.scoreboard.usage"));
        assertions.assertMessage(player, messages.key("essentials.help.scoreboard"));
        assertThat(player.nextComponentMessage()).isNull();
    }

    private void dispatch(String commandLine, String message) {
        assertThat(player.performCommand(commandLine)).isTrue();
        new MessageAssertions(messages).assertMessage(player, messages.key("essentials.scoreboard." + message));
        assertThat(player.nextComponentMessage()).isNull();
    }
}
