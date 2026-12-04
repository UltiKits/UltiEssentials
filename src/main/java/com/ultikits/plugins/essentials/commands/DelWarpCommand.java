package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.service.WarpService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.annotations.command.*;
import com.ultikits.ultitools.text.Arg;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Command for deleting warps.
 * <p>
 * Usage: /delwarp <name>
 *
 * @author wisdomme
 * @version 1.0.0
 */
@CmdTarget(CmdTarget.CmdTargetType.PLAYER)
@CmdExecutor(
    alias = {"delwarp", "deletewarp", "rmwarp", "removewarp"},
    permission = "ultiessentials.warp.delete",
    description = "essentials.command.delwarp.description"
)
public class DelWarpCommand extends BaseEssentialsCommand {
    
    @Autowired
    private WarpService warpService;
    
    @CmdMapping(format = "<name>")
    public void delWarp(@CmdSender Player player, @CmdParam("name") String name) {
        switch (warpService.deleteWarp(name)) {
            case REMOVED:
                messages.send(player, messages.key("essentials.warp.deleted"), Arg.string("warp", name));
                break;
            case NOT_FOUND:
                messages.send(player, messages.key("essentials.warp.not_found"), Arg.string("warp", name));
                break;
            case FAILED:
                // Distinct from NOT_FOUND: the warp is still there and still usable by everyone.
                messages.send(player, messages.key("essentials.warp.delete_failed"), Arg.string("warp", name));
                break;
        }
    }
    
    @Override
    protected void handleHelp(CommandSender sender) {
        messages.send(sender, messages.key("essentials.help.delwarp.usage"));
        messages.send(sender, messages.key("essentials.help.delwarp"));
    }
    
    @Override
    protected List<String> suggest(CommandSender sender, String label, String[] args) {
        if (sender instanceof Player && args.length == 1) {
            return warpService.getAllWarps().stream()
                .map(w -> w.getName())
                .filter(n -> n.toLowerCase().startsWith(args[0].toLowerCase()))
                .collect(Collectors.toList());
        }
        return super.suggest(sender, label, args);
    }
}
