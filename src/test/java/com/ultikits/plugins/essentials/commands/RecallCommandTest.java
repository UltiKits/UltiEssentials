package com.ultikits.plugins.essentials.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.suggestion.Suggestion;
import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.service.OwnTeleports;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.plugin.lifecycle.event.registrar.ReloadableRegistrarEvent;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.command.CommandSourceStackMock;
import org.mockbukkit.mockbukkit.command.brigadier.PaperCommandsMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.plugin.lifecycle.event.LifecycleEventRunnerMock;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(UltiEssentials.class)
class RecallCommandTest {
    @Autowired
    private EssentialsConfig config;

    @Autowired
    private Messages messages;

    private ServerMock server;
    private Plugin framework;
    private PlayerMock sender;
    private PlayerMock target;
    private CommandDispatcher<CommandSourceStack> dispatcher;

    @BeforeEach
    void setUp(ServerMock server) {
        this.server = server;
        if (server.getWorld("staff_world") == null) {
            server.addSimpleWorld("staff_world");
            server.addSimpleWorld("travel_world");
        }
        framework = server.getPluginManager().getPlugin("UltiTools");
        sender = server.addPlayer("Staff");
        target = server.addPlayer("Traveler");
        sender.setLocale(Locale.ENGLISH);
        target.setLocale(Locale.ENGLISH);
        sender.setOp(false);
        target.setOp(false);
        permit(sender, "ultiessentials.recall.other", true);
        permit(sender, "ultiessentials.back", true);
        permit(sender, "ultiessentials.hide.see", false);
        permit(target, "ultiessentials.back", true);
        permit(target, "ultiessentials.hide", true);
        assertThat(sender.teleport(new Location(server.getWorld("staff_world"), 42.5, 80, -12.5, 90, 15))).isTrue();
        assertThat(target.teleport(new Location(server.getWorld("travel_world"), 200, 65, 300))).isTrue();
        drain(sender);
        drain(target);

        var registrar = new PaperCommandsMock();
        registrar.newDispatcher();
        LifecycleEventRunnerMock.INSTANCE.callReloadableRegistrarEvent(LifecycleEvents.COMMANDS,
                registrar, Plugin.class, ReloadableRegistrarEvent.Cause.RELOAD);
        dispatcher = registrar.getDispatcherInternal();
    }

    @AfterEach
    void tearDown() {
        config.setRecallEnabled(true);
        List.copyOf(server.getOnlinePlayers()).stream().map(PlayerMock.class::cast).forEach(PlayerMock::disconnect);
    }

    @Test
    void recallsExactNameCaseInsensitivelyAcrossWorldsAndNotifiesBoth() {
        Location destination = sender.getLocation();

        run(sender, "recall tRaVeLeR");

        assertThat(target.getLocation()).isEqualTo(destination);
        assertThat(sender.getLocation()).isEqualTo(destination);
        reply(sender, "essentials.recall.success", Arg.string("player", "Traveler"));
        reply(target, "essentials.recall.target", Arg.string("player", "Staff"));
        assertThat(sender.nextComponentMessage()).isNull();
        assertThat(target.nextComponentMessage()).isNull();
    }

    @Test
    void prefixDoesNotRecallAnUnintendedPlayer() {
        Location before = target.getLocation();

        run(sender, "recall Trav");

        assertThat(target.getLocation()).isEqualTo(before);
        reply(sender, "essentials.error.player_not_found_or_offline");
        assertThat(target.nextComponentMessage()).isNull();
    }

    @Test
    void offlineTargetIsRefused() {
        target.disconnect();
        drain(sender);

        run(sender, "recall Traveler");

        reply(sender, "essentials.error.player_not_found_or_offline");
    }

    @Test
    void selfTargetIsRefused() {
        Location before = sender.getLocation();

        run(sender, "recall Staff");

        reply(sender, "essentials.recall.self");
        assertThat(sender.getLocation()).isEqualTo(before);
    }

    @Test
    void disabledFeatureDoesNotMoveOrNotifyTargetAndAppliesAtCallTime() {
        Location before = target.getLocation();
        config.setRecallEnabled(false);

        run(sender, "recall Traveler");

        reply(sender, "essentials.error.feature_disabled");
        assertThat(target.getLocation()).isEqualTo(before);
        assertThat(target.nextComponentMessage()).isNull();

        config.setRecallEnabled(true);
        run(sender, "recall Traveler");
        assertThat(target.getLocation()).isEqualTo(sender.getLocation());
    }

    @Test
    void vanishedTargetLooksOfflineWithoutSeePermission() {
        hideTarget();
        Location before = target.getLocation();

        run(sender, "recall Traveler");

        reply(sender, "essentials.error.player_not_found_or_offline");
        assertThat(target.getLocation()).isEqualTo(before);
        assertThat(target.nextComponentMessage()).isNull();

        permit(sender, "ultiessentials.hide.see", true);
        run(sender, "recall Traveler");
        assertThat(target.getLocation()).isEqualTo(sender.getLocation());
    }

    @Test
    void completionExcludesSelfAndHiddenTargetsButKeepsVisibleControl() {
        server.addPlayer("TravelBuddy");
        hideTarget();

        assertThat(complete("recall trav")).containsExactly("TravelBuddy");
        permit(sender, "ultiessentials.hide.see", true);
        assertThat(complete("recall trav")).containsExactly("TravelBuddy");
        sender.showPlayer(framework, target);
        assertThat(complete("recall trav")).containsExactlyInAnyOrder("Traveler", "TravelBuddy");
        assertThat(complete("recall Sta")).isEmpty();
        assertThat(complete("recall Traveler ")).isEmpty();
    }

    @Test
    void helpExplainsUsage() {
        run(sender, "recall help");

        reply(sender, "essentials.help.recall");
    }

    @Test
    void ordinarySelfServiceNodesDoNotGrantRecallButDedicatedNodeDoes() {
        Location origin = target.getLocation();
        permit(sender, "ultiessentials.tpahere", true);
        permit(sender, "ultiessentials.recall.other", false);
        var recall = dispatcher.getRoot().getChild("recall");
        assertThat(recall).isNotNull();
        assertThat(recall.canUse(source(sender))).isFalse();
        sender.performCommand("recall Traveler");
        assertThat(target.getLocation()).isEqualTo(origin);

        permit(sender, "ultiessentials.recall.other", true);
        assertThat(sender.isOp()).isFalse();
        assertThat(recall.canUse(source(sender))).isTrue();
        assertThat(recall.canUse(new CommandSourceStackMock(sender.getLocation(), server.getConsoleSender(), null)))
                .isFalse();
        run(sender, "recall Traveler");
        assertThat(target.getLocation()).isEqualTo(sender.getLocation());
    }

    @Test
    void falseTeleportReturnReportsFailureWithoutTargetSuccessAndClearsMarker() {
        List<Location> attempts = new ArrayList<>();
        PlayerMock refused = new PlayerMock(server, "Refused") {
            @Override
            public boolean teleport(Location destination) {
                assertThat(OwnTeleports.isInProgress(this)).isTrue();
                attempts.add(destination);
                return false;
            }
        };
        server.addPlayer(refused);
        drain(sender);
        drain(refused);

        run(sender, "recall Refused");

        assertThat(attempts).containsExactly(sender.getLocation());
        reply(sender, "essentials.recall.failed");
        assertThat(refused.nextComponentMessage()).isNull();
        assertThat(OwnTeleports.isInProgress(refused)).isFalse();
    }

    @Test
    void successfulRecallRecordsTargetsOriginForBackNotSenders() {
        Location origin = target.getLocation();
        run(sender, "recall Traveler");
        drain(sender);
        drain(target);

        run(target, "back");
        assertThat(target.getLocation()).isEqualTo(origin);
        run(sender, "back");
        reply(sender, "essentials.back.no_location");
    }

    @Test
    void cancelledBukkitEventHasNoSuccessOrBackRecord() {
        Listener cancellation = new Listener() {
            @EventHandler
            public void cancel(PlayerTeleportEvent event) {
                event.setCancelled(true);
            }
        };
        server.getPluginManager().registerEvents(cancellation, framework);
        Location origin = target.getLocation();
        try {
            run(sender, "recall Traveler");
        } finally {
            HandlerList.unregisterAll(cancellation);
        }

        assertThat(target.getLocation()).isEqualTo(origin);
        reply(sender, "essentials.recall.failed");
        assertThat(target.nextComponentMessage()).isNull();
        assertThat(OwnTeleports.isInProgress(target)).isFalse();
        run(target, "back");
        reply(target, "essentials.back.no_location");
    }

    private void hideTarget() {
        run(target, "hide");
        assertThat(HideCommand.isHidden(target)).isTrue();
        drain(sender);
        drain(target);
    }

    private void permit(PlayerMock player, String permission, boolean value) {
        player.addAttachment(framework, permission, value);
    }

    private void run(PlayerMock player, String line) {
        assertThat(player.performCommand(line)).isTrue();
    }

    private List<String> complete(String line) {
        return dispatcher.getCompletionSuggestions(dispatcher.parse(line, source(sender))).join()
                .getList().stream().map(Suggestion::getText).toList();
    }

    private CommandSourceStack source(PlayerMock player) {
        return new CommandSourceStackMock(player.getLocation(), player, player);
    }

    private void reply(PlayerMock player, String key, Arg... args) {
        new MessageAssertions(messages).assertMessage(player, messages.key(key), args);
    }

    private void drain(PlayerMock player) {
        while (player.nextComponentMessage() != null) {
        }
    }
}
