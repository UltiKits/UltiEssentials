package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.service.OwnTeleports;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.config.SpawnConfig;
import com.ultikits.ultitools.annotations.command.*;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Command to teleport player to the server spawn point.
 */
@CmdTarget(CmdTarget.CmdTargetType.PLAYER)
@CmdExecutor(alias = {"spawn"}, permission = "ultiessentials.spawn.teleport", description = "essentials.command.spawn.description")
public class SpawnCommand extends BaseEssentialsCommand {

    private final EssentialsConfig config;
    private final SpawnConfig spawnConfig;

    public SpawnCommand(EssentialsConfig config, SpawnConfig spawnConfig) {
        this.config = config;
        this.spawnConfig = spawnConfig;
    }

    @CmdMapping(format = "")
    public void teleportToSpawn(@CmdSender Player player) {
        if (!config.isSpawnEnabled()) {
            messages.send(player, messages.key("essentials.error.feature_disabled"));
            return;
        }

        Location spawn = spawnConfig.getSpawnLocation();
        if (spawn.getWorld() == null) {
            messages.send(player, messages.key("essentials.spawn.world_not_found"));
            return;
        }

        if (!OwnTeleports.teleport(player, spawn)) {
            messages.send(player, messages.key("essentials.teleport.failed"));
            return;
        }
        messages.send(player, messages.key("essentials.spawn.success"));
    }

    @Override
    protected void handleHelp(CommandSender sender) {
        messages.send(sender, messages.key("essentials.help.spawn"));
    }
}
