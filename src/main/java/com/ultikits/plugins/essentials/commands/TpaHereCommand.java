package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.plugins.essentials.service.TpaService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.annotations.command.*;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * Command to send a TPA-here request (request another player to teleport to you).
 * <p>
 * 发送 TPA-here 请求的命令（请求另一个玩家传送到你身边）。
 */
@CmdTarget(CmdTarget.CmdTargetType.PLAYER)
@CmdExecutor(alias = {"tpahere", "tphere"}, permission = "ultiessentials.tpahere", description = "essentials.command.tpahere.description")
public class TpaHereCommand extends BaseEssentialsCommand {
    
    @Autowired
    private TpaService tpaService;
    
    @Autowired
    private EssentialsConfig config;
    
    /**
     * Send TPA-here request to a player.
     */
    @CmdMapping(format = "<player>")
    public void sendTpaHere(@CmdSender Player sender, @CmdParam(value = "player", suggest = "suggestVisiblePlayers") String playerName) {
        if (!config.isTpaEnabled()) {
            messages.send(sender, messages.key("essentials.error.feature_disabled"));
            return;
        }
        
        Player target = Bukkit.getPlayerExact(playerName);
        // A vanished target counts as offline for a sender who may not see vanished players, so the
        // reply does not reveal that they are online (UltiKits/UltiEssentials#56).
        if (target == null || !target.isOnline() || !HideCommand.canSee(sender, target)) {
            messages.send(sender, messages.key("essentials.tpa.player_offline"));
            return;
        }
        
        TpaService.TpaResult result = tpaService.sendTpaHereRequest(sender, target);
        handleResult(sender, target, result);
    }
    
    private void handleResult(Player sender, Player target, TpaService.TpaResult result) {
        switch (result) {
            case SENT:
                messages.send(sender, messages.key("essentials.tpa.sent"), Arg.string("player", target.getName()));
                messages.send(sender, messages.key("essentials.tpa.waiting"));
                messages.send(target, messages.key("essentials.tpa.request_here"), Arg.string("player", sender.getName()));
                messages.send(target, messages.key("essentials.tpa.hint"));
                break;
            case SELF_REQUEST:
                messages.send(sender, messages.key("essentials.tpa.self"));
                break;
            case TARGET_BUSY:
                messages.send(sender, messages.key("essentials.tpa.target_has_pending"));
                break;
            case ON_COOLDOWN:
                int remaining = tpaService.getRemainingCooldown(sender.getUniqueId());
                messages.send(sender, messages.key("essentials.tpa.cooldown"), Arg.number("seconds", remaining));
                break;
            case CROSS_WORLD_DISABLED:
                messages.send(sender, messages.key("essentials.tpa.cross_world"));
                break;
            case DISABLED:
                messages.send(sender, messages.key("essentials.error.feature_disabled"));
                break;
            default:
                break;
        }
    }
}
