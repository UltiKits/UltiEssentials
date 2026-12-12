package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.plugins.essentials.service.BanService;
import com.ultikits.plugins.essentials.utils.MessageText;
import com.ultikits.ultitools.text.Text;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.annotations.command.*;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.UUID;

/** Permanently bans a numeric IP in this module's store, not in the vanilla ban list. */
@CmdTarget(CmdTarget.CmdTargetType.BOTH)
@CmdExecutor(alias = {"banip"}, permission = "ultiessentials.banip",
        description = "essentials.command.banip.description")
public class BanIpCommand extends BaseEssentialsCommand {
    @Autowired
    private BanService banService;
    @Autowired
    private EssentialsConfig config;

    public void ban(@CmdSender CommandSender sender, @CmdParam("ip") String ip) {
        banWithReason(sender, ip, null);
    }

    @CmdMapping(format = "<ip> <reason...>")
    public void banWithReason(@CmdSender CommandSender sender, @CmdParam("ip") String address,
                              @CmdParam("reason") String reason) {
        reason = BanCommand.parseReason(reason);
        String ip = BanService.normalizeIpAddress(address);
        if (ip == null) {
            messages.send(sender, messages.key("essentials.ipban.invalid"));
            return;
        }
        UUID issuer = sender instanceof Player ? ((Player) sender).getUniqueId() : null;
        String name = sender instanceof Player ? sender.getName() : MessageText.fallback(messages, "essentials.ban.console");
        BanService.IpBanResult result = banService.banIp(ip, reason, issuer, name);
        switch (result) {
            case SUCCESS:
                messages.send(sender, messages.key("essentials.ipban.success"), Arg.string("address", String.valueOf(ip)));
                if (config.isBanBroadcast()) {
                    Text operatorText = sender instanceof Player ? Text.plain(name) : Text.of(messages.key("essentials.ban.console"));
                    Text reasonText = reason == null ? Text.of(messages.key("essentials.ban.no_reason")) : Text.plain(reason);
                    announce(sender, true, Text.of(messages.key("essentials.ipban.broadcast"),
                            Arg.string("address", ip), Arg.text("operator", operatorText), Arg.text("reason", reasonText)));
                }
                break;
            case ALREADY_BANNED:
                messages.send(sender, messages.key("essentials.ipban.already_banned"), Arg.string("address", String.valueOf(ip)));
                break;
            case DISABLED:
                messages.send(sender, messages.key("essentials.ban.disabled"));
                break;
            case INVALID_ADDRESS:
                messages.send(sender, messages.key("essentials.ipban.invalid"));
                break;
            case FAILED:
                messages.send(sender, messages.key("essentials.ipban.failed"), Arg.string("address", String.valueOf(ip)));
                break;
        }
    }

    @Override
    protected void handleHelp(CommandSender sender) {
        messages.send(sender, messages.key("essentials.help.banip.usage"));
    }
}
