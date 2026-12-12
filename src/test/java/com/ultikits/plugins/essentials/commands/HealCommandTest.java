package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import org.bukkit.attribute.Attribute;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(UltiEssentials.class)
class HealCommandTest {
    @Autowired
    private HealCommand command;

    @Autowired
    private Messages messages;

    @Test
    void restoresTheSendersActualMaximumHealth(ServerMock server) {
        PlayerMock sender = player(server, "SelfHeal");
        sender.getAttribute(Attribute.MAX_HEALTH).setBaseValue(24.0);

        assertThat(sender.performCommand("heal")).isTrue();

        assertThat(sender.getHealth()).isEqualTo(24.0);
        new MessageAssertions(messages).assertMessage(sender, messages.key("essentials.heal.self"));
    }

    @Test
    void restoresAnotherPlayersHealthAndNotifiesBothPlayers(ServerMock server) {
        PlayerMock sender = player(server, "OtherHealer");
        PlayerMock target = player(server, "OtherTarget");
        target.setLocale(Locale.SIMPLIFIED_CHINESE);

        assertThat(sender.performCommand("heal OtherTarget")).isTrue();

        assertThat(sender.getHealth()).isEqualTo(5.0);
        assertThat(target.getHealth()).isEqualTo(target.getAttribute(Attribute.MAX_HEALTH).getValue());
        MessageAssertions replies = new MessageAssertions(messages);
        replies.assertMessage(sender, messages.key("essentials.heal.other"), Arg.string("player", target.getName()));
        replies.assertMessage(target, messages.key("essentials.heal.target"));
    }

    @Test
    void reportsWhenTheNamedPlayerIsOffline(ServerMock server) {
        PlayerMock sender = player(server, "OfflineHealer");
        PlayerMock similar = player(server, "Steve_2");

        assertThat(sender.performCommand("heal Steve")).isTrue();

        assertThat(similar.getHealth()).isEqualTo(5.0);
        new MessageAssertions(messages).assertMessage(sender, messages.key("essentials.error.player_not_found_or_offline"));
    }

    @Test
    void helpShowsTheUsage(ServerMock server) {
        PlayerMock sender = player(server, "HealHelp");

        command.handleHelp(sender);

        new MessageAssertions(messages).assertMessage(sender, messages.key("essentials.help.heal"));
    }

    static PlayerMock player(ServerMock server, String name) {
        PlayerMock player = server.addPlayer(name);
        player.setLocale(Locale.ENGLISH);
        player.setOp(true);
        player.setHealth(5.0);
        while (player.nextComponentMessage() != null) {
        }
        return player;
    }
}
