package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.service.TpaService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.beans.BeanOverrides;
import com.ultikits.ultitools.testkit.beans.ConfigureTestBeans;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mockStatic;

@UltiToolsTest(UltiEssentials.class)
class TpaResultRoutingTest {
    @Autowired private TpaService service;
    @Autowired private Messages messages;
    private PlayerMock sender;
    private PlayerMock target;
    private RouteProbe probe;

    @ConfigureTestBeans
    static void wireResultProbe(BeanOverrides overrides) {
        overrides.replace(UltiEssentials.class, TpaService.class, new RouteProbe());
    }

    @BeforeEach
    void setUp(ServerMock server) {
        probe = (RouteProbe) service;
        probe.result = TpaService.TpaResult.DISABLED;
        probe.sent = 0;
        probe.seconds = 0;
        probe.pending = null;
        sender = server.addPlayer("Sender");
        target = server.addPlayer("Target");
        sender.setLocale(Locale.SIMPLIFIED_CHINESE);
        target.setLocale(Locale.SIMPLIFIED_CHINESE);
        for (String permission : List.of("tpa", "tpahere", "tpaccept")) {
            var framework = server.getPluginManager().getPlugin("UltiTools");
            sender.addAttachment(framework, "ultiessentials." + permission, true);
            target.addAttachment(framework, "ultiessentials." + permission, true);
        }
        while (sender.nextComponentMessage() != null) {
        }
        while (target.nextComponentMessage() != null) {
        }
    }

    @AfterEach
    void cleanUp() {
        sender.disconnect();
        target.disconnect();
    }

    @ParameterizedTest
    @CsvSource({"tpa, 30", "tpahere, 17"})
    void cooldownReportKeepsTheActualSecondsAndChineseUnit(String label, int seconds) {
        probe.result = TpaService.TpaResult.ON_COOLDOWN;
        probe.seconds = seconds;

        assertThat(sender.performCommand(label + " Target")).isTrue();

        assertThat(sender.nextComponentMessage()).isEqualTo(Component.text("请稍后再发送请求（" + seconds + " 秒）"));
        assertThat(target.nextComponentMessage()).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"tpa", "tpahere"})
    void aDisabledServiceResultStillNotifiesOnlyTheSender(String label) {
        assertThat(sender.performCommand(label + " Target")).isTrue();

        new MessageAssertions(messages).assertMessage(sender, messages.key("essentials.error.feature_disabled"));
        assertThat(probe.sent).isOne();
        assertThat(target.nextComponentMessage()).isNull();
    }

    @Test
    void aNameWhichResolvesToAnOfflineHandleIsStillRefused(ServerMock server) {
        var absent = new PlayerMock(server, "OfflineTarget");
        assertThat(absent.isOnline()).isFalse();
        try (var bukkit = mockStatic(Bukkit.class, CALLS_REAL_METHODS)) {
            bukkit.when(() -> Bukkit.getPlayerExact("OfflineTarget")).thenReturn(absent);
            assertThat(sender.performCommand("tpahere OfflineTarget")).isTrue();
        }

        new MessageAssertions(messages).assertMessage(sender, messages.key("essentials.tpa.player_offline"));
        assertThat(probe.sent).isZero();
    }

    @Test
    void aRequestThatDisappearsBeforeAcceptStillReportsNoRequest() {
        probe.pending = new TpaService.TpaRequest(sender.getUniqueId(), target.getUniqueId(),
                TpaService.TpaType.TPA, System.currentTimeMillis());
        probe.result = TpaService.TpaResult.NO_REQUEST;

        assertThat(target.performCommand("tpaccept")).isTrue();

        new MessageAssertions(messages).assertMessage(target, messages.key("essentials.tpa.no_pending"));
        assertThat(sender.nextComponentMessage()).isNull();
    }

    private static final class RouteProbe extends TpaService {
        private TpaResult result;
        private TpaRequest pending;
        private int seconds;
        private int sent;

        @Override
        public TpaResult sendTpaRequest(Player sender, Player target) {
            sent++;
            return result;
        }

        @Override
        public TpaResult sendTpaHereRequest(Player sender, Player target) {
            sent++;
            return result;
        }

        @Override
        public int getRemainingCooldown(UUID uuid) {
            return seconds;
        }

        @Override
        public TpaRequest getRequest(UUID targetUuid) {
            return pending;
        }

        @Override
        public TpaResult acceptRequest(Player target) {
            return result;
        }
    }
}
