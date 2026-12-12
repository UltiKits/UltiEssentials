package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.annotations.command.*;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Command to restore player hunger.
 */
@CmdTarget(CmdTarget.CmdTargetType.PLAYER)
@CmdExecutor(alias = {"feed"}, permission = "ultiessentials.heal.self", description = "essentials.command.feed.description")
public class FeedCommand extends BaseEssentialsCommand {

    private final EssentialsConfig config;

    public FeedCommand(EssentialsConfig config) {
        this.config = config;
    }

    @CmdMapping(format = "")
    public void feedSelf(@CmdSender Player player) {
        if (!config.isHealEnabled()) {
            messages.send(player, messages.key("essentials.error.feature_disabled"));
            return;
        }

        player.setFoodLevel(20);
        player.setSaturation(20.0f);
        messages.send(player, messages.key("essentials.feed.self"));
    }

    @CmdMapping(format = "<player>", permission = "ultiessentials.heal.other")
    public void feedOtherByName(
            @CmdSender Player sender,
            @CmdParam(value = "player", suggest = "suggestVisiblePlayers") String name) {
        feedOther(sender, Bukkit.getPlayerExact(name));
    }

    public void feedOther(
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

        target.setFoodLevel(20);
        target.setSaturation(20.0f);
        messages.send(sender, messages.key("essentials.feed.other"), Arg.string("player", target.getName()));
        messages.send(target, messages.key("essentials.feed.target"));
    }

    @Override
    protected void handleHelp(CommandSender sender) {
        messages.send(sender, messages.key("essentials.help.feed"));
    }
}
