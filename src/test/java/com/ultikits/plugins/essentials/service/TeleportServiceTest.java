package com.ultikits.plugins.essentials.service;

import com.ultikits.plugins.essentials.utils.CancelTeleports;
import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.enums.TeleportResult;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.testkit.time.TestTime;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(UltiEssentials.class)
class TeleportServiceTest {
    @Autowired
    private TeleportService service;
    @Autowired
    private Messages messages;
    private PlayerMock player;
    private Location start;
    private Location destination;
    private TestTime time;

    @BeforeEach
    void join(ServerMock server) {
        time = new TestTime(server);
        player = server.addPlayer();
        player.setLocale(Locale.ENGLISH);
        start = new Location(player.getWorld(), 0, 64, 0);
        destination = new Location(player.getWorld(), 100, 64, 200);
        player.setLocation(start);
        while (player.nextComponentMessage() != null) { }
    }

    @AfterEach
    void quit() {
        service.shutdown();
        if (player.isOnline()) {
            player.disconnect();
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void teleportsImmediatelyAndCallsTheSuccessCallback(int seconds) {
        List<Player> completed = new ArrayList<>();
        assertThat(service.teleport(player, destination, seconds, false, completed::add, null))
                .isEqualTo(TeleportResult.SUCCESS);
        assertThat(player.getLocation()).isEqualTo(destination);
        assertThat(completed).containsExactly(player);
        assertThat(isPending()).isFalse();
    }

    @Test
    void waitsForTheCountdownAndRejectsAnOverlappingRequest() {
        List<Location> completed = new ArrayList<>();
        assertThat(isPending()).isFalse();
        assertThat(service.teleport(player, destination, 1, false, recipient -> completed.add(recipient.getLocation()), null))
                .isEqualTo(TeleportResult.WARMUP_STARTED);
        assertThat(isPending()).isTrue();
        assertThat(service.teleport(player, destination.clone().add(1, 0, 1), 5, true))
                .isEqualTo(TeleportResult.ALREADY_TELEPORTING);

        time.advanceTicks(1);
        assertMessage("warmup", Arg.number("seconds", 1));
        time.advanceTicks(19);
        assertThat(player.getLocation()).isEqualTo(start);
        assertThat(completed).isEmpty();

        time.advanceTicks(1);
        assertMessage("success_warmup");
        assertThat(player.getLocation()).isEqualTo(destination);
        assertThat(completed).containsExactly(destination);
        assertThat(isPending()).isFalse();
    }

    @Test
    void cancellingIsIdempotentAndPreventsThePendingTeleport() {
        service.cancelTeleport(player.getUniqueId());
        assertThat(isPending()).isFalse();
        service.teleport(player, destination, 1, false);
        assertThat(isPending()).isTrue();

        service.cancelTeleport(player.getUniqueId());
        service.cancelTeleport(player.getUniqueId());
        time.advanceTicks(21);

        assertThat(isPending()).isFalse();
        assertThat(player.getLocation()).isEqualTo(start);
        assertThat(player.nextComponentMessage()).isNull();
    }

    @Test
    void movingTooFarCancelsAndInvokesTheCancelCallback() {
        List<Location> cancelled = new ArrayList<>();
        service.teleport(player, destination, 1, true, null, recipient -> cancelled.add(recipient.getLocation()));
        Location moved = start.clone().add(2, 0, 0);
        player.setLocation(moved);

        time.advanceTicks(21);

        assertMessage("cancelled_moved");
        assertThat(cancelled).containsExactly(moved);
        assertThat(player.getLocation()).isEqualTo(moved);
        assertThat(isPending()).isFalse();
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void movementDoesNotCancelWithinTheThresholdOrWhenCancellationIsDisabled(boolean cancelOnMove) {
        List<Location> cancelled = new ArrayList<>();
        service.teleport(player, destination, 1, cancelOnMove, null, recipient -> cancelled.add(recipient.getLocation()));
        Location moved = start.clone().add(cancelOnMove ? 0.2 : 50, 0, 0);
        player.setLocation(moved);

        time.advanceTicks(1);

        assertMessage("warmup", Arg.number("seconds", 1));
        assertThat(cancelled).isEmpty();
        assertThat(player.getLocation()).isEqualTo(moved);
        assertThat(isPending()).isTrue();
    }

    @Test
    void disconnectingReleasesTheWarmupEvenWhenPaperRetiresTheTask(ServerMock server) {
        List<Location> completed = new ArrayList<>();
        var existingTasks = server.getScheduler().getPendingTasks();
        assertThat(service.teleport(player, destination, 1, true,
                recipient -> completed.add(recipient.getLocation()), null)).isEqualTo(TeleportResult.WARMUP_STARTED);
        assertThat(isPending()).isTrue();
        var warmupTasks = server.getScheduler().getPendingTasks().stream()
                .filter(task -> !existingTasks.contains(task))
                .toList();
        assertThat(warmupTasks).hasSize(1);

        assertThat(player.disconnect()).isTrue();
        warmupTasks.getFirst().cancel();

        time.advanceTicks(21);

        assertThat(completed).isEmpty();
        assertThat(player.getLocation()).isEqualTo(start);
        assertThat(player.reconnect()).isTrue();
        assertThat(service.teleport(player, destination, 1, true,
                recipient -> completed.add(recipient.getLocation()), null)).isEqualTo(TeleportResult.WARMUP_STARTED);
        time.advanceTicks(21);

        assertThat(player.getLocation()).isEqualTo(destination);
        assertThat(completed).containsExactly(destination);
        assertThat(isPending()).isFalse();
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void dyingEndsTheWarmupInsteadOfTeleportingAfterRespawn(boolean cancelOnMove) {
        List<Player> completed = new ArrayList<>();
        service.teleport(player, destination, 2, cancelOnMove, completed::add, null);
        time.advanceTicks(1);
        assertMessage("warmup", Arg.number("seconds", 2));

        player.setHealth(0);
        assertThat(player.isDead()).isTrue();
        assertThat(isPending()).isFalse();
        player.respawn();
        player.setLocation(start);
        time.advanceTicks(60);

        assertThat(completed).isEmpty();
        assertThat(player.getLocation()).isEqualTo(start);
        assertThat(service.teleport(player, destination, 1, cancelOnMove)).isEqualTo(TeleportResult.WARMUP_STARTED);
        time.advanceTicks(21);
        assertThat(player.getLocation()).isEqualTo(destination);
    }

    @Test
    void aCancelledDeathKeepsTheWarmup(ServerMock server) {
        var plugin = server.getPluginManager().getPlugin("UltiTools");
        var undying = new Listener() { };
        server.getPluginManager().registerEvent(PlayerDeathEvent.class, undying, EventPriority.NORMAL,
                (listener, event) -> ((PlayerDeathEvent) event).setCancelled(true), plugin);
        try {
            service.teleport(player, destination, 1, false);
            player.setHealth(0);
            assertThat(isPending()).isTrue();
        } finally {
            HandlerList.unregisterAll(undying);
        }
    }

    private boolean isPending() {
        return service.isTeleporting(player.getUniqueId());
    }

    private void assertMessage(String suffix, Arg... args) {
        new MessageAssertions(messages).assertMessage(player, messages.key("essentials.teleport." + suffix), args);
        assertThat(player.nextComponentMessage()).isNull();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    void rejectedTeleportSkipsSuccessAndClearsPendingState(int seconds) {
        List<Player> completed = new ArrayList<>();
        List<Player> cancelled = new ArrayList<>();
        try (var ignored = new CancelTeleports()) {
            var result = service.teleport(player, destination, seconds, false, completed::add, cancelled::add);
            if (seconds == 0) {
                assertThat(result).isEqualTo(TeleportResult.CANCELLED);
            } else {
                time.advanceTicks(1);
                assertMessage("warmup", Arg.number("seconds", 1));
                time.advanceTicks(20);
                assertMessage("failed");
            }
        }
        assertThat(completed).isEmpty();
        assertThat(cancelled).containsExactly(player);
        assertThat(player.getLocation()).isEqualTo(start);
        assertThat(isPending()).isFalse();
    }
}
