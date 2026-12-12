package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.entity.BanData;
import com.ultikits.plugins.essentials.service.BanService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.annotations.command.CmdExecutor;
import com.ultikits.ultitools.annotations.command.CmdMapping;
import com.ultikits.ultitools.annotations.command.CmdTarget;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.beans.BeanOverrides;
import com.ultikits.ultitools.testkit.beans.ConfigureTestBeans;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import com.ultikits.ultitools.text.Text;
import org.bukkit.Server;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.command.ConsoleCommandSenderMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.Arrays;
import java.util.Locale;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(UltiEssentials.class)
@Timeout(25)
class IpBanCommandsTest {
    private static final String IPV6 = "2001:db8:0:0:0:0:0:1";
    private static final String IPV4 = "192.0.2.1";

    @Autowired
    private BanService service;
    @Autowired
    private EssentialsConfig config;
    @Autowired
    private Messages messages;

    private ServerMock server;
    private PlayerMock issuer;
    private PlayerMock observer;
    private ProbeBans bans;

    @ConfigureTestBeans
    static void replaceBanStoreOutcomes(BeanOverrides overrides) {
        overrides.replace(UltiEssentials.class, BanService.class, new ProbeBans());
    }

    @BeforeEach
    void setUp(ServerMock server) {
        this.server = server;
        bans = (ProbeBans) service;
        bans.reset();
        var framework = (JavaPlugin) server.getPluginManager().getPlugin("UltiTools");
        framework.getConfig().set("language", "en");
        framework.getConfig().set("fallback-language", "en");
        if (server.getWorlds().isEmpty()) {
            server.addSimpleWorld("ip_bans");
        }
        issuer = server.addPlayer("Moderator");
        issuer.setLocale(Locale.US);
        issuer.setOp(true);
        observer = server.addPlayer("Observer");
        observer.setLocale(Locale.US);
        observer.addAttachment(framework, Server.BROADCAST_CHANNEL_USERS, true);
        while (issuer.nextComponentMessage() != null) {
        }
        while (observer.nextComponentMessage() != null) {
        }
    }

    @AfterEach
    void restoreConfig() {
        config.setBanBroadcast(true);
        config.setUnbanBroadcast(true);
        issuer.disconnect();
        observer.disconnect();
    }

    @ParameterizedTest
    @ValueSource(classes = {BanIpCommand.class, UnbanIpCommand.class})
    void registersDedicatedPermissionsAndBothSenderTypes(Class<?> type) {
        CmdExecutor executor = type.getAnnotation(CmdExecutor.class);
        String label = type == BanIpCommand.class ? "banip" : "unbanip";
        assertThat(executor.alias()).containsExactly(label);
        assertThat(executor.permission()).isEqualTo("ultiessentials." + label);
        assertThat(type.getAnnotation(CmdTarget.class).value()).isEqualTo(CmdTarget.CmdTargetType.BOTH);
        assertThat(Arrays.stream(type.getDeclaredMethods())
                .filter(method -> method.isAnnotationPresent(CmdMapping.class))
                .map(method -> method.getAnnotation(CmdMapping.class).format())).contains(type == BanIpCommand.class ? "<ip> <reason...>" : "<ip>");

        assertThat(issuer.performCommand(label + " help")).isTrue();
        reply(issuer, "essentials.help." + label + ".usage");
        var console = consoleCommand(label + " help");
        reply(console, "essentials.help." + label + ".usage");
    }

    @ParameterizedTest
    @ValueSource(strings = {"localhost", "192.0.2.999", "127.1", "192.0.2.1:25565", "192.0.2.1/24"})
    void invalidInputsNeverReachMutation(String ip) {
        assertThat(issuer.performCommand("banip " + ip)).isTrue();
        assertThat(issuer.performCommand("unbanip " + ip)).isTrue();
        assertThat(bans.creation).isNull();
        assertThat(bans.removedAddress).isNull();
        reply(issuer, "essentials.ipban.invalid");
        reply(issuer, "essentials.ipban.invalid");
        assertThat(issuer.nextComponentMessage()).isNull();
        assertThat(observer.nextComponentMessage()).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"griefing spawn", "\"griefing spawn\""})
    void acceptsQuotedAndUnquotedReasons(String reason) {
        consoleCommand("banip 2001:db8::1 " + reason);
        assertThat(bans.creation).isEqualTo(new Creation(IPV6, "griefing spawn", null, "Console"));
    }

    @ParameterizedTest
    @EnumSource(BanService.IpBanResult.class)
    void reportsEveryCreationOutcome(BanService.IpBanResult result) {
        bans.createResult = result;
        var console = consoleCommand("banip 2001:db8::1 griefing");

        assertThat(bans.creation).isEqualTo(new Creation(IPV6, "griefing", null, "Console"));
        var address = Arg.string("address", IPV6);
        switch (result) {
            case SUCCESS -> {
                reply(console, "essentials.ipban.success", address);
                reply(observer, "essentials.ipban.broadcast", address,
                        Arg.text("operator", Text.of(messages.key("essentials.ban.console"))),
                        Arg.text("reason", Text.plain("griefing")));
            }
            case ALREADY_BANNED -> reply(console, "essentials.ipban.already_banned", address);
            case DISABLED -> reply(console, "essentials.ban.disabled");
            case INVALID_ADDRESS -> reply(console, "essentials.ipban.invalid");
            case FAILED -> reply(console, "essentials.ipban.failed", address);
        }
        assertThat(observer.nextComponentMessage()).isNull();
    }

    @Test
    void defaultReasonAndPlayerIdentityAndSilentBroadcastSwitch() {
        config.setBanBroadcast(false);
        assertThat(issuer.performCommand("banip 2001:db8::1")).isTrue();
        assertThat(bans.creation).isEqualTo(new Creation(IPV6, null, issuer.getUniqueId(), "Moderator"));
        reply(issuer, "essentials.ipban.success", Arg.string("address", IPV6));
        assertThat(observer.nextComponentMessage()).isNull();
    }

    @ParameterizedTest
    @EnumSource(value = BanService.UnbanResult.class, mode = EnumSource.Mode.EXCLUDE, names = "AMBIGUOUS")
    void reportsAllLiftingOutcomesWithoutFalseSuccess(BanService.UnbanResult result) {
        bans.liftResult = result;
        assertThat(issuer.performCommand("unbanip " + IPV4)).isTrue();
        assertThat(bans.removedAddress).isEqualTo(IPV4);
        String key = switch (result) {
            case REMOVED -> "essentials.ipunban.success";
            case FAILED -> "essentials.ipunban.failed";
            case NOT_BANNED -> "essentials.ipunban.not_banned";
            case AMBIGUOUS -> throw new AssertionError("IP addresses cannot match ambiguous player names");
        };
        var address = Arg.string("address", IPV4);
        reply(issuer, key, address);
        if (result == BanService.UnbanResult.REMOVED) {
            reply(observer, "essentials.ipunban.broadcast", address);
        }
        assertThat(observer.nextComponentMessage()).isNull();
    }

    @ParameterizedTest
    @EnumSource(value = BanService.UnbanResult.class, names = {"REMOVED", "NOT_BANNED"})
    void separateVanillaBanIsReportedAndNeverAnnouncedAsLifted(BanService.UnbanResult result) {
        bans.liftResult = result;
        bans.serverBanned = true;
        assertThat(issuer.performCommand("unbanip 2001:db8::1")).isTrue();
        assertThat(bans.removedAddress).isEqualTo(IPV6);
        assertThat(bans.serverListLookup).isEqualTo(IPV6);
        reply(issuer, result == BanService.UnbanResult.REMOVED
                ? "essentials.ipunban.plugin_only" : "essentials.ipunban.server_only", Arg.string("address", IPV6));
        assertThat(observer.nextComponentMessage()).isNull();
    }

    @Test
    void liftingWhileBroadcastDisabledStillConfirmsToIssuer() {
        config.setUnbanBroadcast(false);
        bans.liftResult = BanService.UnbanResult.REMOVED;
        assertThat(issuer.performCommand("unbanip " + IPV4)).isTrue();
        reply(issuer, "essentials.ipunban.success", Arg.string("address", IPV4));
        assertThat(observer.nextComponentMessage()).isNull();
    }

    private ConsoleCommandSenderMock consoleCommand(String command) {
        var console = server.getConsoleSender();
        while (console.nextComponentMessage() != null) {
        }
        assertThat(server.dispatchCommand(console, command)).isTrue();
        return console;
    }

    private void reply(PlayerMock recipient, String key, Arg... args) {
        new MessageAssertions(messages).assertMessage(recipient, messages.key(key), args);
    }

    private void reply(ConsoleCommandSenderMock console, String key, Arg... args) {
        assertThat(console.nextComponentMessage()).isEqualTo(messages.render(messages.key(key), Locale.US, args));
    }

    private record Creation(String address, String reason, UUID operator, String operatorName) {
    }

    private static final class ProbeBans extends BanService {
        private IpBanResult createResult;
        private UnbanResult liftResult;
        private Creation creation;
        private boolean serverBanned;
        private String removedAddress;
        private String serverListLookup;

        void reset() {
            createResult = IpBanResult.SUCCESS;
            liftResult = UnbanResult.NOT_BANNED;
            creation = null;
            serverBanned = false;
            removedAddress = null;
            serverListLookup = null;
        }

        @Override
        public IpBanResult banIp(String address, String reason, UUID operator, String operatorName) {
            creation = new Creation(address, reason, operator, operatorName);
            return createResult;
        }

        @Override
        public UnbanResult unbanIp(String address) {
            removedAddress = address;
            return liftResult;
        }

        @Override
        public boolean isIpBannedInServerBanList(String address) {
            serverListLookup = address;
            return serverBanned;
        }

        @Override
        public BanData getActiveBan(UUID uuid) {
            return null;
        }

        @Override
        public BanData getActiveIpBan(String address) {
            return null;
        }
    }
}
