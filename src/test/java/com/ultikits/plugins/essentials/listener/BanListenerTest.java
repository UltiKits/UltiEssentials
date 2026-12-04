package com.ultikits.plugins.essentials.listener;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.service.BanService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(UltiEssentials.class)
class BanListenerTest {
    @Autowired
    private BanService bans;

    @Autowired
    private EssentialsConfig config;

    @AfterEach
    void restoreBanEnforcement() {
        config.setBanEnabled(true);
    }

    @Test
    void allowsLoginWithNoMatchingRecord() throws UnknownHostException {
        var login = login(UUID.randomUUID(), "192.0.2.10");

        assertThat(login.getLoginResult()).isEqualTo(AsyncPlayerPreLoginEvent.Result.ALLOWED);
    }

    @Test
    void rejectsLoginWithAUuidBan() throws UnknownHostException {
        UUID playerId = bannedPlayer();
        var login = login(playerId, "192.0.2.11");

        assertThat(login.getLoginResult()).isEqualTo(AsyncPlayerPreLoginEvent.Result.KICK_BANNED);
        assertThat(login.kickMessage()).isEqualTo(bans.formatKickMessage(bans.getActiveBan(playerId), Audience.empty()));
        assertThat(reason(login)).contains("UUID reason", "ProbeAdmin");
    }

    @Test
    void rejectsLoginWithOnlyAnIpBan() throws UnknownHostException {
        String ip = "192.0.2.12";
        banIp(ip);
        var login = login(UUID.randomUUID(), ip);

        assertThat(login.getLoginResult()).isEqualTo(AsyncPlayerPreLoginEvent.Result.KICK_BANNED);
        assertThat(login.kickMessage()).isEqualTo(bans.formatKickMessage(bans.getActiveIpBan(ip), Audience.empty()));
        assertThat(reason(login)).contains("IP reason", "ProbeAdmin");
    }

    @Test
    void reportsTheUuidBanWhenBothMatch() throws UnknownHostException {
        String ip = "192.0.2.13";
        UUID playerId = bannedPlayer();
        banIp(ip);
        var login = login(playerId, ip);

        assertThat(login.getLoginResult()).isEqualTo(AsyncPlayerPreLoginEvent.Result.KICK_BANNED);
        assertThat(reason(login)).contains("UUID reason").doesNotContain("IP reason");
    }

    @Test
    void disablingBanEnforcementAllowsLoginWithoutDeletingBanRecords() throws UnknownHostException {
        String ip = "192.0.2.14";
        UUID playerId = bannedPlayer();
        banIp(ip);
        config.setBanEnabled(false);

        var login = login(playerId, ip);

        assertThat(login.getLoginResult()).isEqualTo(AsyncPlayerPreLoginEvent.Result.ALLOWED);
        assertThat(bans.getBanHistory(playerId)).singleElement().satisfies(ban -> assertThat(ban.isActive()).isTrue());
        config.setBanEnabled(true);
        assertThat(bans.getActiveIpBan(ip)).isNotNull();
        assertThat(login(playerId, ip).getLoginResult()).isEqualTo(AsyncPlayerPreLoginEvent.Result.KICK_BANNED);
    }

    private AsyncPlayerPreLoginEvent login(UUID playerId, String address) throws UnknownHostException {
        var event = new AsyncPlayerPreLoginEvent("JoiningPlayer", InetAddress.getByName(address), playerId);
        CompletableFuture.runAsync(event::callEvent).join();
        return event;
    }

    private UUID bannedPlayer() {
        UUID playerId = UUID.randomUUID();
        assertThat(bans.banPlayer(playerId, "JoiningPlayer", "UUID reason", null, "ProbeAdmin"))
                .isEqualTo(BanService.BanResult.SUCCESS);
        return playerId;
    }

    private void banIp(String address) {
        assertThat(bans.banIp(address, "IP reason", null, "ProbeAdmin")).isEqualTo(BanService.IpBanResult.SUCCESS);
    }

    private String reason(AsyncPlayerPreLoginEvent login) {
        return PlainTextComponentSerializer.plainText().serialize(login.kickMessage());
    }
}
