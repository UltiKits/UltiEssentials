package com.ultikits.plugins.essentials.config;

import com.ultikits.ultitools.abstracts.AbstractConfigEntity;
import com.ultikits.ultitools.annotations.ConfigEntity;
import com.ultikits.ultitools.annotations.ConfigEntry;
import lombok.Getter;
import lombok.Setter;

/**
 * Configuration for server MOTD (Message of the Day).
 */
@Getter
@Setter
@ConfigEntity("config/motd.yml")
public class MotdConfig extends AbstractConfigEntity {

    @ConfigEntry(path = "motd.line1", comment = "{essentials.config.motd.motd.line1}")
    private String line1 = SHIPPED_LINE1;

    @ConfigEntry(path = "motd.line2", comment = "{essentials.config.motd.motd.line2}")
    private String line2 = SHIPPED_LINE2;

    @ConfigEntry(path = "motd.max-players", comment = "{essentials.config.motd.motd.max-players}")
    private int maxPlayers = -1;

    private static final String SHIPPED_LINE1 = "&6Welcome to our server!";

    private static final String SHIPPED_LINE2 = "&7Powered by UltiTools";

    public MotdConfig() {
        super("config/motd.yml");
    }
}
