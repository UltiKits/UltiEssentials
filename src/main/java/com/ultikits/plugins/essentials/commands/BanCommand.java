package com.ultikits.plugins.essentials.commands;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.service.BanService;
import com.ultikits.plugins.essentials.utils.MessageText;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.annotations.command.*;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Text;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.UUID;

/**
 * Command for banning players.
 * <p>
 * Usage: /ban <player> [reason]
 *        /tempban <player> <duration> [reason]
 * IP-only bans are handled separately by {@link BanIpCommand}.
 *
 * @author wisdomme
 * @version 1.0.0
 */
@CmdTarget(CmdTarget.CmdTargetType.BOTH)
@CmdExecutor(
    alias = {"ban", "eban"},
    permission = "ultiessentials.ban",
    description = "essentials.command.ban.description"
)
public class BanCommand extends BaseEssentialsCommand {
    
    @Autowired
    private BanService banService;
    
    /** Read on every ban for {@code features.ban.broadcast-ban} (UltiKits/UltiEssentials#27). */
    @Autowired
    private EssentialsConfig config;
    
    public void ban(@CmdSender CommandSender sender, @CmdParam(value = "player", suggest = "suggestBanPlayers") String playerName) {
        banWithReason(sender, playerName, null);
    }
    
    @CmdMapping(format = "<player> <reason...>")
    public void banWithReason(
        @CmdSender CommandSender sender,
        @CmdParam(value = "player", suggest = "suggestBanPlayers") String playerName,
        @CmdParam("reason") String reason
    ) {
        reason = BanCommand.parseReason(reason);
        OfflinePlayer target = Bukkit.getOfflinePlayer(playerName);
        if (target.getUniqueId() == null && !target.hasPlayedBefore()) {
            messages.send(sender, messages.key("essentials.ban.player_not_found"), Arg.string("player", playerName));
            return;
        }
        
        UUID operatorUuid = sender instanceof Player ? ((Player) sender).getUniqueId() : null;
        String operatorName = sender instanceof Player ? sender.getName()
                : MessageText.fallback(messages, "essentials.ban.console");
        
        BanService.BanResult result = banService.banPlayer(
            target.getUniqueId(),
            target.getName() != null ? target.getName() : playerName,
            reason,
            operatorUuid,
            operatorName
        );
        
        switch (result) {
            case SUCCESS:
                boolean broadcast = config.isBanBroadcast();
                Text operatorText = sender instanceof Player ? Text.plain(operatorName) : Text.of(messages.key("essentials.ban.console"));
                Text reasonText = reason == null ? Text.of(messages.key("essentials.ban.no_reason")) : Text.plain(reason);
                announce(sender, broadcast, Text.of(messages.key("essentials.ban.broadcast"),
                        Arg.string("player", String.valueOf(target.getName())), Arg.text("operator", operatorText)));
                announce(sender, broadcast, Text.of(messages.key("essentials.ban.reason"), Arg.text("reason", reasonText)));
                break;
            case ALREADY_BANNED:
                messages.send(sender, messages.key("essentials.ban.already_banned"));
                break;
            case DISABLED:
                messages.send(sender, messages.key("essentials.ban.disabled"));
                break;
            default:
                // Handle unexpected result types
                break;
        }
    }
    
    static String parseReason(String reason) {
        if (reason == null || reason.isBlank()) {
            return null;
        }
        // Greedy arguments retain quotes. Decode only a single fully quoted reason.
        if (reason.startsWith("\"")) {
            StringReader reader = new StringReader(reason);
            try {
                String quoted = reader.readQuotedString();
                reader.skipWhitespace();
                if (!reader.canRead()) {
                    return quoted;
                }
            } catch (CommandSyntaxException ignored) {
                // An unmatched quote is part of the free-form text.
            }
        }
        return reason;
    }

    @Override
    protected void handleHelp(CommandSender sender) {
        messages.send(sender, messages.key("essentials.help.ban.usage"));
        messages.send(sender, messages.key("essentials.help.ban"));
    }
    
}
