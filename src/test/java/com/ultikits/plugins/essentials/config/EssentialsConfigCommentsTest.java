package com.ultikits.plugins.essentials.config;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.utils.MessageText;
import com.ultikits.ultitools.abstracts.AbstractConfigEntity;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.annotations.ConfigEntity;
import com.ultikits.ultitools.annotations.ConfigEntry;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.text.Messages;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.ServerMock;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The comments above the keys of this module's five configuration files come from the module's
 * language files, so a server set to English writes English comments (UltiKits/UltiEssentials#67;
 * framework UltiTools-Reborn#542, rewritten in the current language on every write of the file by the
 * maintainer's decision of 2026-09-29). Every case runs the framework's real load
 * ({@code AbstractConfigEntity#init}) through the testkit with the module's real catalogues.
 * <p>
 * The expected texts come from {@code src/test/resources/config/config-comments.tsv}: each comment as
 * master {@code 0875d16} wrote it (or release {@code v1.0.0} for the restored recall switch), its English
 * translation, and an optional updated Chinese text. They are not read from the catalogue, so a missing
 * or changed catalogue entry fails on the written file, not in the fixture.
 * <p>
 * 注释从语言文件取：英文服务器写入英文注释，中文服务器写入与之前完全相同的中文注释；升级时只改注释，不改值。
 */
@DisplayName("config comments are written in the server's language (#67)")
@UltiToolsTest(UltiEssentials.class)
class EssentialsConfigCommentsTest {

    /** The five configuration classes, each with the file it writes. */
    private static final List<Supplier<AbstractConfigEntity>> CONFIGS = Arrays.<Supplier<AbstractConfigEntity>>asList(
            EssentialsConfig::new, LobbyConfig::new, MotdConfig::new, SpawnConfig::new, TabBarConfig::new);

    @Autowired
    private UltiEssentials module;

    @Autowired
    private Messages messages;

    private final Map<Path, String> original = new LinkedHashMap<>();
    private JavaPlugin framework;

    @BeforeEach
    void setUp(ServerMock server) throws IOException {
        framework = (JavaPlugin) server.getPluginManager().getPlugin("UltiTools");
        for (var supplier : CONFIGS) {
            Path file = configPath(fileOf(supplier.get()));
            original.put(file, Files.readString(file));
            Files.delete(file);
        }
    }

    @AfterEach
    void tearDown() throws IOException {
        for (var entry : original.entrySet()) {
            Files.writeString(entry.getKey(), entry.getValue());
        }
    }

    /** One fixture row. */
    private static final class Row {
        final String file;
        final String path;
        final String key;
        final String historical;
        final String zh;
        final String en;

        Row(String[] cells) {
            this.file = cells[0];
            this.path = cells[1];
            this.key = cells[2];
            this.historical = cells[3];
            this.zh = cells.length == 6 ? cells[5] : cells[3];
            this.en = cells[4];
        }
    }

    private static List<Row> rows() throws IOException {
        List<Row> rows = new ArrayList<>();
        try (InputStream in = EssentialsConfigCommentsTest.class.getResourceAsStream("/config/config-comments.tsv");
             BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                String[] cells = line.split("\t", -1);
                assertThat(cells.length).as("fixture column count for " + line).isBetween(5, 6);
                rows.add(new Row(cells));
            }
        }
        return rows;
    }

    private static List<Row> rowsFor(String file) throws IOException {
        List<Row> found = new ArrayList<>();
        for (Row row : rows()) {
            if (row.file.equals(file)) {
                found.add(row);
            }
        }
        return found;
    }

    private static String fileOf(AbstractConfigEntity config) {
        return config.getClass().getAnnotation(ConfigEntity.class).value();
    }

    // ==================== the declarations ====================

    @Test
    @DisplayName("every @ConfigEntry comment of the five files is one {key} token, the key the fixture names; 79 in all")
    void everyCommentIsOneCatalogueToken() throws Exception {
        Map<String, String> declared = new LinkedHashMap<>();
        for (Supplier<AbstractConfigEntity> config : CONFIGS) {
            AbstractConfigEntity entity = config.get();
            for (Field field : entity.getClass().getDeclaredFields()) {
                ConfigEntry entry = field.getAnnotation(ConfigEntry.class);
                if (entry != null && !entry.comment().trim().isEmpty()) {
                    declared.put(fileOf(entity) + " " + entry.path(), entry.comment());
                }
            }
        }
        Map<String, String> expected = new LinkedHashMap<>();
        for (Row row : rows()) {
            expected.put(row.file + " " + row.path, "{" + row.key + "}");
        }
        // Control: the reflection reads the real declarations, all 79 of them.
        assertThat(declared).hasSize(79);
        assertThat(declared).containsExactlyInAnyOrderEntriesOf(expected);
    }

    @Test
    @DisplayName("the catalogues hold exactly these texts: zh the comment master wrote, en its translation")
    void theCataloguesHoldTheseTexts() throws Exception {
        for (Row row : rows()) {
            assertThat(message("zh", row.key)).as("zh " + row.key).isEqualTo(row.zh);
            assertThat(message("en", row.key)).as("en " + row.key).isEqualTo(row.en);
        }
    }

    // ==================== the written files ====================

    @Test
    @DisplayName("a fresh install with fallback-language: en writes the English comment above every key, and no Chinese comment")
    void freshInstallWritesEnglishComments() throws Exception {
        for (Supplier<AbstractConfigEntity> config : CONFIGS) {
            AbstractConfigEntity entity = load(config, "en");
            String text = read(entity);
            for (Row row : rowsFor(fileOf(entity))) {
                assertThat(commentAbove(text, row.path)).as(row.file + " " + row.path).isEqualTo(row.en);
            }
            assertThat(text).as("no Chinese comment in " + fileOf(entity))
                    .doesNotContainPattern("#.*[\\u3000-\\u303f\\u4e00-\\u9fff\\uff00-\\uffef]");
        }
    }

    @Test
    @DisplayName("a fresh install with fallback-language: zh writes the Chinese comment above every key, the text master wrote")
    void freshInstallWritesChineseComments() throws Exception {
        for (Supplier<AbstractConfigEntity> config : CONFIGS) {
            AbstractConfigEntity entity = load(config, "zh");
            String text = read(entity);
            for (Row row : rowsFor(fileOf(entity))) {
                assertThat(commentAbove(text, row.path)).as(row.file + " " + row.path).isEqualTo(row.zh);
            }
        }
    }

    @Test
    @DisplayName("an upgrade: a file with the Chinese comments gets the English ones, its values stay, and a second start leaves it byte for byte")
    void upgradeSwitchesTheCommentsAndKeepsTheValues() throws Exception {
        // The file a server running master holds: the Chinese comments master wrote (the zh catalogue
        // text, verbatim, as the case above proves) with an operator-edited value.
        load(EssentialsConfig::new, "zh");
        File file = configPath("config/essentials.yml").toFile();
        String chinese = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8)
                .replace("default-max-homes: 3", "default-max-homes: 7");
        assertThat(chinese).as("precondition: the value was edited").contains("default-max-homes: 7");
        Files.write(file.toPath(), chinese.getBytes(StandardCharsets.UTF_8));

        EssentialsConfig first = (EssentialsConfig) load(EssentialsConfig::new, "en");

        String afterFirst = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
        for (Row row : rowsFor("config/essentials.yml")) {
            assertThat(commentAbove(afterFirst, row.path)).as(row.path).isEqualTo(row.en);
        }
        assertThat(first.getHomeDefaultMaxHomes()).isEqualTo(7);
        assertThat(nonCommentLines(afterFirst)).as("only comment lines changed").isEqualTo(nonCommentLines(chinese));

        load(EssentialsConfig::new, "en");

        assertThat(new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8))
                .as("the second start").isEqualTo(afterFirst);
    }

    /** The comment release {@code v1.0.0} wrote above {@code features.wild.cooldown}, before the catalogue text gained "，0 为不冷却". */
    private static final String V1_WILD_COOLDOWN_COMMENT = "随机传送冷却时间(秒)";

    /**
     * An upgrade from release {@code v1.0.0}: its comment above {@code features.wild.cooldown} differs from the current
     * catalogue text, so it is registered as one the module shipped earlier ({@code @ConfigEntry(previousComments)},
     * maintainer decision 2026-10-04) and is replaced by the server language's comment; a one-character variant is the
     * operator's and stays (UltiKits/UltiEssentials#73).
     */
    @Test
    @DisplayName("an upgraded file holding release v1.0.0's features.wild.cooldown comment gets the server language's comment; a variant stays (#73)")
    void releaseOneWildCooldownCommentFollowsTheLanguage() throws Exception {
        Row row = null;
        for (Row candidate : rowsFor("config/essentials.yml")) {
            if (candidate.path.equals("features.wild.cooldown")) {
                row = candidate;
            }
        }
        assertThat(row).as("control: the fixture has the row").isNotNull();
        File file = configPath("config/essentials.yml").toFile();
        for (String language : new String[] {"en", "zh"}) {
            for (String old : new String[] {V1_WILD_COOLDOWN_COMMENT, V1_WILD_COOLDOWN_COMMENT + "!"}) {
                Files.deleteIfExists(file.toPath());
                load(EssentialsConfig::new, "zh");
                String text = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
                assertThat(text).as("control: the current comment is in the file").contains("# " + row.zh + "\n");
                Files.write(file.toPath(), text.replace("# " + row.zh + "\n", "# " + old + "\n").getBytes(StandardCharsets.UTF_8));

                load(EssentialsConfig::new, language);

                String after = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
                String expected = old.equals(V1_WILD_COOLDOWN_COMMENT) ? ("en".equals(language) ? row.en : row.zh) : old;
                assertThat(commentAbove(after, "features.wild.cooldown")).as(language + " after " + old).isEqualTo(expected);
            }
        }
    }

    @Test
    @DisplayName("release v1.0.0's recall comment follows the language, an operator variant stays, and false survives (#53)")
    void releaseOneRecallCommentFollowsTheLanguage() throws Exception {
        Row row = null;
        for (Row candidate : rowsFor("config/essentials.yml")) {
            if (candidate.path.equals("features.recall.enabled")) {
                row = candidate;
            }
        }
        assertThat(row).as("control: the fixture has the restored recall row").isNotNull();
        // Byte-exact text from v1.0.0's EssentialsConfig annotation (the generated default).
        assertThat(row.historical).isEqualTo("启用 /recall 召回命令");
        File file = configPath("config/essentials.yml").toFile();
        for (String language : new String[] {"en", "zh"}) {
            for (String old : new String[] {row.historical, row.historical + "!"}) {
                Files.deleteIfExists(file.toPath());
                load(EssentialsConfig::new, "zh");
                String current = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
                assertThat(commentAbove(current, row.path)).isEqualTo(row.zh);
                assertThat(current).contains("recall:\n    # " + row.zh + "\n    enabled: true");
                String legacy = current.replace("# " + row.zh + "\n    enabled: true",
                        "# " + old + "\n    enabled: false");
                Files.write(file.toPath(), legacy.getBytes(StandardCharsets.UTF_8));

                EssentialsConfig config = (EssentialsConfig) load(EssentialsConfig::new, language);

                String after = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
                String expected = old.equals(row.historical) ? ("en".equals(language) ? row.en : row.zh) : old;
                assertThat(commentAbove(after, row.path)).as(language + " after " + old).isEqualTo(expected);
                assertThat(config.isRecallEnabled()).isFalse();
                assertThat(nonCommentLines(after)).isEqualTo(nonCommentLines(legacy));
                load(EssentialsConfig::new, language);
                assertThat(new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8))
                        .as("the second load is byte-stable").isEqualTo(after);
            }
        }
    }

    @Test
    @DisplayName("upgrading replaces both old ban switch comments and preserves custom comments and disabled bans")
    void previousBanSwitchCommentsFollowTheLanguage() throws Exception {
        Row row = rowsFor("config/essentials.yml").stream()
                .filter(candidate -> candidate.path.equals("features.ban.enabled"))
                .findFirst().orElseThrow();
        Path file = configPath("config/essentials.yml");
        String custom = "Keep bans disabled during maintenance";
        for (String language : List.of("en", "zh")) {
            for (String previous : List.of("Enable the ban system", "启用封禁系统", custom)) {
                Files.deleteIfExists(file);
                load(EssentialsConfig::new, "zh");
                String current = Files.readString(file);
                String generated = "ban:\n    # " + row.zh + "\n    enabled: true";
                assertThat(current).contains(generated);
                String legacy = current.replace(generated, "ban:\n    # " + previous + "\n    enabled: false");
                Files.writeString(file, legacy);

                EssentialsConfig config = (EssentialsConfig) load(EssentialsConfig::new, language);

                String after = Files.readString(file);
                String expected = previous.equals(custom) ? custom : ("en".equals(language) ? row.en : row.zh);
                assertThat(commentAbove(after, row.path)).as(language + " after " + previous).isEqualTo(expected);
                assertThat(config.isBanEnabled()).isFalse();
                assertThat(nonCommentLines(after)).isEqualTo(nonCommentLines(legacy));
            }
        }
    }

    // ==================== helpers ====================

    private AbstractConfigEntity load(Supplier<AbstractConfigEntity> config, String language) throws IOException {
        fallback(language);
        AbstractConfigEntity entity = config.get();
        entity.init(module);
        return entity;
    }

    private String message(String language, String key) {
        fallback(language);
        return MessageText.fallback(messages, key);
    }

    private void fallback(String language) {
        framework.getConfig().set("language", "auto");
        framework.getConfig().set("fallback-language", language);
    }

    private Path configPath(String suffix) {
        return Path.of(module.getResourceFolderPath(), suffix);
    }

    private String read(AbstractConfigEntity entity) throws IOException {
        return new String(Files.readAllBytes(configPath(fileOf(entity))), StandardCharsets.UTF_8);
    }

    /**
     * The comment line directly above the key at the dotted {@code path} in the file text, without its
     * indentation and leading {@code # }. Walks the file's indentation so a nested key is found under
     * its own parents, not under a sibling section with a key of the same name.
     */
    static String commentAbove(String text, String path) {
        String[] lines = text.split("\\R");
        List<Integer> indents = new ArrayList<>();
        List<String> keys = new ArrayList<>();
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("-") || !trimmed.contains(":")) {
                continue;
            }
            int indent = line.length() - line.replaceAll("^\\s+", "").length();
            while (!indents.isEmpty() && indents.get(indents.size() - 1) >= indent) {
                indents.remove(indents.size() - 1);
                keys.remove(keys.size() - 1);
            }
            String key = trimmed.substring(0, trimmed.indexOf(':'));
            if (key.startsWith("'") || key.startsWith("\"")) {
                key = key.substring(1, key.length() - 1);
            }
            indents.add(indent);
            keys.add(key);
            if (String.join(".", keys).equals(path)) {
                String above = i > 0 ? lines[i - 1].trim() : "";
                return above.startsWith("# ") ? above.substring(2) : above;
            }
        }
        throw new AssertionError("no line for key " + path + " in:\n" + text);
    }

    private static List<String> nonCommentLines(String text) {
        List<String> kept = new ArrayList<>();
        for (String line : text.split("\\R")) {
            if (!line.trim().startsWith("#")) {
                kept.add(line);
            }
        }
        return kept;
    }
}
