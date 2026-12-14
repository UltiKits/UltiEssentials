package com.ultikits.plugins.essentials.service;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.utils.EssentialsTestHelper;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.scheduling.Scheduler;
import com.ultikits.ultitools.scheduling.TaskHandle;
import com.ultikits.ultitools.scheduling.TaskState;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.time.TestTime;
import com.ultikits.ultitools.text.Messages;
import me.clip.placeholderapi.PlaceholderAPI;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

@UltiToolsTest(UltiEssentials.class)
class NamePrefixServiceBehaviorTest {
    @Autowired
    private Messages messages;
    @Autowired
    private Scheduler scheduler;
    private NamePrefixService service;
    private EssentialsConfig config;
    private Scoreboard main;
    private PlayerMock player;
    private TestTime time;

    @BeforeEach
    void setUp(ServerMock server) throws Exception {
        config = new EssentialsConfig();
        config.setNamePrefixEnabled(true);
        config.setNamePrefixFormat("&aPrefix ");
        config.setNameSuffixFormat(" Suffix");
        service = new NamePrefixService();
        EssentialsTestHelper.setField(service, "config", config);
        EssentialsTestHelper.setField(service, "messages", messages);
        EssentialsTestHelper.setField(service, "scheduler", scheduler);
        main = server.getScoreboardManager().getMainScoreboard();
        time = new TestTime(server);
        player = server.addPlayer();
    }

    @AfterEach
    void quit() {
        service.shutdown();
        player.disconnect();
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void onlyStartsTheTaskWhenEnabled(boolean enabled) throws Exception {
        config.setNamePrefixEnabled(enabled);
        service.init();

        if (enabled) {
            assertThat(updateTask().state()).isEqualTo(TaskState.SCHEDULED);
        } else {
            assertThat(updateTask()).isNull();
            service.updatePlayer(player);
        }
        time.advanceTicks(19);
        assertThat(main.getEntryTeam(player.getName())).isNull();
        time.advanceTicks(1);
        assertThat(main.getEntryTeam(player.getName()) != null).isEqualTo(enabled);
    }

    @Test
    void matchingUuidPrefixesKeepIndependentTitles(ServerMock server) {
        PlayerMock first = new PlayerMock(server, "First", new UUID(0, 1));
        PlayerMock second = new PlayerMock(server, "Second", new UUID(0, 2));
        config.setNamePrefixFormat("[%player_name%]");
        config.setNameSuffixFormat("-%player_name%");
        service.init();
        service.updatePlayer(first);
        service.updatePlayer(second);

        Team one = main.getEntryTeam("First");
        Team two = main.getEntryTeam("Second");
        assertThat(one).isNotSameAs(two);
        assertThat(one.prefix()).isEqualTo(Component.text("[First]"));
        assertThat(one.suffix()).isEqualTo(Component.text("-First"));
        assertThat(two.prefix()).isEqualTo(Component.text("[Second]"));
        assertThat(two.suffix()).isEqualTo(Component.text("-Second"));
        service.removePlayer(first);
        assertThat(two.getEntries()).containsExactly("Second");
    }

    @Test
    void createsUpdatesAndReusesThePlayersTeam() {
        service.init();
        service.updatePlayer(player);

        Team team = main.getEntryTeam(player.getName());
        assertThat(team.prefix()).isEqualTo(Component.text("Prefix ", net.kyori.adventure.text.format.NamedTextColor.GREEN));
        assertThat(team.suffix()).isEqualTo(Component.text(" Suffix"));
        assertThat(team.getEntries()).containsExactly(player.getName());
        config.setNamePrefixFormat("New");
        service.updatePlayer(player);

        assertThat(main.getEntryTeam(player.getName())).isSameAs(team);
        assertThat(team.getEntries()).containsExactly(player.getName());
        assertThat(team.prefix()).isEqualTo(Component.text("New"));
    }

    @Test
    void usesAnExistingTeamWithoutReplacingItOrDroppingOtherEntries() {
        Team team = main.registerNewTeam("up_" + player.getUniqueId());
        team.addEntry(player.getName());
        team.addEntry("Other");
        service.init();
        service.updatePlayer(player);

        assertThat(main.getEntryTeam(player.getName())).isSameAs(team);
        assertThat(team.getEntries()).containsExactlyInAnyOrder(player.getName(), "Other");

        service.removePlayer(player);
        assertThat(team.getEntries()).containsExactlyInAnyOrder(player.getName(), "Other");

        service.updatePlayer(player);
        service.reload();
        assertThat(team.getEntries()).containsExactlyInAnyOrder(player.getName(), "Other");
    }

    @Test
    void truncatesBothPrefixAndSuffixToExactlySixtyFourCharacters() {
        config.setNamePrefixFormat("p".repeat(100));
        config.setNameSuffixFormat("s".repeat(100));
        service.init();
        service.updatePlayer(player);

        Team team = main.getEntryTeam(player.getName());
        assertThat(team.prefix()).isEqualTo(Component.text("p".repeat(64)));
        assertThat(team.suffix()).isEqualTo(Component.text("s".repeat(64)));
    }

    @Test
    void fillsOwnPlaceholdersBeforeDelegatingToPlaceholderApi() {
        config.setNamePrefixFormat("[%player_name%] %vault_rank% ");
        service.init();
        var plugins = mock(PluginManager.class);
        when(plugins.getPlugin("PlaceholderAPI")).thenReturn(mock(Plugin.class));
        try (var bukkit = mockStatic(Bukkit.class, CALLS_REAL_METHODS); var papi = mockStatic(PlaceholderAPI.class)) {
            bukkit.when(Bukkit::getPluginManager).thenReturn(plugins);
            papi.when(() -> PlaceholderAPI.setPlaceholders(eq(player), anyString())).thenAnswer(call ->
                    call.<String>getArgument(1).replace("%vault_rank%", "VIP"));

            service.updatePlayer(player);

            papi.verify(() -> PlaceholderAPI.setPlaceholders(player, "[" + player.getName() + "] %vault_rank% "));
            assertThat(main.getEntryTeam(player.getName()).prefix())
                    .isEqualTo(Component.text("[" + player.getName() + "] VIP "));
        }
    }

    @Test
    void restoresRemovedTeamOnNextRefresh() {
        config.setNamePrefixUpdateInterval(5);
        service.init();
        time.advanceTicks(20);
        Team original = main.getEntryTeam(player.getName());
        String name = original.getName();
        original.unregister();

        time.advanceTicks(100);

        Team restored = main.getTeam(name);
        assertThat(restored).isNotNull().isNotSameAs(original);
        assertThat(restored.hasEntry(player.getName())).isTrue();
        assertThat(restored.prefix()).isEqualTo(Component.text("Prefix ", net.kyori.adventure.text.format.NamedTextColor.GREEN));
        assertThat(restored.suffix()).isEqualTo(Component.text(" Suffix"));
    }

    @Test
    void removesTheEntryButLeavesItsTeamRegistered() {
        service.init();
        service.removePlayer(player);
        assertThat(main.getEntryTeam(player.getName())).isNull();
        service.updatePlayer(player);
        Team team = main.getEntryTeam(player.getName());

        service.removePlayer(player);

        assertThat(main.getEntryTeam(player.getName())).isNull();
        assertThat(main.getTeam(team.getName())).isSameAs(team);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void keepsOtherEntriesAfterPlayerQuits(boolean reload) {
        service.init();
        service.updatePlayer(player);
        Team team = main.getEntryTeam(player.getName());
        team.addEntry("Other");

        service.removePlayer(player);
        assertThat(team.getEntries()).containsExactly("Other");

        if (reload) {
            service.reload();
        } else {
            service.shutdown();
        }
        assertThat(main.getTeam(team.getName())).isSameAs(team);
        assertThat(team.getEntries()).containsExactly("Other");
    }

    @Test
    void recreatesTeamOnFirstUpdateAfterQuitAndTeamRemoval() {
        service.init();
        service.updatePlayer(player);
        Team team = main.getEntryTeam(player.getName());
        String name = team.getName();
        team.addEntry("Other");
        service.removePlayer(player);
        team.unregister();

        service.updatePlayer(player);

        Team recreated = main.getEntryTeam(player.getName());
        assertThat(recreated.getName()).isEqualTo(name);
        assertThat(recreated.prefix()).isEqualTo(Component.text("Prefix ", net.kyori.adventure.text.format.NamedTextColor.GREEN));
    }

    @Test
    void quitBeforeJoinUpdateIgnoresRemovedTeam() {
        service.init();
        service.updatePlayer(player);
        Team team = main.getEntryTeam(player.getName());
        team.addEntry("Other");
        service.removePlayer(player);
        team.unregister();

        service.removePlayer(player);

        assertThat(main.getEntryTeam(player.getName())).isNull();
    }

    @Test
    void shutdownCancelsTheCurrentTaskAndPreventsALateJoinUpdate() throws Exception {
        service.shutdown();
        service.reload();
        service.updatePlayer(player);
        var task = updateTask();
        var team = main.getEntryTeam(player.getName());

        service.shutdown();
        service.updatePlayer(player);
        time.advanceTicks(40);

        assertThat(task.state()).isEqualTo(TaskState.CANCELLED);
        assertThat(main.getEntryTeam(player.getName())).isNull();
        assertThat(main.getTeam(team.getName())).isSameAs(team);
        assertThat(team.getEntries()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void reloadStartsANewTaskOnlyIfTheFeatureIsEnabled(boolean enabled) throws Exception {
        service.init();
        var previous = updateTask();
        config.setNamePrefixEnabled(enabled);

        service.reload();
        time.advanceTicks(20);

        assertThat(previous.state()).isEqualTo(TaskState.CANCELLED);
        if (enabled) {
            assertThat(updateTask()).isNotSameAs(previous);
            assertThat(main.getEntryTeam(player.getName())).isNotNull();
        } else {
            assertThat(updateTask()).isNull();
            assertThat(main.getEntryTeam(player.getName())).isNull();
        }
    }

    private TaskHandle updateTask() throws Exception {
        return (TaskHandle) EssentialsTestHelper.getField(service, "updateTask");
    }
}
