package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.utils.CancelTeleports;
import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.service.TpaService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import org.bukkit.Location;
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

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(UltiEssentials.class)
class TpaCommandsTest {
    @Autowired private EssentialsConfig config;
    @Autowired private TpaService requests;
    @Autowired private Messages messages;
    private PlayerMock sender;
    private PlayerMock target;
    private PlayerMock other;

    @BeforeEach
    void setUp(ServerMock server) {
        sender = join(server, "Sender");
        target = join(server, "Target");
        other = join(server, "OtherSender");
        sender.setLocation(new Location(sender.getWorld(), 15, 70, 20));
        target.setLocation(new Location(sender.getWorld(), 123, 70, 204));
        other.setLocation(sender.getLocation());
    }

    @AfterEach
    void cleanUp() {
        config.setTpaEnabled(true);
        config.setTpaAllowCrossWorld(true);
        for (PlayerMock player : List.of(sender, target, other)) {
            if (player.isOnline()) {
                player.disconnect();
            }
        }
    }

    @ParameterizedTest
    @CsvSource({"tpa, essentials.tpa.request_to_you, TPA", "tpahere, essentials.tpa.request_here, TPA_HERE"})
    void requestAndAcceptMoveTheCorrectPlayerAndNotifyBoth(String label, String notice, TpaService.TpaType type) {
        Location senderOrigin = sender.getLocation();
        Location targetOrigin = target.getLocation();
        PlayerMock moving = type == TpaService.TpaType.TPA ? sender : target;
        Location arrival = type == TpaService.TpaType.TPA ? targetOrigin : senderOrigin;
        run(sender, label + " Target");

        expect(sender, "essentials.tpa.sent", Arg.string("player", "Target"));
        expect(sender, "essentials.tpa.waiting");
        expect(target, notice, Arg.string("player", "Sender"));
        expect(target, "essentials.tpa.hint");
        assertThat(requests.getRequest(target.getUniqueId()).getType()).isEqualTo(type);
        assertThat(sender.getLocation()).isEqualTo(senderOrigin);
        assertThat(target.getLocation()).isEqualTo(targetOrigin);

        run(target, "tpok");

        expect(moving, "essentials.teleport.success");
        expect(target, "essentials.tpa.accepted");
        expect(sender, "essentials.tpa.accepted_by", Arg.string("player", "Target"));
        assertThat(sender.getLocation()).isEqualTo(arrival);
        assertThat(target.getLocation()).isEqualTo(arrival);
        assertThat(requests.getRequest(target.getUniqueId())).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"tpa", "tpahere"})
    void selfOfflineBusyAndCrossWorldRefusalsDoNotNotifyTheTarget(String label, ServerMock server) {
        run(sender, label + " Sender");
        expect(sender, "essentials.tpa.self");
        run(sender, label + " NoSuchPlayer");
        expect(sender, "essentials.tpa.player_offline");
        assertThat(requests.sendTpaRequest(other, target)).isEqualTo(TpaService.TpaResult.SENT);
        run(sender, label + " Target");
        expect(sender, "essentials.tpa.target_has_pending");
        assertThat(requests.getRequest(target.getUniqueId()).getSenderUuid()).isEqualTo(other.getUniqueId());
        requests.cancelRequest(target.getUniqueId());

        config.setTpaAllowCrossWorld(false);
        var remote = server.addSimpleWorld("different_" + server.getWorlds().size());
        target.setLocation(new Location(remote, 100, 64, 100));
        run(sender, label + " Target");
        expect(sender, "essentials.tpa.cross_world");
        assertThat(requests.getRequest(target.getUniqueId())).isNull();
        assertThat(target.nextComponentMessage()).isNull();
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void acceptanceRechecksBothWorlds(boolean here, ServerMock server) {
        config.setTpaAllowCrossWorld(false);
        var sent = here ? requests.sendTpaHereRequest(sender, target) : requests.sendTpaRequest(sender, target);
        assertThat(sent).isEqualTo(TpaService.TpaResult.SENT);
        var pending = requests.getRequest(target.getUniqueId());
        PlayerMock destination = here ? sender : target;
        Location original = destination.getLocation();
        var remote = server.addSimpleWorld("remote_" + server.getWorlds().size());
        destination.setLocation(new Location(remote, 100, 64, 100));
        Location senderBefore = sender.getLocation();
        Location targetBefore = target.getLocation();

        run(target, "tpaccept");

        assertThat(sender.getLocation()).isEqualTo(senderBefore);
        assertThat(target.getLocation()).isEqualTo(targetBefore);
        expect(target, "essentials.tpa.cross_world");
        assertThat(requests.getRequest(target.getUniqueId())).isSameAs(pending);

        destination.setLocation(original);
        run(target, "tpaccept");
        assertThat(sender.getLocation()).isEqualTo(original);
        assertThat(target.getLocation()).isEqualTo(original);
        assertThat(requests.getRequest(target.getUniqueId())).isNull();
    }

    @Test
    void denyClearsTheRequestAndNotifiesBothPlayersWithoutMovingThem() {
        Location origin = sender.getLocation();
        assertThat(requests.sendTpaRequest(sender, target)).isEqualTo(TpaService.TpaResult.SENT);

        run(target, "tpno");

        expect(target, "essentials.tpa.denied");
        expect(sender, "essentials.tpa.denied_notice");
        assertThat(requests.getRequest(target.getUniqueId())).isNull();
        assertThat(sender.getLocation()).isEqualTo(origin);
    }

    @Test
    void acceptingARequestWhoseSenderIsMissingGivesTheOfflineReply(ServerMock server) {
        PlayerMock absent = new PlayerMock(server, "MissingSender");
        absent.setLocation(sender.getLocation());
        assertThat(server.getPlayer(absent.getUniqueId())).isNull();
        assertThat(requests.sendTpaRequest(absent, target)).isEqualTo(TpaService.TpaResult.SENT);

        run(target, "tpaccept");

        expect(target, "essentials.tpa.sender_offline");
        assertThat(requests.getRequest(target.getUniqueId())).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"tpaccept", "tpdeny"})
    void acceptingOrDenyingWithoutAPendingRequestGivesTheNoRequestReply(String label) {
        run(target, label);

        expect(target, "essentials.tpa.no_pending");
        assertThat(sender.nextComponentMessage()).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"tpa Target", "tpahere Target", "tpaccept", "tpdeny"})
    void allFourCommandsRefuseWhileTheFeatureIsDisabled(String input) {
        config.setTpaEnabled(false);

        run(sender, input);

        expect(sender, "essentials.error.feature_disabled");
        assertThat(requests.getRequest(target.getUniqueId())).isNull();
        assertThat(target.nextComponentMessage()).isNull();
    }

    private static PlayerMock join(ServerMock server, String name) {
        PlayerMock player = server.addPlayer(name);
        player.setLocale(Locale.ENGLISH);
        for (String command : List.of("tpa", "tpahere", "tpaccept", "tpdeny")) {
            player.addAttachment(server.getPluginManager().getPlugin("UltiTools"), "ultiessentials." + command, true);
        }
        while (player.nextComponentMessage() != null) {
        }
        return player;
    }

    private void run(PlayerMock player, String command) {
        assertThat(player.performCommand(command)).isTrue();
    }

    private void expect(PlayerMock player, String key, Arg... args) {
        new MessageAssertions(messages).assertMessage(player, messages.key(key), args);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void rejectedAcceptanceKeepsTheOriginalRequest(boolean here) {
        var sent = here ? requests.sendTpaHereRequest(sender, target) : requests.sendTpaRequest(sender, target);
        assertThat(sent).isEqualTo(TpaService.TpaResult.SENT);
        var request = requests.getRequest(target.getUniqueId());
        try (var ignored = new CancelTeleports()) {
            run(target, "tpaccept");
        }

        assertThat(requests.getRequest(target.getUniqueId())).isSameAs(request);
        expect(target, "essentials.teleport.failed");
        expect(sender, "essentials.teleport.failed");
        assertThat(requests.acceptRequest(target)).isEqualTo(TpaService.TpaResult.ACCEPTED);
    }
}
