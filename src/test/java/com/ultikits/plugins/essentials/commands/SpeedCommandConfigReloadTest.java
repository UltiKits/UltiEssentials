package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.ServerMock;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

@UltiToolsTest(value = UltiEssentials.class, config = @ConfigOverride(module = UltiEssentials.class,
        entity = EssentialsConfig.class, key = "features.speed.max-speed", value = "10"))
class SpeedCommandConfigReloadTest {
    @Autowired
    private UltiEssentials module;

    @Autowired
    private EssentialsConfig config;

    @Autowired
    private Messages messages;

    @Test
    void inPlaceReloadOfMaxSpeedIsObserved(ServerMock server) throws Exception {
        var player = HealCommandTest.player(server, "Runner");
        var replies = new MessageAssertions(messages);
        assertThat(config.getSpeedMaxSpeed()).isEqualTo(10);
        assertThat(player.performCommand("speed 4")).isTrue();
        assertThat(player.getWalkSpeed()).isCloseTo(0.8f, within(0.0001f));
        assertThat(player.getFlySpeed()).isCloseTo(0.4f, within(0.0001f));
        replies.assertMessage(player, messages.key("essentials.speed.set"), Arg.number("speed", 4));

        Path path = Path.of(module.getResourceFolderPath(), "config", "essentials.yml");
        String original = Files.readString(path);
        try {
            var yaml = YamlConfiguration.loadConfiguration(path.toFile());
            yaml.set("features.speed.max-speed", 3);
            yaml.save(path.toFile());
            assertThat(server.dispatchCommand(server.getConsoleSender(), "ul reload UltiEssentials")).isTrue();
            assertThat(module.getBeanRegistry().getBean(EssentialsConfig.class)).isSameAs(config);
            assertThat(config.getSpeedMaxSpeed()).isEqualTo(3);

            player.setWalkSpeed(0.4f);
            player.setFlySpeed(0.3f);
            assertThat(player.performCommand("speed 4")).isTrue();
            assertThat(player.getWalkSpeed()).isEqualTo(0.4f);
            assertThat(player.getFlySpeed()).isEqualTo(0.3f);
            replies.assertMessage(player, messages.key("essentials.speed.out_of_range"), Arg.number("maximum", 3));
        } finally {
            Files.writeString(path, original);
        }
    }
}
