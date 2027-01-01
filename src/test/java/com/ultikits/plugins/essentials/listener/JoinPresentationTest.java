package com.ultikits.plugins.essentials.listener;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.commands.HideCommand;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.config.TabBarConfig;
import com.ultikits.plugins.essentials.service.ScoreboardService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import com.ultikits.ultitools.testkit.time.TestTime;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Scoreboard;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(value = UltiEssentials.class, config = {
        @ConfigOverride(module = UltiEssentials.class, entity = EssentialsConfig.class,
                key = "features.scoreboard.enabled", value = "true"),
        @ConfigOverride(module = UltiEssentials.class, entity = EssentialsConfig.class,
                key = "features.scoreboard.auto-enable", value = "true"),
        @ConfigOverride(module = UltiEssentials.class, entity = EssentialsConfig.class,
                key = "features.nameprefix.enabled", value = "true"),
        @ConfigOverride(module = UltiEssentials.class, entity = EssentialsConfig.class,
                key = "features.nameprefix.prefix-format", value = "'&A%player_name%'"),
        @ConfigOverride(module = UltiEssentials.class, entity = EssentialsConfig.class,
                key = "features.nameprefix.update-interval", value = "60"),
        @ConfigOverride(module = UltiEssentials.class, entity = EssentialsConfig.class,
                key = "features.tab-bar.enabled", value = "true"),
        @ConfigOverride(module = UltiEssentials.class, entity = TabBarConfig.class,
                key = "tabbar.header", value = "'Online: %online%/%max%'"),
        @ConfigOverride(module = UltiEssentials.class, entity = TabBarConfig.class,
                key = "tabbar.footer", value = "'Players: %online%'")
})
class JoinPresentationTest {
    @Autowired
    private EssentialsConfig config;

    @Autowired
    private ScoreboardService scoreboards;

    private final List<TabPlayer> joined = new ArrayList<>();
    private ServerMock server;
    private TestTime time;
    private Scoreboard main;

    @BeforeEach
    void setUp(ServerMock server) {
        this.server = server;
        if (server.getWorlds().isEmpty()) {
            server.addSimpleWorld("presentation_world");
        }
        main = server.getScoreboardManager().getMainScoreboard();
        time = new TestTime(server);
    }

    @AfterEach
    void disconnectAndRestoreFeatureSwitches() {
        joined.stream().filter(PlayerMock::isOnline).forEach(PlayerMock::disconnect);
        config.setScoreboardEnabled(true);
        config.setScoreboardAutoEnable(true);
        config.setNamePrefixEnabled(true);
        config.setTabBarEnabled(true);
    }

    @Test
    void realJoinUpdatesTabThenPrefixAndSidebarAtTheirOwnDelays() {
        TabPlayer player = join("Presentation");
        time.advanceTicks(2);

        assertThat(player.headers).containsExactly(Component.text("Online: 1/" + server.getMaxPlayers()));
        assertThat(player.footers).containsExactly(Component.text("Players: 1"));
        assertThat(main.getEntryTeam(player.getName())).isNull();
        assertThat(player.getScoreboard().getObjective(DisplaySlot.SIDEBAR)).isNull();
        time.advanceTicks(7);
        assertThat(main.getEntryTeam(player.getName())).isNull();
        time.advanceTicks(1);
        assertThat(main.getEntryTeam(player.getName()).prefix())
                .isEqualTo(Component.text(player.getName(), NamedTextColor.GREEN));
        time.advanceTicks(9);
        assertThat(player.getScoreboard().getObjective(DisplaySlot.SIDEBAR)).isNull();
        time.advanceTicks(1);

        assertThat(player.getScoreboard().getObjective(DisplaySlot.SIDEBAR).getName()).isEqualTo("ultiessentials");
        assertThat(scoreboards.isEnabled(player)).isTrue();

        assertThat(player.disconnect()).isTrue();

        assertThat(main.getEntryTeam(player.getName())).isNull();
        assertThat(player.getScoreboard()).isSameAs(main);
        assertThat(scoreboards.isEnabled(player)).isFalse();
    }

    @Test
    void refreshesEveryoneOncePerBurstAndExcludesDepartedPlayers() {
        TabPlayer first = join("First");
        time.advanceTicks(2);
        TabPlayer second = join("Second");
        TabPlayer transientPlayer = join("Transient");
        assertThat(transientPlayer.disconnect()).isTrue();
        time.advanceTicks(3);

        int max = server.getMaxPlayers();
        assertThat(first.headers).containsExactly(Component.text("Online: 1/" + max), Component.text("Online: 2/" + max));
        assertThat(second.headers).containsExactly(Component.text("Online: 2/" + max));
        assertThat(transientPlayer.headers).isEmpty();

        assertThat(second.disconnect()).isTrue();
        time.advanceTicks(3);
        assertThat(first.footers).containsExactly(Component.text("Players: 1"),
                Component.text("Players: 2"), Component.text("Players: 1"));
        assertThat(second.footers).containsExactly(Component.text("Players: 2"));
    }

    @Test
    void disablingTabSuppressesPendingRefreshAndSubsequentQuits() {
        TabPlayer first = join("First");
        time.advanceTicks(2);
        TabPlayer second = join("Second");
        config.setTabBarEnabled(false);
        time.advanceTicks(3);
        assertThat(second.disconnect()).isTrue();
        time.advanceTicks(3);

        assertThat(first.footers).containsExactly(Component.text("Players: 1"));
        assertThat(second.footers).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({"false, true", "true, false"})
    void neitherSidebarSwitchOnItsOwnEnablesTheSidebar(boolean enabled, boolean autoEnable) {
        config.setScoreboardEnabled(enabled);
        config.setScoreboardAutoEnable(autoEnable);
        config.setNamePrefixEnabled(false);
        config.setTabBarEnabled(false);
        TabPlayer player = join("DisabledView");

        time.advanceTicks(20);

        assertThat(player.getScoreboard().getObjective(DisplaySlot.SIDEBAR)).isNull();
        assertThat(scoreboards.isEnabled(player)).isFalse();
        assertThat(main.getEntryTeam(player.getName())).isNull();
        assertThat(player.headers).isEmpty();
        assertThat(player.footers).isEmpty();
    }

    @Test
    void leavingBeforeEitherDelayDoesNotRecreateTheRemovedState() {
        TabPlayer player = join("LeavesEarly");
        var framework = server.getPluginManager().getPlugin("UltiTools");
        player.addAttachment(framework, "ultiessentials.hide", true);
        assertThat(player.performCommand("hide")).isTrue();
        assertThat(HideCommand.isHidden(player)).isTrue();

        assertThat(player.disconnect()).isTrue();
        time.advanceTicks(20);

        assertThat(HideCommand.isHidden(player)).isFalse();
        assertThat(main.getEntryTeam(player.getName())).isNull();
        assertThat(scoreboards.isEnabled(player)).isFalse();
        assertThat(player.getScoreboard().getObjective(DisplaySlot.SIDEBAR)).isNull();
    }

    private TabPlayer join(String name) {
        var player = new TabPlayer(server, name);
        player.setLocale(Locale.ENGLISH);
        joined.add(player);
        server.addPlayer(player);
        return player;
    }

    private static final class TabPlayer extends PlayerMock {
        private final List<Component> headers = new ArrayList<>();
        private final List<Component> footers = new ArrayList<>();

        private TabPlayer(ServerMock server, String name) {
            super(server, name);
        }

        @Override
        public void sendPlayerListHeaderAndFooter(Component header, Component footer) {
            headers.add(header);
            footers.add(footer);
        }
    }
}
