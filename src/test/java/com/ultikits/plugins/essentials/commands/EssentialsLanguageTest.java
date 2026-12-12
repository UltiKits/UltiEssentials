package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.entity.BanData;
import com.ultikits.plugins.essentials.service.BanService;
import com.ultikits.plugins.essentials.service.TpaService;
import com.ultikits.ultitools.UltiTools;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.command.MessageTarget;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.time.Duration;
import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(value = UltiEssentials.class, config = {
        @ConfigOverride(module = UltiEssentials.class, entity = EssentialsConfig.class,
                key = "features.ban.broadcast-ban", value = "false"),
        @ConfigOverride(module = UltiEssentials.class, entity = EssentialsConfig.class,
                key = "features.scoreboard.enabled", value = "true"),
        @ConfigOverride(module = UltiEssentials.class, entity = EssentialsConfig.class,
                key = "features.tpa.cooldown", value = "6")
})
class EssentialsLanguageTest {
    @Autowired
    private BanService bans;

    @Autowired
    private TpaService tpa;

    @Autowired
    private Messages messages;

    @BeforeEach
    void setUp(ServerMock server) {
        if (server.getWorlds().isEmpty()) {
            server.addSimpleWorld("messages");
        }
        var config = ((UltiTools) server.getPluginManager().getPlugin("UltiTools")).getConfig();
        config.set("language", "auto");
        config.set("fallback-language", "en");
    }

    @AfterEach
    void disconnectPlayers(ServerMock server) {
        List.copyOf(server.getOnlinePlayers()).stream().map(PlayerMock.class::cast).forEach(PlayerMock::disconnect);
    }

    @Test
    void scoreboardToggleUsesEachViewersLanguage(ServerMock server) {
        var english = player(server, "English", Locale.ENGLISH);
        var chinese = player(server, "Chinese", Locale.SIMPLIFIED_CHINESE);

        for (PlayerMock viewer : List.of(english, chinese)) {
            run(viewer, "scoreboard off");
            drain(viewer);
            run(viewer, "scoreboard");
        }

        assertThat(english.nextMessage()).isEqualTo("§aScoreboard enabled");
        assertThat(chinese.nextMessage()).isEqualTo("§a计分板已启用");
    }

    @Test
    void banFromConsoleUsesEnglishFallbackAndIncludesItsOperator(ServerMock server) {
        server.addPlayer("Griefer").disconnect();
        var console = (MessageTarget) server.getConsoleSender();
        drain(console);

        assertThat(server.dispatchCommand(server.getConsoleSender(), "eban Griefer")).isTrue();

        assertThat(console.nextMessage()).isEqualTo("§c[Ban] §fGriefer §7was permanently banned by Console");
        assertThat(console.nextMessage()).isEqualTo("§7Reason: §fNo reason");
        assertThat(console.nextComponentMessage()).isNull();
    }

    @Test
    void tpaRequestNotifiesTheSenderAndTargetInEnglish(ServerMock server) {
        var sender = player(server, "Alice", Locale.ENGLISH);
        var target = player(server, "Bob", Locale.ENGLISH);
        drain(sender);

        run(sender, "tpa Bob");

        assertThat(sender.nextMessage()).isEqualTo("Teleport request sent to Bob");
        assertThat(sender.nextMessage()).isEqualTo("Waiting for them to accept...");
        assertThat(target.nextMessage()).isEqualTo("Alice wants to teleport to you");
        assertThat(target.nextMessage()).isEqualTo("Use /tpaccept to accept or /tpdeny to deny");
        assertThat(sender.nextComponentMessage()).isNull();
        assertThat(target.nextComponentMessage()).isNull();
    }

    @Test
    void tpaCooldownShowsTheRemainingTimeInSeconds(ServerMock server) {
        var sender = player(server, "Waiter", Locale.ENGLISH);
        var target = player(server, "Companion", Locale.ENGLISH);
        assertThat(tpa.sendTpaRequest(sender, target)).isEqualTo(TpaService.TpaResult.SENT);
        drain(sender);
        int before = tpa.getRemainingCooldown(sender.getUniqueId());

        run(sender, "tpa Companion");

        int after = tpa.getRemainingCooldown(sender.getUniqueId());
        assertThat(after).isPositive();
        var line = sender.nextMessage();
        assertThat(line).matches("Please wait before sending another request \\([0-6]s\\)");
        assertThat(Integer.parseInt(line.substring(line.lastIndexOf('(') + 1, line.length() - 2)))
                .isBetween(after, before);
        assertThat(sender.nextComponentMessage()).isNull();
        tpa.cancelRequest(target.getUniqueId());

        var key = messages.key("essentials.tpa.cooldown");
        var seconds = Arg.number("seconds", 5);
        messages.send(sender, key, seconds);
        new MessageAssertions(messages).assertMessage(sender, key, seconds);
        assertThat(LegacyComponentSerializer.legacySection().serialize(messages.render(key, sender, seconds)))
                .isEqualTo("Please wait before sending another request (5s)");
    }

    @Test
    void kickScreenUsesEnglishAndPreservesEveryStyledLine(ServerMock server) {
        var viewer = player(server, "EnglishViewer", Locale.ENGLISH);
        long now = System.currentTimeMillis();
        BanData ban = new BanData() {
            @Override
            public long getRemainingTime() {
                return Duration.ofDays(1).plusHours(2).plusMinutes(30).toMillis();
            }
        };
        ban.setReason("griefing");
        ban.setBannedByName("Moderator");
        ban.setBanTime(now);
        ban.setExpireTime(now + ban.getRemainingTime());
        ban.setActive(true);
        var serializer = LegacyComponentSerializer.legacySection();

        assertThat(serializer.serialize(bans.formatKickMessage(ban, viewer)).replace("§r\n", "\n")).isEqualTo(
                "§cYou have been banned\n\n§7Reason: §fgriefing\n§7Banned by: §fModerator\n"
                        + "§7Time left: §f1d 2h 30m\n\n§7If you think this is a mistake, contact the server staff");
        assertThat(serializer.serialize(bans.formatDuration(0, viewer))).isEqualTo("Expired");
    }

    private PlayerMock player(ServerMock server, String name, Locale locale) {
        var player = server.addPlayer(name);
        player.setLocale(locale);
        player.setOp(true);
        drain(player);
        return player;
    }

    private void run(PlayerMock player, String line) {
        assertThat(player.performCommand(line)).isTrue();
    }

    private void drain(MessageTarget recipient) {
        while (recipient.nextComponentMessage() != null) {
        }
    }
}
