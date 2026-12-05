package com.ultikits.plugins.essentials.config;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.listener.MotdListener;
import com.ultikits.plugins.essentials.listener.TabBarListener;
import com.ultikits.plugins.essentials.service.ScoreboardService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.config.document.ConfigDocument;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.server.ServerListPingEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.lang.classfile.ClassFile;
import java.lang.classfile.CodeModel;
import java.lang.classfile.instruction.InvokeInstruction;
import java.net.InetAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(value = UltiEssentials.class, config = @ConfigOverride(module = UltiEssentials.class,
        entity = EssentialsConfig.class, key = "features.scoreboard.auto-enable", value = "false"))
class RuntimeLayoutTest {

    @Autowired
    private UltiEssentials module;

    @Autowired
    private ScoreboardService scoreboards;

    @Autowired
    private TabBarListener tabBar;

    @Test
    void defaultsUseTheViewerLanguageInTabAndSidebarAndFallbackOnPings(ServerMock server) throws Exception {
        useClientLanguage(server, "zh");
        var before = storedLayouts();
        assertThat(before.get("essentials.yml")).isNotEmpty();
        module.reloadSelf();

        var english = show(server, "LayoutEnglish", Locale.US);
        var chinese = show(server, "LayoutChinese", Locale.SIMPLIFIED_CHINESE);
        assertThat(english.getPlayerListHeader()).isEqualTo("§6=== Server Name ===");
        assertThat(chinese.getPlayerListHeader()).isEqualTo("§6=== 服务器名称 ===");
        assertThat(chinese.getPlayerListFooter()).isEqualTo("§7在线: §e2§7/§e" + server.getMaxPlayers());
        assertThat(sidebar(english).displayName()).isEqualTo(Component.text("Server Info", NamedTextColor.GOLD, TextDecoration.BOLD));
        assertThat(sidebar(chinese).displayName()).isEqualTo(Component.text("服务器信息", NamedTextColor.GOLD, TextDecoration.BOLD));
        assertThat(sidebar(english).getScore("§7Welcome, §eLayoutEnglish").getScore()).isEqualTo(10);
        assertThat(sidebar(chinese).getScore("§7欢迎, §eLayoutChinese").getScore()).isEqualTo(10);
        assertThat(sidebar(chinese).getScore("§7").getScore()).isEqualTo(9);
        assertThat(sidebar(chinese).getScore("§ewww.example.com").getScore()).isOne();
        assertMotd(server, "欢迎来到我们的服务器!", "由 UltiTools 强力驱动");

        useClientLanguage(server, "en");
        module.reloadSelf();
        assertMotd(server, "Welcome to our server!", "Powered by UltiTools");
        assertThat(storedLayouts()).isEqualTo(before);
    }

    @Test
    void keepsCustomValuesAndBlanksAcrossLanguageChanges(ServerMock server) throws Exception {
        Map<Path, String> original = new LinkedHashMap<>();
        for (String name : List.of("essentials.yml", "tabbar.yml", "motd.yml")) {
            Path file = configFile(name);
            original.put(file, Files.readString(file));
        }
        try {
            edit("essentials.yml", Map.of("features.scoreboard.title", "&B&l<red>Operator",
                    "features.scoreboard.lines", List.of()));
            edit("tabbar.yml", Map.of("tabbar.header", "", "tabbar.footer", "&A%online%/%max%"));
            edit("motd.yml", Map.of("motd.line1", "&C<gold>Literal", "motd.line2", "", "motd.max-players", 17));
            var before = storedLayouts();
            for (String language : List.of("zh", "en")) {
                useClientLanguage(server, language);
                module.reloadSelf();
                var player = show(server, "Custom" + language, Locale.forLanguageTag(language));
                assertThat(player.getPlayerListHeader()).isEmpty();
                assertThat(player.getPlayerListFooter()).isEqualTo("§a" + server.getOnlinePlayers().size() + "/" + server.getMaxPlayers());
                assertThat(sidebar(player).displayName()).isEqualTo(Component.text("<red>Operator", NamedTextColor.AQUA, TextDecoration.BOLD));
                assertThat(sidebar(player).getScore("").isScoreSet()).isFalse();
                assertThat(sidebar(player).getScore("§ewww.example.com").isScoreSet()).isFalse();
                var ping = ping(server);
                assertThat(ping.motd().compact()).isEqualTo(Component.text("<gold>Literal\n", NamedTextColor.RED));
                assertThat(ping.getMaxPlayers()).isEqualTo(17);
                assertThat(storedLayouts()).isEqualTo(before);
            }
        } finally {
            for (var file : original.entrySet()) {
                Files.writeString(file.getKey(), file.getValue());
            }
            module.reloadSelf();
        }
    }

    @Test
    void legacyMotdStyleContinuesAcrossTheLineBreakUnlessReset(ServerMock server) throws Exception {
        Path file = configFile("motd.yml");
        String before = Files.readString(file);
        useClientLanguage(server, "zh");
        try {
            edit("motd.yml", Map.of("motd.line1", "&C&lFirst", "motd.line2", "Still styled &rReset"));
            module.reloadSelf();

            Component expected = Component.text().append(
                    Component.text("First\nStill styled ", NamedTextColor.RED, TextDecoration.BOLD),
                    Component.text("Reset")).build();
            assertThat(ping(server).motd().compact()).isEqualTo(expected.compact());

            edit("motd.yml", Map.of("motd.line1", "&6Welcome to our server!", "motd.line2", "Operator line"));
            module.reloadSelf();

            assertThat(ping(server).motd().compact())
                    .isEqualTo(Component.text("欢迎来到我们的服务器!\nOperator line", NamedTextColor.GOLD));
        } finally {
            Files.writeString(file, before);
            module.reloadSelf();
        }
    }

    @Test
    void layoutCodeDoesNotSaveConfiguration() throws Exception {
        for (Class<?> owner : List.of(UltiEssentials.class, EssentialsConfig.class, MotdConfig.class,
                TabBarConfig.class, MotdListener.class, TabBarListener.class, ScoreboardService.class)) {
            try (var bytes = owner.getResourceAsStream(owner.getSimpleName() + ".class")) {
                var calls = ClassFile.of().parse(Objects.requireNonNull(bytes).readAllBytes()).methods().stream()
                        .flatMap(method -> method.code().stream())
                        .flatMap(CodeModel::elementStream)
                        .filter(InvokeInstruction.class::isInstance)
                        .map(InvokeInstruction.class::cast)
                        .map(call -> call.name().stringValue()).toList();
                assertThat(calls).as("calls in %s", owner.getSimpleName()).isNotEmpty()
                        .doesNotContain("save", "saveOperatorChange", "saveOperatorMapEntry", "updateProperties");
            }
        }
    }

    private void edit(String name, Map<String, Object> overrides) throws Exception {
        var file = configFile(name).toFile();
        var yaml = YamlConfiguration.loadConfiguration(file);
        overrides.forEach(yaml::set);
        yaml.save(file);
    }

    private Map<String, Map<String, Object>> storedLayouts() throws Exception {
        Map<String, Map<String, Object>> result = new LinkedHashMap<>();
        for (String name : List.of("essentials.yml", "tabbar.yml", "motd.yml")) {
            result.put(name, ConfigDocument.parse(Files.readString(configFile(name))).toPlain());
        }
        return result;
    }

    private Path configFile(String name) {
        return Path.of(module.getResourceFolderPath(), "config", name);
    }

    private Player show(ServerMock server, String name, Locale locale) {
        var player = new PlayerMock(server, name) {
            @Override
            public void sendPlayerListHeaderAndFooter(Component header, Component footer) {
                var legacy = LegacyComponentSerializer.legacySection();
                setPlayerListHeaderFooter(legacy.serialize(header), legacy.serialize(footer));
            }
        };
        player.setLocale(locale);
        server.addPlayer(player);
        tabBar.updateTabBar(player);
        scoreboards.enableScoreboard(player);
        return player;
    }

    private static Objective sidebar(Player player) {
        return Objects.requireNonNull(player.getScoreboard().getObjective(DisplaySlot.SIDEBAR));
    }

    private static ServerListPingEvent ping(ServerMock server) {
        var event = new ServerListPingEvent(InetAddress.getLoopbackAddress(), Component.empty(),
                server.getOnlinePlayers().size(), server.getMaxPlayers());
        CompletableFuture.runAsync(() -> server.getPluginManager().callEvent(event)).join();
        return event;
    }

    private static void assertMotd(ServerMock server, String first, String second) {
        assertThat(ping(server).motd().compact()).isEqualTo(Component.text().append(
                Component.text(first, NamedTextColor.GOLD), Component.newline(),
                Component.text(second, NamedTextColor.GRAY)).build().compact());
    }

    private static void useClientLanguage(ServerMock server, String fallback) {
        var framework = (JavaPlugin) server.getPluginManager().getPlugin("UltiTools");
        Objects.requireNonNull(framework).getConfig().set("language", "auto");
        framework.getConfig().set("fallback-language", fallback);
    }
}
