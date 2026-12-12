package com.ultikits.plugins.essentials.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.entity.BanData;
import com.ultikits.plugins.essentials.service.BanService;
import com.ultikits.plugins.essentials.utils.MessageText;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.plugin.lifecycle.event.registrar.ReloadableRegistrarEvent;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.BanList;
import org.bukkit.Server;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.command.CommandSourceStackMock;
import org.mockbukkit.mockbukkit.command.brigadier.PaperCommandsMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.plugin.lifecycle.event.LifecycleEventRunnerMock;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(UltiEssentials.class)
class BanCommandsTest {
    @Autowired
    private BanService bans;
    @Autowired
    private Messages messages;
    @Autowired
    private UltiEssentials module;

    private ServerMock server;
    private PlayerMock issuer;
    private PlayerMock witness;
    private CommandDispatcher<CommandSourceStack> dispatcher;

    @BeforeEach
    void setUp(ServerMock server) {
        this.server = server;
        if (server.getWorlds().isEmpty()) {
            server.addSimpleWorld("ban-commands");
        }
        clearBanRows();
        issuer = server.addPlayer("BanIssuer");
        witness = server.addPlayer("BanWitness");
        issuer.setLocale(Locale.ENGLISH);
        witness.setLocale(Locale.ENGLISH);
        Plugin framework = server.getPluginManager().getPlugin("UltiTools");
        issuer.addAttachment(framework, Server.BROADCAST_CHANNEL_USERS, true);
        witness.addAttachment(framework, Server.BROADCAST_CHANNEL_USERS, true);
        for (String permission : List.of("ban", "ban.temp", "banlist", "unban")) {
            issuer.addAttachment(framework, "ultiessentials." + permission, true);
        }
        var registrar = new PaperCommandsMock();
        registrar.newDispatcher();
        LifecycleEventRunnerMock.INSTANCE.callReloadableRegistrarEvent(LifecycleEvents.COMMANDS,
                registrar, Plugin.class, ReloadableRegistrarEvent.Cause.RELOAD);
        dispatcher = registrar.getDispatcherInternal();
        drain(issuer);
        drain(witness);
    }

    @AfterEach
    void tearDown() {
        clearBanRows();
        List.copyOf(server.getOnlinePlayers()).stream().map(PlayerMock.class::cast).forEach(PlayerMock::disconnect);
    }

    @ParameterizedTest
    @ValueSource(strings = {"griefing twice", "\"griefing twice\""})
    void acceptsQuotedAndUnquotedReasons(String reason) throws CommandSyntaxException {
        PlayerMock target = server.addPlayer("QuotedTarget");
        run("eban QuotedTarget " + reason);

        assertStoredBan(target.getUniqueId(), "griefing twice", issuer.getUniqueId().toString(), issuer.getName());
        assertThat(target.isOnline()).isFalse();
        assertBanAnnouncement("QuotedTarget", "griefing twice");
    }

    @Test
    void omittedReasonUsesTheDefaultAndAnnouncesIt() throws CommandSyntaxException {
        server.addPlayer("DefaultTarget").disconnect();
        UUID targetId = server.getOfflinePlayer("DefaultTarget").getUniqueId();
        run("ban DefaultTarget");

        String reason = MessageText.fallback(messages, "essentials.ban.no_reason");
        assertStoredBan(targetId, reason, issuer.getUniqueId().toString(), issuer.getName());
        assertBanAnnouncement("DefaultTarget", reason);
    }

    @Test
    void consoleRecordsTheReasonAndLocalizedOperatorWithoutAUuid() throws CommandSyntaxException {
        server.addPlayer("ConsoleTarget").disconnect();
        UUID targetId = server.getOfflinePlayer("ConsoleTarget").getUniqueId();
        execute("ban ConsoleTarget griefing", server.getConsoleSender());

        assertStoredBan(targetId, "griefing", null, MessageText.fallback(messages, "essentials.ban.console"));
    }

    @Test
    void alreadyBannedDoesNotReplaceTheStoredRecordOrBroadcast() throws CommandSyntaxException {
        server.addPlayer("BannedTarget").disconnect();
        UUID targetId = seedBan("BannedTarget", "original");
        var original = bans.getActiveBan(targetId);

        run("ban BannedTarget different");

        assertThat(bans.getBanHistory(targetId)).containsExactly(original);
        replies().assertMessage(issuer, messages.key("essentials.ban.already_banned"));
        assertThat(witness.nextComponentMessage()).isNull();
    }

    @Test
    void emptyBanListReportsNoActiveBans() throws CommandSyntaxException {
        run("banlist");
        replies().assertMessage(issuer, messages.key("essentials.banlist.empty"));
        assertThat(issuer.nextComponentMessage()).isNull();
    }

    @ParameterizedTest
    @CsvSource({"'banlist', 1", "'banlist 0', 1", "'banlist 2', 2", "'banlist 99', 2"})
    void listShowsOnlyTheRequestedPageWithClamping(String command, int expectedPage) throws CommandSyntaxException {
        for (int index = 0; index < 12; index++) {
            seedBan("PageTarget" + index, "case" + index);
        }
        List<BanData> active = bans.getActiveBans();
        assertThat(active).hasSize(12);
        List<BanData> page = expectedPage == 1 ? active.subList(0, 10) : active.subList(10, 12);

        run(command);

        List<String> lines = drain(issuer);
        assertThat(lines.getFirst()).endsWith("(" + expectedPage + "/2)");
        assertThat(lines).filteredOn(text -> text.startsWith("PageTarget"))
                .containsExactlyElementsOf(page.stream().map(ban -> ban.getPlayerName() + " [Permanent]").toList());
        assertThat(lines).filteredOn(text -> text.stripLeading().startsWith("Reason:"))
                .containsExactlyElementsOf(page.stream().map(ban -> "  Reason: " + ban.getReason()).toList());
        assertThat(lines).contains("Total: 12 active bans", "Use /banlist <page> to see more");
    }

    @Test
    void ambiguousUnbanExplainsWhyNoRecordsChanged() throws CommandSyntaxException {
        for (String name : List.of("Steve", "STEVE")) {
            assertThat(bans.banPlayer(UUID.randomUUID(), name, "test", null, "Console"))
                    .isEqualTo(BanService.BanResult.SUCCESS);
        }
        run("unban Steve");
        assertThat(drain(issuer)).containsExactly("Multiple players match Steve. No bans were changed.");
        assertThat(bans.getActiveBans()).hasSize(2);
        assertThat(witness.nextComponentMessage()).isNull();
    }

    @Test
    void unbanAcceptsDifferentCapitalization() throws CommandSyntaxException {
        server.addPlayer("Steve").disconnect();
        UUID target = server.getOfflinePlayer("Steve").getUniqueId();
        run("eban Steve");
        assertThat(bans.getActiveBan(target)).isNotNull();
        run("unban steve");
        assertThat(bans.getActiveBan(target)).isNull();
    }

    @Test
    void unbanWithoutAnyRecordReportsNotBanned() throws CommandSyntaxException {
        run("unban UnbannedTarget");
        replies().assertMessage(issuer, messages.key("essentials.unban.not_banned"),
                Arg.string("player", "UnbannedTarget"));
        assertThat(witness.nextComponentMessage()).isNull();
    }

    @SuppressWarnings("deprecation")
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void unbanReportsAnIndependentServerBanWithoutRemovingIt(boolean moduleBan) throws CommandSyntaxException {
        String name = "ServerBanned";
        UUID targetId = moduleBan ? seedBan(name, "module reason") : server.getOfflinePlayer(name).getUniqueId();
        var vanilla = server.getBanList(BanList.Type.NAME);
        vanilla.addBan(name, "server reason", (Date) null, "console");
        try {
            assertThat(vanilla.isBanned(name)).isTrue();
            run("unban " + name);
            String key = moduleBan ? "essentials.unban.plugin_only" : "essentials.unban.server_list_only";
            replies().assertMessage(issuer, messages.key(key), Arg.string("player", name));
            assertThat(witness.nextComponentMessage()).isNull();
            assertThat(bans.getActiveBan(targetId)).isNull();
            assertThat(vanilla.isBanned(name)).isTrue();
        } finally {
            vanilla.pardon(name);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"ban", "tempban", "banlist", "unban"})
    void helpShowsTheUseOfEachCommandWithoutMakingABan(String command) throws CommandSyntaxException {
        run(command + " help");

        var assertions = replies();
        assertions.assertMessage(issuer, messages.key("essentials.help." + command + ".usage"));
        assertions.assertMessage(issuer, messages.key("essentials.help." + command));
        assertThat(bans.getActiveBans()).isEmpty();
    }

    private void clearBanRows() {
        var store = module.getDataOperator(BanData.class);
        store.getAll().forEach(ban -> store.delById(ban.getId()));
    }

    private UUID seedBan(String name, String reason) {
        UUID id = server.getOfflinePlayer(name).getUniqueId();
        assertThat(bans.banPlayer(id, name, reason, null, "Fixture")).isEqualTo(BanService.BanResult.SUCCESS);
        return id;
    }

    private void assertStoredBan(UUID targetId, String reason, String operatorId, String operatorName) {
        assertThat(bans.getBanHistory(targetId)).singleElement().satisfies(ban -> {
            assertThat(ban.getReason()).isEqualTo(reason);
            assertThat(ban.getBannedBy()).isEqualTo(operatorId);
            assertThat(ban.getBannedByName()).isEqualTo(operatorName);
            assertThat(ban.isPermanent()).isTrue();
            assertThat(ban.isActive()).isTrue();
        });
    }

    private void assertBanAnnouncement(String player, String reason) {
        var assertions = replies();
        assertions.assertMessage(issuer, messages.key("essentials.ban.broadcast"),
                Arg.string("player", player), Arg.string("operator", issuer.getName()));
        assertions.assertMessage(issuer, messages.key("essentials.ban.reason"), Arg.string("reason", reason));
    }

    private MessageAssertions replies() {
        return new MessageAssertions(messages);
    }

    private void run(String command) throws CommandSyntaxException {
        execute(command, issuer);
    }

    private void execute(String command, CommandSender sender) throws CommandSyntaxException {
        var location = server.getWorlds().getFirst().getSpawnLocation();
        dispatcher.execute(command, new CommandSourceStackMock(location, sender, sender instanceof PlayerMock player ? player : null));
    }

    private List<String> drain(PlayerMock player) {
        List<String> lines = new ArrayList<>();
        for (var message = player.nextComponentMessage(); message != null; message = player.nextComponentMessage()) {
            lines.add(PlainTextComponentSerializer.plainText().serialize(message));
        }
        return lines;
    }
}
