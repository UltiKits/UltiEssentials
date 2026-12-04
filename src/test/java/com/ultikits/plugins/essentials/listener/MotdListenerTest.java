package com.ultikits.plugins.essentials.listener;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.config.MotdConfig;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.event.server.ServerListPingEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;

import java.net.InetSocketAddress;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(value = UltiEssentials.class, config = {
        @ConfigOverride(module = UltiEssentials.class, entity = EssentialsConfig.class,
                key = "features.motd.enabled", value = "true"),
        @ConfigOverride(module = UltiEssentials.class, entity = MotdConfig.class,
                key = "motd.line1", value = "'&aServer Name'"),
        @ConfigOverride(module = UltiEssentials.class, entity = MotdConfig.class,
                key = "motd.line2", value = "'&cWelcome!'"),
        @ConfigOverride(module = UltiEssentials.class, entity = MotdConfig.class,
                key = "motd.max-players", value = "200")
})
class MotdListenerTest {
    @Autowired private EssentialsConfig config;
    @Autowired private MotdConfig motd;

    @AfterEach
    void restoreConfig() {
        config.setMotdEnabled(true);
        motd.setMaxPlayers(200);
    }

    @Test
    void disabledListenerLeavesTheServerResponseUntouched(ServerMock server) {
        config.setMotdEnabled(false);

        var event = ping(server);

        assertThat(event.motd()).isEqualTo(Component.text("Server default"));
        assertThat(event.getMaxPlayers()).isEqualTo(20);
    }

    @Test
    void enabledListenerUsesBothCustomLinesWithTheirColorsAndTheConfiguredMaximum(ServerMock server) {
        var event = ping(server);

        assertThat(event.motd()).isEqualTo(Component.text()
                .append(Component.text("Server Name\n", NamedTextColor.GREEN),
                        Component.text("Welcome!", NamedTextColor.RED))
                .build());
        assertThat(event.getMaxPlayers()).isEqualTo(200);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void nonPositiveMaximumLeavesTheServerMaximumUntouched(int maximum, ServerMock server) {
        motd.setMaxPlayers(maximum);

        assertThat(ping(server).getMaxPlayers()).isEqualTo(20);
    }

    private ServerListPingEvent ping(ServerMock server) {
        var event = new ServerListPingEvent("localhost", new InetSocketAddress("127.0.0.1", 25565),
                Component.text("Server default"), 0, 20);
        CompletableFuture.runAsync(() -> server.getPluginManager().callEvent(event)).join();
        return event;
    }
}
