package com.ultikits.plugins.essentials.config;

import com.ultikits.ultitools.abstracts.AbstractConfigEntity;
import com.ultikits.ultitools.annotations.ConfigEntity;
import com.ultikits.ultitools.annotations.ConfigEntry;
import lombok.Getter;
import lombok.Setter;

/**
 * Configuration for player tab list header and footer.
 */
@Getter
@Setter
@ConfigEntity("config/tabbar.yml")
public class TabBarConfig extends AbstractConfigEntity {

    @ConfigEntry(path = "tabbar.header", comment = "{essentials.config.tabbar.tabbar.header}")
    private String header = SHIPPED_HEADER;

    @ConfigEntry(path = "tabbar.footer", comment = "{essentials.config.tabbar.tabbar.footer}")
    private String footer = SHIPPED_FOOTER;

    private static final String SHIPPED_HEADER = "&6=== 服务器名称 ===";

    private static final String SHIPPED_FOOTER = "&7在线: &e%online%&7/&e%max%";

    public TabBarConfig() {
        super("config/tabbar.yml");
    }
}
