package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.service.BanService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import net.kyori.adventure.text.Component;
import org.bukkit.Server;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(UltiEssentials.class)
class BanBroadcastSwitchTest {
    @Autowired
    private BanService bans;

    @Autowired
    private Messages messages;

    @Autowired
    private EssentialsConfig config;

    private PlayerMock issuer;
    private PlayerMock observer;
    private UUID targetId;

    @BeforeEach
    void setUp(ServerMock server) {
        if (server.getWorlds().isEmpty()) {
            server.addSimpleWorld("ban_broadcast");
        }
        bans.getActiveBans().forEach(ban -> bans.unbanPlayerByName(ban.getPlayerName()));
        issuer = player(server, "Moderator", Locale.ENGLISH);
        observer = player(server, "Witness", Locale.SIMPLIFIED_CHINESE);
        server.addPlayer("Griefer").disconnect();
        targetId = server.getOfflinePlayer("Griefer").getUniqueId();
        drain(issuer);
        drain(observer);
    }

    @AfterEach
    void restoreDefaults() {
        config.setBanBroadcast(true);
        config.setUnbanBroadcast(true);
        issuer.disconnect();
        observer.disconnect();
    }

    @ParameterizedTest
    @CsvSource({"false,true,true", "false,false,true", "false,true,false", "true,true,true", "true,false,true"})
    void banBroadcastsOrRepliesPrivatelyWithoutChangingTheStoredBan(boolean temporary, boolean broadcastBan,
                                                                   boolean broadcastUnban) {
        config.setBanBroadcast(broadcastBan);
        config.setUnbanBroadcast(broadcastUnban);
        String command = temporary ? "tempban Griefer 1h griefing" : "eban Griefer griefing";

        assertThat(issuer.performCommand(command)).isTrue();

        assertThat(bans.getBanHistory(targetId)).filteredOn(ban -> ban.isActive()).singleElement()
                .satisfies(ban -> {
                    assertThat(ban.getPlayerName()).isEqualTo("Griefer");
                    assertThat(ban.getBannedBy()).isEqualTo(issuer.getUniqueId().toString());
                    assertThat(ban.getBannedByName()).isEqualTo("Moderator");
                    assertThat(ban.getReason()).isEqualTo("griefing");
                    assertThat(ban.isPermanent()).isEqualTo(!temporary);
                    if (temporary) {
                        assertThat(ban.getExpireTime() - ban.getBanTime()).isEqualTo(TimeUnit.HOURS.toMillis(1));
                    }
                });
        assertBanLines(issuer, temporary, Component.text("1h"));
        if (broadcastBan) {
            assertBanLines(observer, temporary, Component.text("1小时"));
        }
        assertThat(issuer.nextComponentMessage()).isNull();
        assertThat(observer.nextComponentMessage()).isNull();
    }

    @ParameterizedTest
    @CsvSource({"true,true", "true,false", "false,true"})
    void unbanAlwaysConfirmsToTheIssuerAndUsesItsOwnBroadcastSwitch(boolean broadcastBan, boolean broadcastUnban) {
        config.setBanBroadcast(broadcastBan);
        config.setUnbanBroadcast(broadcastUnban);
        assertThat(bans.banPlayer(targetId, "Griefer", "test", null, "Console"))
                .isEqualTo(BanService.BanResult.SUCCESS);

        assertThat(issuer.performCommand("unban Griefer")).isTrue();

        assertThat(bans.getBanHistory(targetId)).filteredOn(ban -> ban.isActive()).isEmpty();
        var replies = new MessageAssertions(messages);
        var player = Arg.string("player", "Griefer");
        replies.assertMessage(issuer, messages.key("essentials.unban.success"), player);
        if (broadcastUnban) {
            replies.assertMessage(issuer, messages.key("essentials.unban.broadcast"), player);
            replies.assertMessage(observer, messages.key("essentials.unban.broadcast"), player);
        }
        assertThat(issuer.nextComponentMessage()).isNull();
        assertThat(observer.nextComponentMessage()).isNull();
    }

    private void assertBanLines(PlayerMock recipient, boolean temporary, Component duration) {
        var replies = new MessageAssertions(messages);
        var player = Arg.string("player", "Griefer");
        var operator = Arg.string("operator", "Moderator");
        if (temporary) {
            replies.assertMessage(recipient, messages.key("essentials.tempban.broadcast"), player, operator,
                    Arg.component("duration", duration));
        } else {
            replies.assertMessage(recipient, messages.key("essentials.ban.broadcast"), player, operator);
        }
        replies.assertMessage(recipient, messages.key("essentials.ban.reason"), Arg.string("reason", "griefing"));
    }

    private PlayerMock player(ServerMock server, String name, Locale locale) {
        PlayerMock player = server.addPlayer(name);
        player.setLocale(locale);
        player.setOp(true);
        player.addAttachment(server.getPluginManager().getPlugin("UltiTools"), Server.BROADCAST_CHANNEL_USERS, true);
        return player;
    }

    private void drain(PlayerMock player) {
        while (player.nextComponentMessage() != null) {
        }
    }
}
