package com.ultikits.plugins.essentials.listener;

import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.config.ConfigTextDefaults;
import com.ultikits.plugins.essentials.config.TabBarConfig;
import com.ultikits.plugins.essentials.utils.MessageText;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.annotations.EventListener;
import com.ultikits.ultitools.scheduling.Scheduler;
import com.ultikits.ultitools.scheduling.Ticks;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Listener for customizing player tab list header and footer.
 */
@EventListener
public class TabBarListener implements Listener {

    @Autowired
    private EssentialsConfig config;

    @Autowired
    private TabBarConfig tabBarConfig;

    @Autowired
    private Messages messages;

    @Autowired
    private Scheduler scheduler;

    private final AtomicBoolean refreshPending = new AtomicBoolean();

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        scheduleRefresh();
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        scheduleRefresh();
    }

    private void scheduleRefresh() {
        if (!config.isTabBarEnabled() || !refreshPending.compareAndSet(false, true)) {
            return;
        }
        // Paper removes quitting players after PlayerQuitEvent. Read the roster once the tick ends.
        scheduler.global().runLater(Ticks.of(1), () -> {
            refreshPending.set(false);
            if (!config.isTabBarEnabled()) {
                return;
            }
            for (Player player : Bukkit.getOnlinePlayers()) {
                scheduler.entity(player).run(() -> {
                    if (player.isOnline() && config.isTabBarEnabled()) {
                        updateTabBar(player);
                    }
                });
            }
        });
    }

    /**
     * Updates the player's tab list header and footer.
     *
     * @param player the player to update
     */
    public void updateTabBar(Player player) {
        int online = Bukkit.getOnlinePlayers().size();
        int max = Bukkit.getMaxPlayers();
        Component header = render(player, "essentials.tabbar.default_header", tabBarConfig.getHeader(), online, max);
        Component footer = render(player, "essentials.tabbar.default_footer", tabBarConfig.getFooter(), online, max);

        player.sendPlayerListHeaderAndFooter(header, footer);
    }

    private Component render(Player player, String key, String value, int online, int max) {
        if (ConfigTextDefaults.builtIn(key, value)) {
            return messages.render(messages.key(key), player, Arg.number("online", online), Arg.number("max", max));
        }
        return MessageText.legacy(value.replace("%online%", String.valueOf(online)).replace("%max%", String.valueOf(max)));
    }
}
