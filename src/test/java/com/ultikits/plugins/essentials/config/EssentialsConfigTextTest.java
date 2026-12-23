package com.ultikits.plugins.essentials.config;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.ultitools.UltiTools;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.annotations.ConfigEntry;
import com.ultikits.ultitools.annotations.config.NotEmpty;
import com.ultikits.ultitools.config.document.ConfigDocument;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.text.Messages;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(UltiEssentials.class)
class EssentialsConfigTextTest {
    private static final String TITLE = "essentials.scoreboard.default_title";
    private static final String SCOREBOARD_PATH = "features.scoreboard.title";
    private static final String ALIAS_PATH = "features.commandalias.aliases";
    private static final List<String> SCOREBOARD_LINES_ZH = List.of(
            "&7欢迎, &e%player_name%", "&7", "&6在线玩家: &f%online_players%/%max_players%",
            "&6当前世界: &f%player_world%", "&7", "&6生命值: &c%player_health%",
            "&6饥饿值: &a%player_food%", "&6等级: &e%player_level%", "&7", "&ewww.example.com");
    private static final List<String> SCHEDULE = List.of("300:say Server is online!", "600:say Reminder: follow server rules!");
    private static final Map<String, String> ALIASES = Map.of("gmc", "gamemode creative", "gms", "gamemode survival",
            "gma", "gamemode adventure", "gmsp", "gamemode spectator");

    @Autowired
    private UltiEssentials module;
    private UltiTools framework;
    private Path root;
    private final Map<Path, String> originals = new LinkedHashMap<>();

    @BeforeEach
    void rememberModuleFiles(ServerMock server) throws Exception {
        framework = (UltiTools) server.getPluginManager().getPlugin("UltiTools");
        root = Path.of(module.getResourceFolderPath());
        for (String name : List.of("essentials.yml", "tabbar.yml", "motd.yml")) {
            Path file = file(name);
            originals.put(file, Files.readString(file));
        }
    }

    @AfterEach
    void restoreFiles() throws Exception {
        for (var entry : originals.entrySet()) {
            Files.writeString(entry.getKey(), entry.getValue());
        }
        useFallback("en");
        module.reloadSelf();
    }

    @Test
    void onlyTheTitleRequiresNonemptyTextAndJavaDefaultsKeepTheShippedValues() {
        assertThat(Arrays.stream(EssentialsConfig.class.getDeclaredFields())
                .filter(field -> field.isAnnotationPresent(ConfigEntry.class) && field.isAnnotationPresent(NotEmpty.class))
                .map(Field::getName)).containsExactly("scoreboardTitle");
        assertThat(TabBarConfig.class.getDeclaredFields()).noneMatch(field -> field.isAnnotationPresent(NotEmpty.class));

        var essentials = new EssentialsConfig();
        assertThat(essentials.getScoreboardTitle()).isEqualTo("&6&l服务器信息");
        assertThat(essentials.getScoreboardLines()).containsExactlyElementsOf(SCOREBOARD_LINES_ZH);
        assertThat(essentials.getScheduledCommands()).containsExactlyElementsOf(SCHEDULE);
        assertThat(essentials.getDeathPunishCommands()).containsExactly("say {PLAYER} 死亡了!");
        var tab = new TabBarConfig();
        assertThat(tab.getHeader()).isEqualTo("&6=== 服务器名称 ===");
        assertThat(tab.getFooter()).isEqualTo("&7在线: &e%online%&7/&e%max%");
        var motd = new MotdConfig();
        assertThat(motd.getLine1()).isEqualTo("&6Welcome to our server!");
        assertThat(motd.getLine2()).isEqualTo("&7Powered by UltiTools");
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void switchingFallbackBothWaysDoesNotWriteLayoutValuesOrTouchOperatorComments(boolean startInChinese) throws Exception {
        var legacy = Map.of(
                "essentials.yml", Map.of(SCOREBOARD_PATH, startInChinese ? "&6&l服务器信息" : "&6&lServer Info",
                        "features.home.default-max-homes", 7),
                "tabbar.yml", Map.of("tabbar.header", startInChinese ? "&6=== 服务器名称 ===" : "&6=== Server Name ==="),
                "motd.yml", Map.of("motd.line1", startInChinese ? "&6欢迎来到我们的服务器!" : "&6Welcome to our server!"));
        var expected = new LinkedHashMap<Path, Map<String, Object>>();
        for (var entry : legacy.entrySet()) {
            Path path = file(entry.getKey());
            var yaml = YamlConfiguration.loadConfiguration(path.toFile());
            entry.getValue().forEach(yaml::set);
            var operator = "# Operator: keep this layout note for " + entry.getKey() + "\n";
            String saved = operator + yaml.saveToString();
            Files.writeString(path, saved);
            expected.put(path, ConfigDocument.parse(saved).toPlain());
        }

        for (String fallback : startInChinese ? List.of("en", "zh", "en") : List.of("zh", "en", "zh")) {
            useFallback(fallback);
            assertThat(module.reloadWithReport().isPartial()).isFalse();
            for (var entry : expected.entrySet()) {
                var path = entry.getKey();
                String disk = Files.readString(path);
                assertThat(disk).contains("# Operator: keep this layout note for " + path.getFileName() + "\n");
                assertThat(ConfigDocument.parse(disk).toPlain()).isEqualTo(entry.getValue());
            }
        }
    }

    @Test
    void reloadOverridesTheRuntimeTemplateButDoesNotWidenTheListOfShippedValues() throws Exception {
        Path override = root.resolve("messages/en.yml");
        String previous = Files.exists(override) ? Files.readString(override) : null;
        Files.createDirectories(override.getParent());
        var configFile = file("essentials.yml");
        var before = ConfigDocument.parse(Files.readString(configFile)).toPlain();
        var value = "Operator <red>layout";
        useFallback("en");
        try {
            Files.writeString(override, TITLE + ": '" + value + "'\n");
            assertThat(module.reloadWithReport().isPartial()).isFalse();

            Messages messages = module.getBeanRegistry().getBean(Messages.class);
            assertThat(ConfigTextDefaults.builtIn(TITLE, value)).isFalse();
            assertThat(ConfigTextDefaults.render(messages, Audience.empty(), TITLE, value)).isEqualTo(Component.text(value));
            assertThat(ConfigTextDefaults.render(messages, Audience.empty(), TITLE, "&6&l服务器信息"))
                    .isEqualTo(Component.text().append(Component.text("Operator "),
                            Component.text("layout", net.kyori.adventure.text.format.NamedTextColor.RED)).build().compact());
            assertThat(ConfigDocument.parse(Files.readString(configFile)).toPlain()).isEqualTo(before);
        } finally {
            if (previous == null) {
                Files.deleteIfExists(override);
            } else {
                Files.writeString(override, previous);
            }
        }
    }

    @Test
    void freshFileShipsOnlyDayAndNightAliases() {
        assertThat(module.getBeanRegistry().getBean(EssentialsConfig.class).getCommandAliases())
                .containsExactlyInAnyOrderEntriesOf(Map.of("day", "time set day", "night", "time set night"));
        var disk = YamlConfiguration.loadConfiguration(file("essentials.yml").toFile());
        assertThat(disk.getConfigurationSection(ALIAS_PATH).getKeys(false)).containsExactlyInAnyOrder("day", "night");
    }

    @Test
    void reloadKeepsTheLegacyGamemodeAliasesAndTheirExactFileBlock() throws Exception {
        var path = file("essentials.yml");
        String text = Files.readString(path);
        var aliasBlock = aliasBlock(text);
        assertThat(aliasBlock).contains("day: time set day", "night: time set night");
        String indent = aliasBlock.lines().skip(1).findFirst().orElseThrow().replaceFirst("\\S.*$", "");
        var injected = new StringBuilder(aliasBlock);
        ALIASES.forEach((label, command) -> injected.append(indent).append(label).append(": ").append(command).append('\n'));
        Files.writeString(path, text.replace(aliasBlock, injected.toString()));

        useFallback("zh");
        assertThat(module.reloadWithReport().isPartial()).isFalse();

        var observed = module.getBeanRegistry().getBean(EssentialsConfig.class).getCommandAliases();
        ALIASES.forEach((alias, command) -> assertThat(observed).containsEntry(alias, command));
        assertThat(observed).containsEntry("day", "time set day").containsEntry("night", "time set night");
        assertThat(aliasBlock(Files.readString(path))).isEqualTo(injected.toString());
    }

    private static String aliasBlock(String text) {
        var lines = text.lines().toList();
        var block = new ArrayList<String>();
        int indent = -1;
        for (String line : lines) {
            int level = line.length() - line.stripLeading().length();
            if (indent < 0 && line.strip().equals("aliases:")) {
                indent = level;
                block.add(line);
            } else if (indent >= 0 && level > indent) {
                block.add(line);
            } else if (indent >= 0) {
                break;
            }
        }
        assertThat(block).hasSizeGreaterThan(1);
        return String.join("\n", block) + "\n";
    }

    private Path file(String name) {
        return root.resolve("config").resolve(name);
    }

    private void useFallback(String language) {
        framework.getConfig().set("language", "auto");
        framework.getConfig().set("fallback-language", language);
    }
}
