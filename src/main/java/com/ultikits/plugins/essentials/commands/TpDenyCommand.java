package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.service.TpaService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.annotations.command.*;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * Command to deny a TPA request.
 * <p>
 * 拒绝 TPA 请求的命令。
 */
@CmdTarget(CmdTarget.CmdTargetType.PLAYER)
@CmdExecutor(alias = {"tpdeny", "tpno", "tpcancel"}, permission = "ultiessentials.tpdeny", description = "essentials.command.tpdeny.description")
public class TpDenyCommand extends BaseEssentialsCommand {
    
    @Autowired
    private TpaService tpaService;
    
    @Autowired
    private EssentialsConfig config;
    
    /**
     * Deny a pending TPA request.
     */
    @CmdMapping(format = "")
    public void denyTpa(@CmdSender Player player) {
        if (!config.isTpaEnabled()) {
            messages.send(player, messages.key("essentials.error.feature_disabled"));
            return;
        }
        
        TpaService.TpaRequest request = tpaService.getRequest(player.getUniqueId());
        if (request == null) {
            messages.send(player, messages.key("essentials.tpa.no_pending"));
            return;
        }
        
        TpaService.TpaResult result = tpaService.denyRequest(player);
        
        if (result == TpaService.TpaResult.DENIED) {
            messages.send(player, messages.key("essentials.tpa.denied"));
        }
    }
}
