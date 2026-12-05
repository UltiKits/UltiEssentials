package com.ultikits.plugins.essentials.service;

import com.ultikits.plugins.essentials.utils.MessageText;
import com.ultikits.ultitools.abstracts.UltiToolsPlugin;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.config.ConfigTextDefaults;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.scheduling.Scheduler;
import com.ultikits.ultitools.scheduling.TaskHandle;
import com.ultikits.ultitools.scheduling.Ticks;
import com.ultikits.ultitools.annotations.PostConstruct;
import com.ultikits.ultitools.annotations.Service;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;

import java.util.ArrayList;
import java.util.List;

/**
 * Service for executing scheduled console commands.
 * <p>
 * 定时执行控制台命令的服务。
 *
 * @author wisdomme
 * @version 1.0.0
 */
@Slf4j
@Service
public class ScheduledCommandService {

    @Autowired
    private EssentialsConfig config;

    @Autowired
    private UltiToolsPlugin plugin;

    @Autowired
    private Messages messages;

    @Autowired
    private Scheduler scheduler;
    private final List<TaskHandle> tasks = new ArrayList<>();

    @PostConstruct
    public void init() {
        startTasks();
    }

    /**
     * Start all scheduled command tasks.
     */
    public void startTasks() {
        if (!config.isScheduledCommandsEnabled()) {
            return;
        }

        for (String entry : ConfigTextDefaults.commands(messages, "essentials.scheduled-commands.default_commands",
                config.getScheduledCommands())) {
            int colonIndex = entry.indexOf(':');
            if (colonIndex <= 0) {
                log.warn(MessageText.fallback(messages, "essentials.log.scheduled_missing_interval", Arg.string("entry", String.valueOf(entry))));
                continue;
            }

            int interval;
            try {
                interval = Integer.parseInt(entry.substring(0, colonIndex));
            } catch (NumberFormatException e) {
                log.warn(MessageText.fallback(messages, "essentials.log.scheduled_invalid_interval", Arg.string("entry", String.valueOf(entry))));
                continue;
            }

            if (interval <= 0) {
                log.warn(MessageText.fallback(messages, "essentials.log.scheduled_interval_not_positive", Arg.string("entry", String.valueOf(entry))));
                continue;
            }

            String command = entry.substring(colonIndex + 1).trim();
            if (command.isEmpty()) {
                log.warn(MessageText.fallback(messages, "essentials.log.scheduled_empty_command", Arg.string("entry", String.valueOf(entry))));
                continue;
            }

            TaskHandle task = scheduler.global().runRepeating(Ticks.of(interval * 20L), Ticks.of(interval * 20L), handle -> {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
            });

            tasks.add(task);
            log.info(MessageText.fallback(messages, "essentials.log.scheduled_started", Arg.number("seconds", interval), Arg.string("command", String.valueOf(command))));
        }
    }

    /**
     * Stop all scheduled tasks.
     */
    public void shutdown() {
        for (TaskHandle task : tasks) {
            task.cancel();
        }
        tasks.clear();
    }

    /**
     * Reload: stop and restart all tasks.
     */
    public void reload() {
        shutdown();
        startTasks();
    }

    /**
     * Parse a scheduled command entry. Returns interval or null if invalid.
     * Exposed for testing.
     *
     * @param entry format "interval:command"
     * @return int array with [interval] or null if invalid
     */
    public static int[] parseEntry(String entry) {
        int colonIndex = entry.indexOf(':');
        if (colonIndex <= 0) {
            return null;
        }
        try {
            int interval = Integer.parseInt(entry.substring(0, colonIndex));
            if (interval <= 0) return null;
            return new int[]{interval};
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
