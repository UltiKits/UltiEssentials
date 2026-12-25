package com.ultikits.plugins.essentials.commands;

import com.ultikits.plugins.essentials.utils.MessageText;
import com.ultikits.ultitools.abstracts.UltiToolsPlugin;
import com.ultikits.ultitools.abstracts.command.BaseCommandExecutor;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import com.ultikits.ultitools.text.Text;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Base class for all UltiEssentials commands.
 * Provides announcement delivery and online-player tab completion.
 * <p>
 * Four further helpers that no command ever called -- a feature-enabled check, a teleport-result
 * message router, and offline/all-player tab completion -- were removed together with the unused
 * {@code utils.MessageUtils} class (UltiKits/UltiEssentials#29).
 * <p>
 * Uses the new BaseCommandExecutor introduced in UltiTools-API 6.2.0.
 *
 * @author wisdomme
 * @version 1.1.0
 */
public abstract class BaseEssentialsCommand extends BaseCommandExecutor {

    @Autowired
    protected UltiToolsPlugin plugin;

    @Autowired
    protected Messages messages;

    protected void announce(CommandSender sender, boolean broadcast, Text text) {
        announce(sender, broadcast, recipient -> messages.render(text, recipient));
    }

    protected void announce(CommandSender sender, boolean broadcast, Function<Audience, Component> render) {
        if (broadcast) {
            MessageText.broadcast(render);
        } else {
            sender.sendMessage(render.apply(sender));
        }
    }

    /** Returns the home limit as a message argument: the number, or the word for an unlimited one. */
    protected Arg homeLimit(String name, int maxHomes) {
        return maxHomes == Integer.MAX_VALUE
                ? Arg.text(name, Text.of(messages.key("essentials.home.unlimited")))
                : Arg.number(name, maxHomes);
    }

    /**
     * Suggests the names of the online players {@code viewer} may see, starting with {@code prefix}
     * (case-insensitive). A vanished player is left out for a viewer without
     * {@code ultiessentials.hide.see}, so completion does not reveal the vanish
     * (UltiKits/UltiEssentials#56).
     *
     * @param viewer the player completing, or {@code null} for the console
     * @param prefix the typed prefix, or {@code null}
     * @return the matching names
     */
    protected List<String> suggestOnlinePlayers(Player viewer, String prefix) {
        String lowerPrefix = prefix != null ? prefix.toLowerCase() : "";
        return Bukkit.getOnlinePlayers().stream()
                .filter(online -> HideCommand.canSee(viewer, online))
                .filter(online -> viewer == null || viewer.equals(online) || viewer.canSee(online))
                .map(Player::getName)
                .filter(name -> name.toLowerCase().startsWith(lowerPrefix))
                .collect(Collectors.toList());
    }

    /**
     * Suggests online ban targets using the existing player visibility filter.
     * A non-player sender is treated as the console and sees all online players,
     * including vanished players.
     *
     * @param sender the sender requesting completion
     * @param prefix the typed prefix, or {@code null}
     * @return the matching names visible to the sender
     */
    protected List<String> suggestBanPlayers(CommandSender sender, String prefix) {
        return suggestVisiblePlayers(sender, prefix);
    }

    protected List<String> suggestVisiblePlayers(CommandSender sender, String prefix) {
        return suggestOnlinePlayers(sender instanceof Player ? (Player) sender : null, prefix);
    }

    /**
     * Default implementation for help command.
     * Subclasses can override this to provide custom help messages.
     *
     * @param sender the command sender
     */
    @Override
    protected void handleHelp(CommandSender sender) {
        messages.send(sender, messages.key("essentials.help.default"));
    }
}
