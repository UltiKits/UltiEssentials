package com.ultikits.plugins.essentials.commands;

import org.bukkit.Bukkit;
import org.bukkit.attribute.Attribute;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.ultitools.annotations.command.*;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Command to restore player health.
 */
@CmdTarget(CmdTarget.CmdTargetType.PLAYER)
@CmdExecutor(alias = {"heal"}, permission = "ultiessentials.heal.self", description = "essentials.command.heal.description")
public class HealCommand extends BaseEssentialsCommand {

    private final EssentialsConfig config;

    public HealCommand(EssentialsConfig config) {
        this.config = config;
    }

    @CmdMapping(format = "")
    public void healSelf(@CmdSender Player player) {
        if (!config.isHealEnabled()) {
            messages.send(player, messages.key("essentials.error.feature_disabled"));
            return;
        }

        double maxHealth = player.getAttribute(Attribute.MAX_HEALTH).getValue();
        player.setHealth(maxHealth);
        messages.send(player, messages.key("essentials.heal.self"));
    }

    @CmdMapping(format = "<player>", permission = "ultiessentials.heal.other")
    public void healOtherByName(
            @CmdSender Player sender,
            @CmdParam(value = "player", suggest = "suggestVisiblePlayers") String name) {
        healOther(sender, Bukkit.getPlayerExact(name));
    }

    public void healOther(
            Player sender,
            Player target) {

        if (!config.isHealEnabled()) {
            messages.send(sender, messages.key("essentials.error.feature_disabled"));
            return;
        }

        if (target == null) {
            messages.send(sender, messages.key("essentials.error.player_not_found_or_offline"));
            return;
        }

        double maxHealth = target.getAttribute(Attribute.MAX_HEALTH).getValue();
        target.setHealth(maxHealth);
        messages.send(sender, messages.key("essentials.heal.other"), Arg.string("player", target.getName()));
        messages.send(target, messages.key("essentials.heal.target"));
    }

    @Override
    protected void handleHelp(CommandSender sender) {
        messages.send(sender, messages.key("essentials.help.heal"));
    }
}
