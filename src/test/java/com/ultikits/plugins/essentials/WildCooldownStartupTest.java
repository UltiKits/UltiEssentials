package com.ultikits.plugins.essentials;

import com.ultikits.ultitools.UltiTools;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.ServerMock;

import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(UltiEssentials.class)
class WildCooldownStartupTest {
    @Test
    void invalidCooldownRefusesRegistrationAndLeavesTheFileUnchanged(ServerMock server) throws Exception {
        var framework = (UltiTools) server.getPluginManager().getPlugin("UltiTools");
        var manager = framework.getPluginManager();
        var loaded = manager.getPluginList().stream().filter(UltiEssentials.class::isInstance).findFirst().orElseThrow();
        manager.unregister(loaded);
        assertThat(manager.getPluginList()).doesNotContain(loaded);
        var file = framework.getDataFolder().toPath().resolve("pluginConfig/UltiEssentials/config/essentials.yml");
        Files.createDirectories(file.getParent());
        String malformed = "features:\n  wild:\n    cooldown: -1\n";
        Files.writeString(file, malformed);

        List<String> records = new ArrayList<>();
        var capture = new Handler() {
            @Override
            public void publish(LogRecord record) {
                records.add(record.getMessage());
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        };
        // The framework logs partly outside the server logger, so listen at the root as well.
        var loggers = List.of(Bukkit.getLogger(), Logger.getLogger(""));
        loggers.forEach(logger -> logger.addHandler(capture));
        try {
            assertThat(manager.register(UltiEssentials.class)).isFalse();
            assertThat(manager.getPluginList()).noneMatch(module -> module.getPluginName().equals("UltiEssentials"));
            assertThat(records).anySatisfy(record -> assertThat(record)
                    .contains("ULTI-5004", "refused to load", "features.wild.cooldown", "value -1"));
            // The framework validates before it writes missing defaults, so a refusal leaves the file alone.
            assertThat(file).hasContent(malformed);

            records.clear();
            Files.writeString(file, malformed.replace("-1", "0"));
            assertThat(manager.register(UltiEssentials.class)).isTrue();
        } finally {
            loggers.forEach(logger -> logger.removeHandler(capture));
        }
        assertThat(manager.getPluginList()).anyMatch(module -> module.getPluginName().equals("UltiEssentials"));
        assertThat(records).as("control: the successful start-up was captured").isNotEmpty();
        assertThat(records).noneSatisfy(record -> assertThat(record).contains("ignores @Autowired"));
        var saved = YamlConfiguration.loadConfiguration(file.toFile());
        assertThat(saved.getInt("features.wild.cooldown")).isZero();
        assertThat(saved.getInt("features.wild.max-range")).isEqualTo(10000);
    }
}
