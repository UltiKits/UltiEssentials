package com.ultikits.plugins.essentials.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.plugin.lifecycle.event.registrar.ReloadableRegistrarEvent;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.command.CommandSourceStackMock;
import org.mockbukkit.mockbukkit.command.brigadier.PaperCommandsMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.plugin.lifecycle.event.LifecycleEventRunnerMock;

import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(UltiEssentials.class)
class FlyCommandTest {
    @Autowired
    private Messages messages;

    private CommandDispatcher<CommandSourceStack> dispatcher;
    private ServerMock server;

    @BeforeEach
    void registerCommands(ServerMock server) {
        this.server = server;
        if (server.getWorlds().isEmpty()) {
            server.addSimpleWorld("flight");
        }
        var registrar = new PaperCommandsMock();
        registrar.newDispatcher();
        LifecycleEventRunnerMock.INSTANCE.callReloadableRegistrarEvent(LifecycleEvents.COMMANDS,
                registrar, Plugin.class, ReloadableRegistrarEvent.Cause.RELOAD);
        dispatcher = registrar.getDispatcherInternal();
        assertThat(dispatcher.getRoot().getChild("fly")).isNotNull();
    }

    @AfterEach
    void disconnectPlayers() {
        List.copyOf(server.getOnlinePlayers()).stream().map(PlayerMock.class::cast).forEach(PlayerMock::disconnect);
    }

    @Test
    void togglesOwnFlightAndStopsActiveFlightWhenDisabling() throws CommandSyntaxException {
        var sender = player(server, "FlySender");
        assertThat(sender.getAllowFlight()).isFalse();

        execute(sender, "fly");
        assertThat(sender.getAllowFlight()).isTrue();
        assertMessage(sender, "essentials.fly.enabled");

        sender.setFlying(true);
        execute(sender, "fly");
        assertThat(sender.getAllowFlight()).isFalse();
        assertThat(sender.isFlying()).isFalse();
        assertMessage(sender, "essentials.fly.disabled");
    }

    @Test
    void refusesOtherMappingAndNamesItsPermissionUntilGranted() throws CommandSyntaxException {
        var sender = player(server, "FlySender");
        var target = player(server, "FlyTarget");
        assertThat(sender.hasPermission("ultiessentials.fly")).isTrue();
        assertThat(sender.hasPermission("ultiessentials.fly.other")).isFalse();
        assertThat(target.getAllowFlight()).isFalse();

        execute(sender, "fly FlyTarget");

        assertThat(sender.nextMessage())
                .isEqualTo("§7Executing this command requires §fultiessentials.fly.other §7permission");
        assertThat(sender.nextComponentMessage()).isNull();
        assertThat(sender.getAllowFlight()).isFalse();
        assertThat(target.getAllowFlight()).isFalse();
        assertThat(target.nextComponentMessage()).isNull();

        grantOther(server, sender);
        execute(sender, "fly FlyTarget");

        assertThat(sender.getAllowFlight()).isFalse();
        assertThat(target.getAllowFlight()).isTrue();
        assertMessage(sender, "essentials.fly.enabled_other", Arg.string("player", target.getName()));
        assertMessage(target, "essentials.fly.enabled_target");

        target.setFlying(true);
        execute(sender, "fly FlyTarget");
        assertThat(target.getAllowFlight()).isFalse();
        assertThat(target.isFlying()).isFalse();
        assertMessage(sender, "essentials.fly.disabled_other", Arg.string("player", target.getName()));
        assertMessage(target, "essentials.fly.disabled_target");
    }

    @Test
    void reportsMissingTargetToSenderWhoMayUseTheMapping() throws CommandSyntaxException {
        var sender = player(server, "FlySender");
        grantOther(server, sender);

        execute(sender, "fly NobodyOnline");

        assertMessage(sender, "essentials.error.player_not_found_or_offline");
    }

    @Test
    void helpShowsUsage() throws CommandSyntaxException {
        var sender = player(server, "FlySender");

        execute(sender, "fly help");

        assertMessage(sender, "essentials.help.fly");
    }

    static PlayerMock player(ServerMock server, String name) {
        var player = server.addPlayer(name);
        player.setLocale(Locale.ENGLISH);
        player.setOp(false);
        player.addAttachment(server.getPluginManager().getPlugin("UltiTools"), "ultiessentials.fly", true);
        player.addAttachment(server.getPluginManager().getPlugin("UltiTools"), "ultiessentials.fly.other", false);
        while (player.nextComponentMessage() != null) {
        }
        return player;
    }

    static void grantOther(ServerMock server, PlayerMock sender) {
        sender.addAttachment(server.getPluginManager().getPlugin("UltiTools"), "ultiessentials.fly.other", true);
    }

    private void execute(PlayerMock sender, String line) throws CommandSyntaxException {
        var source = new CommandSourceStackMock(sender.getLocation(), sender, sender);
        dispatcher.execute(line, source);
    }

    private void assertMessage(PlayerMock recipient, String key, Arg... args) {
        new MessageAssertions(messages).assertMessage(recipient, messages.key(key), args);
    }
}
