package com.ultikits.plugins.essentials.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ConfigTextDefaultsTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            scoreboard.default_title | &6&lServer Info | &6&l服务器信息
            tabbar.default_header | &6=== Server Name === | &6=== 服务器名称 ===
            tabbar.default_footer | &7Online: &e%online%&7/&e%max% | &7在线: &e%online%&7/&e%max%
            motd.default_line1 | &6Welcome to our server! | &6欢迎来到我们的服务器!
            motd.default_line2 | &7Powered by UltiTools | &7由 UltiTools 强力驱动
            deathpunish.default_commands | say {PLAYER} died! | say {PLAYER} 死亡了!
            """)
    void onlyExactHistoricalValuesQualify(String suffix, String english, String chinese) {
        String key = "essentials." + suffix;
        for (String value : List.of(english, chinese)) {
            assertThat(ConfigTextDefaults.builtIn(key, value)).isTrue();
            assertThat(ConfigTextDefaults.builtIn(key, value + " ")).isFalse();
            assertThat(ConfigTextDefaults.builtIn(key + ".unrelated", value)).isFalse();
        }
        assertThat(ConfigTextDefaults.builtIn(key, "")).isFalse();
        assertThat(ConfigTextDefaults.builtIn(key, null)).isTrue();
    }

    @Test
    void aDefaultListIsRecognizedAsAWholeNotEntryByEntry() {
        String key = "essentials.scoreboard.default_lines";
        List<String> lines = new EssentialsConfig().getScoreboardLines();
        assertThat(ConfigTextDefaults.builtIn(key, String.join("\n", lines))).isTrue();
        assertThat(ConfigTextDefaults.builtIn(key, String.join("\n", lines.reversed()))).isFalse();
        assertThat(ConfigTextDefaults.builtIn(key, lines.getFirst())).isFalse();
    }
}
