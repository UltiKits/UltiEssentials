package com.ultikits.plugins.essentials.service;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.utils.EssentialsTestHelper;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.scheduling.Scheduler;
import com.ultikits.ultitools.scheduling.TaskHandle;
import com.ultikits.ultitools.scheduling.TaskState;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.text.Messages;
import me.clip.placeholderapi.PlaceholderAPI;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

@UltiToolsTest(UltiEssentials.class)
class ScoreboardServiceBehaviorTest {
    @Autowired
    private Scheduler scheduler;
    @Autowired
    private Messages messages;
    private ScoreboardService service;
    private EssentialsConfig config;
    private PlayerMock player;

    @BeforeEach
    void configureService(ServerMock server) throws Exception {
        player = server.addPlayer();
        config = new EssentialsConfig();
        config.setScoreboardTitle("Title");
        config.setScoreboardLines(List.of("Line"));
        service = new ScoreboardService();
        EssentialsTestHelper.setField(service, "config", config);
        EssentialsTestHelper.setField(service, "messages", messages);
        EssentialsTestHelper.setField(service, "scheduler", scheduler);
        EssentialsTestHelper.setField(service, "manager", server.getScoreboardManager());
    }

    @AfterEach
    void quit() {
        service.shutdown();
        player.disconnect();
    }

    @ParameterizedTest
    @CsvSource({"true, true, true", "false, true, false", "true, false, false"})
    void startsTheTaskOnlyWithTheFeatureAndManagerPresent(boolean enabled, boolean managerPresent, boolean running)
            throws Exception {
        config.setScoreboardEnabled(enabled);
        try (var bukkit = mockStatic(Bukkit.class, CALLS_REAL_METHODS)) {
            if (!managerPresent) {
                bukkit.when(Bukkit::getScoreboardManager).thenReturn(null);
            }
            service.init();
        }

        var task = (TaskHandle) EssentialsTestHelper.getField(service, "updateTask");
        if (running) {
            assertThat(task).isNotNull();
            assertThat(task.state()).isEqualTo(TaskState.SCHEDULED);
        } else {
            assertThat(task).isNull();
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  ", "&bMy Server"})
    void showsTheExactRuntimeTitleAndCanDrawNoLines(String title) {
        config.setScoreboardTitle(title);
        config.setScoreboardLines(List.of());

        service.enableScoreboard(player);

        assertThat(shown().displayName()).isEqualTo(LegacyComponentSerializer.legacyAmpersand().deserialize(title));
        assertThat(scoredEntries()).isEmpty();
    }

    @Test
    void preservesTwoEqualLinesAsDistinctEntries() {
        var entries = entries("Same Line", "Same Line");

        assertThat(entries).hasSize(2).contains("Same Line");
        assertThat(entries).anyMatch(entry -> !entry.equals("Same Line") && entry.startsWith("Same Line§"));
        assertThat(shown().getScore("Same Line").getScore()).isEqualTo(2);
    }

    @Test
    void truncatesLongLinesBeforeMakingEntriesDistinct() {
        String longLine = "This line is exactly long enough to exceed forty characters";
        assertThat(entries(longLine)).containsExactly(longLine.substring(0, 40));
        service.disableScoreboard(player);

        var entries = entries(longLine + "A", longLine + "B");

        assertThat(entries).hasSize(2).contains(longLine.substring(0, 40));
        assertThat(entries).allMatch(entry -> entry.length() <= 40);
    }

    @Test
    void delegatesExternalPlaceholdersAfterFillingItsOwn(ServerMock server) {
        var other = server.addPlayer();
        config.setScoreboardTitle("%external_title%");
        config.setScoreboardLines(List.of("Online: %online_players%/%max_players%", "Food: %player_food%", "Rank: %vault_rank%"));
        var plugins = mock(PluginManager.class);
        when(plugins.getPlugin("PlaceholderAPI")).thenReturn(mock(Plugin.class));
        try (var bukkit = mockStatic(Bukkit.class, CALLS_REAL_METHODS);
             var papi = mockStatic(PlaceholderAPI.class)) {
            bukkit.when(Bukkit::getPluginManager).thenReturn(plugins);
            papi.when(() -> PlaceholderAPI.setPlaceholders(eq(player), anyString())).thenAnswer(call ->
                    call.<String>getArgument(1).replace("%external_title%", "PAPI-RESOLVED").replace("%vault_rank%", "VIP"));

            service.enableScoreboard(player);

            assertThat(shown().displayName()).isEqualTo(Component.text("PAPI-RESOLVED"));
            assertThat(scoredEntries()).containsExactlyInAnyOrder(
                    "Online: 2/" + server.getMaxPlayers(), "Food: " + player.getFoodLevel(), "Rank: VIP");
        } finally {
            other.disconnect();
        }
    }

    @Test
    void doesNotReparseABuiltInReplacementAsAnotherPlaceholder(ServerMock server) {
        var world = server.addSimpleWorld("%player_name%");
        assertThat(player.teleport(world.getSpawnLocation())).isTrue();

        assertThat(entries("World: %player_world%")).containsExactly("World: %player_name%");
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void switchingTheFeatureOnOnlyShowsTheSidebarWhenAutoEnableIsSet(boolean autoEnable) {
        config.setScoreboardAutoEnable(autoEnable);

        service.reload();

        assertThat(service.isEnabled(player)).isEqualTo(autoEnable);
        assertThat(player.getScoreboard().getObjective(DisplaySlot.SIDEBAR) != null).isEqualTo(autoEnable);
    }

    private Objective shown() {
        Objective sidebar = player.getScoreboard().getObjective(DisplaySlot.SIDEBAR);
        assertThat(sidebar).isNotNull();
        return sidebar;
    }

    private Set<String> entries(String... lines) {
        config.setScoreboardLines(List.of(lines));
        service.enableScoreboard(player);
        return scoredEntries();
    }

    private Set<String> scoredEntries() {
        try {
            @SuppressWarnings("unchecked")
            var scores = (Map<String, Score>) EssentialsTestHelper.getField(shown(), "scores");
            return scores.entrySet().stream().filter(entry -> entry.getValue().isScoreSet())
                    .map(Map.Entry::getKey).collect(Collectors.toSet());
        } catch (Exception failure) {
            throw new AssertionError("Cannot read MockBukkit objective scores", failure);
        }
    }
}
