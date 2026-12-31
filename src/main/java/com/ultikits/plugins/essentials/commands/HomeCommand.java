package com.ultikits.plugins.essentials.commands;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.entity.HomeData;
import com.ultikits.plugins.essentials.enums.TeleportResult;
import com.ultikits.plugins.essentials.service.HomeService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.text.Messages;
import com.ultikits.ultitools.annotations.command.*;
import org.bukkit.entity.Player;
import org.bukkit.command.CommandSender;

import java.util.List;

/**
 * Command to teleport to a home.
 * <p>
 * 传送到家的命令。
 */
@CmdTarget(CmdTarget.CmdTargetType.PLAYER)
@CmdExecutor(alias = {"home", "h"}, permission = "ultiessentials.home", description = "essentials.command.home.description")
public class HomeCommand extends BaseEssentialsCommand {
    
    @Autowired
    private HomeService homeService;
    
    @Autowired
    private EssentialsConfig config;

    private List<String> suggestHomes(CommandSender sender) {
        return homeSuggestions(homeService, sender);
    }

    static List<String> homeSuggestions(HomeService homes, CommandSender sender) {
        if (!(sender instanceof Player player)) {
            return List.of();
        }
        return homes.homeNames(player.getUniqueId()).stream()
                .map(name -> name.startsWith("\"") || name.chars().anyMatch(Character::isWhitespace)
                        ? StringArgumentType.escapeIfRequired(name) : name)
                .toList();
    }
    
    /**
     * Teleport to default home (named "home") or first home.
     */
    @CmdMapping(format = "")
    public void teleportToDefaultHome(@CmdSender Player player) {
        if (!config.isHomeEnabled()) {
            messages.send(player, messages.key("essentials.error.feature_disabled"));
            return;
        }
        
        // Try default home first
        TeleportResult result = homeService.teleportToHome(player, "home");
        
        if (result == TeleportResult.NOT_FOUND) {
            // Try first home
            List<HomeData> homes = homeService.getHomes(player.getUniqueId());
            if (homes.isEmpty()) {
                messages.send(player, messages.key("essentials.home.none"));
                return;
            }
            result = homeService.teleportToHome(player, homes.get(0).getName());
        }
        
        report(messages, player, result);
    }
    
    /**
     * Teleport to a specific home.
     */
    @CmdMapping(format = "<name>")
    public void teleportToHome(@CmdSender Player player, @CmdParam(value = "name", suggest = "suggestHomes") String name) {
        if (!config.isHomeEnabled()) {
            messages.send(player, messages.key("essentials.error.feature_disabled"));
            return;
        }
        
        TeleportResult result = homeService.teleportToHome(player, name);
        report(messages, player, result);
    }
    
    static void report(Messages messages, Player player, TeleportResult result) {
        switch (result) {
            case CANCELLED:
                messages.send(player, messages.key("essentials.teleport.failed"));
                break;
            case SUCCESS:
                messages.send(player, messages.key("essentials.teleport.success"));
                break;
            case WARMUP_STARTED:
                messages.send(player, messages.key("essentials.teleport.warmup_do_not_move"));
                break;
            case NOT_FOUND:
                messages.send(player, messages.key("essentials.home.not_found"));
                break;
            case WORLD_NOT_FOUND:
                messages.send(player, messages.key("essentials.teleport.world_not_found"));
                break;
            case ALREADY_TELEPORTING:
                messages.send(player, messages.key("essentials.teleport.in_progress"));
                break;
            case DISABLED:
                messages.send(player, messages.key("essentials.error.feature_disabled"));
                break;
        }
    }
}
