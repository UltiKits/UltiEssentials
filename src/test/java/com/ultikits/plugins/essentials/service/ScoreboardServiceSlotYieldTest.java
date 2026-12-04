package com.ultikits.plugins.essentials.service;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.utils.EssentialsTestHelper;
import com.ultikits.plugins.essentials.utils.MessageText;
import com.ultikits.ultitools.abstracts.UltiToolsPlugin;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.manager.PluginManager;
import com.ultikits.ultitools.scheduling.Scheduler;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.time.TestTime;
import com.ultikits.ultitools.text.Messages;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Scoreboard;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The sidebar slot goes to whichever sidebar a player sees first: this module's sidebar is shown
 * only while the player views the main scoreboard or this module's own board, is removed only while
 * it is on screen, and comes back on the next update once the slot is free (maintainer decision
 * 2026-09-27, UltiKits/UltiEssentials#40 with UltiKits/UltiSideBar#26).
 */
@DisplayName("ScoreboardService yields the sidebar slot to another scoreboard (#40)")
@UltiToolsTest(UltiEssentials.class)
class ScoreboardServiceSlotYieldTest {

    @Autowired
    private Scheduler scheduler;
    @Autowired
    private Messages messages;
    private ScoreboardService service;
    private Scoreboard mainBoard;
    private Scoreboard foreignBoard;
    private PlayerMock player;
    private TestTime time;

    @BeforeEach
    void setUp(ServerMock server) throws Exception {
        time = new TestTime(server);
        var manager = server.getScoreboardManager();
        mainBoard = manager.getMainScoreboard();
        foreignBoard = manager.getNewScoreboard();
        var config = new EssentialsConfig();
        config.setScoreboardEnabled(true);
        config.setScoreboardTitle("Title");
        config.setScoreboardLines(List.of("Line"));

        service = new ScoreboardService();
        EssentialsTestHelper.setField(service, "config", config);
        EssentialsTestHelper.setField(service, "messages", messages);
        EssentialsTestHelper.setField(service, "scheduler", scheduler);
        EssentialsTestHelper.setField(service, "manager", manager);
        player = server.addPlayer();
    }

    @AfterEach
    void tearDown() {
        service.shutdown();
        player.disconnect();
    }

    @Test
    @DisplayName("Enabling while another scoreboard holds the slot leaves that scoreboard on screen and reports the slot as taken")
    void enableYieldsToAForeignBoard() {
        player.setScoreboard(foreignBoard);

        service.enableScoreboard(player);

        assertThat(player.getScoreboard()).isSameAs(foreignBoard);
        assertThat(service.isEnabled(player)).isTrue();
        assertThat(service.isSlotTakenByAnother(player)).isTrue();
    }

    @Test
    @DisplayName("Enabling while the player is on the main scoreboard shows this sidebar")
    void enableTakesAFreeSlot() {
        player.setScoreboard(mainBoard);

        service.enableScoreboard(player);

        assertOwnSidebar();
        assertThat(service.isSlotTakenByAnother(player)).isFalse();
    }

    @Test
    @DisplayName("An update does not take the slot back while another scoreboard holds it, and shows this sidebar again once the slot is free")
    void updateWaitsForTheSlotAndThenComesBack() {
        player.setScoreboard(foreignBoard);
        service.enableScoreboard(player);

        service.updateScoreboard(player);
        assertThat(player.getScoreboard()).isSameAs(foreignBoard);

        player.setScoreboard(mainBoard);
        service.updateScoreboard(player);
        assertOwnSidebar();
    }

    @Test
    @DisplayName("/scoreboard off while another scoreboard is showing leaves that scoreboard on screen")
    void disableLeavesAForeignBoardAlone() {
        player.setScoreboard(mainBoard);
        service.enableScoreboard(player);
        player.setScoreboard(foreignBoard);

        service.disableScoreboard(player);

        assertThat(player.getScoreboard()).isSameAs(foreignBoard);
    }

    @Test
    @DisplayName("/scoreboard off while this sidebar is showing returns the player to the main scoreboard")
    void disableReturnsItsOwnBoardToMain() {
        player.setScoreboard(mainBoard);
        service.enableScoreboard(player);

        service.disableScoreboard(player);

        assertThat(player.getScoreboard()).isSameAs(mainBoard);
    }

    @Test
    @DisplayName("Shutdown leaves a player who is viewing another scoreboard on it")
    void shutdownLeavesAForeignBoardAlone() {
        player.setScoreboard(mainBoard);
        service.enableScoreboard(player);
        player.setScoreboard(foreignBoard);

        service.shutdown();

        assertThat(player.getScoreboard()).isSameAs(foreignBoard);
    }

    private void assertOwnSidebar() {
        assertThat(player.getScoreboard()).isNotSameAs(mainBoard).isNotSameAs(foreignBoard);
        assertThat(player.getScoreboard().getObjective(DisplaySlot.SIDEBAR).getName()).isEqualTo("ultiessentials");
    }

    @Nested
    @DisplayName("Start-up notice when UltiSideBar's sidebar is also enabled")
    class OtherSidebarNotice {

        @TempDir
        Path moduleFolder;

        private UltiToolsPlugin sideBar(String enabledLine) throws Exception {
            Path configFolder = moduleFolder.resolve("config");
            Files.createDirectories(configFolder);
            Files.write(configFolder.resolve("sidebar.yml"), enabledLine.getBytes(StandardCharsets.UTF_8));
            UltiToolsPlugin module = mock(UltiToolsPlugin.class);
            lenient().when(module.getPluginName()).thenReturn("UltiSideBar");
            lenient().when(module.getResourceFolderPath()).thenReturn(moduleFolder.toString());
            return module;
        }

        private org.slf4j.Logger runStartUp(List<UltiToolsPlugin> modules) throws Exception {
            org.slf4j.Logger log = mock(org.slf4j.Logger.class);
            EssentialsTestHelper.setField(service, "failureLog", log);
            PluginManager pluginManager = mock(PluginManager.class);
            when(pluginManager.getPluginList()).thenReturn(modules);
            try (var framework = mockStatic(UltiToolsPlugin.class, CALLS_REAL_METHODS)) {
                framework.when(UltiToolsPlugin::getPluginManager).thenReturn(pluginManager);
                service.init();
                verify(log, never()).info(anyString());
                time.advanceTicks(1);
            }
            return log;
        }

        @Test
        @DisplayName("Logs one line after start-up when UltiSideBar is loaded with its sidebar enabled")
        void logsWhenBothSidebarsAreEnabled() throws Exception {
            org.slf4j.Logger log = runStartUp(Collections.singletonList(sideBar("enabled: true\n")));

            verify(log, times(1)).info(MessageText.fallback(messages, "essentials.log.scoreboard_other_sidebar"));
        }

        @Test
        @DisplayName("Logs nothing when UltiSideBar's sidebar is disabled")
        void silentWhenTheOtherSidebarIsDisabled() throws Exception {
            org.slf4j.Logger log = runStartUp(Collections.singletonList(sideBar("enabled: false\n")));

            verify(log, never()).info(anyString());
        }

        @Test
        @DisplayName("Logs nothing when UltiSideBar is not loaded")
        void silentWithoutTheOtherModule() throws Exception {
            org.slf4j.Logger log = runStartUp(Collections.<UltiToolsPlugin>emptyList());

            verify(log, never()).info(anyString());
        }
    }
}
