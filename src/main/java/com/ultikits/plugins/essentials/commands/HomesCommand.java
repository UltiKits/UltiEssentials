package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.entity.HomeData;
import com.ultikits.plugins.essentials.service.HomeService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.annotations.command.*;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * Command to list all homes.
 * <p>
 * 列出所有家的命令。
 */
@CmdTarget(CmdTarget.CmdTargetType.PLAYER)
@CmdExecutor(alias = {"homes", "homelist"}, permission = "ultiessentials.homes", description = "essentials.command.homes.description")
public class HomesCommand extends BaseEssentialsCommand {
    
    @Autowired private DestinationPages pages;

    @Autowired
    private HomeService homeService;
    
    @Autowired
    private EssentialsConfig config;
    
    /**
     * List all homes.
     */
    @CmdMapping(format = "")
    public void listHomes(@CmdSender Player player) {
        if (!config.isHomeEnabled()) {
            messages.send(player, messages.key("essentials.error.feature_disabled"));
            return;
        }
        
        pages.homes(player, rows -> chat(player, rows));
    }

    private void chat(Player player, List<HomeData> homes) {
        int maxHomes = homeService.getMaxHomes(player);
        
        messages.send(player, messages.key("essentials.homes.layout"),
                Arg.text("title", Text.of(messages.key("essentials.homes.header"))),
                Arg.number("count", homes.size()), homeLimit("max", maxHomes));
        
        if (homes.isEmpty()) {
            player.sendMessage(Component.text().color(NamedTextColor.GRAY)
                    .append(messages.render(messages.key("essentials.home.none"), player)).build());
            player.sendMessage(Component.text().color(NamedTextColor.GRAY)
                    .append(messages.render(messages.key("essentials.homes.hint_sethome"), player)).build());
        } else {
            for (HomeData home : homes) {
                messages.send(player, messages.key("essentials.homes.entry"),
                        Arg.string("home", home.getName()), Arg.string("world", home.getWorld()),
                        Arg.number("x", (int) home.getX()), Arg.number("y", (int) home.getY()),
                        Arg.number("z", (int) home.getZ()));
            }
        }
        
        player.sendMessage(Component.text("=".repeat(40), NamedTextColor.GOLD));
    }
}
