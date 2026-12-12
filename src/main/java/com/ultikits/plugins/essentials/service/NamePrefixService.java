package com.ultikits.plugins.essentials.service;

import com.ultikits.plugins.essentials.utils.MessageText;
import com.ultikits.ultitools.abstracts.UltiToolsPlugin;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.scheduling.Scheduler;
import com.ultikits.ultitools.scheduling.TaskHandle;
import com.ultikits.ultitools.scheduling.Ticks;
import com.ultikits.ultitools.annotations.Service;
import lombok.extern.slf4j.Slf4j;
import me.clip.placeholderapi.PlaceholderAPI;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import com.ultikits.ultitools.annotations.PostConstruct;
import java.util.*;

/**
 * Service for managing player name prefixes/suffixes.
 * <p>
 * 管理玩家头顶称号的服务。
 *
 * @author wisdomme
 * @version 1.0.0
 */
@Slf4j
@Service
public class NamePrefixService {

    @Autowired
    private EssentialsConfig config;

    @Autowired
    private UltiToolsPlugin plugin;

    @Autowired
    private Messages messages;

    @Autowired
    private Scheduler scheduler;
    private TaskHandle updateTask;
    private Scoreboard scoreboard;

    // Set by shutdown() and cleared again only by reload(): once the module is unloaded, a delayed
    // join callback that still fires is a no-op (UltiKits/UltiEssentials#51)
    private volatile boolean shutDown;

    // Instance reference to the class logger, so a test can observe the per-player failure reports
    // (the module's test classpath has no slf4j binding to capture them otherwise).
    private org.slf4j.Logger failureLog = log;

    // Players whose prefix update is currently failing, so the update task logs each failure once.
    private final RepeatedFailureFilter<UUID> updateFailures = new RepeatedFailureFilter<>();

    // Player teams
    private final Map<UUID, Team> playerTeams = new HashMap<>();

    /**
     * Initializes the name prefix service.
     * Automatically called by the IoC container after construction.
     */
    @PostConstruct
    public void init() {

        if (!config.isNamePrefixEnabled()) {
            return;
        }

        scoreboard = Bukkit.getScoreboardManager().getMainScoreboard();
        startUpdateTask();
    }

    /**
     * Starts the update task.
     */
    private void startUpdateTask() {
        if (updateTask != null) {
            updateTask.cancel();
        }

        updateTask = scheduler.global().runRepeating(Ticks.of(20L), Ticks.of(config.getNamePrefixUpdateInterval() * 20L), handle -> {
            updateAllPlayers();
        });
    }

    /**
     * Updates name prefix/suffix for all online players.
     */
    private void updateAllPlayers() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            updateIsolated(player);
        }
    }

    /**
     * Updates one player's prefix for the update task. A failure stays with that player: it is logged
     * at error level the first time, suppressed while it repeats, and retried on the next update; the
     * other players are updated regardless.
     */
    private void updateIsolated(Player player) {
        UUID uuid = player.getUniqueId();
        try {
            updatePlayer(player);
        } catch (RuntimeException e) {
            // Drop the cached team only if it is stale: once it was removed (for example with the
            // vanilla team command) it throws on every use, and the next update must look the team up
            // again or register a new one. A still-registered team is kept, because quit and shutdown
            // need it to remove the entry an earlier step of this update may already have added.
            Team cached = playerTeams.get(uuid);
            if (cached != null && isStale(uuid, cached)) {
                playerTeams.remove(uuid);
            }
            if (updateFailures.firstFailure(uuid)) {
                failureLog.error(MessageText.fallback(messages, "essentials.log.name_prefix_failed", Arg.string("player", String.valueOf(player.getName()))), e);
            }
            return;
        }
        if (updateFailures.recovered(uuid)) {
            failureLog.info(MessageText.fallback(messages, "essentials.log.name_prefix_recovered", Arg.string("player", String.valueOf(player.getName()))));
        }
    }

    /**
     * Updates name prefix/suffix for a player.
     */
    public void updatePlayer(Player player) {
        if (shutDown || !config.isNamePrefixEnabled()) {
            // After an unload, the delayed join update must not add an entry to a team that
            // nothing clears any more (UltiKits/UltiEssentials#51).
            return;
        }

        UUID uuid = player.getUniqueId();

        // Get or create team
        Team team = playerTeams.get(uuid);
        if (team == null) {
            String teamName = teamNameFor(uuid);
            team = scoreboard.getTeam(teamName);
            if (team == null) {
                team = scoreboard.registerNewTeam(teamName);
            }
            playerTeams.put(uuid, team);
        }

        // Add player to team
        if (!team.hasEntry(player.getName())) {
            team.addEntry(player.getName());
        }

        // Set prefix
        String prefix = config.getNamePrefixFormat();
        prefix = parsePlaceholders(player, prefix);
        prefix = MessageText.legacyCodes(prefix);

        // Truncate if too long (16 chars limit for older versions, 64 for newer)
        if (prefix.length() > 64) {
            prefix = prefix.substring(0, 64);
        }
        team.prefix(LegacyComponentSerializer.legacySection().deserialize(prefix));

        // Set suffix
        String suffix = config.getNameSuffixFormat();
        suffix = parsePlaceholders(player, suffix);
        suffix = MessageText.legacyCodes(suffix);

        if (suffix.length() > 64) {
            suffix = suffix.substring(0, 64);
        }
        team.suffix(LegacyComponentSerializer.legacySection().deserialize(suffix));
    }

    private static String teamNameFor(UUID uuid) {
        return "up_" + uuid.toString().substring(0, 8);
    }

    /**
     * Whether a cached team no longer is the team the scoreboard holds under its name. Compared by
     * the scoreboard's current team rather than by calling the cached object, which throws once its
     * team was removed; CraftBukkit's {@code CraftTeam#equals} compares the underlying team, so a team
     * re-registered under the same name is also detected.
     */
    private boolean isStale(UUID uuid, Team cached) {
        return !cached.equals(scoreboard.getTeam(teamNameFor(uuid)));
    }

    /**
     * Removes a player from the system.
     */
    public void removePlayer(Player player) {
        UUID uuid = player.getUniqueId();
        updateFailures.forget(uuid);
        Team team = playerTeams.get(uuid);

        if (team != null) {
            team.removeEntry(player.getName());
            // Keep nonempty teams tracked so shutdown can clear the remaining entries.
            if (team.getSize() == 0) {
                playerTeams.remove(uuid);
            }
        }
    }

    /**
     * Fills this module's own {@code %player_name%}, then PlaceholderAPI's placeholders when it is
     * installed (UltiKits/UltiEssentials#59).
     */
    private String parsePlaceholders(Player player, String text) {
        String filled = BuiltInPlaceholders.forNamePrefix(player, text);
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            return PlaceholderAPI.setPlaceholders(player, filled);
        }
        return filled;
    }


    /**
     * Shuts down the service.
     */
    public void shutdown() {
        shutDown = true;
        if (updateTask != null) {
            updateTask.cancel();
            updateTask = null;
        }

        // Clean up teams, one at a time: a team that can no longer be cleared (for example removed with
        // the vanilla team command) must not keep the others populated.
        for (Map.Entry<UUID, Team> recorded : playerTeams.entrySet()) {
            try {
                Team team = recorded.getValue();
                for (String entry : team.getEntries()) {
                    team.removeEntry(entry);
                }
            } catch (RuntimeException e) {
                // Name the player when they are online; only the UUID is known otherwise.
                Player player = Bukkit.getPlayer(recorded.getKey());
                Object who = player != null ? player.getName() : recorded.getKey();
                failureLog.error(MessageText.fallback(messages, "essentials.log.name_prefix_clear_failed", Arg.string("player", String.valueOf(who))), e);
            }
        }
        playerTeams.clear();
        updateFailures.clear();
    }

    /**
     * Reloads the service.
     */
    public void reload() {
        shutdown();
        shutDown = false;
        if (config.isNamePrefixEnabled()) {
            init();
        }
    }
}
