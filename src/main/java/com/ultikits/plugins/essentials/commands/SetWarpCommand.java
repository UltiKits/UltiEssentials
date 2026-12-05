package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.service.WarpService;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.annotations.command.*;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Command for creating warps.
 * <p>
 * Usage: /setwarp <name> [permission]
 *
 * @author wisdomme
 * @version 1.0.0
 */
@CmdTarget(CmdTarget.CmdTargetType.PLAYER)
@CmdExecutor(
    alias = {"setwarp", "swarp", "addwarp"},
    permission = "ultiessentials.warp.set",
    description = "essentials.command.setwarp.description"
)
public class SetWarpCommand extends BaseEssentialsCommand {
    
    @Autowired
    private WarpService warpService;
    
    @CmdMapping(format = "<name>")
    public void setWarp(@CmdSender Player player, @CmdParam("name") String name) {
        setWarpWithPermission(player, name, null);
    }
    
    @CmdMapping(format = "<name> <permission>")
    public void setWarpWithPermission(
        @CmdSender Player player,
        @CmdParam("name") String name,
        @CmdParam("permission") String permission
    ) {
        WarpService.WarpResult result = warpService.createWarp(
            name,
            player.getLocation(),
            player.getUniqueId(),
            permission
        );
        
        switch (result) {
            case CREATED:
                if (permission != null && !permission.isEmpty()) {
                    messages.send(player, messages.key("essentials.warp.created_with_permission"), Arg.string("warp", String.valueOf(name)), Arg.string("permission", String.valueOf(permission)));
                } else {
                    messages.send(player, messages.key("essentials.warp.created"), Arg.string("warp", name));
                }
                break;
            case ALREADY_EXISTS:
                messages.send(player, messages.key("essentials.warp.exists"), Arg.string("warp", name));
                break;
            case INVALID_NAME:
                messages.send(player, messages.key("essentials.warp.invalid_name"));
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
        messages.send(sender, messages.key("essentials.help.setwarp.usage"));
        messages.send(sender, messages.key("essentials.help.setwarp"));
        messages.send(sender, messages.key("essentials.help.setwarp.permission"));
    }
}
