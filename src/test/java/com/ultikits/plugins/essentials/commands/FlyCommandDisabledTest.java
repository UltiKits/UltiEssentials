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

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(value = UltiEssentials.class, config = {
        @ConfigOverride(module = UltiEssentials.class, entity = EssentialsConfig.class,
                key = "features.fly.enabled", value = "false")
})
class FlyCommandDisabledTest {
    @Autowired
    private Messages messages;

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void disabledFeatureDoesNotToggleEitherPlayersFlight(boolean flyOther, ServerMock server) {
        var sender = FlyCommandTest.player(server, "FlySender" + flyOther);
        var target = FlyCommandTest.player(server, "FlyTarget" + flyOther);
        FlyCommandTest.grantOther(server, sender);

        assertThat(sender.performCommand(flyOther ? "fly " + target.getName() : "fly")).isTrue();

        assertThat(sender.getAllowFlight()).isFalse();
        assertThat(target.getAllowFlight()).isFalse();
        new MessageAssertions(messages).assertMessage(sender, messages.key("essentials.error.feature_disabled"));
    }
}
