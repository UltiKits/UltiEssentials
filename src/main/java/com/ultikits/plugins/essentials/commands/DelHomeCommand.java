package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.service.HomeService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.annotations.command.*;
import com.ultikits.ultitools.text.Arg;
import org.bukkit.entity.Player;
import org.bukkit.command.CommandSender;
import java.util.List;

/**
 * Command to delete a home.
 * <p>
 * 删除家的命令。
 */
@CmdTarget(CmdTarget.CmdTargetType.PLAYER)
@CmdExecutor(alias = {"delhome", "deletehome", "rmhome"}, permission = "ultiessentials.delhome", description = "essentials.command.delhome.description")
public class DelHomeCommand extends BaseEssentialsCommand {
    
    @Autowired
    private HomeService homeService;
    
    @Autowired
    private EssentialsConfig config;

    private List<String> suggestHomes(CommandSender sender) {
        return sender instanceof Player player ? homeService.homeNames(player.getUniqueId()) : List.of();
    }
    
    /**
     * Delete a home by name.
     */
    @CmdMapping(format = "<name>")
    public void deleteHome(@CmdSender Player player, @CmdParam(value = "name", suggest = "suggestHomes") String name) {
        if (!config.isHomeEnabled()) {
            messages.send(player, messages.key("essentials.error.feature_disabled"));
            return;
        }
        
        switch (homeService.deleteHome(player.getUniqueId(), name)) {
            case REMOVED:
                messages.send(player, messages.key("essentials.home.deleted"), Arg.string("home", name.toLowerCase()));
                break;
            case NOT_FOUND:
                messages.send(player, messages.key("essentials.home.not_found"));
                break;
            case FAILED:
                // Distinct from NOT_FOUND on purpose: the home is still there, so telling the
                // player it does not exist would send them away while /homes still lists it.
                messages.send(player, messages.key("essentials.home.delete_failed"));
                break;
        }
    }
}
