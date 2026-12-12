package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Text;
import com.ultikits.plugins.essentials.entity.BanData;
import com.ultikits.plugins.essentials.service.BanService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.annotations.command.*;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Command for unbanning players.
 * <p>
 * Usage: /unban <player>
 *
 * @author wisdomme
 * @version 1.0.0
 */
@CmdTarget(CmdTarget.CmdTargetType.BOTH)
@CmdExecutor(
    alias = {"unban"},
    permission = "ultiessentials.unban",
    description = "essentials.command.unban.description"
)
public class UnbanCommand extends BaseEssentialsCommand {
    
    @Autowired
    private BanService banService;
    
    /** Read on every unban for {@code features.ban.broadcast-unban} (UltiKits/UltiEssentials#27). */
    @Autowired
    private EssentialsConfig config;
    
    @CmdMapping(format = "<player>")
    public void unban(@CmdSender CommandSender sender, @CmdParam(value = "player", suggest = "suggestBannedPlayers") String playerName) {
        BanService.UnbanResult outcome = banService.unbanPlayerByName(playerName);

        if (outcome == BanService.UnbanResult.AMBIGUOUS) {
            messages.send(sender, messages.key("essentials.unban.ambiguous"), Arg.string("player", playerName));
            return;
        }
        if (outcome == BanService.UnbanResult.FAILED) {
            // Never the "not banned" branch below: the ban record is still active, so the player is
            // still rejected at login and /banlist still lists them. Reporting "not banned" would
            // stop the operator looking just as effectively as the old false success did.
            messages.send(sender, messages.key("essentials.unban.failed"), Arg.string("player", playerName));
            return;
        }

        boolean success = outcome == BanService.UnbanResult.REMOVED;

        if (success && banService.isBannedInServerBanList(playerName)) {
            // The plugin's own ban record was removed, but the same name is also banned in
            // the server's own ban list (e.g. an additional vanilla /ban) -- reporting this
            // as a full unban, and broadcasting it, would tell everyone the player can
            // rejoin when the server will still reject them. See
            // BanService#isBannedInServerBanList.
            messages.send(sender, messages.key("essentials.unban.plugin_only"), Arg.string("player", String.valueOf(playerName)));
        } else if (success) {
            messages.send(sender, messages.key("essentials.unban.success"), Arg.string("player", String.valueOf(playerName)));
            // features.ban.broadcast-unban (UltiKits/UltiEssentials#27). The issuer has just been
            // told above, so with the switch off nothing is lost but the server-wide line.
            if (config.isUnbanBroadcast()) {
                announce(sender, true, Text.of(messages.key("essentials.unban.broadcast"), Arg.string("player", playerName)));
            }
        } else if (banService.isBannedInServerBanList(playerName)) {
            // banPlayer() never writes to the server's own ban list, so a name absent from this
            // plugin's own records may still be banned there (e.g. a vanilla /ban). Reporting
            // that the same way as "not banned anywhere" would be a false "not banned" for a
            // player who is demonstrably banned -- see BanService#isBannedInServerBanList.
            messages.send(sender, messages.key("essentials.unban.server_list_only"), Arg.string("player", playerName));
        } else {
            messages.send(sender, messages.key("essentials.unban.not_banned"), Arg.string("player", playerName));
        }
    }
    
    @Override
    protected void handleHelp(CommandSender sender) {
        messages.send(sender, messages.key("essentials.help.unban.usage"));
        messages.send(sender, messages.key("essentials.help.unban"));
    }
    
    private List<String> suggestBannedPlayers(CommandSender sender) {
        return banService.getActiveBans().stream()
            .filter(ban -> ban.getPlayerUuid() != null)
            .map(BanData::getPlayerName)
            .distinct()
            .collect(Collectors.toList());
    }
}
