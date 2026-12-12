package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.plugins.essentials.service.TpaService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.annotations.command.*;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * Command to accept a TPA request.
 * <p>
 * 接受 TPA 请求的命令。
 */
@CmdTarget(CmdTarget.CmdTargetType.PLAYER)
@CmdExecutor(alias = {"tpaccept", "tpyes", "tpok"}, permission = "ultiessentials.tpaccept", description = "essentials.command.tpaccept.description")
public class TpAcceptCommand extends BaseEssentialsCommand {
    
    @Autowired
    private TpaService tpaService;
    
    @Autowired
    private EssentialsConfig config;
    
    /**
     * Accept a pending TPA request.
     */
    @CmdMapping(format = "")
    public void acceptTpa(@CmdSender Player player) {
        if (!config.isTpaEnabled()) {
            messages.send(player, messages.key("essentials.error.feature_disabled"));
            return;
        }
        
        TpaService.TpaRequest request = tpaService.getRequest(player.getUniqueId());
        if (request == null) {
            messages.send(player, messages.key("essentials.tpa.no_pending"));
            return;
        }
        
        TpaService.TpaResult result = tpaService.acceptRequest(player);
        
        switch (result) {
            case ACCEPTED:
                messages.send(player, messages.key("essentials.tpa.accepted"));
                // Notify sender
                Player sender = Bukkit.getPlayer(request.getSenderUuid());
                if (sender != null && sender.isOnline()) {
                    messages.send(sender, messages.key("essentials.tpa.accepted_by"), Arg.string("player", player.getName()));
                }
                break;
            case TELEPORT_FAILED:
                messages.send(player, messages.key("essentials.teleport.failed"));
                break;
            case SENDER_OFFLINE:
                messages.send(player, messages.key("essentials.tpa.sender_offline"));
                break;
            case CROSS_WORLD_DISABLED:
                messages.send(player, messages.key("essentials.tpa.cross_world"));
                break;
            case NO_REQUEST:
                messages.send(player, messages.key("essentials.tpa.no_pending"));
                break;
            default:
                break;
        }
    }
}
