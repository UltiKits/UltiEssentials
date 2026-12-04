package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.entity.WarpData;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Text;
import com.ultikits.plugins.essentials.service.WarpService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.annotations.command.*;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * Command for listing all warps.
 * <p>
 * Usage: /warps
 *
 * @author wisdomme
 * @version 1.0.0
 */
@CmdTarget(CmdTarget.CmdTargetType.PLAYER)
@CmdExecutor(
    alias = {"warps", "warplist", "listwarp"},
    permission = "ultiessentials.warp.list",
    description = "essentials.command.warps.description"
)
public class WarpsCommand extends BaseEssentialsCommand {
    
    @Autowired
    private WarpService warpService;
    
    @CmdMapping(format = "")
    public void listWarps(@CmdSender Player player) {
        List<WarpData> accessibleWarps = warpService.getAccessibleWarps(player);
        
        if (accessibleWarps.isEmpty()) {
            messages.send(player, messages.key("essentials.warps.empty"));
            return;
        }
        
        messages.send(player, messages.key("essentials.warps.header"));
        
        for (WarpData warp : accessibleWarps) {
            Text access = warp.getPermission() == null || warp.getPermission().isEmpty() ? Text.plain("")
                    : Text.of(messages.key("essentials.warps.entry_access"),
                            Arg.text("label", Text.of(messages.key("essentials.warps.permission_required"))));
            messages.send(player, messages.key("essentials.warps.entry"),
                    Arg.string("warp", warp.getName()), Arg.string("world", warp.getWorld()),
                    Arg.number("x", warp.getX()), Arg.number("y", warp.getY()), Arg.number("z", warp.getZ()),
                    Arg.text("access", access));
        }
        
        messages.send(player, messages.key("essentials.warps.total"), Arg.number("count", accessibleWarps.size()));
    }
    
    @Override
    protected void handleHelp(CommandSender sender) {
        messages.send(sender, messages.key("essentials.help.warps.usage"));
        messages.send(sender, messages.key("essentials.help.warps"));
    }
}
