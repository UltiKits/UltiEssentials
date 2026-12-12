package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.service.BanService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.Server;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.Locale;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

@UltiToolsTest(UltiEssentials.class)
class BanCommandBehaviorTest {
    @Autowired
    private BanCommand command;

    @Autowired
    private BanService bans;

    @Autowired
    private Messages messages;

    @Test
    void nonexistentPlayerIsRejected(ServerMock server) {
        PlayerMock sender = issuer(server);
        PlayerMock witness = server.addPlayer("Witness");
        witness.addAttachment(server.getPluginManager().getPlugin("UltiTools"), Server.BROADCAST_CHANNEL_USERS, true);
        while (witness.nextComponentMessage() != null) {
        }
        OfflinePlayer target = mock(OfflinePlayer.class);
        when(target.getUniqueId()).thenReturn(UUID.randomUUID());
        when(target.hasPlayedBefore()).thenReturn(false);
        int activeCount = bans.getActiveBans().size();

        ban(sender, target, "Nobody");

        new MessageAssertions(messages).assertMessage(sender, messages.key("essentials.ban.player_not_found"),
                Arg.string("player", "Nobody"));
        assertThat(bans.getActiveBans()).hasSize(activeCount);
        assertThat(witness.nextComponentMessage()).isNull();
        assertThat(sender.nextComponentMessage()).isNull();
    }

    @Test
    void previouslyPlayedOfflinePlayerIsAccepted(ServerMock server) {
        PlayerMock sender = issuer(server);
        UUID targetId = UUID.randomUUID();
        OfflinePlayer target = mock(OfflinePlayer.class);
        when(target.getUniqueId()).thenReturn(targetId);
        when(target.hasPlayedBefore()).thenReturn(true);
        when(target.getName()).thenReturn("ReturningPlayer");

        ban(sender, target, "ReturningPlayer");

        assertStoredBan(sender, targetId, "ReturningPlayer");
    }

    @Test
    void nullTargetNameFallsBackToTypedName(ServerMock server) {
        PlayerMock sender = issuer(server);
        UUID targetId = UUID.randomUUID();
        OfflinePlayer target = mock(OfflinePlayer.class);
        when(target.getUniqueId()).thenReturn(targetId);
        when(target.isOnline()).thenReturn(true);
        when(target.getName()).thenReturn(null);

        ban(sender, target, "TypedName");

        assertStoredBan(sender, targetId, "TypedName");
    }

    private void ban(PlayerMock sender, OfflinePlayer target, String name) {
        try (var bukkit = mockStatic(Bukkit.class, CALLS_REAL_METHODS)) {
            bukkit.when(() -> Bukkit.getOfflinePlayer(name)).thenReturn(target);
            command.banWithReason(sender, name, "reason");
        }
    }

    private void assertStoredBan(PlayerMock sender, UUID targetId, String name) {
        assertThat(bans.getBanHistory(targetId)).singleElement().satisfies(ban -> {
            assertThat(ban.getPlayerName()).isEqualTo(name);
            assertThat(ban.getReason()).isEqualTo("reason");
            assertThat(ban.getBannedBy()).isEqualTo(sender.getUniqueId().toString());
            assertThat(ban.getBannedByName()).isEqualTo(sender.getName());
            assertThat(ban.isActive()).isTrue();
        });
    }

    private PlayerMock issuer(ServerMock server) {
        if (server.getWorlds().isEmpty()) {
            server.addSimpleWorld("ban_behaviour");
        }
        PlayerMock player = server.addPlayer("Moderator");
        player.setLocale(Locale.ENGLISH);
        while (player.nextComponentMessage() != null) {
        }
        return player;
    }
}
