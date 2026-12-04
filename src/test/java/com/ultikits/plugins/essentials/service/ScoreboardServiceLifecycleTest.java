package com.ultikits.plugins.essentials.service;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.utils.EssentialsTestHelper;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.scheduling.TaskHandle;
import com.ultikits.ultitools.scheduling.TaskState;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import com.ultikits.ultitools.testkit.time.TestTime;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Scoreboard;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(value = UltiEssentials.class, config = @ConfigOverride(module = UltiEssentials.class,
        entity = EssentialsConfig.class, key = "features.scoreboard.auto-enable", value = "false"))
class ScoreboardServiceLifecycleTest {
    @Autowired
    private ScoreboardService service;
    @Autowired
    private EssentialsConfig config;
    private PlayerMock player;
    private Scoreboard main;
    private TestTime time;

    @BeforeEach
    void join(ServerMock server) {
        time = new TestTime(server);
        player = server.addPlayer();
        main = server.getScoreboardManager().getMainScoreboard();
        assertThat(service.isEnabled(player)).isFalse();
        assertThat(player.getScoreboard()).isSameAs(main);
    }

    @AfterEach
    void restore() {
        player.disconnect();
        config.setScoreboardEnabled(true);
        service.reload();
    }

    @Test
    void enablingAndDisablingShowsAndRestoresTheBoard() {
        service.enableScoreboard(player);
        assertOn();

        service.disableScoreboard(player);

        assertOff();
    }

    @Test
    void disablingTheFeaturePreventsEnabling() {
        config.setScoreboardEnabled(false);

        service.enableScoreboard(player);

        assertOff();
    }

    @Test
    void toggleReturnsTheNewState() {
        assertThat(service.toggleScoreboard(player)).isTrue();
        assertOn();
        assertThat(service.toggleScoreboard(player)).isFalse();
        assertOff();
    }

    @Test
    void updatesAnEnabledPlayersSidebarOnTheSameBoard() {
        service.enableScoreboard(player);
        Scoreboard board = player.getScoreboard();
        config.setScoreboardLines(List.of("After the update"));

        service.updateScoreboard(player);

        assertThat(player.getScoreboard()).isSameAs(board);
        assertThat(board.getObjective(DisplaySlot.SIDEBAR).getScore("After the update").isScoreSet()).isTrue();
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void updateDoesNotCreateABoardWithNoEnabledPlayerOrNoManager(boolean missingManager) throws Exception {
        var manager = EssentialsTestHelper.getField(service, "manager");
        if (missingManager) {
            EssentialsTestHelper.setField(service, "manager", null);
        }
        try {
            service.updateScoreboard(player);
            assertOff();
        } finally {
            EssentialsTestHelper.setField(service, "manager", manager);
        }
    }

    @Test
    void shutdownClearsThePlayerAndTheDelayedEnableStillDoesNothing() throws Exception {
        service.enableScoreboard(player);
        assertOn();
        var task = (TaskHandle) EssentialsTestHelper.getField(service, "updateTask");

        service.shutdown();
        assertOff();
        assertThat(task.state()).isEqualTo(TaskState.CANCELLED);
        service.enableScoreboard(player);
        time.advanceTicks(40);
        assertOff();

        service.reload();
        service.enableScoreboard(player);
        assertOn();
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void reloadReplacesTheTaskOnlyWhenEnabled(boolean enabled) throws Exception {
        var old = (TaskHandle) EssentialsTestHelper.getField(service, "updateTask");
        config.setScoreboardEnabled(enabled);

        service.reload();

        assertThat(old.state()).isEqualTo(TaskState.CANCELLED);
        var current = (TaskHandle) EssentialsTestHelper.getField(service, "updateTask");
        if (enabled) {
            assertThat(current).isNotNull().isNotSameAs(old);
            assertThat(current.state()).isEqualTo(TaskState.SCHEDULED);
        } else {
            assertThat(current).isNull();
        }
    }

    private void assertOff() {
        assertThat(service.isEnabled(player)).isFalse();
        assertThat(player.getScoreboard()).isSameAs(main);
    }

    private void assertOn() {
        assertThat(service.isEnabled(player)).isTrue();
        assertThat(player.getScoreboard()).isNotSameAs(main);
        assertThat(player.getScoreboard().getObjective(DisplaySlot.SIDEBAR)).isNotNull();
    }
}
