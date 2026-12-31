package com.ultikits.plugins.essentials.commands;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.ultikits.plugins.essentials.entity.WarpData;
import com.ultikits.plugins.essentials.enums.TeleportResult;
import com.ultikits.plugins.essentials.service.WarpService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.text.Messages;
import com.ultikits.ultitools.annotations.command.*;
import com.ultikits.ultitools.text.Arg;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * Command for teleporting to warps.
 * <p>
 * Usage: /warp <name>
 *
 * @author wisdomme
 * @version 1.0.0
 */
@CmdTarget(CmdTarget.CmdTargetType.PLAYER)
@CmdExecutor(
    manualRegister = true,
    alias = {"warp"},
    permission = "ultiessentials.warp.use",
    description = "essentials.command.warp.description"
)
public class WarpCommand extends BaseEssentialsCommand {
    
    @Autowired
    private WarpService warpService;
    
    @CmdMapping(format = "<name>")
    public void warp(@CmdSender Player player, @CmdParam("name") String name) {
        TeleportResult result = warpService.teleportToWarp(player, name);
        
        report(messages, player, name, result);
    }

    static void report(Messages messages, Player player, String name, TeleportResult result) {
        switch (result) {
            case CANCELLED:
                messages.send(player, messages.key("essentials.teleport.failed"));
                break;
            case SUCCESS:
                messages.send(player, messages.key("essentials.warp.teleported"), Arg.string("warp", name));
                break;
            case WARMUP_STARTED:
                messages.send(player, messages.key("essentials.warp.warmup"));
                break;
            case NOT_FOUND:
                messages.send(player, messages.key("essentials.warp.not_found"), Arg.string("warp", name));
                break;
            case WORLD_NOT_FOUND:
                messages.send(player, messages.key("essentials.warp.world_not_found"));
                break;
            case NO_PERMISSION:
                messages.send(player, messages.key("essentials.warp.no_permission"));
                break;
            case ALREADY_TELEPORTING:
                messages.send(player, messages.key("essentials.warp.in_progress"));
                break;
            case DISABLED:
                messages.send(player, messages.key("essentials.warp.disabled"));
                break;
            default:
                // Handle any unexpected result types
                break;
        }
    }
    
    @Override
    protected void handleHelp(CommandSender sender) {
        messages.send(sender, messages.key("essentials.help.warp.usage"));
        messages.send(sender, messages.key("essentials.help.warp"));
    }
    
    @Override
    protected List<String> suggest(CommandSender sender, String label, String[] args) {
        if (sender instanceof Player player && args.length == 1) {
            return warpSuggestions(warpService.getAccessibleWarps(player), args[0]);
        }
        return super.suggest(sender, label, args);
    }

    static List<String> warpSuggestions(List<WarpData> warps, String prefix) {
        return warps.stream()
                .map(WarpData::getName)
                .map(name -> name.startsWith("\"") || name.chars().anyMatch(Character::isWhitespace)
                        ? StringArgumentType.escapeIfRequired(name) : name)
                .filter(name -> name.regionMatches(true, 0, prefix, 0, prefix.length())
                        || (name.startsWith("\"") && name.regionMatches(true, 1, prefix, 0, prefix.length())))
                .toList();
    }
}
