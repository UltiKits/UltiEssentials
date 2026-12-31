package com.ultikits.plugins.essentials.service;

import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.entity.WarpData;
import com.ultikits.plugins.essentials.enums.TeleportResult;
import com.ultikits.plugins.essentials.utils.MessageText;
import com.ultikits.ultitools.abstracts.UltiToolsPlugin;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.annotations.Service;
import com.ultikits.ultitools.interfaces.DataOperator;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import org.jetbrains.annotations.Nullable;
import com.ultikits.ultitools.annotations.PostConstruct;
import java.util.*;

/**
 * Service for managing server warp points.
 * <p>
 * 管理服务器地标点的服务。
 *
 * @author wisdomme
 * @version 1.0.0
 */
@Slf4j
@Service
public class WarpService {

    @Autowired
    private UltiToolsPlugin plugin;

    @Autowired
    private Messages messages;

    @Autowired
    private EssentialsConfig config;

    @Autowired
    private TeleportService teleportService;

    private DataOperator<WarpData> warpOperator;

    /**
     * Initializes the service with the data operator.
     * Automatically called by the IoC container after construction.
     */
    @PostConstruct
    public void init() {
        this.warpOperator = plugin.getDataOperator(WarpData.class);
    }
    
    /**
     * Gets all warps.
     *
     * @return list of all warps
     */
    public List<WarpData> getAllWarps() {
        return warpOperator.getAll();
    }
    
    /**
     * Gets warps that a player can access.
     *
     * @param player the player
     * @return list of accessible warps
     */
    public List<WarpData> getAccessibleWarps(Player player) {
        List<WarpData> allWarps = getAllWarps();
        List<WarpData> accessible = new ArrayList<>();
        
        for (WarpData warp : allWarps) {
            if (canAccess(player, warp)) {
                accessible.add(warp);
            }
        }
        
        return accessible;
    }
    
    /**
     * Checks if a player can access a warp.
     */
    public boolean canAccess(Player player, WarpData warp) {
        if (warp.getPermission() == null || warp.getPermission().isEmpty()) {
            return true;
        }
        return player.hasPermission(warp.getPermission());
    }
    
    /**
     * Gets a warp by name.
     *
     * @param name the warp name (case-insensitive)
     * @return the warp, or null if not found
     */
    @Nullable
    public WarpData getWarp(String name) {
        return warpOperator.query()
            .where("name").eq(name.toLowerCase())
            .first();
    }
    
    /**
     * Creates a new warp.
     *
     * @param name       the warp name
     * @param location   the warp location
     * @param createdBy  the UUID of the creator
     * @param permission optional permission required to use this warp
     * @return result of the operation
     */
    public WarpResult createWarp(String name, Location location, UUID createdBy, @Nullable String permission) {
        if (!config.isWarpEnabled()) {
            return WarpResult.DISABLED;
        }
        
        String normalizedName = name.toLowerCase().trim();
        if (normalizedName.isEmpty() || normalizedName.length() > 32) {
            return WarpResult.INVALID_NAME;
        }
        
        // Check if warp already exists
        if (getWarp(normalizedName) != null) {
            return WarpResult.ALREADY_EXISTS;
        }
        
        WarpData warp = WarpData.builder()
            .uuid(UUID.randomUUID())
            .name(normalizedName)
            .world(location.getWorld().getName())
            .x(location.getX())
            .y(location.getY())
            .z(location.getZ())
            .yaw(location.getYaw())
            .pitch(location.getPitch())
            .permission(permission)
            .createdBy(createdBy.toString())
            .createdAt(System.currentTimeMillis())
            .build();
        
        warpOperator.insert(warp);
        return WarpResult.CREATED;
    }
    
    /**
     * Deletes a warp, reporting success only once the record is confirmed gone from the store.
     * <p>
     * The confirmation is a re-query, not the delete call returning: the framework's
     * {@code delById} returns {@code void} and discards the affected-row count, so a delete that
     * matched no row is indistinguishable from one that removed the record at the call site. That
     * is what let {@code /delwarp shop} report success while {@code /warps} kept listing
     * {@code shop} (UltiKits/UltiEssentials#34). The re-query is by name rather than by id, because
     * that is what the player observes: a duplicate record under the same name surviving is still a
     * warp that was not deleted.
     *
     * @param name the warp name
     * @return what happened: removed, no such warp, or the record survived
     */
    public DeleteResult deleteWarp(String name) {
        String normalizedName = name.toLowerCase().trim();
        WarpData warp = getWarp(normalizedName);
        if (warp == null) {
            return DeleteResult.NOT_FOUND;
        }
        warpOperator.delById(warp.getId());
        if (getWarp(normalizedName) != null) {
            log.error(MessageText.fallback(messages, "essentials.log.warp_delete_not_applied", Arg.string("warp", String.valueOf(normalizedName)), Arg.string("record", String.valueOf(warp.getId()))));
            return DeleteResult.FAILED;
        }
        return DeleteResult.REMOVED;
    }
    
    /**
     * Teleports a player to a warp with warmup support.
     *
     * @param player the player
     * @param name   the warp name
     * @return result of the operation
     */
    public TeleportResult teleportToWarp(Player player, String name) {
        return teleportResolvedWarp(player, () -> getWarp(name.toLowerCase().trim()));
    }

    /** The page supplies a freshly queried record. All Bukkit checks stay on the player thread. */
    public TeleportResult teleportResolvedWarp(Player player, java.util.function.Supplier<WarpData> lookup) {
        if (!config.isWarpEnabled()) {
            return TeleportResult.DISABLED;
        }
        
        // Check if already teleporting
        if (teleportService.isTeleporting(player.getUniqueId())) {
            return TeleportResult.ALREADY_TELEPORTING;
        }
        
        WarpData warp = lookup.get();
        if (warp == null) {
            return TeleportResult.NOT_FOUND;
        }
        
        // Check permission
        if (!canAccess(player, warp)) {
            return TeleportResult.NO_PERMISSION;
        }
        
        Location targetLocation = warp.toLocation();
        if (targetLocation == null) {
            return TeleportResult.WORLD_NOT_FOUND;
        }
        
        int warmup = config.getWarpTeleportWarmup();
        boolean skipWarmup = player.hasPermission("ultiessentials.warp.nowarmup");
        
        return teleportService.teleport(
            player, 
            targetLocation, 
            skipWarmup ? 0 : warmup, 
            config.isHomeCancelOnMove()  // Reuse home cancel on move setting
        );
    }
    
    /**
     * Cancels a pending teleport for a player.
     *
     * @param uuid the player's UUID
     */
    public void cancelTeleport(UUID uuid) {
        teleportService.cancelTeleport(uuid);
    }
    
    /**
     * Checks if a player is currently teleporting.
     *
     * @param uuid the player's UUID
     * @return true if teleporting
     */
    public boolean isTeleporting(UUID uuid) {
        return teleportService.isTeleporting(uuid);
    }
    
    public enum WarpResult {
        CREATED,
        ALREADY_EXISTS,
        INVALID_NAME,
        DISABLED
    }

    /**
     * What a deletion did, so the caller can tell a record that was never there from one the store
     * would not give up.
     * <p>
     * Three values rather than a boolean because the two failures are not the same thing to the
     * person reading the message: "there is no such record" ends the matter, while "the record is
     * still there" means the thing they asked for did not happen and they need to look. Collapsing
     * them told an operator a home did not exist while {@code /homes} still listed it.
     * Matches {@link ChestLockService.UnlockResult}, which already had this shape.
     */
    public enum DeleteResult {
        REMOVED,
        NOT_FOUND,
        FAILED
    }
}
