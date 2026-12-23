package com.ultikits.plugins.essentials.listener;

import com.ultikits.plugins.essentials.commands.BackCommand;
import com.ultikits.plugins.essentials.commands.HideCommand;
import com.ultikits.plugins.essentials.service.TeleportService;
import com.ultikits.plugins.essentials.service.TpaService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.annotations.EventListener;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.ArrayList;
import java.util.UUID;

/**
 * Listener for cleaning up player data when they quit, and for ending a teleport warmup on death.
 */
@EventListener
public class PlayerQuitListener implements Listener {

    @Autowired
    private TpaService tpaService;

    @Autowired
    private TeleportService teleportService;

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player target = event.getPlayer();
        UUID uuid = target.getUniqueId();

        // Clean up BackCommand temporary data
        BackCommand.removePlayer(uuid);

        // Clean up HideCommand vanish state
        HideCommand.removePlayer(uuid);

        teleportService.cancelTeleport(uuid);

        // Clear every pending /tpa request the player sent or received, and cancel its timeout
        // task, instead of leaving the other party's request "busy" until it times out
        // (UltiKits/UltiEssentials#30).
        tpaService.onPlayerQuit(uuid);
    }

    /**
     * Ends the player's {@code /home} or {@code /warp} warmup when they die. As of UltiTools-API
     * 7.3.0 a repeating entity task survives death and respawn, so the countdown would otherwise
     * resume and take the respawned player to the destination. A cancelled death changes nothing.
     *
     * @param event the death event
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerDeath(PlayerDeathEvent event) {
        teleportService.cancelTeleport(event.getEntity().getUniqueId());
    }

    /**
     * Closes every other player's view of the quitter's ender chest before Paper saves player
     * data; unlike /invsee, Paper keeps /endersee views open across disconnect.
     * <p>
     * Runs at {@link EventPriority#MONITOR}, after every listener that may still act on the quit,
     * so a view another plugin opens during the same quit event (for example by making an admin run
     * {@code /endersee <quitter>} at {@code HIGHEST}) is closed too (UltiKits/UltiEssentials#105).
     * Closing a view only reacts to the quit; it does not change the event's outcome.
     *
     * @param event the quit event
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void closeEnderChestViewers(PlayerQuitEvent event) {
        Player target = event.getPlayer();
        // Copy getViewers() first because closeInventory() removes from Bukkit's live list.
        for (HumanEntity viewer : new ArrayList<>(target.getEnderChest().getViewers())) {
            if (!viewer.equals(target)) {
                viewer.closeInventory();
            }
        }
    }
}
