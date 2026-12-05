package com.ultikits.plugins.essentials.service;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.utils.EssentialsTestHelper;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import com.ultikits.ultitools.testkit.time.TestTime;
import net.kyori.adventure.text.Component;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Scoreboard;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@UltiToolsTest(value = UltiEssentials.class, config = {
        @ConfigOverride(module = UltiEssentials.class, entity = EssentialsConfig.class,
                key = "features.scoreboard.auto-enable", value = "false"),
        @ConfigOverride(module = UltiEssentials.class, entity = EssentialsConfig.class,
                key = "features.scoreboard.update-interval", value = "1"),
        @ConfigOverride(module = UltiEssentials.class, entity = EssentialsConfig.class,
                key = "features.scoreboard.title", value = "'%player_world% %player_food%'")
})
class ScoreboardServiceUpdateLoopIsolationTest {
    @Autowired
    private ScoreboardService service;
    private final IllegalStateException failure = new IllegalStateException("world lookup failed");
    private final List<String> refreshed = new ArrayList<>();
    private FaultyPlayer first;
    private FaultyPlayer second;
    private TestTime time;
    private Scoreboard main;
    private Logger failureLog;
    private Object originalLog;

    @BeforeEach
    void setUp(ServerMock server) throws Exception {
        time = new TestTime(server);
        main = server.getScoreboardManager().getMainScoreboard();
        if (server.getWorlds().isEmpty()) {
            server.addSimpleWorld("sidebar");
        }
        first = new FaultyPlayer(server, "First", new UUID(0, 1));
        second = new FaultyPlayer(server, "Second", new UUID(0, 2));
        server.addPlayer(first);
        server.addPlayer(second);
        service.enableScoreboard(first);
        service.enableScoreboard(second);
        service.reload();
        originalLog = EssentialsTestHelper.getField(service, "failureLog");
        failureLog = mock(Logger.class);
        EssentialsTestHelper.setField(service, "failureLog", failureLog);
    }

    @AfterEach
    void tearDown() throws Exception {
        first.worldFailure = false;
        first.resetFailure = null;
        first.offline = false;
        first.disconnect();
        second.disconnect();
        EssentialsTestHelper.setField(service, "failureLog", originalLog);
    }

    @Test
    void failingPlayerDoesNotStopLaterPlayers() {
        first.worldFailure = true;
        second.setFoodLevel(7);
        String worldName = second.getWorld().getName();

        runUpdate();

        assertThat(refreshed).containsSubsequence("First", "Second");
        assertThat(service.isEnabled(first)).isTrue();
        assertThat(service.isEnabled(second)).isTrue();
        assertThat(second.getScoreboard().getObjective(DisplaySlot.SIDEBAR).displayName())
                .isEqualTo(Component.text(worldName + " 7"));
    }

    @Test
    void repeatedFailureIsLoggedOnceUntilRecovery() {
        first.worldFailure = true;
        runUpdate();
        runUpdate();
        runUpdate();
        verify(failureLog, times(1)).error(contains("First"), same(failure));

        first.worldFailure = false;
        runUpdate();
        first.worldFailure = true;
        runUpdate();
        runUpdate();

        verify(failureLog, times(2)).error(contains("First"), same(failure));
        verify(failureLog).info(contains("First"));
    }

    @Test
    void shutdownForgetsSuppressedFailures() {
        first.worldFailure = true;
        runUpdate();

        first.worldFailure = false;
        service.reload();
        first.worldFailure = true;
        runUpdate();

        verify(failureLog, times(2)).error(contains("First"), same(failure));
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void leavingTheSidebarForgetsSuppressedFailure(boolean goesOffline) {
        first.worldFailure = true;
        runUpdate();
        if (goesOffline) {
            first.offline = true;
            runUpdate();
            first.offline = false;
            first.setScoreboard(main);
        } else {
            service.disableScoreboard(first);
        }
        assertThat(service.isEnabled(first)).isFalse();

        first.worldFailure = false;
        service.enableScoreboard(first);
        first.worldFailure = true;
        runUpdate();

        verify(failureLog, times(2)).error(contains("First"), same(failure));
    }

    @Test
    void shutdownIsolatesEachPlayer() {
        first.resetFailure = new IllegalStateException("cannot set scoreboard");

        assertThatCode(service::shutdown).doesNotThrowAnyException();

        assertThat(second.getScoreboard()).isSameAs(main);
        assertThat(service.isEnabled(second)).isFalse();
        verify(failureLog).error(contains("First"), same(first.resetFailure));
    }

    private void runUpdate() {
        refreshed.clear();
        time.advanceTicks(20);
    }

    private final class FaultyPlayer extends PlayerMock {
        private boolean worldFailure;
        private boolean offline;
        private IllegalStateException resetFailure;

        private FaultyPlayer(ServerMock server, String name, UUID id) {
            super(server, name, id);
        }

        @Override
        public WorldMock getWorld() {
            refreshed.add(getName());
            if (worldFailure) {
                throw failure;
            }
            return super.getWorld();
        }

        @Override
        public boolean isOnline() {
            return !offline && super.isOnline();
        }

        @Override
        public void setScoreboard(Scoreboard board) {
            if (board == main && resetFailure != null) {
                throw resetFailure;
            }
            super.setScoreboard(board);
        }
    }
}
