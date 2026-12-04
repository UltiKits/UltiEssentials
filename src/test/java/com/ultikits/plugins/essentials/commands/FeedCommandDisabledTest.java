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

@UltiToolsTest(value = UltiEssentials.class, config = @ConfigOverride(module = UltiEssentials.class,
        entity = EssentialsConfig.class, key = "features.heal.enabled", value = "false"))
class FeedCommandDisabledTest {
    @Autowired
    private Messages messages;

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void disabledSwitchLeavesBothPlayersFoodAndSaturationUnchanged(boolean other, ServerMock server) {
        String suffix = other ? "Other" : "Self";
        PlayerMock sender = FeedCommandTest.hungryPlayer(server, "Disabled" + suffix);
        PlayerMock target = FeedCommandTest.hungryPlayer(server, "Target" + suffix);

        assertThat(sender.performCommand(other ? "feed " + target.getName() : "feed")).isTrue();

        assertThat(sender.getFoodLevel()).isEqualTo(5);
        assertThat(target.getFoodLevel()).isEqualTo(5);
        assertThat(sender.getSaturation()).isEqualTo(1.0F);
        assertThat(target.getSaturation()).isEqualTo(1.0F);
        new MessageAssertions(messages).assertMessage(sender, messages.key("essentials.error.feature_disabled"));
    }
}
