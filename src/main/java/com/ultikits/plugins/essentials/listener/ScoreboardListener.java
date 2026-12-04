package com.ultikits.plugins.essentials.listener;

import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.service.ScoreboardService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.scheduling.Scheduler;
import com.ultikits.ultitools.scheduling.Ticks;
import com.ultikits.ultitools.annotations.EventListener;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Listener for scoreboard-related events.
 *
 * @author wisdomme
 * @version 1.0.0
 */
@EventListener
public class ScoreboardListener implements Listener {

    @Autowired
    private EssentialsConfig config;

    @Autowired
    private ScoreboardService scoreboardService;

    @Autowired
    private Scheduler scheduler;


    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        if (!config.isScoreboardEnabled()) {
            return;
        }

        if (config.isScoreboardAutoEnable()) {
            // Delay a bit to ensure player is fully loaded. A player who disconnects during the
            // delay is already removed by onPlayerQuit (ScoreboardService#disableScoreboard) by
            // the time this runs; calling enableScoreboard anyway would re-add their (now
            // offline) UUID to ScoreboardService#enabledPlayers and immediately build and assign
            // a scoreboard to a disconnected Player, undoing the quit cleanup until a later
            // periodic update removes it.
            scheduler.entity(event.getPlayer()).runLater(Ticks.of(20), () -> {
                // Re-check auto-enable: a /ul reload during the delay may have turned it off,
                // and players who join after a reload follow the reloaded value (#28). A player
                // who turned the sidebar off during the delay keeps it off (#45).
                if (event.getPlayer().isOnline() && config.isScoreboardAutoEnable()
                        && !scoreboardService.hasDeclined(event.getPlayer())) {
                    scoreboardService.enableScoreboard(event.getPlayer());
                }
            });
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        scoreboardService.disableScoreboard(event.getPlayer());
        scoreboardService.forgetChoice(event.getPlayer());
    }
}
