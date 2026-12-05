package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.entity.BanData;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Text;
import com.ultikits.plugins.essentials.service.BanService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.annotations.command.*;
import org.bukkit.command.CommandSender;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

/**
 * Command for listing bans.
 * <p>
 * Usage: /banlist [page]
 *
 * @author wisdomme
 * @version 1.0.0
 */
@CmdTarget(CmdTarget.CmdTargetType.BOTH)
@CmdExecutor(
    alias = {"banlist", "bans"},
    permission = "ultiessentials.banlist",
    description = "essentials.command.banlist.description"
)
public class BanListCommand extends BaseEssentialsCommand {
    
    private static final int PAGE_SIZE = 10;
    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd HH:mm");
    
    @Autowired
    private BanService banService;
    
    @CmdMapping(format = "")
    public void banlist(@CmdSender CommandSender sender) {
        showBanList(sender, 1);
    }
    
    @CmdMapping(format = "<page>")
    public void banlistPage(@CmdSender CommandSender sender, @CmdParam("page") int page) {
        showBanList(sender, Math.max(1, page));
    }
    
    private void showBanList(CommandSender sender, int page) {
        List<BanData> allBans = banService.getActiveBans();
        
        if (allBans.isEmpty()) {
            messages.send(sender, messages.key("essentials.banlist.empty"));
            return;
        }
        
        int totalPages = (int) Math.ceil((double) allBans.size() / PAGE_SIZE);
        int currentPage = Math.min(page, totalPages);

        int start = (currentPage - 1) * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, allBans.size());
        
        messages.send(sender, messages.key("essentials.banlist.page"),
                Arg.text("title", Text.of(messages.key("essentials.banlist.header"))),
                Arg.number("page", currentPage), Arg.number("pages", totalPages));
        
        for (int i = start; i < end; i++) {
            BanData ban = allBans.get(i);
            Text duration = ban.isPermanent() ? Text.of(messages.key("essentials.banlist.permanent"))
                    : Text.of(messages.key("essentials.banlist.remaining"),
                            Arg.component("duration", banService.formatDuration(ban.getRemainingTime(), sender)));
            messages.send(sender, messages.key("essentials.banlist.entry"),
                    Arg.string("player", String.valueOf(ban.getPlayerName())), Arg.text("duration", duration));
            messages.send(sender, messages.key("essentials.banlist.reason"), Arg.string("reason", ban.getReason()));
            messages.send(sender, messages.key("essentials.banlist.operator"), Arg.string("operator", String.valueOf(ban.getBannedByName())), Arg.string("date", String.valueOf(DATE_FORMAT.format(new Date(ban.getBanTime())))));
        }
        
        messages.send(sender, messages.key("essentials.banlist.total"), Arg.number("count", allBans.size()));
        
        if (totalPages > 1) {
            messages.send(sender, messages.key("essentials.banlist.more"));
        }
    }
    
    @Override
    protected void handleHelp(CommandSender sender) {
        messages.send(sender, messages.key("essentials.help.banlist.usage"));
        messages.send(sender, messages.key("essentials.help.banlist"));
    }
}
