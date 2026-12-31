package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.utils.CancelTeleports;
import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.entity.HomeData;
import com.ultikits.plugins.essentials.service.HomeService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.testkit.time.TestTime;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import com.ultikits.ultitools.text.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.Locale;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(value = UltiEssentials.class, config = @ConfigOverride(module = UltiEssentials.class,
        entity = EssentialsConfig.class, key = "features.home.teleport-warmup", value = "0"))
class HomeCommandsTest {
    @Autowired private UltiEssentials module;
    @Autowired private EssentialsConfig config;
    @Autowired private HomeService homes;
    @Autowired private Messages messages;

    private PlayerMock player;
    @Autowired private DestinationPages browser;
    private com.ultikits.ultitools.ui.UiService original;
    private ServerMock host;
    private Location destination;
    private Location elsewhere;

    @BeforeEach
    void setUp(ServerMock server) {
        host = server;
        original = browser.ui;
        browser.ui = DestinationTest.unsupported();
        player = server.addPlayer();
        player.setLocale(Locale.ENGLISH);
        var framework = server.getPluginManager().getPlugin("UltiTools");
        for (String permission : new String[]{"home", "homes", "sethome", "delhome"}) {
            player.addAttachment(framework, "ultiessentials." + permission, true);
        }
        destination = new Location(player.getWorld(), 44.5, 73, 204.5);
        elsewhere = new Location(player.getWorld(), 88.5, 72, 305.5);
        assertThat(player.teleport(destination)).isTrue();
        while (player.nextComponentMessage() != null) {
        }
    }

    @AfterEach
    void cleanUp() {
        browser.ui = original;
        config.setHomeEnabled(true);
        config.setHomeTeleportWarmup(0);
        for (HomeData home : homes.getHomes(player.getUniqueId())) {
            homes.deleteHome(player.getUniqueId(), home.getName());
        }
        player.disconnect();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "farm"})
    void createsAndTeleportsToDefaultNamedOrOnlyHome(String name) {
        String storedName = name.isEmpty() ? "home" : name;
        run(name.isEmpty() ? "sethome" : "sh " + name);
        expect("essentials.home.set", Arg.string("home", storedName));
        expect("essentials.home.count", Arg.number("current", 1), Arg.number("maximum", 3));
        assertThat(homes.getHome(player.getUniqueId(), storedName).toLocation()).isEqualTo(destination);

        assertThat(player.teleport(elsewhere)).isTrue();
        run("home");
        expect("essentials.teleport.success");
        assertThat(player.getLocation()).isEqualTo(destination);

        assertThat(player.teleport(elsewhere)).isTrue();
        run("h " + storedName);
        expect("essentials.teleport.success");
        assertThat(player.getLocation()).isEqualTo(destination);
    }

    @Test
    void replacesAHomeLocationAndDeletesThePersistedRecord() {
        assertThat(homes.setHome(player, "villa")).isEqualTo(HomeService.SetHomeResult.CREATED);
        assertThat(player.teleport(elsewhere)).isTrue();
        run("sethome Villa");
        expect("essentials.home.updated", Arg.string("home", "villa"));
        assertThat(homes.getHome(player.getUniqueId(), "villa").toLocation()).isEqualTo(elsewhere);
        assertThat(homes.getHomeCount(player.getUniqueId())).isOne();

        run("delhome Villa");
        expect("essentials.home.deleted", Arg.string("home", "villa"));
        assertThat(homes.getHomes(player.getUniqueId())).isEmpty();
        run("delhome Villa");
        expect("essentials.home.not_found");
    }

    @Test
    void refusesMissingHomesInvalidNamesAndHomesOverTheLimit() {
        run("home");
        expect("essentials.home.none");
        run("home missing");
        expect("essentials.home.not_found");
        run("sethome " + "x".repeat(33));
        expect("essentials.home.invalid_name");
        for (String name : new String[]{"one", "two", "three"}) {
            assertThat(homes.setHome(player, name)).isEqualTo(HomeService.SetHomeResult.CREATED);
        }
        run("sethome excess");
        expect("essentials.home.limit_reached");
        expect("essentials.home.hint_delhome");
        assertThat(homes.getHomeCount(player.getUniqueId())).isEqualTo(3);
    }

    @Test
    void aMissingWorldReportsTheReasonAndLeavesThePlayerInPlace() {
        HomeData row = HomeData.builder().uuid(UUID.randomUUID()).playerUuid(player.getUniqueId().toString()).name("unloaded")
                .world("not_a_loaded_world").x(10).y(70).z(20).build();
        module.getDataOperator(HomeData.class).insert(row);

        run("home unloaded");

        expect("essentials.teleport.world_not_found");
        assertThat(player.getLocation()).isEqualTo(destination);
    }

    @Test
    void aWarmupDefersMovementAndASecondRequestDoesNotStartAnother(ServerMock server) {
        config.setHomeTeleportWarmup(2);
        assertThat(homes.setHome(player, "home")).isEqualTo(HomeService.SetHomeResult.CREATED);
        assertThat(player.teleport(elsewhere)).isTrue();
        run("home");
        expect("essentials.teleport.warmup_do_not_move");
        assertThat(player.getLocation()).isEqualTo(elsewhere);
        run("home");
        expect("essentials.teleport.in_progress");

        var time = new TestTime(server);
        time.advanceTicks(40);
        expect("essentials.teleport.warmup", Arg.number("seconds", 2));
        expect("essentials.teleport.warmup", Arg.number("seconds", 1));
        assertThat(player.getLocation()).isEqualTo(elsewhere);
        time.advanceTicks(1);

        assertThat(player.getLocation()).isEqualTo(destination);
        expect("essentials.teleport.success_warmup");
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2})
    void listsThePlayersHomesWithAccurateCountsAndCoordinates(int count) {
        for (int index = 1; index <= count; index++) {
            assertThat(homes.setHome(player, "home" + index)).isEqualTo(HomeService.SetHomeResult.CREATED);
        }

        run("homes");
        DestinationTest.settle(host);

        expect("essentials.homes.layout", Arg.text("title", Text.of(messages.key("essentials.homes.header"))),
                Arg.number("count", count), Arg.number("max", 3));
        if (count == 0) {
            for (String key : new String[]{"essentials.home.none", "essentials.homes.hint_sethome"}) {
                assertThat(player.nextComponentMessage()).isEqualTo(Component.text().color(NamedTextColor.GRAY)
                        .append(messages.render(messages.key(key), player)).build());
            }
        } else {
            for (HomeData home : homes.getHomes(player.getUniqueId())) {
                expect("essentials.homes.entry", Arg.string("home", home.getName()),
                        Arg.string("world", destination.getWorld().getName()), Arg.number("x", 44),
                        Arg.number("y", 73), Arg.number("z", 204));
            }
        }
        assertThat(player.nextComponentMessage()).isEqualTo(Component.text("=".repeat(40), NamedTextColor.GOLD));
        assertThat(player.nextComponentMessage()).isNull();
    }

    @ParameterizedTest
    @CsvSource({"en, Current homes: 1/unlimited, ========== Your homes (1/unlimited) ==========",
            "zh, 当前家数量: 1/无限, ========== 你的家 (1/无限) =========="})
    void showsAnUnlimitedHomeLimitAsAWord(String language, String count, String header, ServerMock server) {
        player.addAttachment(server.getPluginManager().getPlugin("UltiTools"), "ultiessentials.home.unlimited", true);
        player.setLocale(Locale.forLanguageTag(language));

        run("sethome");
        expect("essentials.home.set", Arg.string("home", "home"));
        assertThat(plain(player.nextComponentMessage())).isEqualTo(count);

        run("homes");
        DestinationTest.settle(host);
        assertThat(plain(player.nextComponentMessage())).isEqualTo(header);
    }

    private static String plain(Component message) {
        return PlainTextComponentSerializer.plainText().serialize(message);
    }

    @ParameterizedTest
    @ValueSource(strings = {"home", "home farm", "sethome", "sethome farm", "delhome farm", "homes"})
    void disabledHomeCommandsDoNotMoveThePlayerOrWriteData(String command) {
        config.setHomeEnabled(false);

        run(command);

        expect("essentials.error.feature_disabled");
        assertThat(homes.getHomes(player.getUniqueId())).isEmpty();
        assertThat(player.getLocation()).isEqualTo(destination);
    }

    private void run(String command) {
        assertThat(player.performCommand(command)).isTrue();
    }

    private void expect(String key, Arg... args) {
        new MessageAssertions(messages).assertMessage(player, messages.key(key), args);
    }

    @Test
    void rejectedHomeReportsFailure() {
        assertThat(homes.setHome(player, "home")).isEqualTo(HomeService.SetHomeResult.CREATED);
        assertThat(player.teleport(elsewhere)).isTrue();
        try (var ignored = new CancelTeleports()) {
            run("home");
        }
        expect("essentials.teleport.failed");
    }
}
