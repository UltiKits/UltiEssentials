package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.service.BanService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.text.Messages;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.ServerMock;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(value = UltiEssentials.class, config = @ConfigOverride(module = UltiEssentials.class,
        entity = EssentialsConfig.class, key = "features.ban.enabled", value = "false"))
class BanCommandDisabledTest {
    @Autowired
    private BanService bans;

    @Autowired
    private Messages messages;

    @Test
    void disabledBanLeavesTargetOnlineAndDoesNotWriteARecord(ServerMock server) {
        var issuer = server.addPlayer("DisabledIssuer");
        issuer.addAttachment(server.getPluginManager().getPlugin("UltiTools"), "ultiessentials.ban", true);
        var target = server.addPlayer("DisabledTarget");
        int previousRows = bans.getBanHistory(target.getUniqueId()).size();
        while (issuer.nextComponentMessage() != null) {
        }

        assertThat(issuer.performCommand("ban DisabledTarget griefing")).isTrue();

        new MessageAssertions(messages).assertMessage(issuer, messages.key("essentials.ban.disabled"));
        assertThat(target.isOnline()).isTrue();
        assertThat(bans.getBanHistory(target.getUniqueId())).hasSize(previousRows);
    }
}
