package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.service.OwnTeleports;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.annotations.command.*;
import com.ultikits.ultitools.scheduling.Scheduler;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockSupport;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Command to randomly teleport player within a configured range.
 */
@CmdTarget(CmdTarget.CmdTargetType.PLAYER)
@CmdExecutor(alias = {"wild", "rtp"}, permission = "ultiessentials.wild", description = "essentials.command.wild.description")
public class WildCommand extends BaseEssentialsCommand {

    private static final Random RANDOM = new Random();

    /** Candidate locations tried before /wild gives up. */
    private static final int MAX_ATTEMPTS = 10;

    /**
     * Bumped when the module unloads. A search's continuation runs in a task of the {@code UltiTools}
     * Bukkit plugin, which outlives this module, so the unload cannot cancel it by plugin; each search
     * remembers the generation it started in and stops at its next step once that has changed.
     */
    private static final AtomicInteger GENERATION = new AtomicInteger();

    private final EssentialsConfig config;

    @Autowired
    private Scheduler scheduler;

    public WildCommand(EssentialsConfig config) {
        this.config = config;
    }

    @CmdMapping(format = "")
    // The cooldown is features.wild.cooldown in config/essentials.yml (default 60 seconds, 0 for none),
    // resolved by the framework at load and again at /ul reload (UltiKits/UltiEssentials#27,
    // UltiKits/UltiTools-Reborn#531). No literal here: the default lives only in EssentialsConfig,
    // and a literal beside the binding is refused at load.
    @CmdCD(config = EssentialsConfig.class, key = "features.wild.cooldown")
    public void wildTeleport(@CmdSender Player player) {
        if (!config.isWildEnabled()) {
            messages.send(player, messages.key("essentials.error.feature_disabled"));
            return;
        }

        World world = player.getWorld();
        int maxRange = config.getWildMaxRange();
        int minRange = config.getWildMinRange();

        // EssentialsConfig validates each of wildMinRange/wildMaxRange individually (@Range) but
        // not their relationship, so a misconfigured server could otherwise reach
        // RANDOM.nextInt(maxRange - minRange) with a non-positive bound and throw.
        if (minRange >= maxRange) {
            messages.send(player, messages.key("essentials.wild.misconfigured"));
            return;
        }

        messages.send(player, messages.key("essentials.wild.searching"));

        Location origin = player.getLocation();
        tryLocation(player, world, origin.getX(), origin.getZ(), minRange, maxRange, 0, GENERATION.get());
    }

    /**
     * Invalidates every search still waiting for a chunk or for its main-thread check, so none of them
     * teleports or messages a player after the module has unloaded. Called from the module's
     * {@code onUnregister()} hook.
     */
    public static void cancelPendingSearches() {
        GENERATION.incrementAndGet();
    }

    /**
     * Tries one random candidate location. Its chunk is loaded asynchronously, so an unexplored
     * chunk is generated without stalling the server tick; the height lookup, the safety check and
     * the teleport then run in a task on the main thread, where world and player state may be read
     * and changed. An unsafe candidate tries the next one, up to {@link #MAX_ATTEMPTS} in all
     * (UltiKits/UltiEssentials#24). A player who logged out while a chunk loaded is left alone.
     */
    private void tryLocation(Player player, World world, double originX, double originZ,
                             int minRange, int maxRange, int attempt, int generation) {
        if (generation != GENERATION.get()) {
            return;
        }
        if (attempt >= MAX_ATTEMPTS) {
            messages.send(player, messages.key("essentials.wild.no_safe_location"));
            return;
        }
        int range = minRange + RANDOM.nextInt(maxRange - minRange);
        double angle = RANDOM.nextDouble() * 2 * Math.PI;
        int x = (int) (originX + range * Math.cos(angle));
        int z = (int) (originZ + range * Math.sin(angle));
        if (!insideBorder(world.getWorldBorder(), new Location(world, x + 0.5, 0, z + 0.5))) {
            tryLocation(player, world, originX, originZ, minRange, maxRange, attempt + 1, generation);
            return;
        }

        world.getChunkAtAsync(x >> 4, z >> 4).whenComplete((chunk, loadFailure) -> {
            if (generation != GENERATION.get()) {
                return;
            }
            scheduler.entity(player).run(() -> {
                if (generation != GENERATION.get() || !player.isOnline()) {
                    return;
                }
                if (loadFailure == null) {
                    Location target = findSafeLocation(world, x, z);
                    // The border may have moved while the chunk was loading.
                    if (target != null && insideBorder(world.getWorldBorder(), target)) {
                        if (!OwnTeleports.teleport(player, target)) {
                            messages.send(player, messages.key("essentials.teleport.failed"));
                            return;
                        }
                        // Report where the player lands -- the destination's own block position,
                        // feet included -- not the ground block below it (UltiKits/UltiEssentials#33).
                        messages.send(player, messages.key("essentials.wild.success"), Arg.number("x", target.getBlockX()), Arg.number("y", target.getBlockY()), Arg.number("z", target.getBlockZ()));
                        return;
                    }
                }
                tryLocation(player, world, originX, originZ, minRange, maxRange, attempt + 1, generation);
            });
        });
    }

    private static boolean insideBorder(WorldBorder border, Location target) {
        // Paper checks block coordinates, so also check the precise landing point.
        Location center = border.getCenter();
        double halfSize = border.getSize() / 2;
        return border.isInside(target)
                && Math.abs(target.getX() - center.getX()) < halfSize
                && Math.abs(target.getZ() - center.getZ()) < halfSize;
    }

    private Location findSafeLocation(World world, int x, int z) {
        if (!world.hasCeiling()) {
            Location target = new Location(world, x + 0.5, world.getHighestBlockYAt(x, z) + 1, z + 0.5);
            return isSafeLocation(target) ? target : null;
        }

        // Count only air inside the logical height so neither feet nor head can be above the roof.
        int bottom = world.getMinHeight();
        int top = Math.min(world.getMaxHeight(), bottom + world.getLogicalHeight());
        int airAbove = 0;
        for (int y = top - 1; y >= bottom; y--) {
            Block ground = world.getBlockAt(x, y, z);
            Material type = ground.getType();
            if (type.isAir()) {
                airAbove++;
                continue;
            }
            if (airAbove >= 2 && type.isSolid() && type != Material.MAGMA_BLOCK
                    && ground.getBlockData().isFaceSturdy(BlockFace.UP, BlockSupport.FULL)) {
                return new Location(world, x + 0.5, y + 1, z + 0.5);
            }
            airAbove = 0;
        }
        return null;
    }

    /**
     * Checks if a location is safe for teleportation.
     *
     * @param location the location to check
     * @return true if safe, false otherwise
     */
    private boolean isSafeLocation(Location location) {
        Block feet = location.getBlock();
        Block head = feet.getRelative(0, 1, 0);
        Block ground = feet.getRelative(0, -1, 0);

        // Feet and head position must be air or passable
        if (feet.getType().isSolid() || head.getType().isSolid()) {
            return false;
        }

        // Ground must be solid
        if (!ground.getType().isSolid()) {
            return false;
        }

        // Cannot teleport onto lava or water
        if (ground.getType() == Material.LAVA || ground.getType() == Material.WATER) {
            return false;
        }

        return true;
    }

    @Override
    protected void handleHelp(CommandSender sender) {
        messages.send(sender, messages.key("essentials.help.wild"));
    }
}
