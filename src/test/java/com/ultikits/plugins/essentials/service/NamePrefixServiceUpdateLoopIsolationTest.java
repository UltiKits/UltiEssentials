package com.ultikits.plugins.essentials.service;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.utils.EssentialsTestHelper;
import com.ultikits.plugins.essentials.utils.MessageText;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.scheduling.Scheduler;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.time.TestTime;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.ScoreboardManager;
import org.bukkit.scoreboard.Team;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Same defect class as {@link ScoreboardServiceUpdateLoopIsolationTest}, for
 * {@link NamePrefixService}: its repeating task updates every online player, and its
 * {@code shutdown()} removes each recorded entry. One player whose prefix cannot be applied, or one
 * team that can no longer be cleared (for example removed with the vanilla {@code team remove}
 * command), must not stop the others. A repeating failure is logged once until that player succeeds
 * again, and {@code removePlayer} (quit) forgets it.
 * <p>
 * The two players are created so that the first is also first in the service's team map order.
 * <p>
 * 验证头顶称号更新任务与关闭清理中单个玩家失败不会影响其他玩家，且失败日志不会刷屏。
 */
@DisplayName("NamePrefixService isolates each player in its update loop and shutdown")
@UltiToolsTest(UltiEssentials.class)
class NamePrefixServiceUpdateLoopIsolationTest {

    private static final Component PREFIX = Component.text("[P] ");
    private final IllegalStateException failure = new IllegalStateException("placeholder expansion failed");

    @Autowired
    private Scheduler scheduler;
    @Autowired
    private Messages messages;
    private NamePrefixService service;
    private org.slf4j.Logger failureLog;
    private TestTime time;
    private PlayerMock first;
    private PlayerMock second;
    private Team firstTeam;
    private Team secondTeam;
    private Map<String, Team> teams;
    private ScoreboardManager manager;

    @BeforeEach
    void setUp(ServerMock server) throws Exception {
        time = new TestTime(server);
        first = new PlayerMock(server, "First", new UUID(0x1000000000000000L, 0));
        second = new PlayerMock(server, "Second", new UUID(0x2000000000000000L, 1));
        server.addPlayer(first);
        server.addPlayer(second);
        firstTeam = teamFor("First");
        secondTeam = teamFor("Second");
        teams = new HashMap<>();
        teams.put("up_" + first.getUniqueId(), firstTeam);
        teams.put("up_" + second.getUniqueId(), secondTeam);
        Scoreboard mainScoreboard = mock(Scoreboard.class);
        lenient().when(mainScoreboard.getTeam(anyString())).thenAnswer(inv -> teams.get(inv.<String>getArgument(0)));
        manager = mock(ScoreboardManager.class);
        when(manager.getMainScoreboard()).thenReturn(mainScoreboard);
        EssentialsConfig config = new EssentialsConfig();
        config.setNamePrefixEnabled(true);
        config.setNamePrefixFormat("[P] ");
        config.setNameSuffixFormat("");
        config.setNamePrefixUpdateInterval(1);

        service = new NamePrefixService();
        EssentialsTestHelper.setField(service, "config", config);
        EssentialsTestHelper.setField(service, "messages", messages);
        EssentialsTestHelper.setField(service, "scheduler", scheduler);
        failureLog = mock(org.slf4j.Logger.class);
        EssentialsTestHelper.setField(service, "failureLog", failureLog);
        withTestScoreboard(service::init);
    }

    @AfterEach
    void tearDown() {
        service.shutdown();
        if (first.isOnline()) {
            first.disconnect();
        }
        second.disconnect();
    }

    @Test
    @DisplayName("a player whose prefix cannot be applied does not stop the next player's update")
    void failingPlayerDoesNotStopLaterPlayers() {
        doThrow(failure).when(firstTeam).prefix(any(Component.class));

        runUpdate();

        verify(secondTeam).prefix(PREFIX);
    }

    @Test
    @DisplayName("a repeating failure is logged once, and again only after the player recovered and failed anew")
    void repeatedFailureIsLoggedOnceUntilRecovery() {
        doThrow(failure).when(firstTeam).prefix(any(Component.class));
        runUpdate();
        runUpdate();
        runUpdate();
        verify(failureLog, times(1)).error(eq(logText("failed", "First")), same(failure));

        doNothing().when(firstTeam).prefix(any(Component.class));
        runUpdate();
        doThrow(failure).when(firstTeam).prefix(any(Component.class));
        runUpdate();
        runUpdate();

        verify(failureLog, times(2)).error(eq(logText("failed", "First")), same(failure));
        verify(failureLog, times(1)).info(logText("recovered", "First"));
    }

    @Test
    @DisplayName("removal during an update logs the failure and recovery on the next refresh")
    void removedTeamIsResolvedAgain() {
        runUpdate();
        verify(firstTeam).prefix(PREFIX);
        UUID firstId = first.getUniqueId();
        String teamName = "up_" + firstId;
        IllegalStateException unregistered = new IllegalStateException("Unregistered scoreboard component");
        // Removal during the update can still fail after the scoreboard lookup.
        when(firstTeam.hasEntry(anyString())).thenAnswer(call -> {
            teams.remove(teamName);
            throw unregistered;
        });
        runUpdate();

        Team recreated = teamFor("First");
        teams.put(teamName, recreated);
        runUpdate();

        verify(failureLog, times(1)).error(eq(logText("failed", "First")), same(unregistered));
        verify(recreated).prefix(PREFIX);
        verify(failureLog).info(logText("recovered", "First"));
    }

    @Test
    void replacementReceivesTheNextUpdate() {
        runUpdate();
        Team replacement = teamFor("First");
        teams.replaceAll((name, team) -> team == firstTeam ? replacement : team);

        runUpdate();

        verify(replacement).addEntry("First");
        verify(replacement).prefix(PREFIX);
        verify(replacement).suffix(Component.empty());
        verifyNoInteractions(failureLog);
        verify(firstTeam).prefix(PREFIX);
        service.removePlayer(first);
        verify(replacement).removeEntry("First");
    }

    @Test
    @DisplayName("an ordinary failure keeps the still-registered team, so quit still removes the player's entry")
    void ordinaryFailureKeepsTeamForQuitCleanup() {
        doThrow(failure).when(firstTeam).prefix(any(Component.class)); // thrown after the entry was added
        runUpdate();

        service.removePlayer(first); // NamePrefixListener#onPlayerQuit

        verify(firstTeam).removeEntry("First");
    }

    @Test
    @DisplayName("an ordinary failure keeps the still-registered team, so turning name prefixes off still clears it")
    void ordinaryFailureKeepsTeamForShutdownCleanup() {
        doThrow(failure).when(firstTeam).prefix(any(Component.class));
        runUpdate();

        service.shutdown();

        verify(firstTeam).removeEntry("First");
    }

    @Test
    @DisplayName("reload (shutdown) forgets a suppressed failure, so a failure that persists is reported again")
    void shutdownForgetsSuppressedFailures() {
        doThrow(failure).when(firstTeam).prefix(any(Component.class));
        runUpdate();

        withTestScoreboard(service::reload);
        runUpdate();

        verify(failureLog, times(2)).error(eq(logText("failed", "First")), same(failure));
    }

    @Test
    @DisplayName("removePlayer (quit) forgets a suppressed failure")
    void quitForgetsSuppressedFailure() {
        doThrow(failure).when(firstTeam).prefix(any(Component.class));
        runUpdate();

        service.removePlayer(first); // NamePrefixListener#onPlayerQuit
        runUpdate();

        verify(failureLog, times(2)).error(eq(logText("failed", "First")), same(failure));
    }

    @Test
    void reloadKeepsOtherEntries() {
        runUpdate();
        lenient().when(firstTeam.getEntries()).thenReturn(Set.of("First", "Other"));
        first.disconnect();

        withTestScoreboard(service::reload);

        verify(firstTeam).removeEntry("First");
        verify(firstTeam, times(0)).removeEntry("Other");
    }

    @Test
    @DisplayName("shutdown still clears the next team when one team can no longer be cleared")
    void shutdownIsolatesEachTeam() {
        runUpdate();
        IllegalStateException unregistered = new IllegalStateException("Unregistered scoreboard component");
        doThrow(unregistered).when(firstTeam).removeEntry("First");

        assertThatCode(service::shutdown).doesNotThrowAnyException();

        verify(secondTeam).removeEntry("Second");
        verify(failureLog).error(eq(logText("clear_failed", "First")), same(unregistered));
    }

    @Test
    @DisplayName("shutdown names a player who is offline by UUID")
    void shutdownNamesOfflinePlayerByUuid() {
        runUpdate();
        IllegalStateException unregistered = new IllegalStateException("Unregistered scoreboard component");
        doThrow(unregistered).when(firstTeam).removeEntry("First");
        UUID firstId = first.getUniqueId();
        first.disconnect();

        assertThatCode(service::shutdown).doesNotThrowAnyException();

        verify(failureLog).error(eq(logText("clear_failed", firstId.toString())), same(unregistered));
    }

    private void runUpdate() {
        assertThatCode(() -> time.advanceTicks(20)).doesNotThrowAnyException();
    }

    private void withTestScoreboard(Runnable operation) {
        try (var bukkit = mockStatic(Bukkit.class, CALLS_REAL_METHODS)) {
            bukkit.when(Bukkit::getScoreboardManager).thenReturn(manager);
            operation.run();
        }
    }

    private String logText(String action, String player) {
        return MessageText.fallback(messages, "essentials.log.name_prefix_" + action, Arg.string("player", player));
    }

    private static Team teamFor(String entry) {
        Team team = mock(Team.class);
        lenient().when(team.hasEntry(anyString())).thenReturn(false);
        lenient().when(team.getEntries()).thenReturn(Collections.singleton(entry));
        return team;
    }

}
