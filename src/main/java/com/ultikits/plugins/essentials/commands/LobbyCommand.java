package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.service.OwnTeleports;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.config.LobbyConfig;
import com.ultikits.ultitools.annotations.command.*;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Command to teleport player to the server lobby/hub.
 */
@CmdTarget(CmdTarget.CmdTargetType.PLAYER)
@CmdExecutor(alias = {"lobby", "hub"}, permission = "ultiessentials.lobby.teleport", description = "essentials.command.lobby.description")
public class LobbyCommand extends BaseEssentialsCommand {

    private final EssentialsConfig config;
    private final LobbyConfig lobbyConfig;

    public LobbyCommand(EssentialsConfig config, LobbyConfig lobbyConfig) {
        this.config = config;
        this.lobbyConfig = lobbyConfig;
    }

    @CmdMapping(format = "")
    public void teleportToLobby(@CmdSender Player player) {
        if (!config.isLobbyEnabled()) {
            messages.send(player, messages.key("essentials.error.feature_disabled"));
            return;
        }

        Location lobby = lobbyConfig.getLobbyLocation();
        if (lobby.getWorld() == null) {
            messages.send(player, messages.key("essentials.lobby.world_not_found"));
            return;
        }

        if (!OwnTeleports.teleport(player, lobby)) {
            messages.send(player, messages.key("essentials.teleport.failed"));
            return;
        }
        messages.send(player, messages.key("essentials.lobby.success"));
    }

    @Override
    protected void handleHelp(CommandSender sender) {
        messages.send(sender, messages.key("essentials.help.lobby"));
    }
}
