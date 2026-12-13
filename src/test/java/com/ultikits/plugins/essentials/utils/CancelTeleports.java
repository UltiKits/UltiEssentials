package com.ultikits.plugins.essentials.utils;

import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerTeleportEvent;

/** Simulates a server plugin vetoing teleports during a test. */
public final class CancelTeleports implements Listener, AutoCloseable {
    public CancelTeleports() {
        Bukkit.getPluginManager().registerEvents(this, Bukkit.getPluginManager().getPlugin("UltiTools"));
    }

    @EventHandler
    public void cancel(PlayerTeleportEvent event) {
        event.setCancelled(true);
    }

    @Override
    public void close() {
        HandlerList.unregisterAll(this);
    }
}
