package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.annotations.command.*;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Command to view another player's inventory.
 */
@CmdTarget(CmdTarget.CmdTargetType.PLAYER)
@CmdExecutor(alias = {"invsee"}, permission = "ultiessentials.invsee", description = "essentials.command.invsee.description")
public class InvseeCommand extends BaseEssentialsCommand {

    private final EssentialsConfig config;

    public InvseeCommand(EssentialsConfig config) {
        this.config = config;
    }

    @CmdMapping(format = "<player>")
    public void invseeByName(@CmdSender Player sender, @CmdParam(value = "player", suggest = "suggestVisiblePlayers") String name) {
        invsee(sender, Bukkit.getPlayerExact(name));
    }

    public void invsee(Player sender, Player target) {
        if (!config.isInvseeEnabled()) {
            messages.send(sender, messages.key("essentials.error.feature_disabled"));
            return;
        }

        if (target == null) {
            messages.send(sender, messages.key("essentials.error.player_not_found_or_offline"));
            return;
        }

        if (target.equals(sender)) {
            messages.send(sender, messages.key("essentials.invsee.self"));
            return;
        }

        // UiService (checked in 7.8.0) cannot bind an existing inventory; both players must edit the same live inventory.
        sender.openInventory(target.getInventory());
        messages.send(sender, messages.key("essentials.invsee.viewing"), Arg.string("player", target.getName()));
    }

    @Override
    protected void handleHelp(CommandSender sender) {
        messages.send(sender, messages.key("essentials.help.invsee"));
    }
}
