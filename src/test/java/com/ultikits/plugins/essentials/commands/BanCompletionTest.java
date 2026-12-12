package com.ultikits.plugins.essentials.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestion;
import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.entity.BanData;
import com.ultikits.plugins.essentials.service.BanService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.plugin.lifecycle.event.registrar.ReloadableRegistrarEvent;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.command.RemoteConsoleCommandSender;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.command.CommandSourceStackMock;
import org.mockbukkit.mockbukkit.command.brigadier.PaperCommandsMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.plugin.lifecycle.event.LifecycleEventRunnerMock;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@UltiToolsTest(UltiEssentials.class)
class BanCompletionTest {
    @Autowired
    private BanService bans;
    @Autowired
    private UltiEssentials module;

    private CommandDispatcher<CommandSourceStack> dispatcher;

    @BeforeEach
    void setUp(ServerMock server) {
        if (server.getWorlds().isEmpty()) {
            server.addSimpleWorld("completion");
        }
        var store = module.getDataOperator(BanData.class);
        store.getAll().forEach(ban -> store.delById(ban.getId()));
        var registrar = new PaperCommandsMock();
        registrar.newDispatcher();
        LifecycleEventRunnerMock.INSTANCE.callReloadableRegistrarEvent(LifecycleEvents.COMMANDS,
                registrar, Plugin.class, ReloadableRegistrarEvent.Cause.RELOAD);
        dispatcher = registrar.getDispatcherInternal();
    }

    @AfterEach
    void disconnectPlayers(ServerMock server) {
        List.copyOf(server.getOnlinePlayers()).stream().map(PlayerMock.class::cast).forEach(PlayerMock::disconnect);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ban", "tempban"})
    void consoleAndRconExplicitlyCompleteOnlineNames(String name, ServerMock server) throws CommandSyntaxException {
        onlinePlayers(server);
        assertThat(complete(server.getConsoleSender(), name + " aL", server))
                .containsExactlyInAnyOrder("Alice", "AlexHidden");
        assertThat(complete(rcon(permission(name)), name + " aL", server))
                .containsExactlyInAnyOrder("Alice", "AlexHidden");
    }

    @Test
    void consoleAndRconCompleteActiveBanNamesNotOnlineNames(ServerMock server) {
        server.addPlayer("Alice");
        ban("AlexBanned");
        ban("BobBanned");
        assertThat(bans.banPlayer(UUID.randomUUID(), "AlexExpired", "test", null, "Console", -2, null))
                .isEqualTo(BanService.BanResult.SUCCESS);
        assertThat(complete(server.getConsoleSender(), "unban aL", server)).containsExactly("AlexBanned");
        assertThat(complete(rcon("ultiessentials.unban"), "unban aL", server)).containsExactly("AlexBanned");
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void consoleAndPlayerCompleteDurationPresetsWithPrefixFiltering(boolean playerSender, ServerMock server) {
        server.addPlayer("Alice");
        CommandSender sender = playerSender ? moderator(server, "ultiessentials.ban.temp") : server.getConsoleSender();
        assertThat(complete(sender, "tempban Alice ", server))
                .containsExactlyInAnyOrder("1h", "6h", "12h", "1d", "3d", "7d", "30d", "1w");
        assertThat(complete(sender, "tempban Alice 1", server)).containsExactlyInAnyOrder("1h", "12h", "1d", "1w");
    }

    @ParameterizedTest
    @ValueSource(strings = {"ban", "tempban"})
    void playerCompletionPreservesVanishVisibility(String name, ServerMock server) throws CommandSyntaxException {
        PlayerMock viewer = moderator(server, permission(name));
        PlayerMock hidden = onlinePlayers(server);
        assertThat(complete(viewer, name + " aL", server)).containsExactly("Alice");
        viewer.addAttachment(server.getPluginManager().getPlugin("UltiTools"), "ultiessentials.hide.see", true);
        assertThat(complete(viewer, name + " aL", server)).containsExactly("Alice");
        viewer.showPlayer(server.getPluginManager().getPlugin("UltiTools"), hidden);
        assertThat(complete(viewer, name + " aL", server)).containsExactlyInAnyOrder("Alice", "AlexHidden");
    }

    @Test
    void vanishedPlayerCanCompleteTheirOwnNameWithoutVisibilityPermission(ServerMock server)
            throws CommandSyntaxException {
        PlayerMock hidden = onlinePlayers(server);
        hidden.addAttachment(server.getPluginManager().getPlugin("UltiTools"), "ultiessentials.hide.see", false);
        assertThat(hidden.hasPermission("ultiessentials.hide.see")).isFalse();
        assertThat(complete(hidden, "ban aL", server)).containsExactlyInAnyOrder("Alice", "AlexHidden");
    }

    @Test
    void playerNamesAreSuggestedOnlyInThePlayerArgument(ServerMock server) {
        PlayerMock viewer = moderator(server, "ultiessentials.ban");
        server.addPlayer("Alice");
        assertThat(complete(viewer, "ban", server)).doesNotContain("Alice");
        assertThat(complete(viewer, "ban ", server)).contains("Alice");
        assertThat(complete(viewer, "ban Alice ", server)).isEmpty();
    }

    @Test
    void unbanOmitsIpOnlyBansButKeepsPlayersWithAddresses(ServerMock server) {
        assertThat(bans.banIp("192.0.2.1", "test", null, "Console")).isEqualTo(BanService.IpBanResult.SUCCESS);
        assertThat(bans.banIp("2001:db8::1", "test", null, "Console")).isEqualTo(BanService.IpBanResult.SUCCESS);
        assertThat(bans.banPlayer(UUID.randomUUID(), "AlexBanned", "test", null, "Console", -1, "192.0.2.2"))
                .isEqualTo(BanService.BanResult.SUCCESS);

        for (CommandSender sender : List.of(server.getConsoleSender(), rcon("ultiessentials.unban"),
                moderator(server, "ultiessentials.unban"))) {
            assertThat(complete(sender, "unban ", server)).doesNotContain("192.0.2.1", "2001:db8:0:0:0:0:0:1")
                    .contains("AlexBanned");
            assertThat(complete(sender, "unban 192", server)).isEmpty();
        }
    }

    @Test
    void playerUnbanCompletionUsesDeduplicatedActiveBanNames(ServerMock server) {
        PlayerMock viewer = moderator(server, "ultiessentials.unban");
        ban("AlexBanned");
        ban("AlexBanned");
        ban("BobBanned");
        assertThat(bans.getActiveBans()).filteredOn(ban -> ban.getPlayerName().equals("AlexBanned")).hasSize(2);
        assertThat(complete(viewer, "unban aL", server)).containsExactly("AlexBanned");
    }

    @ParameterizedTest
    @ValueSource(strings = {"ban", "tempban", "unban"})
    void unauthorizedPlayerGetsNoCandidatesOrDenialMessages(String name, ServerMock server) {
        server.addPlayer("Alice");
        ban("AlexBanned");
        PlayerMock viewer = moderator(server);
        while (viewer.nextComponentMessage() != null) {
        }
        assertThat(complete(viewer, name + " aL", server)).isEmpty();
        assertThat(viewer.nextComponentMessage()).isNull();

        viewer.addAttachment(server.getPluginManager().getPlugin("UltiTools"), permission(name), true);
        assertThat(complete(viewer, name + " aL", server))
                .containsExactly(name.equals("unban") ? "AlexBanned" : "Alice");
    }

    @Test
    void unbanWithNoMatchingActiveBansDoesNotFallBackToOnlineNames(ServerMock server) {
        server.addPlayer("Alice");
        List<CommandSender> senders = List.of(server.getConsoleSender(), rcon("ultiessentials.unban"),
                moderator(server, "ultiessentials.unban"));
        assertThat(bans.getActiveBans()).isEmpty();
        assertThat(complete(server.getConsoleSender(), "ban aL", server)).contains("Alice");
        for (CommandSender sender : senders) {
            assertThat(complete(sender, "unban aL", server)).isEmpty();
        }

        ban("BobBanned");
        for (CommandSender sender : senders) {
            assertThat(complete(sender, "unban aL", server)).isEmpty();
            assertThat(complete(sender, "unban bO", server)).containsExactly("BobBanned");
        }
    }

    @Test
    void respectsBukkitVisibility(ServerMock server) {
        PlayerMock viewer = moderator(server, "ultiessentials.tpa", "ultiessentials.hide.see");
        PlayerMock alex = server.addPlayer("Alex");
        viewer.hidePlayer(server.getPluginManager().getPlugin("UltiTools"), alex);
        assertThat(viewer.canSee(alex)).isFalse();
        assertThat(complete(viewer, "tpa Al", server)).doesNotContain("Alex");
    }

    @Test
    void playerArgumentsRespectVisibilityAndOtherPermissions(ServerMock server) throws CommandSyntaxException {
        PlayerMock viewer = moderator(server, "ultiessentials.heal.self", "ultiessentials.gamemode.self",
                "ultiessentials.fly", "ultiessentials.tpa", "ultiessentials.tpahere", "ultiessentials.invsee",
                "ultiessentials.armorsee", "ultiessentials.endersee");
        onlinePlayers(server);
        for (String label : List.of("heal", "feed", "fly", "gm survival")) {
            assertThat(complete(viewer, label + " aL", server)).as(label).isEmpty();
        }
        for (String node : List.of("heal.other", "gamemode.other", "fly.other")) {
            viewer.addAttachment(server.getPluginManager().getPlugin("UltiTools"), "ultiessentials." + node, true);
        }
        for (String label : List.of("heal", "feed", "fly", "gm survival", "tpa", "tpahere", "invsee",
                "armorsee", "endersee")) {
            assertThat(complete(viewer, label + " aL", server)).as(label).containsExactly("Alice");
        }
    }

    @Test
    void appliesHomeSuggestions(ServerMock server) throws CommandSyntaxException {
        PlayerMock viewer = moderator(server, "ultiessentials.home", "ultiessentials.home.nowarmup", "ultiessentials.sethome", "ultiessentials.delhome");
        var source = source(viewer, server);
        dispatcher.execute("sethome \"my farm\"", source);
        Location home = viewer.getLocation();
        assertThat(viewer.teleport(home.clone().add(8, 0, 0))).isTrue();
        // The framework filters by the literal prefix, including the opening quote.
        assertThat(complete(viewer, "home m", server)).doesNotContain("my farm");
        for (String input : List.of("home ", "delhome \"m")) {
            var suggestions = dispatcher.getCompletionSuggestions(dispatcher.parse(input, source)).join().getList();
            String command = suggestions.stream().filter(s -> s.getText().equals("\"my farm\""))
                    .findFirst().orElseThrow().apply(input);
            dispatcher.execute(command, source);
            assertThat(viewer.getLocation()).isEqualTo(home);
        }
        assertThat(complete(viewer, "home ", server)).doesNotContain("\"my farm\"");
    }

    @Test
    void modesAndOwnedHomesCompleteByPrefix(ServerMock server) throws CommandSyntaxException {
        PlayerMock viewer = moderator(server, "ultiessentials.gamemode.self", "ultiessentials.home",
                "ultiessentials.sethome", "ultiessentials.delhome");
        dispatcher.execute("sethome farm", source(viewer, server));
        PlayerMock other = server.addPlayer("Other");
        other.setOp(true);
        dispatcher.execute("sethome factory", source(other, server));
        assertThat(complete(viewer, "home f", server)).containsExactly("farm");
        assertThat(complete(viewer, "delhome f", server)).containsExactly("farm");
        assertThat(complete(viewer, "gm su", server)).containsExactly("survival");
        dispatcher.execute("delhome farm", source(viewer, server));
        assertThat(complete(viewer, "home f", server)).isEmpty();
    }

    private List<String> complete(CommandSender sender, String commandLine, ServerMock server) {
        assertThat(dispatcher.getRoot().getChild(commandLine.split(" ", 2)[0])).isNotNull();
        return dispatcher.getCompletionSuggestions(dispatcher.parse(commandLine, source(sender, server))).join()
                .getList().stream().map(Suggestion::getText).toList();
    }

    private CommandSourceStack source(CommandSender sender, ServerMock server) {
        Location location = server.getWorlds().getFirst().getSpawnLocation();
        return new CommandSourceStackMock(location, sender, sender instanceof PlayerMock player ? player : null);
    }

    private PlayerMock onlinePlayers(ServerMock server) throws CommandSyntaxException {
        server.addPlayer("Alice");
        PlayerMock hidden = server.addPlayer("AlexHidden");
        hidden.setOp(true);
        dispatcher.execute("hide", source(hidden, server));
        assertThat(HideCommand.isHidden(hidden)).isTrue();
        return hidden;
    }

    private PlayerMock moderator(ServerMock server, String... permissions) {
        PlayerMock player = server.addPlayer("Moderator");
        player.setOp(false);
        for (String permission : permissions) {
            player.addAttachment(server.getPluginManager().getPlugin("UltiTools"), permission, true);
        }
        return player;
    }

    private RemoteConsoleCommandSender rcon(String permission) {
        RemoteConsoleCommandSender sender = mock(RemoteConsoleCommandSender.class);
        when(sender.hasPermission(permission)).thenReturn(true);
        return sender;
    }

    private String permission(String name) {
        return name.equals("tempban") ? "ultiessentials.ban.temp" : "ultiessentials." + name;
    }

    private void ban(String name) {
        assertThat(bans.banPlayer(UUID.randomUUID(), name, "test", null, "Console"))
                .isEqualTo(BanService.BanResult.SUCCESS);
    }
}
