package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.text.Messages;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(value = UltiEssentials.class, config = {
        @ConfigOverride(module = UltiEssentials.class, entity = EssentialsConfig.class,
                key = "features.invsee.enabled", value = "false")
})
class InvseeCommandsDisabledTest {
    @Autowired
    private Messages messages;

    @ParameterizedTest
    @ValueSource(strings = {"invsee", "endersee", "armorsee"})
    void reportsDisabledWithoutOpeningAWindow(String command, ServerMock server) {
        PlayerMock viewer = InvseeCommandsTest.viewer(server);
        PlayerMock target = server.addPlayer();
        InvseeCommandsTest.drainMessages(viewer);
        var before = viewer.getOpenInventory();

        assertThat(viewer.performCommand(command + " " + target.getName())).isTrue();

        assertThat(viewer.getOpenInventory()).isSameAs(before);
        new MessageAssertions(messages).assertMessage(viewer, messages.key("essentials.error.feature_disabled"));
    }
}
