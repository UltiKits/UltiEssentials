package com.ultikits.plugins.essentials.service;

import com.ultikits.plugins.essentials.UltiEssentials;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.service.TpaService.TpaResult;
import com.ultikits.plugins.essentials.service.TpaService.TpaRequest;
import com.ultikits.plugins.essentials.service.TpaService.TpaType;
import com.ultikits.plugins.essentials.utils.CancelTeleports;
import com.ultikits.plugins.essentials.utils.EssentialsTestHelper;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.testkit.time.TestTime;
import com.ultikits.ultitools.text.Messages;
import org.bukkit.Location;
import org.bukkit.World;
import org.junit.jupiter.api.*;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for TpaService.
 * <p>
 * 测试TPA传送请求服务。
 *
 * @author wisdomme
 * @version 1.0.0
 */
@DisplayName("TpaService Tests")
@Timeout(value = 30, unit = TimeUnit.SECONDS)
@UltiToolsTest(value = UltiEssentials.class, config = {
        @ConfigOverride(module = UltiEssentials.class, entity = EssentialsConfig.class,
                key = "features.tpa.timeout", value = "5")
})
class TpaServiceTest {

    private ServerMock server;
    private World world;
    private PlayerMock sender;
    private PlayerMock target;
    @Autowired
    private TpaService tpaService;

    @Autowired
    private EssentialsConfig config;

    @Autowired
    private Messages messages;

    @BeforeEach
    void setUp(ServerMock server) {
        this.server = server;
        world = server.addSimpleWorld("tpa_" + server.getWorlds().size());
        sender = server.addPlayer("Sender");
        target = server.addPlayer("Target");
        sender.setLocale(Locale.ENGLISH);
        target.setLocale(Locale.ENGLISH);
        sender.setLocation(new Location(world, 0, 64, 0));
        target.setLocation(new Location(world, 100, 64, 100));
    }

    @AfterEach
    void tearDown() {
        config.setTpaEnabled(true);
        config.setTpaAllowCrossWorld(true);
        for (PlayerMock player : server.getOnlinePlayers().stream().map(PlayerMock.class::cast).toList()) {
            player.disconnect();
        }
    }

    @Nested
    @DisplayName("Send TPA Request Tests")
    class SendTpaRequestTests {

        @Test
        @DisplayName("Should send TPA request successfully")
        void shouldSendTpaRequestSuccessfully() {
            long before = System.currentTimeMillis();
            TpaResult result = tpaService.sendTpaRequest(sender, target);

            assertThat(result).isEqualTo(TpaResult.SENT);
            TpaRequest request = tpaService.getRequest(target.getUniqueId());
            assertThat(request).isNotNull();
            assertThat(request.getSenderUuid()).isEqualTo(sender.getUniqueId());
            assertThat(request.getTargetUuid()).isEqualTo(target.getUniqueId());
            assertThat(request.getType()).isEqualTo(TpaType.TPA);
            assertThat(request.getTimestamp()).isBetween(before, System.currentTimeMillis());
        }

        @Test
        @DisplayName("Should reject self request")
        void shouldRejectSelfRequest() {
            TpaResult result = tpaService.sendTpaRequest(sender, sender);

            assertThat(result).isEqualTo(TpaResult.SELF_REQUEST);
        }

        @Test
        @DisplayName("Should reject when target has pending request")
        void shouldRejectWhenTargetHasPendingRequest() {
            tpaService.sendTpaRequest(sender, target);

            PlayerMock anotherSender = server.addPlayer("Another");
            TpaResult result = tpaService.sendTpaRequest(anotherSender, target);

            assertThat(result).isEqualTo(TpaResult.TARGET_BUSY);
        }

        @Test
        @DisplayName("Should return disabled when feature disabled")
        void shouldReturnDisabledWhenFeatureDisabled() {
            config.setTpaEnabled(false);

            TpaResult result = tpaService.sendTpaRequest(sender, target);

            assertThat(result).isEqualTo(TpaResult.DISABLED);
        }
    }

    @Test
    void rejectsCrossWorldRequestsWhenTheSwitchIsOff() {
        config.setTpaAllowCrossWorld(false);
        target.setLocation(new Location(server.addSimpleWorld("remote_" + server.getWorlds().size()), 0, 64, 0));

        assertThat(tpaService.sendTpaRequest(sender, target)).isEqualTo(TpaResult.CROSS_WORLD_DISABLED);
        assertThat(tpaService.getRequest(target.getUniqueId())).isNull();
    }

    @Test
    void aSecondRequestBeforeCooldownEndsIsRefusedEvenToADifferentTarget() {
        PlayerMock otherTarget = server.addPlayer("OtherTarget");
        otherTarget.setLocation(target.getLocation());
        assertThat(tpaService.sendTpaRequest(sender, target)).isEqualTo(TpaResult.SENT);

        assertThat(tpaService.sendTpaRequest(sender, otherTarget)).isEqualTo(TpaResult.ON_COOLDOWN);
        assertThat(tpaService.getRequest(otherTarget.getUniqueId())).isNull();
    }

    @Nested
    @DisplayName("Send TPA Here Request Tests")
    class SendTpaHereRequestTests {

        @Test
        @DisplayName("Should send TPA here request successfully")
        void shouldSendTpaHereRequestSuccessfully() {
            TpaResult result = tpaService.sendTpaHereRequest(sender, target);

            assertThat(result).isEqualTo(TpaResult.SENT);
            TpaRequest request = tpaService.getRequest(target.getUniqueId());
            assertThat(request).isNotNull();
            assertThat(request.getType()).isEqualTo(TpaService.TpaType.TPA_HERE);
        }
    }

    @Test
    void acceptingTpaHereMovesOnlyTheTargetAndConfirmsArrival() {
        Location original = sender.getLocation();
        assertThat(tpaService.sendTpaHereRequest(sender, target)).isEqualTo(TpaResult.SENT);

        assertThat(tpaService.acceptRequest(target)).isEqualTo(TpaResult.ACCEPTED);

        assertThat(sender.getLocation()).isEqualTo(original);
        assertThat(target.getLocation()).isEqualTo(original);
        assertThat(tpaService.getRequest(target.getUniqueId())).isNull();
        new MessageAssertions(messages).assertMessage(target, messages.key("essentials.teleport.success"));
    }

    @Test
    void crossWorldRefusalKeepsTheOriginalExpiry() {
        TestTime time = new TestTime(server);
        config.setTpaAllowCrossWorld(false);
        assertThat(tpaService.sendTpaRequest(sender, target)).isEqualTo(TpaResult.SENT);
        time.advanceTicks(99);
        target.setLocation(new Location(server.addSimpleWorld("remote_" + server.getWorlds().size()), 0, 64, 0));

        assertThat(tpaService.acceptRequest(target)).isEqualTo(TpaResult.CROSS_WORLD_DISABLED);
        assertThat(tpaService.getRequest(target.getUniqueId())).isNotNull();

        time.advanceTicks(1);
        assertThat(tpaService.getRequest(target.getUniqueId())).isNull();
        MessageAssertions replies = new MessageAssertions(messages);
        replies.assertMessage(sender, messages.key("essentials.tpa.expired"));
        replies.assertMessage(target, messages.key("essentials.tpa.expired"));
    }

    @Test
    void aDisabledAcceptCannotMoveEitherPlayer() {
        Location original = sender.getLocation();
        assertThat(tpaService.sendTpaRequest(sender, target)).isEqualTo(TpaResult.SENT);
        config.setTpaEnabled(false);

        assertThat(tpaService.acceptRequest(target)).isEqualTo(TpaResult.DISABLED);
        assertThat(sender.getLocation()).isEqualTo(original);
        assertThat(sender.nextComponentMessage()).isNull();
    }

    @Test
    void acceptingOrDenyingARequestWithoutAnOnlineSenderStillClearsIt() {
        PlayerMock absent = new PlayerMock(server, "AbsentSender");
        absent.setLocation(sender.getLocation());
        assertThat(server.getPlayer(absent.getUniqueId())).isNull();
        assertThat(tpaService.sendTpaRequest(absent, target)).isEqualTo(TpaResult.SENT);

        assertThat(tpaService.acceptRequest(target)).isEqualTo(TpaResult.SENDER_OFFLINE);
        assertThat(tpaService.getRequest(target.getUniqueId())).isNull();

        PlayerMock otherAbsent = new PlayerMock(server, "OtherAbsentSender");
        otherAbsent.setLocation(sender.getLocation());
        assertThat(tpaService.sendTpaRequest(otherAbsent, target)).isEqualTo(TpaResult.SENT);
        assertThat(tpaService.denyRequest(target)).isEqualTo(TpaResult.DENIED);
        assertThat(tpaService.getRequest(target.getUniqueId())).isNull();
    }

    @Nested
    @DisplayName("Accept Request Tests")
    class AcceptRequestTests {

        @Test
        @DisplayName("Should accept TPA request")
        void shouldAcceptTpaRequest() {
            tpaService.sendTpaRequest(sender, target);

            TpaResult result = tpaService.acceptRequest(target);

            assertThat(result).isEqualTo(TpaResult.ACCEPTED);
            assertThat(tpaService.getRequest(target.getUniqueId())).isNull();
            assertThat(sender.getLocation()).isEqualTo(target.getLocation());
            new MessageAssertions(messages).assertMessage(sender, messages.key("essentials.teleport.success"));
        }

        @Test
        @DisplayName("Should return no request when no pending request")
        void shouldReturnNoRequestWhenNoPendingRequest() {
            TpaResult result = tpaService.acceptRequest(target);

            assertThat(result).isEqualTo(TpaResult.NO_REQUEST);
        }
    }

    @Nested
    @DisplayName("Deny Request Tests")
    class DenyRequestTests {

        @Test
        @DisplayName("Should deny TPA request")
        void shouldDenyTpaRequest() {
            tpaService.sendTpaRequest(sender, target);

            TpaResult result = tpaService.denyRequest(target);

            assertThat(result).isEqualTo(TpaResult.DENIED);
            assertThat(tpaService.getRequest(target.getUniqueId())).isNull();
            new MessageAssertions(messages).assertMessage(sender, messages.key("essentials.tpa.denied_notice"));
        }

        @Test
        @DisplayName("Should return no request when no pending request")
        void shouldReturnNoRequestWhenNoPendingRequest() {
            TpaResult result = tpaService.denyRequest(target);

            assertThat(result).isEqualTo(TpaResult.NO_REQUEST);
        }
    }

    @Test
    void rejectedAcceptanceStillExpiresAtTheOriginalDeadline() {
        TestTime time = new TestTime(server);
        assertThat(tpaService.sendTpaRequest(sender, target)).isEqualTo(TpaResult.SENT);
        time.advanceTicks(80);
        try (var ignored = new CancelTeleports()) {
            assertThat(tpaService.acceptRequest(target)).isEqualTo(TpaResult.TELEPORT_FAILED);
        }
        MessageAssertions replies = new MessageAssertions(messages);
        replies.assertMessage(sender, messages.key("essentials.teleport.failed"));
        time.advanceTicks(19);
        assertThat(tpaService.getRequest(target.getUniqueId())).isNotNull();

        time.advanceTicks(1);
        assertThat(tpaService.getRequest(target.getUniqueId())).isNull();
        replies.assertMessage(sender, messages.key("essentials.tpa.expired"));
        replies.assertMessage(target, messages.key("essentials.tpa.expired"));
        assertThat(tpaService.acceptRequest(target)).isEqualTo(TpaResult.NO_REQUEST);
    }

    @Test
    void expiryClearsTheRequestAndNotifiesBothPlayersAtTheConfiguredTime() {
        TestTime time = new TestTime(server);
        assertThat(tpaService.sendTpaRequest(sender, target)).isEqualTo(TpaResult.SENT);

        time.advanceTicks(99);
        assertThat(tpaService.getRequest(target.getUniqueId())).isNotNull();

        time.advanceTicks(1);
        assertThat(tpaService.getRequest(target.getUniqueId())).isNull();
        MessageAssertions replies = new MessageAssertions(messages);
        replies.assertMessage(sender, messages.key("essentials.tpa.expired"));
        replies.assertMessage(target, messages.key("essentials.tpa.expired"));
    }

    @Test
    void cancelledRequestCannotExpireItsReplacementAtTheOriginalDeadline() {
        TestTime time = new TestTime(server);
        PlayerMock otherSender = server.addPlayer("ReplacementSender");
        otherSender.setLocale(Locale.ENGLISH);
        otherSender.setLocation(sender.getLocation());
        assertThat(tpaService.sendTpaRequest(sender, target)).isEqualTo(TpaResult.SENT);
        time.advanceTicks(20);
        tpaService.cancelRequest(target.getUniqueId());
        assertThat(tpaService.sendTpaRequest(otherSender, target)).isEqualTo(TpaResult.SENT);

        time.advanceTicks(80);
        assertThat(tpaService.getRequest(target.getUniqueId()).getSenderUuid()).isEqualTo(otherSender.getUniqueId());
        assertThat(sender.nextComponentMessage()).isNull();
        assertThat(target.nextComponentMessage()).isNull();

        time.advanceTicks(20);
        new MessageAssertions(messages).assertMessage(target, messages.key("essentials.tpa.expired"));
        assertThat(tpaService.getRequest(target.getUniqueId())).isNull();
    }

    @Test
    void shutdownClearsPendingRequestsAndDoesNotNotifyEitherPlayerAtExpiry() {
        assertThat(tpaService.sendTpaRequest(sender, target)).isEqualTo(TpaResult.SENT);

        tpaService.shutdown();
        new TestTime(server).advanceTicks(100);

        assertThat(tpaService.getRequest(target.getUniqueId())).isNull();
        assertThat(sender.nextComponentMessage()).isNull();
        assertThat(target.nextComponentMessage()).isNull();
    }

    @Nested
    @DisplayName("Cancel Request Tests")
    class CancelRequestTests {

        @Test
        @DisplayName("Should cancel pending request")
        void shouldCancelPendingRequest() {
            tpaService.sendTpaRequest(sender, target);

            tpaService.cancelRequest(target.getUniqueId());

            assertThat(tpaService.getRequest(target.getUniqueId())).isNull();
        }

        @Test
        @DisplayName("Should not error when cancelling non-existent request")
        void shouldNotErrorWhenCancellingNonExistentRequest() {
            Assertions.assertDoesNotThrow(() -> {
                tpaService.cancelRequest(target.getUniqueId());
            });
        }
    }

    @Nested
    @DisplayName("Cooldown Tests")
    class CooldownTests {

        @Test
        @DisplayName("Should not be on cooldown initially")
        void shouldNotBeOnCooldownInitially() {
            boolean onCooldown = tpaService.isOnCooldown(sender.getUniqueId());

            assertThat(onCooldown).isFalse();
            assertThat(tpaService.getRemainingCooldown(sender.getUniqueId())).isZero();
        }

        @Test
        void sendingPrunesExpiredCooldownsButKeepsLiveOnes() throws Exception {
            Map<UUID, Long> cooldowns = cooldownEntries();
            cooldowns.clear();
            long now = System.currentTimeMillis();
            long expiredAt = now - config.getTpaCooldown() * 1000L - 1_000L;
            UUID expired = UUID.randomUUID();
            UUID stillCooling = UUID.randomUUID();
            cooldowns.put(expired, expiredAt);
            cooldowns.put(UUID.randomUUID(), expiredAt);
            cooldowns.put(stillCooling, now);

            assertThat(tpaService.sendTpaRequest(sender, target)).isEqualTo(TpaResult.SENT);

            assertThat(cooldowns.keySet()).containsExactlyInAnyOrder(stillCooling, sender.getUniqueId());
            assertThat(tpaService.isOnCooldown(stillCooling)).isTrue();
            assertThat(tpaService.isOnCooldown(expired)).isFalse();
        }

        @Test
        void readingPrunesAnExpiredCooldown() throws Exception {
            Map<UUID, Long> cooldowns = cooldownEntries();
            UUID expired = UUID.randomUUID();
            cooldowns.put(expired, System.currentTimeMillis() - config.getTpaCooldown() * 1000L - 1_000L);

            assertThat(tpaService.isOnCooldown(expired)).isFalse();
            assertThat(tpaService.getRemainingCooldown(expired)).isZero();
            assertThat(cooldowns).doesNotContainKey(expired);
        }

        @SuppressWarnings("unchecked")
        private Map<UUID, Long> cooldownEntries() throws Exception {
            return (Map<UUID, Long>) EssentialsTestHelper.getField(tpaService, "cooldowns");
        }

        @Test
        @DisplayName("Should be on cooldown after sending request")
        void shouldBeOnCooldownAfterSendingRequest() {
            tpaService.sendTpaRequest(sender, target);

            boolean onCooldown = tpaService.isOnCooldown(sender.getUniqueId());

            assertThat(onCooldown).isTrue();
        }

        @Test
        @DisplayName("Should calculate remaining cooldown")
        void shouldCalculateRemainingCooldown() {
            tpaService.sendTpaRequest(sender, target);

            int remaining = tpaService.getRemainingCooldown(sender.getUniqueId());

            assertThat(remaining).isGreaterThan(0);
            assertThat(remaining).isLessThanOrEqualTo(10);
        }
    }

    @Nested
    @DisplayName("Player Quit Tests")
    class PlayerQuitTests {

        @Test
        @DisplayName("Should clean up when target quits")
        void shouldCleanUpWhenTargetQuits() {
            tpaService.sendTpaRequest(sender, target);

            tpaService.onPlayerQuit(target.getUniqueId());

            assertThat(tpaService.getRequest(target.getUniqueId())).isNull();
        }

        @Test
        @DisplayName("Should clean up when sender quits")
        void shouldCleanUpWhenSenderQuits() {
            tpaService.sendTpaRequest(sender, target);

            tpaService.onPlayerQuit(sender.getUniqueId());

            assertThat(tpaService.getRequest(target.getUniqueId())).isNull();
        }
    }

    @Test
    void requestTypesAndResultVocabularyRemainStable() {
        assertThat(TpaType.values()).containsExactly(TpaType.TPA, TpaType.TPA_HERE);
        assertThat(TpaResult.values()).containsExactly(TpaResult.SENT, TpaResult.ACCEPTED, TpaResult.DENIED,
                TpaResult.NO_REQUEST, TpaResult.SELF_REQUEST, TpaResult.TARGET_BUSY, TpaResult.SENDER_OFFLINE,
                TpaResult.ON_COOLDOWN, TpaResult.CROSS_WORLD_DISABLED, TpaResult.DISABLED, TpaResult.TELEPORT_FAILED);
    }
}
