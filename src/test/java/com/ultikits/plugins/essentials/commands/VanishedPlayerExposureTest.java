package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.service.TpaService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(UltiEssentials.class)
class VanishedPlayerExposureTest {
    @Autowired
    private EssentialsConfig config;

    @Autowired
    private TpaService tpa;

    @Autowired
    private Messages messages;

    @Autowired
    private HideCommand hideCommand;

    private Plugin framework;
    private PlayerMock vanished;
    private PlayerMock sender;

    @BeforeEach
    void setUp(ServerMock server) {
        if (server.getWorlds().isEmpty()) {
            server.addSimpleWorld("vanish_visibility");
        }
        framework = server.getPluginManager().getPlugin("UltiTools");
        vanished = server.addPlayer("Ghost");
        sender = server.addPlayer("Seeker");
        assertThat(server.getPlayerExact("Ghost")).isSameAs(vanished);
        vanished.setLocale(Locale.SIMPLIFIED_CHINESE);
        sender.setLocale(Locale.ENGLISH);
        vanished.addAttachment(framework, "ultiessentials.hide", true);
        vanished.addAttachment(framework, "ultiessentials.tpa", true);
        sender.addAttachment(framework, "ultiessentials.tpa", true);
        sender.addAttachment(framework, "ultiessentials.tpahere", true);
        sender.addAttachment(framework, "ultiessentials.hide.see", false);
        drain(vanished);
        assertThat(vanished.performCommand("hide")).isTrue();
        assertThat(HideCommand.isHidden(vanished)).isTrue();
        assertThat(sender.canSee(vanished)).isFalse();
        new MessageAssertions(messages).assertMessage(vanished, messages.key("essentials.hide.enabled"));
        drain(sender);
    }

    @AfterEach
    void clearFixtures() {
        config.setHideEnabled(true);
        tpa.cancelRequest(vanished.getUniqueId());
        if (HideCommand.isHidden(vanished)) {
            vanished.performCommand("hide");
        }
        vanished.disconnect();
        sender.disconnect();
    }

    @ParameterizedTest
    @ValueSource(strings = {"tpa", "tpahere"})
    void requestsToVanishedPlayersAreIndistinguishableFromOfflineTargets(String label) {
        assertThat(sender.performCommand(label + " Ghost")).isTrue();

        new MessageAssertions(messages).assertMessage(sender, messages.key("essentials.tpa.player_offline"));
        assertThat(tpa.getRequest(vanished.getUniqueId())).isNull();
        assertThat(vanished.nextComponentMessage()).isNull();
    }

    @Test
    void vanishedPlayerStillReachesTheSelfRequestPath() {
        assertThat(vanished.performCommand("tpa Ghost")).isTrue();

        new MessageAssertions(messages).assertMessage(vanished, messages.key("essentials.tpa.self"));
        assertThat(tpa.getRequest(vanished.getUniqueId())).isNull();
        assertThat(vanished.nextComponentMessage()).isNull();
    }

    @Test
    void senderWithVisibilityPermissionCanStillSendARequest() {
        sender.addAttachment(framework, "ultiessentials.hide.see", true);

        assertThat(sender.performCommand("tpa Ghost")).isTrue();

        var request = tpa.getRequest(vanished.getUniqueId());
        assertThat(request).isNotNull();
        assertThat(request.getSenderUuid()).isEqualTo(sender.getUniqueId());
        assertThat(request.getTargetUuid()).isEqualTo(vanished.getUniqueId());
        new MessageAssertions(messages).assertMessage(vanished, messages.key("essentials.tpa.request_to_you"),
                Arg.string("player", sender.getName()));
    }

    @Test
    void disablingVanishAllowsUnvanishButRefusesANewVanish() {
        config.setHideEnabled(false);

        assertThat(vanished.performCommand("hide")).isTrue();
        assertThat(HideCommand.isHidden(vanished)).isFalse();
        assertThat(sender.canSee(vanished)).isTrue();
        var replies = new MessageAssertions(messages);
        replies.assertMessage(vanished, messages.key("essentials.hide.disabled"));

        assertThat(vanished.performCommand("hide")).isTrue();
        assertThat(HideCommand.isHidden(vanished)).isFalse();
        assertThat(sender.canSee(vanished)).isTrue();
        replies.assertMessage(vanished, messages.key("essentials.error.feature_disabled"));
    }

    @Test
    void vanillaVisibilityAndTheModuleRegistryAreRestoredByTheAlias() {
        assertThat(vanished.performCommand("vanish")).isTrue();

        assertThat(HideCommand.isHidden(vanished)).isFalse();
        assertThat(sender.canSee(vanished)).isTrue();
        new MessageAssertions(messages).assertMessage(vanished, messages.key("essentials.hide.disabled"));
    }

    @Test
    void quittingRemovesTheVanishEntry() {
        assertThat(vanished.disconnect()).isTrue();

        assertThat(HideCommand.isHidden(vanished)).isFalse();
    }

    @Test
    void helpDescribesHowToToggleVanish() {
        hideCommand.handleHelp(vanished);

        new MessageAssertions(messages).assertMessage(vanished, messages.key("essentials.help.hide"));
    }

    private void drain(PlayerMock player) {
        while (player.nextComponentMessage() != null) {
        }
    }
}
