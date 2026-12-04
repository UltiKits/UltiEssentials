package com.ultikits.plugins.essentials.listener;

import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.config.ConfigTextDefaults;
import com.ultikits.plugins.essentials.config.MotdConfig;
import com.ultikits.plugins.essentials.utils.MessageText;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.annotations.EventListener;
import com.ultikits.ultitools.text.Messages;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServerListPingEvent;

/**
 * Listener for customizing server MOTD (Message of the Day).
 */
@EventListener
public class MotdListener implements Listener {
    private static final String DEFAULT_LINE_ONE = "essentials.motd.default_line1";
    private static final String DEFAULT_LINE_TWO = "essentials.motd.default_line2";
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.builder()
            .hexColors().useUnusualXRepeatedCharacterHexFormat().build();

    @Autowired
    private EssentialsConfig config;
    
    @Autowired
    private MotdConfig motdConfig;

    @Autowired
    private Messages messages;

    @EventHandler
    public void onServerListPing(ServerListPingEvent event) {
        if (!config.isMotdEnabled()) {
            return;
        }

        event.motd(renderMotd());

        if (motdConfig.getMaxPlayers() > 0) {
            event.setMaxPlayers(motdConfig.getMaxPlayers());
        }
    }

    private Component renderMotd() {
        String first = motdConfig.getLine1();
        String second = motdConfig.getLine2();
        if (!ConfigTextDefaults.builtIn(DEFAULT_LINE_TWO, second)) {
            String legacyHeading = ConfigTextDefaults.builtIn(DEFAULT_LINE_ONE, first)
                    ? LEGACY.serialize(messages.render(messages.key(DEFAULT_LINE_ONE), Audience.empty()))
                    : MessageText.legacyCodes(first);
            return LEGACY.deserialize(legacyHeading + "\n" + MessageText.legacyCodes(second));
        }

        Component heading = ConfigTextDefaults.render(messages, Audience.empty(), DEFAULT_LINE_ONE, first);
        Component footer = messages.render(messages.key(DEFAULT_LINE_TWO), Audience.empty());
        return Component.text().append(heading, Component.newline(), footer).build();
    }
}
