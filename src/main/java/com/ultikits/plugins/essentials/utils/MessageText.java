package com.ultikits.plugins.essentials.utils;

import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import com.ultikits.ultitools.text.Text;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.command.BlockCommandSender;
import org.bukkit.command.CommandSender;
import org.bukkit.event.server.BroadcastMessageEvent;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;

public final class MessageText {
    private static final Pattern ALTERNATE_CODE = Pattern.compile("&([0-9A-FK-ORX])", Pattern.CASE_INSENSITIVE);

    private MessageText() {
    }

    public static String fallback(Messages messages, String key, Arg... args) {
        return fallback(messages, Text.of(messages.key(key), args));
    }

    public static String fallback(Messages messages, Text text) {
        return PlainTextComponentSerializer.plainText().serialize(messages.render(text, Audience.empty()));
    }

    public static Component legacy(String value) {
        return LegacyComponentSerializer.legacySection().deserialize(legacyCodes(value));
    }

    public static String legacyCodes(String value) {
        return ALTERNATE_CODE.matcher(value).replaceAll(match -> "\u00a7" + match.group(1).toLowerCase(Locale.ROOT));
    }

    public static void broadcast(Function<Audience, Component> render) {
        String permission = Server.BROADCAST_CHANNEL_USERS;
        Set<CommandSender> recipients = new HashSet<>();
        for (var subscriber : Bukkit.getPluginManager().getPermissionSubscriptions(permission)) {
            if (subscriber instanceof CommandSender sender && !(sender instanceof BlockCommandSender)
                    && sender.hasPermission(permission)) {
                recipients.add(sender);
            }
        }
        Component fallback = render.apply(Audience.empty());
        BroadcastMessageEvent event = new BroadcastMessageEvent(!Bukkit.isPrimaryThread(), fallback, recipients);
        if (event.callEvent()) {
            for (CommandSender recipient : event.getRecipients()) {
                recipient.sendMessage(fallback.equals(event.message()) ? render.apply(recipient) : event.message());
            }
        }
    }
}
