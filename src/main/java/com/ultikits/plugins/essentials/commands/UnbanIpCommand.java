package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Text;
import com.ultikits.plugins.essentials.service.BanService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.annotations.command.*;
import org.bukkit.command.CommandSender;

/** Lifts all matching module records, confirming the store before announcing success. */
@CmdTarget(CmdTarget.CmdTargetType.BOTH)
@CmdExecutor(alias = {"unbanip"}, permission = "ultiessentials.unbanip",
        description = "essentials.command.unbanip.description")
public class UnbanIpCommand extends BaseEssentialsCommand {
    @Autowired
    private BanService banService;
    @Autowired
    private EssentialsConfig config;

    @CmdMapping(format = "<ip>")
    public void unban(@CmdSender CommandSender sender, @CmdParam("ip") String address) {
        String ip = BanService.normalizeIpAddress(address);
        if (ip == null) {
            messages.send(sender, messages.key("essentials.ipban.invalid"));
            return;
        }
        BanService.UnbanResult result = banService.unbanIp(ip);
        if (result == BanService.UnbanResult.FAILED) {
            messages.send(sender, messages.key("essentials.ipunban.failed"), Arg.string("address", String.valueOf(ip)));
            return;
        }
        boolean removed = result == BanService.UnbanResult.REMOVED;
        if (banService.isIpBannedInServerBanList(ip)) {
            if (removed) {
                messages.send(sender, messages.key("essentials.ipunban.plugin_only"), Arg.string("address", String.valueOf(ip)));
            } else {
                messages.send(sender, messages.key("essentials.ipunban.server_only"), Arg.string("address", String.valueOf(ip)));
            }
        } else if (removed) {
            messages.send(sender, messages.key("essentials.ipunban.success"), Arg.string("address", String.valueOf(ip)));
            if (config.isUnbanBroadcast()) {
                announce(sender, true, Text.of(messages.key("essentials.ipunban.broadcast"), Arg.string("address", ip)));
            }
        } else {
            messages.send(sender, messages.key("essentials.ipunban.not_banned"), Arg.string("address", String.valueOf(ip)));
        }
    }

    @Override
    protected void handleHelp(CommandSender sender) {
        messages.send(sender, messages.key("essentials.help.unbanip.usage"));
    }
}
