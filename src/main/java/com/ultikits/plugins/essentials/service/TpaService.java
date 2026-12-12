package com.ultikits.plugins.essentials.service;

import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.scheduling.Scheduler;
import com.ultikits.ultitools.scheduling.TaskHandle;
import com.ultikits.ultitools.scheduling.Ticks;
import com.ultikits.ultitools.text.Messages;
import com.ultikits.ultitools.annotations.Service;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import org.jetbrains.annotations.Nullable;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service for managing TPA (teleport ask) requests.
 * <p>
 * 管理 TPA（传送请求）的服务。
 *
 * @author wisdomme
 * @version 1.0.0
 */
@Slf4j
@Service
public class TpaService {

    @Autowired
    private Messages messages;

    @Autowired
    private EssentialsConfig config;

    @Autowired
    private Scheduler scheduler;

    /**
     * Active TPA requests: target UUID -> request
     */
    private final Map<UUID, TpaRequest> activeRequests = new ConcurrentHashMap<>();

    /**
     * Cooldown tracking: sender UUID -> last request time
     */
    private final Map<UUID, Long> cooldowns = new ConcurrentHashMap<>();

    /**
     * Timeout tasks for auto-expiration
     */
    private final Map<UUID, TaskHandle> timeoutTasks = new ConcurrentHashMap<>();

    /**
     * Initializes the service.
     * Automatically called by the IoC container after construction.
     */

    /**
     * Sends a TPA request (teleport to target).
     *
     * @param sender the player sending the request
     * @param target the target player
     * @return result of the operation
     */
    public TpaResult sendTpaRequest(Player sender, Player target) {
        return sendRequest(sender, target, TpaType.TPA);
    }

    /**
     * Sends a TPA-here request (target teleport to sender).
     *
     * @param sender the player sending the request
     * @param target the target player
     * @return result of the operation
     */
    public TpaResult sendTpaHereRequest(Player sender, Player target) {
        return sendRequest(sender, target, TpaType.TPA_HERE);
    }

    /**
     * Common method for sending TPA requests.
     */
    private TpaResult sendRequest(Player sender, Player target, TpaType type) {
        if (!config.isTpaEnabled()) {
            return TpaResult.DISABLED;
        }

        if (sender.equals(target)) {
            return TpaResult.SELF_REQUEST;
        }

        if (isCrossWorldBlocked(sender, target)) {
            return TpaResult.CROSS_WORLD_DISABLED;
        }

        // Check cooldown
        if (isOnCooldown(sender.getUniqueId())) {
            return TpaResult.ON_COOLDOWN;
        }

        // Check if target already has a pending request
        if (activeRequests.containsKey(target.getUniqueId())) {
            return TpaResult.TARGET_BUSY;
        }

        // Create request
        TpaRequest request = new TpaRequest(
            sender.getUniqueId(),
            target.getUniqueId(),
            type,
            System.currentTimeMillis()
        );

        activeRequests.put(target.getUniqueId(), request);

        // Update cooldown, dropping every entry whose cooldown has run out, so the table holds only
        // senders still cooling down (maintainer decision 2026-09-27, UltiKits/UltiEssentials#54).
        long now = System.currentTimeMillis();
        long cooldownMillis = config.getTpaCooldown() * 1000L;
        cooldowns.values().removeIf(sentAt -> now - sentAt >= cooldownMillis);
        cooldowns.put(sender.getUniqueId(), now);

        // Start timeout task
        startTimeoutTask(target.getUniqueId());

        return TpaResult.SENT;
    }

    private boolean isCrossWorldBlocked(Player sender, Player target) {
        return !config.isTpaAllowCrossWorld() && !sender.getWorld().equals(target.getWorld());
    }

    /**
     * Accepts a pending TPA request.
     *
     * @param target the target player (who received the request)
     * @return result of the operation
     */
    public TpaResult acceptRequest(Player target) {
        if (!config.isTpaEnabled()) {
            return TpaResult.DISABLED;
        }

        TpaRequest request = activeRequests.get(target.getUniqueId());
        if (request == null) {
            return TpaResult.NO_REQUEST;
        }

        Player sender = Bukkit.getPlayer(request.getSenderUuid());
        if (sender == null || !sender.isOnline()) {
            cancelRequest(target.getUniqueId());
            return TpaResult.SENDER_OFFLINE;
        }
        if (isCrossWorldBlocked(sender, target)) {
            return TpaResult.CROSS_WORLD_DISABLED;
        }

        boolean toTarget = request.getType() == TpaType.TPA;
        Player moving = toTarget ? sender : target;
        Player destination = toTarget ? target : sender;
        if (!OwnTeleports.teleport(moving, destination.getLocation())) {
            // Keep the original request and its timeout so the target can retry.
            messages.send(sender, messages.key("essentials.teleport.failed"));
            return TpaResult.TELEPORT_FAILED;
        }
        messages.send(moving, messages.key("essentials.teleport.success"));
        cancelRequest(target.getUniqueId());
        return TpaResult.ACCEPTED;
    }

    /**
     * Denies a pending TPA request.
     *
     * @param target the target player
     * @return result of the operation
     */
    public TpaResult denyRequest(Player target) {
        TpaRequest request = activeRequests.get(target.getUniqueId());
        if (request == null) {
            return TpaResult.NO_REQUEST;
        }

        // Notify sender
        Player sender = Bukkit.getPlayer(request.getSenderUuid());
        if (sender != null && sender.isOnline()) {
            messages.send(sender, messages.key("essentials.tpa.denied_notice"));
        }

        cancelRequest(target.getUniqueId());
        return TpaResult.DENIED;
    }

    /**
     * Cancels a pending request (called by sender or on timeout).
     *
     * @param targetUuid the target's UUID
     */
    public void cancelRequest(UUID targetUuid) {
        activeRequests.remove(targetUuid);
        TaskHandle task = timeoutTasks.remove(targetUuid);
        if (task != null) {
            task.cancel();
        }
    }

    /**
     * Gets the pending request for a target.
     *
     * @param targetUuid the target's UUID
     * @return the request, or null if none
     */
    @Nullable
    public TpaRequest getRequest(UUID targetUuid) {
        return activeRequests.get(targetUuid);
    }

    /**
     * Checks if a player is on cooldown.
     */
    public boolean isOnCooldown(UUID uuid) {
        return getRemainingCooldownMillis(uuid) > 0;
    }

    /**
     * Gets remaining cooldown time in seconds.
     */
    public int getRemainingCooldown(UUID uuid) {
        return (int) (getRemainingCooldownMillis(uuid) / 1000);
    }

    /**
     * The sender's remaining cooldown in milliseconds, or 0; an entry whose cooldown has run out is
     * dropped when it is read. A reconnect does not reset a cooldown: nothing else removes an entry
     * before it expires (UltiKits/UltiEssentials#54).
     */
    private long getRemainingCooldownMillis(UUID uuid) {
        Long lastRequest = cooldowns.get(uuid);
        if (lastRequest == null) {
            return 0;
        }
        long remaining = config.getTpaCooldown() * 1000L - (System.currentTimeMillis() - lastRequest);
        if (remaining <= 0) {
            cooldowns.remove(uuid, lastRequest);
            return 0;
        }
        return remaining;
    }

    /**
     * Starts a timeout task for auto-expiration.
     */
    private void startTimeoutTask(UUID targetUuid) {
        int timeout = config.getTpaTimeout();

        TaskHandle task = scheduler.global().runLater(Ticks.of(timeout * 20L), () -> {
            TpaRequest request = activeRequests.get(targetUuid);
            if (request != null) {
                // Notify both players
                Player sender = Bukkit.getPlayer(request.getSenderUuid());
                Player target = Bukkit.getPlayer(targetUuid);

                if (sender != null && sender.isOnline()) {
                    messages.send(sender, messages.key("essentials.tpa.expired"));
                }
                if (target != null && target.isOnline()) {
                    messages.send(target, messages.key("essentials.tpa.expired"));
                }

                cancelRequest(targetUuid);
            }
        });

        timeoutTasks.put(targetUuid, task);
    }

    /**
     * Cleans up when a player quits.
     */
    public void onPlayerQuit(UUID uuid) {
        // Cancel any request where player is target
        cancelRequest(uuid);

        // Cancel any request where player is sender
        activeRequests.entrySet().removeIf(entry -> {
            if (entry.getValue().getSenderUuid().equals(uuid)) {
                TaskHandle task = timeoutTasks.remove(entry.getKey());
                if (task != null) {
                    task.cancel();
                }
                return true;
            }
            return false;
        });
    }

    /**
     * Cancels every pending request's expiry and forgets the pending requests, so no expiry fires
     * after the module is unloaded (UltiKits/UltiEssentials#51). Called from the module's
     * {@code onUnregister()} hook.
     */
    public void shutdown() {
        for (TaskHandle task : timeoutTasks.values()) {
            task.cancel();
        }
        timeoutTasks.clear();
        activeRequests.clear();
    }

    public enum TpaType {
        TPA,        // Sender wants to teleport to target
        TPA_HERE    // Sender wants target to teleport to them
    }

    public enum TpaResult {
        SENT,
        ACCEPTED,
        DENIED,
        NO_REQUEST,
        SELF_REQUEST,
        TARGET_BUSY,
        SENDER_OFFLINE,
        ON_COOLDOWN,
        CROSS_WORLD_DISABLED,
        DISABLED,
        TELEPORT_FAILED
    }

    /**
     * Represents a TPA request.
     */
    public static class TpaRequest {
        private final UUID senderUuid;
        private final UUID targetUuid;
        private final TpaType type;
        private final long timestamp;

        public TpaRequest(UUID senderUuid, UUID targetUuid, TpaType type, long timestamp) {
            this.senderUuid = senderUuid;
            this.targetUuid = targetUuid;
            this.type = type;
            this.timestamp = timestamp;
        }

        public UUID getSenderUuid() {
            return senderUuid;
        }

        public UUID getTargetUuid() {
            return targetUuid;
        }

        public TpaType getType() {
            return type;
        }

        public long getTimestamp() {
            return timestamp;
        }
    }
}
