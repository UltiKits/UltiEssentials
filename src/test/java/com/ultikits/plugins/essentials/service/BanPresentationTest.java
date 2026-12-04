package com.ultikits.plugins.essentials.service;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.entity.BanData;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(UltiEssentials.class)
class BanPresentationTest {
    @Autowired
    private BanService bans;

    @ParameterizedTest
    @CsvSource({"604800000,7天,7d", "18000000,5小时,5h", "1800000,30分钟,30m", "45000,45秒,45s",
            "95400000,1天 2小时 30分钟,1d 2h 30m", "9000000,2小时 30分钟,2h 30m", "0,已过期,Expired",
            "-1000,已过期,Expired", "500,0秒,0s"})
    void durationFormatsEachUnitAndExpiryInTheViewersLanguage(long millis, String expectedZh, String expectedEn,
                                                             ServerMock server) {
        var chinese = viewer(server, "Chinese", Locale.SIMPLIFIED_CHINESE);
        var english = viewer(server, "English", Locale.ENGLISH);
        assertThat(bans.formatDuration(millis, chinese).compact()).isEqualTo(Component.text(expectedZh));
        assertThat(bans.formatDuration(millis, english).compact()).isEqualTo(Component.text(expectedEn));
    }

    @Test
    void kickMessagesRetainStyledHeadingReasonOperatorAndDuration(ServerMock server) {
        var chinese = viewer(server, "Chinese", Locale.SIMPLIFIED_CHINESE);
        var english = viewer(server, "English", Locale.ENGLISH);
        BanData permanent = BanData.builder().uuid(UUID.randomUUID()).reason("Cheating").bannedByName("Admin")
                .expireTime(-1).active(true).build();
        BanData temporary = BanData.builder().uuid(UUID.randomUUID()).reason("Griefing").bannedByName("Mod")
                .expireTime(System.currentTimeMillis() + TimeUnit.DAYS.toMillis(2)).active(true).build();
        var serializer = PlainTextComponentSerializer.plainText();

        var permanentZh = bans.formatKickMessage(permanent, chinese);
        assertThat(permanentZh.children().getFirst()).isEqualTo(Component.text("你已被封禁", NamedTextColor.RED));
        assertThat(serializer.serialize(permanentZh)).contains("Cheating", "Admin", "永久封禁");
        var temporaryZh = bans.formatKickMessage(temporary, chinese);
        assertThat(temporaryZh.children().getFirst()).isEqualTo(Component.text("你已被封禁", NamedTextColor.RED));
        assertThat(serializer.serialize(temporaryZh)).contains("Griefing", "Mod", "剩余时间");

        var permanentEn = bans.formatKickMessage(permanent, english);
        assertThat(permanentEn.children().getFirst()).isEqualTo(Component.text("You have been banned", NamedTextColor.RED));
        assertThat(serializer.serialize(permanentEn)).contains("Cheating", "Admin", "Permanent");
        var temporaryEn = bans.formatKickMessage(temporary, english);
        assertThat(temporaryEn.children().getFirst()).isEqualTo(Component.text("You have been banned", NamedTextColor.RED));
        assertThat(serializer.serialize(temporaryEn)).contains("Griefing", "Mod", "Time left");
    }

    private PlayerMock viewer(ServerMock server, String name, Locale locale) {
        if (server.getWorlds().isEmpty()) {
            server.addSimpleWorld("ban_messages");
        }
        PlayerMock viewer = server.addPlayer(name);
        viewer.setLocale(locale);
        return viewer;
    }
}
