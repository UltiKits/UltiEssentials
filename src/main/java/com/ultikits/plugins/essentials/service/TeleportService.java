package com.ultikits.plugins.essentials.service;

import com.ultikits.plugins.essentials.enums.TeleportResult;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.scheduling.Scheduler;
import com.ultikits.ultitools.scheduling.TaskHandle;
import com.ultikits.ultitools.scheduling.Ticks;
import com.ultikits.ultitools.text.Messages;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.annotations.Service;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Centralized teleport service with warmup support.
 * <p>
 * 统一的传送服务，支持预热传送、移动检测和取消功能。
 * 提取自 HomeService 和 WarpService 的重复代码。
 *
 * @author wisdomme
 * @version 1.0.0
 */
@Slf4j
@Service
public class TeleportService {

    @Autowired
    private Messages messages;

    @Autowired
    private Scheduler scheduler;

    /**
     * Players currently in a teleport warmup.
     * Key: Player UUID, Value: TaskHandle for the warmup
     */
    private final Map<UUID, TaskHandle> pendingTeleports = new ConcurrentHashMap<>();

    /**
     * Start locations for movement detection.
     * Key: Player UUID, Value: Location when teleport started
     */
    private final Map<UUID, Location> teleportStartLocations = new ConcurrentHashMap<>();


    /**
     * Teleports a player to a location with optional warmup.
     *
     * @param player       the player to teleport
     * @param target       the target location
     * @param warmupSeconds warmup time in seconds (0 or negative for instant)
     * @param cancelOnMove  whether to cancel if player moves
     * @return result of the operation
     */
    public TeleportResult teleport(Player player, Location target, int warmupSeconds, boolean cancelOnMove) {
        return teleport(player, target, warmupSeconds, cancelOnMove, null, null);
    }

    /**
     * Teleports a player to a location with optional warmup and callbacks.
     *
     * @param player        the player to teleport
     * @param target        the target location
     * @param warmupSeconds warmup time in seconds (0 or negative for instant)
     * @param cancelOnMove  whether to cancel if player moves
     * @param onSuccess     callback when teleport succeeds (can be null)
     * @param onCancel      callback when teleport is cancelled (can be null)
     * @return result of the operation
     */
    public TeleportResult teleport(Player player, Location target, int warmupSeconds, boolean cancelOnMove,
                                   Consumer<Player> onSuccess, Consumer<Player> onCancel) {
        UUID uuid = player.getUniqueId();

        // Check if already teleporting
        if (pendingTeleports.containsKey(uuid)) {
            return TeleportResult.ALREADY_TELEPORTING;
        }

        // Instant teleport if no warmup
        if (warmupSeconds <= 0) {
            if (!OwnTeleports.teleport(player, target)) {
                if (onCancel != null) {
                    onCancel.accept(player);
                }
                return TeleportResult.CANCELLED;
            }
            if (onSuccess != null) {
                onSuccess.accept(player);
            }
            return TeleportResult.SUCCESS;
        }

        // Start warmup teleport
        return startWarmupTeleport(player, target, warmupSeconds, cancelOnMove, onSuccess, onCancel);
    }

    /**
     * Starts a warmup teleport with countdown.
     */
    private TeleportResult startWarmupTeleport(Player player, Location target, int warmupSeconds,
                                               boolean cancelOnMove, Consumer<Player> onSuccess,
                                               Consumer<Player> onCancel) {
        UUID uuid = player.getUniqueId();

        // Store start location for movement detection
        teleportStartLocations.put(uuid, player.getLocation().clone());

        var countdown = new java.util.concurrent.atomic.AtomicInteger(warmupSeconds);
        TaskHandle task = scheduler.entity(player).runRepeating(Ticks.of(0), Ticks.of(20), handle -> {

            // Player left the server
            if (!player.isOnline()) {
                cleanupTeleport(uuid);
                handle.cancel();
                return;
            }

            // Check movement
            if (cancelOnMove) {
                Location startLoc = teleportStartLocations.get(uuid);
                if (startLoc != null && hasMovedTooFar(player.getLocation(), startLoc)) {
                    messages.send(player, messages.key("essentials.teleport.cancelled_moved"));
                    cleanupTeleport(uuid);
                    handle.cancel();
                    if (onCancel != null) {
                        onCancel.accept(player);
                    }
                    return;
                }
            }

            // Teleport when countdown reaches 0
            if (countdown.get() <= 0) {
                boolean moved = OwnTeleports.teleport(player, target);
                cleanupTeleport(uuid);
                handle.cancel();
                if (!moved) {
                    messages.send(player, messages.key("essentials.teleport.failed"));
                    if (onCancel != null) {
                        onCancel.accept(player);
                    }
                    return;
                }
                messages.send(player, messages.key("essentials.teleport.success_warmup"));
                if (onSuccess != null) {
                    onSuccess.accept(player);
                }
                return;
            }

            // Show countdown message
            messages.send(player, messages.key("essentials.teleport.warmup"), Arg.number("seconds", countdown.getAndDecrement()));
        });

        pendingTeleports.put(uuid, task);
        return TeleportResult.WARMUP_STARTED;
    }

    /**
     * Cancels a pending teleport for a player.
     *
     * @param uuid the player's UUID
     */
    public void cancelTeleport(UUID uuid) {
        TaskHandle task = pendingTeleports.get(uuid);
        if (task != null) {
            task.cancel();
        }
        cleanupTeleport(uuid);
    }

    /**
     * Cancels every pending warmup and forgets the state behind it.
     * <p>
     * Called when this module is unloaded (UltiKits/UltiEssentials#43). A warmup countdown is a
     * repeating task owned by the {@code UltiTools} Bukkit plugin, so unloading this module does not
     * stop it: it would go on counting down and finally teleport the player on behalf of a module
     * that is no longer installed. The player is left where they are and not told: telling them
     * would need a new language key -- nothing stops this method from calling
     * a player message, since this hook runs before command unregistration and
     * the catalogue is still loaded -- and this module's key set is being reworked under
     * UltiKits/UltiEssentials#26, so the key would be renamed before it was ever read.
     * <p>
     * 模块卸载时取消所有预热传送任务，玩家留在原地；不发送提示是因为这需要新增语言键，而本模块的语言键
     * 正在 UltiKits/UltiEssentials#26 中统一重命名。
     */
    public void shutdown() {
        for (TaskHandle task : pendingTeleports.values()) {
            task.cancel();
        }
        pendingTeleports.clear();
        teleportStartLocations.clear();
    }

    /**
     * Cleans up teleport state for a player.
     */
    private void cleanupTeleport(UUID uuid) {
        pendingTeleports.remove(uuid);
        teleportStartLocations.remove(uuid);
    }

    /**
     * Checks if a player is currently in a teleport warmup.
     *
     * @param uuid the player's UUID
     * @return true if teleporting
     */
    public boolean isTeleporting(UUID uuid) {
        return pendingTeleports.containsKey(uuid);
    }

    /**
     * Checks if player has moved too far from start position.
     * Currently uses 1 block squared distance threshold.
     *
     * @param current the current location
     * @param start   the start location
     * @return true if moved too far
     */
    private boolean hasMovedTooFar(Location current, Location start) {
        if (!Objects.equals(current.getWorld(), start.getWorld())) {
            return true;
        }
        return current.distanceSquared(start) > 1; // More than 1 block
    }

    /**
     * Helper method to get i18n string.
     */
}
