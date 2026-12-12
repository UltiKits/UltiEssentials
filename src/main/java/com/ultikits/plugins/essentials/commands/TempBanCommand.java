package com.ultikits.plugins.essentials.commands;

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

import java.util.List;
import java.util.UUID;

/**
 * Command for temporarily banning players.
 * <p>
 * Usage: /tempban <player> <duration> [reason]
 * Duration examples: 1d, 2h, 30m, 1w, 1d12h30m
 *
 * @author wisdomme
 * @version 1.0.0
 */
@CmdTarget(CmdTarget.CmdTargetType.BOTH)
@CmdExecutor(
    alias = {"tempban", "tban"},
    permission = "ultiessentials.ban.temp",
    description = "essentials.command.tempban.description"
)
public class TempBanCommand extends BaseEssentialsCommand {
    
    @Autowired
    private BanService banService;
    
    /** Read on every ban for {@code features.ban.broadcast-ban} (UltiKits/UltiEssentials#27). */
    @Autowired
    private EssentialsConfig config;
    
    public void tempban(
        @CmdSender CommandSender sender,
        @CmdParam(value = "player", suggest = "suggestBanPlayers") String playerName,
        @CmdParam(value = "duration", suggest = "suggestDurations") String duration
    ) {
        tempbanWithReason(sender, playerName, duration, null);
    }
    
    @CmdMapping(format = "<player> <duration> <reason...>")
    public void tempbanWithReason(
        @CmdSender CommandSender sender,
        @CmdParam(value = "player", suggest = "suggestBanPlayers") String playerName,
        @CmdParam(value = "duration", suggest = "suggestDurations") String duration,
        @CmdParam("reason") String reason
    ) {
        reason = BanCommand.parseReason(reason);
        OfflinePlayer target = Bukkit.getOfflinePlayer(playerName);
        if (target.getUniqueId() == null && !target.hasPlayedBefore()) {
            messages.send(sender, messages.key("essentials.ban.player_not_found"), Arg.string("player", playerName));
            return;
        }
        
        long durationMillis = BanService.parseDuration(duration);
        if (durationMillis <= 0) {
            sendInvalidDuration(sender);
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
            operatorName,
            durationMillis,
            null
        );
        
        switch (result) {
            case SUCCESS:
                boolean broadcast = config.isBanBroadcast();
                Text operatorText = sender instanceof Player ? Text.plain(operatorName) : Text.of(messages.key("essentials.ban.console"));
                Text reasonText = reason == null ? Text.of(messages.key("essentials.ban.no_reason")) : Text.plain(reason);
                announce(sender, broadcast, recipient -> messages.render(messages.key("essentials.tempban.broadcast"),
                        recipient, Arg.string("player", String.valueOf(target.getName())), Arg.text("operator", operatorText),
                        Arg.component("duration", banService.formatDuration(durationMillis, recipient))));
                announce(sender, broadcast, Text.of(messages.key("essentials.ban.reason"), Arg.text("reason", reasonText)));
                break;
            case INVALID_DURATION:
                sendInvalidDuration(sender);
                break;
            case ALREADY_BANNED:
                messages.send(sender, messages.key("essentials.ban.already_banned"));
                break;
            case DISABLED:
                messages.send(sender, messages.key("essentials.ban.disabled"));
                break;
        }
    }
    
    private void sendInvalidDuration(CommandSender sender) {
        messages.send(sender, messages.key("essentials.tempban.invalid_duration"));
        messages.send(sender, messages.key("essentials.tempban.duration_example"));
    }

    @Override
    protected void handleHelp(CommandSender sender) {
        messages.send(sender, messages.key("essentials.help.tempban.usage"));
        messages.send(sender, messages.key("essentials.help.tempban"));
        messages.send(sender, messages.key("essentials.help.tempban.format"));
        messages.send(sender, messages.key("essentials.help.tempban.combined"));
    }
    
    private List<String> suggestDurations(CommandSender sender) {
        return java.util.Arrays.asList("1h", "6h", "12h", "1d", "3d", "7d", "30d", "1w");
    }
}
