package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

@UltiToolsTest(UltiEssentials.class)
class SpeedCommandTest {
    @Autowired
    private EssentialsConfig config;
    @Autowired
    private SpeedCommand command;
    @Autowired
    private Messages messages;
    private PlayerMock player;

    @BeforeEach
    void join(ServerMock server) {
        config.setSpeedEnabled(true);
        config.setSpeedMaxSpeed(10);
        player = HealCommandTest.player(server, "SpeedTestPlayer");
        player.setWalkSpeed(0.6f);
        player.setFlySpeed(0.5f);
    }

    @AfterEach
    void quit() {
        player.disconnect();
        config.setSpeedEnabled(true);
    }

    @Test
    void appliesTheMultiplierToBothSpeeds() {
        run("speed 4", "essentials.speed.set", Arg.number("speed", 4));

        assertSpeeds(0.8f, 0.4f);
    }

    @Test
    void appliesPapersInclusiveUpperSpeedLimit() {
        PlayerMock speedTarget = spy(player);
        doNothing().when(speedTarget).setWalkSpeed(1.0f);

        command.setSpeed(speedTarget, 10);

        verify(speedTarget).setWalkSpeed(1.0f);
        assertThat(speedTarget.getFlySpeed()).isEqualTo(1.0f);
        new MessageAssertions(messages).assertMessage(speedTarget, messages.key("essentials.speed.set"),
                Arg.number("speed", 10));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "reset"})
    void restoresBothDefaultSpeeds(String argument) {
        run("speed " + argument, "essentials.speed.reset");

        assertSpeeds(0.2f, 0.1f);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 11})
    void rejectsNumbersOutsideTheConfiguredRange(int speed) {
        run("speed " + speed, "essentials.speed.out_of_range", Arg.number("maximum", 10));

        assertSpeeds(0.6f, 0.5f);
    }

    @ParameterizedTest
    @ValueSource(strings = {"4", "reset"})
    void disablingTheFeatureBlocksBothMappings(String argument) {
        config.setSpeedEnabled(false);

        run("speed " + argument, "essentials.error.feature_disabled");

        assertSpeeds(0.6f, 0.5f);
    }

    @Test
    void helpDescribesTheSpeedArgument() {
        command.handleHelp(player);
        assertMessage("essentials.help.speed");
    }

    private void run(String command, String key, Arg... args) {
        assertThat(player.performCommand(command)).isTrue();
        assertMessage(key, args);
    }

    private void assertMessage(String key, Arg... args) {
        new MessageAssertions(messages).assertMessage(player, messages.key(key), args);
        assertThat(player.nextComponentMessage()).isNull();
    }

    private void assertSpeeds(float walk, float fly) {
        assertThat(player.getWalkSpeed()).isCloseTo(walk, within(0.0001f));
        assertThat(player.getFlySpeed()).isCloseTo(fly, within(0.0001f));
    }
}
