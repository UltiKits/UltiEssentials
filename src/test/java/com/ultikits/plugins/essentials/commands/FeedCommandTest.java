package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(UltiEssentials.class)
class FeedCommandTest {
    @Autowired
    private Messages messages;

    @Test
    void restoresTheSendersFoodAndSaturation(ServerMock server) {
        PlayerMock sender = hungryPlayer(server, "FeedSelf");

        assertThat(sender.performCommand("feed")).isTrue();

        assertThat(sender.getFoodLevel()).isEqualTo(20);
        assertThat(sender.getSaturation()).isEqualTo(20.0F);
        new MessageAssertions(messages).assertMessage(sender, messages.key("essentials.feed.self"));
    }

    @Test
    void restoresTheTargetsFoodAndSaturationAndNotifiesBothPlayers(ServerMock server) {
        PlayerMock sender = hungryPlayer(server, "FeedOther");
        PlayerMock target = hungryPlayer(server, "HungryTarget");

        assertThat(sender.performCommand("feed HungryTarget")).isTrue();

        assertThat(sender.getFoodLevel()).isEqualTo(5);
        assertThat(target.getFoodLevel()).isEqualTo(20);
        assertThat(target.getSaturation()).isEqualTo(20.0F);
        MessageAssertions replies = new MessageAssertions(messages);
        replies.assertMessage(sender, messages.key("essentials.feed.other"), Arg.string("player", target.getName()));
        replies.assertMessage(target, messages.key("essentials.feed.target"));
    }

    @Test
    void reportsWhenTheNamedPlayerIsOffline(ServerMock server) {
        PlayerMock sender = hungryPlayer(server, "FeedOffline");

        assertThat(sender.performCommand("feed NobodyOnline")).isTrue();

        new MessageAssertions(messages).assertMessage(sender, messages.key("essentials.error.player_not_found_or_offline"));
    }

    @Test
    void helpShowsTheUsage(ServerMock server) {
        PlayerMock sender = hungryPlayer(server, "FeedHelp");

        assertThat(sender.performCommand("feed help")).isTrue();

        new MessageAssertions(messages).assertMessage(sender, messages.key("essentials.help.feed"));
    }

    static PlayerMock hungryPlayer(ServerMock server, String name) {
        PlayerMock player = HealCommandTest.player(server, name);
        player.setFoodLevel(5);
        player.setSaturation(1.0F);
        return player;
    }
}
