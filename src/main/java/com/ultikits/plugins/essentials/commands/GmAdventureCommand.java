package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.ultitools.annotations.command.*;
import org.bukkit.GameMode;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Shortcut command to switch to adventure mode.
 */
@CmdTarget(CmdTarget.CmdTargetType.PLAYER)
@CmdExecutor(alias = {"gma"}, permission = "ultiessentials.gamemode.self", description = "essentials.command.gma.description")
public class GmAdventureCommand extends BaseEssentialsCommand {

    private final EssentialsConfig config;

    public GmAdventureCommand(EssentialsConfig config) {
        this.config = config;
    }

    @CmdMapping(format = "")
    public void adventure(@CmdSender Player player) {
        if (!config.isGamemodeEnabled()) {
            messages.send(player, messages.key("essentials.error.feature_disabled"));
            return;
        }
        player.setGameMode(GameMode.ADVENTURE);
        messages.send(player, messages.key("essentials.gamemode.changed_adventure"));
    }

    @Override
    protected void handleHelp(CommandSender sender) {
        messages.send(sender, messages.key("essentials.help.gma"));
    }
}
