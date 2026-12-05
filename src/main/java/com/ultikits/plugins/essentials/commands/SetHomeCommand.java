package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.service.HomeService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.annotations.command.*;
import com.ultikits.ultitools.text.Arg;
import org.bukkit.entity.Player;

/**
 * Command to set a home location.
 * <p>
 * 设置家位置的命令。
 */
@CmdTarget(CmdTarget.CmdTargetType.PLAYER)
@CmdExecutor(alias = {"sethome", "sh"}, permission = "ultiessentials.sethome", description = "essentials.command.sethome.description")
public class SetHomeCommand extends BaseEssentialsCommand {
    
    @Autowired
    private HomeService homeService;
    
    @Autowired
    private EssentialsConfig config;
    
    /**
     * Set default home (named "home").
     */
    @CmdMapping(format = "")
    public void setDefaultHome(@CmdSender Player player) {
        setHome(player, "home");
    }
    
    /**
     * Set a named home.
     */
    @CmdMapping(format = "<name>")
    public void setHome(@CmdSender Player player, @CmdParam("name") String name) {
        if (!config.isHomeEnabled()) {
            messages.send(player, messages.key("essentials.error.feature_disabled"));
            return;
        }
        
        HomeService.SetHomeResult result = homeService.setHome(player, name);
        
        switch (result) {
            case CREATED:
                messages.send(player, messages.key("essentials.home.set"), Arg.string("home", name.toLowerCase()));
                int current = homeService.getHomeCount(player.getUniqueId());
                int max = homeService.getMaxHomes(player);
                messages.send(player, messages.key("essentials.home.count"), Arg.number("current", current), Arg.number("maximum", max));
                break;
            case UPDATED:
                messages.send(player, messages.key("essentials.home.updated"), Arg.string("home", name.toLowerCase()));
                break;
            case FAILED:
                // The home exists and the move did not reach storage, so /home would still teleport
                // to the old location. Reporting it as updated is #34's symptom.
                messages.send(player, messages.key("essentials.home.update_failed"), Arg.string("home", name.toLowerCase()));
                break;
            case LIMIT_REACHED:
                messages.send(player, messages.key("essentials.home.limit_reached"));
                messages.send(player, messages.key("essentials.home.hint_delhome"));
                break;
            case INVALID_NAME:
                messages.send(player, messages.key("essentials.home.invalid_name"));
                break;
            case DISABLED:
                messages.send(player, messages.key("essentials.error.feature_disabled"));
                break;
        }
    }
}
