package com.ultikits.plugins.essentials.listener;

import net.kyori.adventure.audience.Audience;

import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.entity.BanData;
import com.ultikits.plugins.essentials.service.BanService;
import com.ultikits.plugins.essentials.utils.MessageText;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.annotations.EventListener;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;

import java.util.UUID;

/**
 * Listener for handling player ban checks on login.
 * <p>
 * 处理玩家登录时的封禁检查监听器。
 *
 * @author wisdomme
 * @version 1.0.0
 */
@Slf4j
@EventListener
public class BanListener implements Listener {

    @Autowired
    private BanService banService;

    @Autowired
    private EssentialsConfig config;

    @Autowired
    private Messages messages;

    /**
     * Handles player login to check for bans.
     * Checks both UUID-based bans and IP-based bans. When either lookup fails, the player's bans are
     * unknown, so the login is refused with a "try again" message.
     *
     * @param event the async player pre-login event
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerLogin(AsyncPlayerPreLoginEvent event) {
        if (!config.isBanEnabled()) {
            return;
        }

        try {
            refuseIfBanned(event);
        } catch (RuntimeException failure) {
            // Leave a refusal by another plugin, and its message, as they are.
            if (event.getLoginResult() == AsyncPlayerPreLoginEvent.Result.ALLOWED) {
                event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER,
                    messages.render(messages.key("essentials.ban.check_failed"), Audience.empty()));
            }
            // One line without a stack trace: players keep retrying while the database is down.
            log.error(MessageText.fallback(messages, "essentials.log.ban_check_failed",
                Arg.string("player", event.getName()), Arg.string("reason", rootCause(failure))));
        }
    }

    private void refuseIfBanned(AsyncPlayerPreLoginEvent event) {
        UUID playerUuid = event.getUniqueId();
        String ipAddress = event.getAddress().getHostAddress();

        // Check UUID ban
        BanData activeBan = banService.getActiveBan(playerUuid);
        if (activeBan != null) {
            event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_BANNED, 
                banService.formatKickMessage(activeBan, Audience.empty()));
            return;
        }

        // Check IP ban
        BanData ipBan = banService.getActiveIpBan(ipAddress);
        if (ipBan != null) {
            event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_BANNED, 
                banService.formatKickMessage(ipBan, Audience.empty()));
        }
    }

    private static String rootCause(Throwable failure) {
        Throwable cause = failure;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        // Driver messages can span several lines.
        return cause.getClass().getSimpleName() + ": " + String.valueOf(cause.getMessage()).replaceAll("\\s+", " ");
    }
}
