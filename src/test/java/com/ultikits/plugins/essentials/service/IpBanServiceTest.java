package com.ultikits.plugins.essentials.service;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.entity.BanData;
import com.ultikits.plugins.essentials.utils.EssentialsTestHelper;
import com.ultikits.plugins.essentials.utils.SilentlyFailingStore;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.interfaces.impl.data.json.SimpleJsonDataOperator;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.text.Messages;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.BanList;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.file.Path;
import java.util.Date;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@UltiToolsTest(UltiEssentials.class)
@Timeout(25)
class IpBanServiceTest {
    @TempDir Path directory;
    private BanService service;
    private EssentialsConfig config;
    private SilentlyFailingStore<BanData> store;

    @Autowired
    private Messages messages;

    @BeforeEach
    void setUp(ServerMock server) throws Exception {
        var framework = (JavaPlugin) server.getPluginManager().getPlugin("UltiTools");
        framework.getConfig().set("fallback-language", "en");
        config = new EssentialsConfig();
        store = new SilentlyFailingStore<>(directory.toString(), BanData.class);
        service = new BanService();
        EssentialsTestHelper.setField(service, "config", config);
        EssentialsTestHelper.setField(service, "messages", messages);
        EssentialsTestHelper.setField(service, "banOperator", store);
    }

    // Reflection lets the feature's absence fail as an assertion/execution, not a compiler error.
    private String ban(String ip, String reason) throws Exception {
        return BanService.class.getMethod("banIp", String.class, String.class, UUID.class, String.class)
                .invoke(service, ip, reason, null, "Console").toString();
    }

    private String unban(String ip) throws Exception {
        return BanService.class.getMethod("unbanIp", String.class).invoke(service, ip).toString();
    }

    private String normalize(String ip) throws Exception {
        return (String) BanService.class.getMethod("normalizeIpAddress", String.class).invoke(null, ip);
    }

    @ParameterizedTest
    @ValueSource(strings = {"192.0.2.1", "2001:db8::1", "2001:0DB8:0:0:0:0:0:1", "::1", "::ffff:192.0.2.1"})
    void storesAndLiftsCanonicalIpOnlyRecordsAcrossReopen(String ip) throws Exception {
        String canonical = InetAddress.getByName(ip).getHostAddress();
        assertThat(normalize(ip)).isEqualTo(canonical);
        assertThat(ban(ip, null)).isEqualTo("SUCCESS");
        BanData record = service.getActiveIpBan(canonical);
        assertThat(record).isNotNull();
        assertThat(record.getPlayerUuid()).isNull();
        assertThat(record.getPlayerName()).isEqualTo(canonical);
        assertThat(record.getId()).isNotBlank();
        assertThat(record.getReason()).isEqualTo("No reason");
        assertThat(record.isPermanent()).isTrue();
        assertThat(ban(canonical, "again")).isEqualTo("ALREADY_BANNED");
        assertThat(store.getAll()).hasSize(1);
        store.flush();
        SimpleJsonDataOperator<BanData> reopened = new SimpleJsonDataOperator<>(directory.toString(), BanData.class);
        EssentialsTestHelper.setField(service, "banOperator", reopened);
        assertThat(service.getActiveIpBan(canonical)).isNotNull();
        assertThat(unban(ip)).isEqualTo("REMOVED");
        reopened.flush();
        EssentialsTestHelper.setField(service, "banOperator",
                new SimpleJsonDataOperator<>(directory.toString(), BanData.class));
        assertThat(service.getActiveIpBan(canonical)).isNull();
        assertThat(unban(ip)).isEqualTo("NOT_BANNED");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"localhost", "example.com", "127.1", "1234", "192.0.2.999", "01.2.3.4",
            "192.0.2.1:25565", "192.0.2.0/24", "[::1]", "fe80::1%eth0", "2001:::1", " ::1", "abcd:host"})
    void rejectsNonliteralOrAmbiguousAddressesWithoutWriting(String ip) throws Exception {
        assertThat(normalize(ip)).isNull();
        assertThat(ban(ip, "bad")).isEqualTo("INVALID_ADDRESS");
        assertThat(store.getAll()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(ints = {255, 256, 300, 999})
    void boundsEveryIpv4OctetBeforeResolution(int octet) throws Exception {
        for (int position = 0; position < 4; position++) {
            String[] parts = {"1", "2", "3", "4"};
            parts[position] = Integer.toString(octet);
            String ip = String.join(".", parts);
            // This is the actual guard before getByName, not just its eventual return value.
            assertThat(BanService.IPV4_LITERAL.matcher(ip).matches()).as(ip).isEqualTo(octet <= 255);
            assertThat(normalize(ip)).as(ip).isEqualTo(octet <= 255 ? ip : null);
        }
    }

    @Test
    void ipv4GuardAcceptsExactlyZeroTo255InEveryPosition() {
        for (int octet = 0; octet <= 999; octet++) {
            for (int position = 0; position < 4; position++) {
                String[] parts = {"1", "2", "3", "4"};
                parts[position] = Integer.toString(octet);
                String ip = String.join(".", parts);
                assertThat(BanService.IPV4_LITERAL.matcher(ip).matches()).as(ip).isEqualTo(octet <= 255);
            }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"127.1", "127.0.1", "2130706433", "4294967295", "4294967296",
            "0177.0.0.1", "127.00.0.1", "127.0.00.1", "127.0.0.01", "0x7f000001",
            "0x7f.0.0.1", "+127.0.0.1", "-1.0.0.1", "127.0.0.1.", "256.0.0.1",
            "1.2.3.1000", "1.2.3", "1.2.3.4.5"})
    void rejectsAlternativeNumericFormsAtTheResolverGuard(String ip) throws Exception {
        assertThat(BanService.IPV4_LITERAL.matcher(ip).matches()).isFalse();
        assertThat(normalize(ip)).isNull();
    }

    @Test
    void disabledCreationDoesNotPreventLifting() throws Exception {
        assertThat(ban("192.0.2.1", "test")).isEqualTo("SUCCESS");
        config.setBanEnabled(false);
        assertThat(ban("192.0.2.2", "test")).isEqualTo("DISABLED");
        assertThat(unban("192.0.2.1")).isEqualTo("REMOVED");
    }

    @Test
    void noOpInsertDoesNotKickOrReportSuccess() throws Exception {
        SimpleJsonDataOperator<BanData> noInsert = spy(store);
        doNothing().when(noInsert).insert(any(BanData.class));
        EssentialsTestHelper.setField(service, "banOperator", noInsert);
        assertThat(ban("192.0.2.1", "test")).isEqualTo("FAILED");
        verify(noInsert).insert(any(BanData.class));
        assertThat(store.getAll()).isEmpty();
    }

    @Test
    void kicksEveryMatchingConnectionButLeavesOtherAddressesAndNullSockets(ServerMock server) throws Exception {
        if (server.getWorlds().isEmpty()) {
            server.addSimpleWorld("ip_bans");
        }
        var first = new KickRecipient(server, "First");
        var second = new KickRecipient(server, "Second");
        server.addPlayer(first);
        server.addPlayer(second);
        var other = server.addPlayer("Other");
        var missing = server.addPlayer("Missing");
        first.setAddress(new InetSocketAddress("192.0.2.1", 1000));
        second.setAddress(new InetSocketAddress("192.0.2.1", 2000));
        other.setAddress(new InetSocketAddress("192.0.2.2", 1000));
        missing.setAddress(null);

        try {
            assertThat(ban("192.0.2.1", "griefing")).isEqualTo("SUCCESS");
            var record = service.getActiveIpBan("192.0.2.1");
            assertThat(first.kickMessage).isEqualTo(service.formatKickMessage(record, first));
            assertThat(second.kickMessage).isEqualTo(service.formatKickMessage(record, second));
            assertThat(PlainTextComponentSerializer.plainText().serialize(first.kickMessage)).contains("griefing");
            assertThat(first.isOnline()).isFalse();
            assertThat(second.isOnline()).isFalse();
            assertThat(other.isOnline()).isTrue();
            assertThat(missing.isOnline()).isTrue();
        } finally {
            other.disconnect();
            missing.disconnect();
        }
    }

    @Test
    void survivingRecordsAreFailureAndAllMatchingRecordsAreAttempted() throws Exception {
        assertThat(ban("192.0.2.1", "test")).isEqualTo("SUCCESS");
        BanData combined = BanData.builder().uuid(UUID.randomUUID()).playerUuid(UUID.randomUUID().toString())
                .playerName("Legacy").ipAddress("192.0.2.1").active(true).expireTime(-1).build();
        store.insert(combined);
        store.ignoreUpdates();
        assertThat(unban("192.0.2.1")).isEqualTo("FAILED");
        assertThat(store.updateAttempts()).isEqualTo(2);
        assertThat(service.getActiveIpBan("192.0.2.1")).isNotNull();
    }

    @Test
    void removesAllMatchingRecordsWithoutTouchingOtherIpsOrUuidBans() throws Exception {
        ban("192.0.2.1", "test");
        store.insert(BanData.builder().uuid(UUID.randomUUID()).playerName("Legacy")
                .ipAddress("192.0.2.1").active(true).expireTime(-1).build());
        ban("192.0.2.2", "other");
        UUID player = UUID.randomUUID();
        service.banPlayer(player, "Player", "UUID ban", null, "Console");
        assertThat(unban("192.0.2.1")).isEqualTo("REMOVED");
        assertThat(service.getActiveIpBan("192.0.2.1")).isNull();
        assertThat(service.getActiveIpBan("192.0.2.2")).isNotNull();
        assertThat(service.getActiveBan(player)).isNotNull();
    }

    @Test
    @SuppressWarnings("deprecation")
    void checksServerIpListWithoutChangingIt(ServerMock server) {
        BanList<?> list = server.getBanList(BanList.Type.IP);
        list.addBan("192.0.2.1", "Independent ban", (Date) null, "Console");
        try {
            assertThat(service.isIpBannedInServerBanList("192.0.2.1")).isTrue();
            assertThat(service.isIpBannedInServerBanList("192.0.2.2")).isFalse();
            assertThat(list.getBanEntry("192.0.2.1").getReason()).isEqualTo("Independent ban");
            assertThat(list.getBanEntries()).hasSize(1);
        } finally {
            list.pardon("192.0.2.1");
        }
    }

    private static final class KickRecipient extends PlayerMock {
        private Component kickMessage;

        private KickRecipient(ServerMock server, String name) {
            super(server, name);
        }

        @Override
        public void kick(Component message) {
            kickMessage = message;
            super.kick(message);
        }
    }
}
