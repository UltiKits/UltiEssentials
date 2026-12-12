package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.service.BanService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.Server;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

@UltiToolsTest(UltiEssentials.class)
class TempBanCommandTest {
    @Autowired
    private TempBanCommand command;

    @Autowired
    private BanService bans;

    @Autowired
    private EssentialsConfig config;

    @Autowired
    private Messages messages;

    private PlayerMock sender;
    private PlayerMock observer;
    private UUID targetId;
    private JavaPlugin framework;
    private Object priorLanguage;
    private Object priorFallback;

    @BeforeEach
    void setUp(ServerMock server) {
        if (server.getWorlds().isEmpty()) {
            server.addSimpleWorld("tempban");
        }
        framework = (JavaPlugin) server.getPluginManager().getPlugin("UltiTools");
        priorLanguage = framework.getConfig().get("language");
        priorFallback = framework.getConfig().get("fallback-language");
        framework.getConfig().set("language", "auto");
        framework.getConfig().set("fallback-language", "zh");
        bans.unbanPlayerByName("BadPlayer");
        server.addPlayer("BadPlayer").disconnect();
        targetId = server.getOfflinePlayer("BadPlayer").getUniqueId();
        sender = player(server, "TestPlayer");
        observer = player(server, "Witness");
        drain(sender);
        drain(observer);
    }

    @AfterEach
    void restoreSettings() {
        config.setBanEnabled(true);
        framework.getConfig().set("language", priorLanguage);
        framework.getConfig().set("fallback-language", priorFallback);
        sender.disconnect();
        observer.disconnect();
    }

    @Test
    void nonexistentPlayerIsRejected() {
        int activeCount = bans.getActiveBans().size();
        try (var bukkit = mockStatic(Bukkit.class, CALLS_REAL_METHODS)) {
            OfflinePlayer target = mock(OfflinePlayer.class);
            when(target.getUniqueId()).thenReturn(UUID.randomUUID());
            when(target.hasPlayedBefore()).thenReturn(false);
            bukkit.when(() -> Bukkit.getOfflinePlayer("Nobody")).thenReturn(target);
            command.tempbanWithReason(sender, "Nobody", "1d", "reason");
        }

        new MessageAssertions(messages).assertMessage(sender, messages.key("essentials.ban.player_not_found"),
                Arg.string("player", "Nobody"));
        assertThat(bans.getActiveBans()).hasSize(activeCount);
        assertThat(sender.nextComponentMessage()).isNull();
        assertThat(observer.nextComponentMessage()).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"not-a-duration", "9223372036854775808s", "9223372036854776s",
            "2635249153387078803w", "9223372036854775s9223372036854775s2s", "9223372036854775s"})
    void invalidDurationIsRejectedWithBothUsageLines(String duration) {
        int historySize = bans.getBanHistory(targetId).size();

        assertThat(sender.performCommand("tempban BadPlayer " + duration + " reason")).isTrue();

        var legacy = LegacyComponentSerializer.legacySection();
        var invalidDuration = messages.key("essentials.tempban.invalid_duration");
        var examples = messages.key("essentials.tempban.duration_example");
        assertThat(legacy.serialize(messages.render(invalidDuration, sender))).isEqualTo("§c无效的时长格式");
        assertThat(legacy.serialize(messages.render(examples, sender))).isEqualTo("§7示例: 1d, 2h, 30m, 1w, 1d12h30m");
        var replies = new MessageAssertions(messages);
        replies.assertMessage(sender, invalidDuration);
        replies.assertMessage(sender, examples);
        assertThat(sender.nextComponentMessage()).isNull();
        assertThat(observer.nextComponentMessage()).isNull();
        assertThat(bans.getBanHistory(targetId)).hasSize(historySize);
    }

    @Test
    void alreadyBannedNotifiesOnlyTheIssuerWithoutReplacingTheRecord() {
        assertThat(bans.banPlayer(targetId, "BadPlayer", "prior reason", null, "Console"))
                .isEqualTo(BanService.BanResult.SUCCESS);
        var prior = bans.getActiveBan(targetId);

        assertThat(sender.performCommand("tempban BadPlayer 1d hacking")).isTrue();

        new MessageAssertions(messages).assertMessage(sender, messages.key("essentials.ban.already_banned"));
        assertThat(sender.nextComponentMessage()).isNull();
        assertThat(observer.nextComponentMessage()).isNull();
        assertThat(bans.getActiveBan(targetId)).isEqualTo(prior);
    }

    @Test
    void disabledNotifiesOnlyTheIssuerWithoutStoringABan() {
        config.setBanEnabled(false);
        int historySize = bans.getBanHistory(targetId).size();

        assertThat(sender.performCommand("tempban BadPlayer 1d hacking")).isTrue();

        new MessageAssertions(messages).assertMessage(sender, messages.key("essentials.ban.disabled"));
        assertThat(sender.nextComponentMessage()).isNull();
        assertThat(observer.nextComponentMessage()).isNull();
        assertThat(bans.getBanHistory(targetId)).hasSize(historySize);
    }

    @Test
    void consoleBanRecordsTheLocalizedOperatorWithNoUuid(ServerMock server) {
        assertThat(server.dispatchCommand(server.getConsoleSender(), "tempban BadPlayer 1d repeated hacking")).isTrue();

        var ban = bans.getActiveBan(targetId);
        assertThat(ban).isNotNull();
        assertThat(ban.getBannedBy()).isNull();
        assertThat(ban.getBannedByName()).isEqualTo("控制台");
        assertThat(ban.getReason()).isEqualTo("repeated hacking");
        assertThat(ban.getIpAddress()).isNull();
        assertThat(ban.getExpireTime() - ban.getBanTime()).isEqualTo(TimeUnit.DAYS.toMillis(1));
    }

    @Test
    void omittedReasonIsStoredWithTheDefaultAndAnnounced() {
        assertThat(sender.performCommand("tempban BadPlayer 1d")).isTrue();

        var ban = bans.getActiveBan(targetId);
        assertThat(ban).isNotNull();
        assertThat(ban.getReason()).isEqualTo("无理由");
        assertThat(ban.getBannedBy()).isEqualTo(sender.getUniqueId().toString());
        assertThat(ban.getBannedByName()).isEqualTo(sender.getName());
        assertThat(ban.getIpAddress()).isNull();
        assertThat(ban.getExpireTime() - ban.getBanTime()).isEqualTo(TimeUnit.DAYS.toMillis(1));

        var replies = new MessageAssertions(messages);
        replies.assertMessage(observer, messages.key("essentials.tempban.broadcast"), Arg.string("player", "BadPlayer"),
                Arg.string("operator", sender.getName()), Arg.component("duration", bans.formatDuration(TimeUnit.DAYS.toMillis(1), observer)));
        replies.assertMessage(observer, messages.key("essentials.ban.reason"), Arg.string("reason", "无理由"));
    }

    private PlayerMock player(ServerMock server, String name) {
        PlayerMock player = server.addPlayer(name);
        player.setLocale(Locale.SIMPLIFIED_CHINESE);
        player.setOp(true);
        player.addAttachment(framework, Server.BROADCAST_CHANNEL_USERS, true);
        return player;
    }

    private void drain(PlayerMock player) {
        while (player.nextComponentMessage() != null) {
        }
    }
}
