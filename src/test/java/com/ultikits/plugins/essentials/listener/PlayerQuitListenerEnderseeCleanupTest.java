package com.ultikits.plugins.essentials.listener;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredListener;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies that when a player quits, {@link PlayerQuitListener#closeEnderChestViewers} closes every other
 * viewer's open view of the quitter's ender chest based on Bukkit's actual viewer list, without
 * touching the quitting player or viewers of other inventories.
 * <p>
 * The close runs at {@link EventPriority#MONITOR}, after every listener that may still act on the
 * quit, so a later-priority listener that opens a new view of the quitter's ender chest during the
 * same quit event cannot leave that view open past the cleanup (UltiKits/UltiEssentials#105).
 */
@DisplayName("Quitting closes other players' views of the quitter's ender chest")
@UltiToolsTest(UltiEssentials.class)
class PlayerQuitListenerEnderseeCleanupTest {

    private final List<PlayerMock> players = new ArrayList<>();
    private final List<Listener> registeredListeners = new ArrayList<>();
    private ServerMock server;

    @BeforeEach
    void setUp(ServerMock server) {
        this.server = server;
    }

    @AfterEach
    void tearDown() {
        registeredListeners.forEach(HandlerList::unregisterAll);
        registeredListeners.clear();
        players.stream().filter(PlayerMock::isOnline).forEach(PlayerMock::disconnect);
        players.clear();
    }

    private PlayerMock online(String name) {
        PlayerMock player = server.addPlayer(name);
        players.add(player);
        return player;
    }

    private PlayerMock admin(String name) {
        PlayerMock player = online(name);
        player.setOp(true);
        return player;
    }

    private List<Player> recordInventoryCloses() {
        List<Player> closed = new ArrayList<>();
        Listener listener = new Listener() {
            @EventHandler
            public void onClose(InventoryCloseEvent event) {
                if (event.getPlayer() instanceof Player player) {
                    closed.add(player);
                }
            }
        };
        Plugin host = server.getPluginManager().getPlugin("UltiTools");
        server.getPluginManager().registerEvents(listener, host);
        registeredListeners.add(listener);
        return closed;
    }

    @Test
    @DisplayName("Target quitting closes all other viewers' views of the target's ender chest")
    void targetQuittingClosesAllOtherEnderChestViewers() {
        PlayerMock target = online("Target");
        PlayerMock firstAdmin = admin("FirstAdmin");
        PlayerMock secondAdmin = admin("SecondAdmin");
        PlayerMock directViewer = online("DirectViewer");
        List<Player> closed = recordInventoryCloses();

        assertThat(firstAdmin.performCommand("endersee " + target.getName())).isTrue();
        assertThat(secondAdmin.performCommand("echest " + target.getName())).isTrue();
        directViewer.openInventory(target.getEnderChest());

        assertThat(firstAdmin.getOpenInventory().getTopInventory()).isSameAs(target.getEnderChest());
        assertThat(secondAdmin.getOpenInventory().getTopInventory()).isSameAs(target.getEnderChest());
        assertThat(directViewer.getOpenInventory().getTopInventory()).isSameAs(target.getEnderChest());
        assertThat(target.getEnderChest().getViewers())
                .containsExactlyInAnyOrder(firstAdmin, secondAdmin, directViewer);

        assertThat(target.disconnect()).isTrue();

        assertThat(firstAdmin.getOpenInventory().getTopInventory()).isNull();
        assertThat(firstAdmin.getOpenInventory().getType()).isEqualTo(InventoryType.CRAFTING);
        assertThat(secondAdmin.getOpenInventory().getTopInventory()).isNull();
        assertThat(secondAdmin.getOpenInventory().getType()).isEqualTo(InventoryType.CRAFTING);
        assertThat(directViewer.getOpenInventory().getTopInventory()).isNull();
        assertThat(directViewer.getOpenInventory().getType()).isEqualTo(InventoryType.CRAFTING);
        assertThat(target.getEnderChest().getViewers()).isEmpty();
        assertThat(closed).containsExactlyInAnyOrder(firstAdmin, secondAdmin, directViewer);
    }

    @Test
    @DisplayName("Target themselves is not redundantly closed when listed as an ender chest viewer")
    void targetIsNotRedundantlyClosed() {
        PlayerMock target = online("Target");
        PlayerMock admin = admin("Admin");
        List<Player> closed = recordInventoryCloses();

        assertThat(admin.performCommand("endersee " + target.getName())).isTrue();
        target.openInventory(target.getEnderChest());
        assertThat(target.getEnderChest().getViewers()).containsExactlyInAnyOrder(admin, target);

        assertThat(target.disconnect()).isTrue();

        assertThat(admin.getOpenInventory().getTopInventory()).isNull();
        assertThat(target.getOpenInventory().getTopInventory()).isSameAs(target.getEnderChest());
        assertThat(target.getEnderChest().getViewers()).containsExactly(target);
        assertThat(closed).containsExactly(admin);
    }

    @Test
    @DisplayName("Viewers looking at other players' ender chests or other inventories stay open")
    void viewersOfOtherInventoriesAreUnaffected() {
        PlayerMock target = online("Target");
        PlayerMock otherTarget = online("OtherTarget");
        PlayerMock targetAdmin = admin("TargetAdmin");
        PlayerMock otherEnderAdmin = admin("OtherEnderAdmin");
        PlayerMock chestViewer = online("ChestViewer");
        Inventory otherChest = server.createInventory(null, 27);
        List<Player> closed = recordInventoryCloses();

        assertThat(targetAdmin.performCommand("endersee " + target.getName())).isTrue();
        assertThat(otherEnderAdmin.performCommand("endersee " + otherTarget.getName())).isTrue();
        chestViewer.openInventory(otherChest);

        assertThat(target.disconnect()).isTrue();

        assertThat(targetAdmin.getOpenInventory().getTopInventory()).isNull();
        assertThat(otherEnderAdmin.getOpenInventory().getTopInventory()).isSameAs(otherTarget.getEnderChest());
        assertThat(chestViewer.getOpenInventory().getTopInventory()).isSameAs(otherChest);
        assertThat(otherTarget.getEnderChest().getViewers()).containsExactly(otherEnderAdmin);
        assertThat(otherChest.getViewers()).containsExactly(chestViewer);
        assertThat(closed).containsExactly(targetAdmin);
    }

    @Test
    @DisplayName("Quitting with no ender chest viewers is a no-op")
    void quittingWithNoViewersDoesNothing() {
        PlayerMock target = online("Target");
        PlayerMock bystander = online("Bystander");
        List<Player> closed = recordInventoryCloses();

        assertThat(target.getEnderChest().getViewers()).isEmpty();
        assertThat(target.disconnect()).isTrue();

        assertThat(target.getEnderChest().getViewers()).isEmpty();
        assertThat(bystander.isOnline()).isTrue();
        assertThat(closed).isEmpty();
    }

    private void onQuit(EventPriority priority, Runnable action) {
        Listener listener = new Listener() {
        };
        Plugin host = server.getPluginManager().getPlugin("UltiTools");
        server.getPluginManager().registerEvent(PlayerQuitEvent.class, listener, priority,
                (ignored, event) -> action.run(), host);
        registeredListeners.add(listener);
    }

    @Test
    @DisplayName("A view opened by a later-priority quit listener is still closed (#105)")
    void viewOpenedByLaterPriorityQuitListenerIsClosed() {
        PlayerMock target = online("Target");
        PlayerMock admin = admin("Admin");
        List<Boolean> reopened = new ArrayList<>();
        // A third-party listener at HIGHEST -- later than the default NORMAL -- makes an admin
        // run /endersee on the quitting player while the quit event is still being dispatched.
        onQuit(EventPriority.HIGHEST, () -> {
            reopened.add(admin.performCommand("endersee " + target.getName()));
            reopened.add(admin.getOpenInventory().getTopInventory() == target.getEnderChest());
        });

        assertThat(target.disconnect()).isTrue();

        assertThat(reopened).containsExactly(true, true);
        assertThat(admin.getOpenInventory().getTopInventory()).isNull();
        assertThat(admin.getOpenInventory().getType()).isEqualTo(InventoryType.CRAFTING);
        assertThat(target.getEnderChest().getViewers()).isEmpty();
    }

    @Test
    @DisplayName("The ender chest view cleanup is registered at MONITOR priority; the other quit cleanup stays at NORMAL (#105)")
    void enderChestCleanupIsRegisteredAtMonitor() {
        List<EventPriority> priorities = Arrays.stream(PlayerQuitEvent.getHandlerList().getRegisteredListeners())
                .filter(registered -> registered.getListener() instanceof PlayerQuitListener)
                .map(RegisteredListener::getPriority)
                .toList();

        assertThat(priorities).containsExactlyInAnyOrder(EventPriority.NORMAL, EventPriority.MONITOR);
    }
}
