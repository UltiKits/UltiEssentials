package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.ultitools.annotations.command.*;
import org.bukkit.GameMode;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Shortcut command to switch to survival mode.
 */
@CmdTarget(CmdTarget.CmdTargetType.PLAYER)
@CmdExecutor(alias = {"gms"}, permission = "ultiessentials.gamemode.self", description = "essentials.command.gms.description")
public class GmSurvivalCommand extends BaseEssentialsCommand {

    private final EssentialsConfig config;

    public GmSurvivalCommand(EssentialsConfig config) {
        this.config = config;
    }

    @CmdMapping(format = "")
    public void survival(@CmdSender Player player) {
        if (!config.isGamemodeEnabled()) {
            messages.send(player, messages.key("essentials.error.feature_disabled"));
            return;
        }
        player.setGameMode(GameMode.SURVIVAL);
        messages.send(player, messages.key("essentials.gamemode.changed_survival"));
    }

    @Override
    protected void handleHelp(CommandSender sender) {
        messages.send(sender, messages.key("essentials.help.gms"));
    }
}
