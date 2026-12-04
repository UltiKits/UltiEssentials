package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.service.ScoreboardService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.annotations.command.*;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Command for toggling scoreboard display.
 * <p>
 * Usage: /scoreboard (toggle)
 *        /scoreboard on/off
 *
 * @author wisdomme
 * @version 1.0.0
 */
@CmdTarget(CmdTarget.CmdTargetType.PLAYER)
@CmdExecutor(
    alias = {"scoreboard"},
    permission = "ultiessentials.scoreboard",
    description = "essentials.command.scoreboard.description"
)
public class ScoreboardCommand extends BaseEssentialsCommand {
    
    @Autowired
    private ScoreboardService scoreboardService;
    
    @CmdMapping(format = "")
    public void toggle(@CmdSender Player player) {
        boolean enabled = scoreboardService.toggleScoreboard(player);
        
        if (enabled) {
            sendEnabledReply(player);
        } else {
            messages.send(player, messages.key("essentials.scoreboard.disabled"));
        }
    }
    
    @CmdMapping(format = "on")
    public void enable(@CmdSender Player player) {
        if (scoreboardService.isEnabled(player)) {
            // On, but another scoreboard keeps the slot: say so rather than "already enabled",
            // which would not explain why no sidebar is on screen (UltiKits/UltiEssentials#40).
            if (scoreboardService.isSlotTakenByAnother(player)) {
                messages.send(player, messages.key("essentials.scoreboard.enabled_occupied"));
            } else {
                messages.send(player, messages.key("essentials.scoreboard.already_enabled"));
            }
            return;
        }
        
        scoreboardService.acceptScoreboard(player);
        sendEnabledReply(player);
    }

    /**
     * Confirms that the scoreboard is on, or says that it is on but another scoreboard keeps the
     * sidebar slot for now (UltiKits/UltiEssentials#40).
     */
    private void sendEnabledReply(Player player) {
        if (scoreboardService.isSlotTakenByAnother(player)) {
            messages.send(player, messages.key("essentials.scoreboard.enabled_occupied"));
        } else {
            messages.send(player, messages.key("essentials.scoreboard.enabled"));
        }
    }
    
    @CmdMapping(format = "off")
    public void disable(@CmdSender Player player) {
        if (!scoreboardService.isEnabled(player)) {
            // Still recorded: right after joining, the sidebar is off only until the delayed
            // auto-enable runs, and this choice must outlast it (UltiKits/UltiEssentials#45).
            scoreboardService.declineScoreboard(player);
            messages.send(player, messages.key("essentials.scoreboard.already_disabled"));
            return;
        }
        
        scoreboardService.declineScoreboard(player);
        messages.send(player, messages.key("essentials.scoreboard.disabled"));
    }
    
    @Override
    protected void handleHelp(CommandSender sender) {
        messages.send(sender, messages.key("essentials.help.scoreboard.usage"));
        messages.send(sender, messages.key("essentials.help.scoreboard"));
    }
}
