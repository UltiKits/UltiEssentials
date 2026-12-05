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

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(UltiEssentials.class)
class WildCooldownStartupTest {
    @Test
    void invalidCooldownRefusesRegistrationAndPreservesTheRejectedValue(ServerMock server) throws Exception {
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
        var logger = Bukkit.getLogger();
        logger.addHandler(capture);
        try {
            assertThat(manager.register(UltiEssentials.class)).isFalse();
        } finally {
            logger.removeHandler(capture);
        }
        assertThat(manager.getPluginList()).noneMatch(module -> module.getPluginName().equals("UltiEssentials"));
        assertThat(records).anySatisfy(record -> assertThat(record)
                .contains("ULTI-5004", "refused to load", "features.wild.cooldown", "value -1"));
        var saved = YamlConfiguration.loadConfiguration(file.toFile());
        assertThat(saved.getInt("features.wild.cooldown")).isEqualTo(-1);
        assertThat(saved.getInt("features.wild.max-range")).isEqualTo(10000);

        Files.writeString(file, malformed.replace("-1", "0"));
        assertThat(manager.register(UltiEssentials.class)).isTrue();
        assertThat(manager.getPluginList()).anyMatch(module -> module.getPluginName().equals("UltiEssentials"));
    }
}
