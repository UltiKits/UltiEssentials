package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.annotations.command.*;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Command to view another player's ender chest.
 */
@CmdTarget(CmdTarget.CmdTargetType.PLAYER)
@CmdExecutor(alias = {"endersee", "echest"}, permission = "ultiessentials.endersee", description = "essentials.command.endersee.description")
public class EnderseeCommand extends BaseEssentialsCommand {

    private final EssentialsConfig config;

    public EnderseeCommand(EssentialsConfig config) {
        this.config = config;
    }

    @CmdMapping(format = "<player>")
    public void enderseeByName(@CmdSender Player sender, @CmdParam(value = "player", suggest = "suggestVisiblePlayers") String name) {
        endersee(sender, Bukkit.getPlayerExact(name));
    }

    public void endersee(Player sender, Player target) {
        if (!config.isInvseeEnabled()) {
            messages.send(sender, messages.key("essentials.error.feature_disabled"));
            return;
        }

        if (target == null) {
            messages.send(sender, messages.key("essentials.error.player_not_found_or_offline"));
            return;
        }

        // UiService (checked in 7.8.0) cannot bind an existing inventory; both players must edit the same live ender chest.
        sender.openInventory(target.getEnderChest());
        messages.send(sender, messages.key("essentials.endersee.viewing"), Arg.string("player", target.getName()));
    }

    @Override
    protected void handleHelp(CommandSender sender) {
        messages.send(sender, messages.key("essentials.help.endersee"));
    }
}
