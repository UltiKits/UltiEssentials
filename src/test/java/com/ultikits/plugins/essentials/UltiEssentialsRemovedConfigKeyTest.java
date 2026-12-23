package com.ultikits.plugins.essentials;

import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.config.RemovedConfigKeys;
import com.ultikits.plugins.essentials.config.TabBarConfig;
import com.ultikits.plugins.essentials.listener.TabBarListener;
import com.ultikits.plugins.essentials.service.ScoreboardService;
import com.ultikits.ultitools.UltiTools;
import com.ultikits.ultitools.abstracts.AbstractConfigEntity;
import com.ultikits.ultitools.annotations.ConfigEntry;
import com.ultikits.ultitools.config.document.ConfigDocument;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.text.Messages;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(UltiEssentials.class)
@Timeout(25)
class UltiEssentialsRemovedConfigKeyTest {
    private static final String WILD_COOLDOWN = "features.wild.cooldown";
    private static final String RECALL_ENABLED = "features.recall.enabled";
    private static final String SCOREBOARD_TITLE = "features.scoreboard.title";
    private static final String SCOREBOARD_LINES = "features.scoreboard.lines";
    private static final String TITLE_ZH = "&6&l服务器信息";

    private ServerMock server;
    private UltiTools framework;
    private Path configFile;
    private Path tabBarFile;
    private String originalEssentials;
    private String originalTabBar;
    private final List<LogRecord> records = new ArrayList<>();
    private final Logger configurationLogger = Logger.getLogger(AbstractConfigEntity.class.getName());
    private final Handler capture = new Handler() {
        @Override
        public void publish(LogRecord record) {
            records.add(record);
        }

        @Override
        public void flush() {
        }

        @Override
        public void close() {
        }
    };

    @BeforeEach
    void setUp(ServerMock server) throws Exception {
        this.server = server;
        framework = (UltiTools) server.getPluginManager().getPlugin("UltiTools");
        framework.getConfig().set("language", "auto");
        framework.getConfig().set("fallback-language", "en");
        var folder = Path.of(module().getResourceFolderPath(), "config");
        configFile = folder.resolve("essentials.yml");
        tabBarFile = folder.resolve("tabbar.yml");
        originalEssentials = Files.readString(configFile);
        originalTabBar = Files.readString(tabBarFile);
        server.getLogger().addHandler(capture);
        framework.getLogger().addHandler(capture);
        configurationLogger.addHandler(capture);
    }

    @AfterEach
    void resetConfiguration() throws Exception {
        server.getLogger().removeHandler(capture);
        framework.getLogger().removeHandler(capture);
        configurationLogger.removeHandler(capture);
        framework.getConfig().set("fallback-language", "en");
        Files.writeString(tabBarFile, originalTabBar);
        boot(originalEssentials);
    }

    @Test
    void declaresBothLiveSettingsAndWritesTheirFreshDefaults() throws Exception {
        assertThat(Arrays.stream(EssentialsConfig.class.getDeclaredFields())
                .map(field -> field.getAnnotation(ConfigEntry.class)).filter(Objects::nonNull).map(ConfigEntry::path))
                .contains(WILD_COOLDOWN, RECALL_ENABLED, "features.wild.enabled", "features.ban.broadcast-ban");

        boot("");
        var written = saved(configFile);
        assertThat(written.contains("features.wild.enabled")).isTrue();
        assertThat(written.contains(WILD_COOLDOWN)).isTrue();
        assertThat(written.contains(RECALL_ENABLED)).isTrue();
        assertThat(written.getBoolean(RECALL_ENABLED)).isTrue();
        assertNoModuleWarnings();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "features:\n  wild:\n    cooldown: 5\n",
            "features:\n  wild:\n    cooldown: 5\n  recall:\n    enabled: true\n",
            "features:\n  wild:\n    enabled: false\n  ban:\n    broadcast-ban: false\n",
            "features:\n  recall:\n    enabled:\n"
    })
    void liveAndUnsetKeysDoNotProduceRemovedKeyWarnings(String yaml) throws Exception {
        boot(yaml);
        assertNoModuleWarnings();
        if (yaml.contains("cooldown: 5")) {
            assertThat(saved(configFile).getInt(WILD_COOLDOWN)).isEqualTo(5);
        }
        if (yaml.contains("enabled: true")) {
            assertThat(saved(configFile).getBoolean(RECALL_ENABLED)).isTrue();
        }
    }

    @Test
    void reloadChangesTheRegisteredRecallCommandAndPreservesLegacyFalse() throws Exception {
        boot("features:\n  recall:\n    enabled: false # operator choice\n");
        assertNoModuleWarnings();
        assertThat(config().isRecallEnabled()).isFalse();
        assertThat(saved(configFile).getBoolean(RECALL_ENABLED)).isFalse();
        assertThat(Files.readString(configFile)).contains("enabled: false # operator choice");
        var sender = player("RecallModerator", Locale.US);
        try {
            assertRecallReply(sender, "essentials.error.feature_disabled");
            reload("features:\n  recall:\n    enabled: true\n");
            assertThat(config().isRecallEnabled()).isTrue();
            assertRecallReply(sender, "essentials.error.player_not_found_or_offline");
            reload("features:\n  recall:\n    enabled: false\n");
            assertThat(config().isRecallEnabled()).isFalse();
            assertThat(saved(configFile).getBoolean(RECALL_ENABLED)).isFalse();
            assertRecallReply(sender, "essentials.error.feature_disabled");
        } finally {
            sender.disconnect();
        }
    }

    @Test
    void addingAndRemovingRecallBetweenReloadsDoesNotReportItRemoved() throws Exception {
        boot("");
        assertNoModuleWarnings();
        reload(Files.readString(configFile));
        reload("features:\n  recall:\n    enabled: true\n");
        reload("features:\n  wild:\n    enabled: true\n");
        assertThat(config().isRecallEnabled()).isTrue();
    }

    @Test
    void unavailableConfigurationIsDiagnosedRatherThanReportingARemovedKey() {
        assertThat(RemovedConfigKeys.warningsFor(null, messages())).singleElement().asString()
                .contains("UltiEssentials", "config/essentials.yml", "could not read");
    }

    @Test
    void malformedFileDoesNotProduceRemovedKeyWarnings() throws Exception {
        var broken = "features:\n  recall:\n    enabled: [unclosed\n";
        restart(broken);
        assertThat(records).anyMatch(record -> record.getMessage().contains("invalid YAML"))
                .noneMatch(record -> record.getMessage().contains(RECALL_ENABLED));
        assertThat(Files.readString(configFile)).isEqualTo(broken);
    }

    @Test
    void unreadableFileDoesNotProduceRemovedKeyWarnings() throws Exception {
        framework.getPluginManager().unregister(module());
        Files.writeString(configFile, "features:\n  recall:\n    enabled: false\n");
        assertThat(configFile.toFile().setReadable(false, false)).isTrue();
        try {
            assertThat(Files.isReadable(configFile)).isFalse();
            records.clear();
            framework.getPluginManager().register(UltiEssentials.class);
            assertThat(records).anyMatch(record -> record.getMessage().contains("AccessDeniedException"))
                    .noneMatch(record -> record.getMessage().contains(RECALL_ENABLED));
        } finally {
            assertThat(configFile.toFile().setReadable(true, false)).isTrue();
        }
    }

    @Test
    void blankScoreboardTitleStillRefusesRegistration() throws Exception {
        assertThat(restart("features:\n  scoreboard:\n    title: \"\"\n")).isFalse();
        assertThat(records).anyMatch(record -> record.getMessage().contains("scoreboardTitle"));
        assertThat(saved(configFile).getString(SCOREBOARD_TITLE)).isEmpty();
    }

    @Test
    void retainsCustomScoreboardTitleAndEmptyLines() throws Exception {
        boot("features:\n  scoreboard:\n    title: '&bMy Server'\n    lines: []\n");
        assertNoModuleWarnings();
        assertThat(config().getScoreboardTitle()).isEqualTo("&bMy Server");
        assertThat(config().getScoreboardLines()).isEmpty();
        assertThat(saved(configFile).getString(SCOREBOARD_TITLE)).isEqualTo("&bMy Server");
        assertThat(saved(configFile).getStringList(SCOREBOARD_LINES)).isEmpty();
    }

    @Test
    void showsOldShippedScoreboardTitleAndLinesInEitherLanguageWithoutWritingThemBack() throws Exception {
        var shippedLines = List.of("&7欢迎, &e%player_name%", "&7", "&6在线玩家: &f%online_players%/%max_players%",
                "&6当前世界: &f%player_world%", "&7", "&6生命值: &c%player_health%", "&6饥饿值: &a%player_food%",
                "&6等级: &e%player_level%", "&7", "&ewww.example.com");
        var yaml = saved(configFile);
        yaml.set(SCOREBOARD_TITLE, TITLE_ZH);
        yaml.set(SCOREBOARD_LINES, shippedLines);
        yaml.set("features.scoreboard.auto-enable", false);
        boot(yaml.saveToString());
        assertNoModuleWarnings();
        assertThat(config().getScoreboardTitle()).isEqualTo(TITLE_ZH);
        assertThat(config().getScoreboardLines()).containsExactlyElementsOf(shippedLines);
        var english = player("LayoutEnglish", Locale.US);
        var chinese = player("LayoutChinese", Locale.SIMPLIFIED_CHINESE);
        try {
            assertThat(sidebar(english).displayName())
                    .isEqualTo(Component.text("Server Info", NamedTextColor.GOLD, TextDecoration.BOLD));
            assertThat(sidebar(chinese).displayName())
                    .isEqualTo(Component.text("服务器信息", NamedTextColor.GOLD, TextDecoration.BOLD));
            assertThat(sidebar(english).getScore("§7Welcome, §eLayoutEnglish").isScoreSet()).isTrue();
            assertThat(sidebar(chinese).getScore("§7欢迎, §eLayoutChinese").isScoreSet()).isTrue();
        } finally {
            english.disconnect();
            chinese.disconnect();
        }
        String before = Files.readString(configFile);
        framework.getConfig().set("fallback-language", "zh");
        boot(before);
        assertNoModuleWarnings();
        assertThat(ConfigDocument.parse(Files.readString(configFile)).toPlain())
                .isEqualTo(ConfigDocument.parse(before).toPlain());
        assertThat(saved(configFile).getString(SCOREBOARD_TITLE)).isEqualTo(TITLE_ZH);
        assertThat(saved(configFile).getStringList(SCOREBOARD_LINES)).containsExactlyElementsOf(shippedLines);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void showsOldShippedTabTextInTheViewerLanguageAndRetainsBlankText(boolean blank) throws Exception {
        String header = blank ? "" : "&6=== 服务器名称 ===";
        String footer = blank ? "" : "&7在线: &e%online%&7/&e%max%";
        var original = Files.readString(tabBarFile);
        try {
            var tab = saved(tabBarFile);
            tab.set("tabbar.header", header);
            tab.set("tabbar.footer", footer);
            tab.save(tabBarFile.toFile());
            boot(Files.readString(configFile));
            assertNoModuleWarnings();
            var config = module().getBeanRegistry().getBean(TabBarConfig.class);
            assertThat(config.getHeader()).isEqualTo(header);
            assertThat(config.getFooter()).isEqualTo(footer);
            var viewer = new PlayerMock(server, "TabViewer") {
                @Override
                public void sendPlayerListHeaderAndFooter(Component headline, Component footline) {
                    var legacy = LegacyComponentSerializer.legacySection();
                    setPlayerListHeaderFooter(legacy.serialize(headline), legacy.serialize(footline));
                }
            };
            viewer.setLocale(Locale.US);
            server.addPlayer(viewer);
            try {
                module().getBeanRegistry().getBean(TabBarListener.class).updateTabBar(viewer);
                assertThat(viewer.getPlayerListHeader()).isEqualTo(blank ? "" : "§6=== Server Name ===");
                assertThat(viewer.getPlayerListFooter()).isEqualTo(blank ? "" : "§7Online: §e1§7/§e" + server.getMaxPlayers());
            } finally {
                viewer.disconnect();
            }
            assertThat(saved(tabBarFile).getString("tabbar.header")).isEqualTo(header);
            assertThat(saved(tabBarFile).getString("tabbar.footer")).isEqualTo(footer);
        } finally {
            Files.writeString(tabBarFile, original);
        }
    }

    private UltiEssentials module() {
        return framework.getPluginManager().getPluginList().stream()
                .filter(UltiEssentials.class::isInstance).map(UltiEssentials.class::cast).findFirst().orElseThrow();
    }

    private EssentialsConfig config() {
        return module().getBeanRegistry().getBean(EssentialsConfig.class);
    }

    private Messages messages() {
        return module().getBeanRegistry().getBean(Messages.class);
    }

    private boolean restart(String yaml) throws Exception {
        framework.getPluginManager().getPluginList().stream().filter(UltiEssentials.class::isInstance).findFirst()
                .ifPresent(framework.getPluginManager()::unregister);
        Files.writeString(configFile, yaml);
        records.clear();
        return framework.getPluginManager().register(UltiEssentials.class);
    }

    private void boot(String yaml) throws Exception {
        assertThat(restart(yaml)).withFailMessage(() -> records.stream().map(LogRecord::getMessage).toList().toString())
                .isTrue();
    }

    private void reload(String yaml) throws Exception {
        Files.writeString(configFile, yaml);
        records.clear();
        module().reloadSelf();
        assertNoModuleWarnings();
    }

    private void assertNoModuleWarnings() {
        assertThat(records).noneMatch(record -> record.getLevel().intValue() >= Level.WARNING.intValue()
                && record.getMessage().contains("[UltiEssentials]"));
    }

    private PlayerMock player(String name, Locale locale) {
        if (server.getWorlds().isEmpty()) {
            server.addSimpleWorld("config_reload");
        }
        var player = server.addPlayer(name);
        player.setLocale(locale);
        player.setOp(true);
        while (player.nextComponentMessage() != null) {
        }
        return player;
    }

    private Objective sidebar(PlayerMock player) {
        module().getBeanRegistry().getBean(ScoreboardService.class).enableScoreboard(player);
        return Objects.requireNonNull(player.getScoreboard().getObjective(DisplaySlot.SIDEBAR));
    }

    private void assertRecallReply(PlayerMock player, String key) {
        assertThat(player.performCommand("recall Nobody")).isTrue();
        Messages catalogue = messages();
        new MessageAssertions(catalogue).assertMessage(player, catalogue.key(key));
        assertThat(player.nextComponentMessage()).isNull();
    }

    private static YamlConfiguration saved(Path file) {
        return YamlConfiguration.loadConfiguration(file.toFile());
    }
}
