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
                key = "features.heal.enabled", value = "false")
})
class HealCommandDisabledTest {
    @Autowired
    private Messages messages;

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void cannotHealTheSenderOrAnotherPlayerWhenDisabled(boolean healOther, ServerMock server) {
        PlayerMock sender = HealCommandTest.player(server, "NoHeal" + healOther);
        PlayerMock target = HealCommandTest.player(server, "NoTarget" + healOther);

        assertThat(sender.performCommand(healOther ? "heal " + target.getName() : "heal")).isTrue();

        assertThat(sender.getHealth()).isEqualTo(5.0);
        assertThat(target.getHealth()).isEqualTo(5.0);
        new MessageAssertions(messages).assertMessage(sender, messages.key("essentials.error.feature_disabled"));
    }
}
