package com.ultikits.plugins.essentials.listener;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.service.ScoreboardService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.testkit.time.TestTime;
import com.ultikits.ultitools.text.Messages;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Scoreboard;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(value = UltiEssentials.class, config = {
        @ConfigOverride(module = UltiEssentials.class, entity = EssentialsConfig.class,
                key = "features.scoreboard.enabled", value = "true"),
        @ConfigOverride(module = UltiEssentials.class, entity = EssentialsConfig.class,
                key = "features.scoreboard.auto-enable", value = "true")
})
class ScoreboardOffBeforeAutoEnableTest {
    @Autowired
    private EssentialsConfig config;
    @Autowired
    private ScoreboardService scoreboards;
    @Autowired
    private Messages messages;
    private PlayerMock player;
    private Scoreboard main;
    private TestTime time;

    @BeforeEach
    void join(ServerMock server) {
        time = new TestTime(server);
        main = server.getScoreboardManager().getMainScoreboard();
        player = server.addPlayer();
        player.setOp(true);
        player.setLocale(Locale.ENGLISH);
        while (player.nextComponentMessage() != null) { }
        assertOff();
        time.advanceTicks(19);
        assertOff();
    }

    @AfterEach
    void quit() {
        player.disconnect();
        config.setScoreboardEnabled(true);
        config.setScoreboardAutoEnable(true);
        scoreboards.reload();
    }

    @Test
    void enablesAutomaticallyOnTheTwentiethTick() {
        time.advanceTicks(1);

        assertOn();
    }

    @Test
    void turningAutoEnableOffBeforeTheTwentiethTickLeavesTheSlotFree() {
        config.setScoreboardAutoEnable(false);
        scoreboards.reload();

        time.advanceTicks(1);

        assertOff();
    }

    @Test
    void offBeforeTheDelayedEnableSticks() {
        run("scoreboard off", "already_disabled");

        time.advanceTicks(1);

        assertOff();
    }

    @Test
    void toggleOffBeforeTheDelayedEnableSticks() {
        run("scoreboard", "enabled");
        assertOn();
        run("scoreboard", "disabled");

        time.advanceTicks(1);

        assertOff();
    }

    @Test
    void theChoiceEndsWithTheSession() {
        run("scoreboard off", "already_disabled");
        time.advanceTicks(1);
        assertOff();
        assertThat(player.disconnect()).isTrue();
        assertThat(player.reconnect()).isTrue();
        time.advanceTicks(19);
        assertOff();

        time.advanceTicks(1);

        assertOn();
    }

    @Test
    void onAfterOffEnablesAgain() {
        run("scoreboard off", "already_disabled");
        run("scoreboard on", "enabled");

        time.advanceTicks(1);

        assertOn();
    }

    @Test
    void aReloadThatTurnsTheFeatureOnKeepsTheChoice() {
        time.advanceTicks(1);
        assertOn();
        run("scoreboard off", "disabled");

        switchFeatureOffThenOn();

        assertOff();
    }

    @Test
    void aReloadThatTurnsTheFeatureOnShowsItOtherwise() {
        switchFeatureOffThenOn();

        assertOn();
    }

    private void switchFeatureOffThenOn() {
        config.setScoreboardEnabled(false);
        scoreboards.reload();
        config.setScoreboardEnabled(true);
        scoreboards.reload();
    }

    private void run(String command, String message) {
        assertThat(player.performCommand(command)).isTrue();
        new MessageAssertions(messages).assertMessage(player, messages.key("essentials.scoreboard." + message));
    }

    private void assertOff() {
        assertThat(scoreboards.isEnabled(player)).isFalse();
        assertThat(player.getScoreboard()).isSameAs(main);
    }

    private void assertOn() {
        assertThat(scoreboards.isEnabled(player)).isTrue();
        assertThat(player.getScoreboard()).isNotSameAs(main);
        assertThat(player.getScoreboard().getObjective(DisplaySlot.SIDEBAR)).isNotNull();
    }
}
