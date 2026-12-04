package com.ultikits.plugins.essentials;

import com.ultikits.ultitools.testkit.server.RealServer;
import com.ultikits.ultitools.testkit.server.UltiToolsServerTest;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsServerTest(alsoInstall = {
        "target/paper-plugins/Vault.jar", "target/paper-plugins/PlaceholderAPI-2.12.3.jar",
        "target/paper-plugins/UltiEssentialsPaperProbe.jar", "target/paper-plugins/LegacyEssentialsDatabaseFixture.jar"
})
class UltiEssentialsServerIT {

    private static final List<String> LABELS = List.of(
            "addwarp", "armorsee", "back", "ban", "banip", "banlist", "bans", "deletehome", "deletewarp",
            "delhome", "delwarp", "eban", "echest", "endersee", "feed", "fly", "gm", "gma", "gmc", "gms",
            "gmsp", "h", "heal", "hide", "home", "homelist", "homes", "hub", "invsee", "listwarp", "lobby",
            "lock", "recall", "removewarp", "rmhome", "rmwarp", "rtp", "scoreboard", "sethome", "sethub",
            "setlobby", "setspawn", "setwarp", "sh", "spawn", "speed", "swarp", "tban", "tempban", "tpa",
            "tpaccept", "tpahere", "tpdeny", "tpcancel", "tphere", "tpno", "tpok", "tpyes", "unban", "unbanip",
            "unlock", "vanish", "warp", "warplist", "warps", "wild", "wl");

    @Test
    void startsPackagedModuleAndKeepsItsCommandsAndConsoleReplies(RealServer server) throws IOException {
        server.assertModuleLoaded("UltiEssentials");
        for (String label : LABELS) {
            server.assertCommandRegistered(label);
            server.assertCommandRegistered("ultitools:" + label);
        }
        assertThat(server.console("version Vault")).contains("1.7.3-b131");
        assertThat(server.console("version PlaceholderAPI")).contains("2.12.3");
        assertThat(server.console("banlist")).containsAnyOf("No active bans", "没有活跃的封禁");
        assertThat(server.console("bans")).containsAnyOf("No active bans", "没有活跃的封禁");
        assertThat(server.console("eban")).contains("/ban");
        assertThat(server.console("essentialspaperprobe console")).contains("player-only command present: true");
        assertThat(Files.readString(server.consoleLog()))
                .containsPattern("(?s)EssentialsProbe armorsee start.*?Unknown or incomplete command.*?EssentialsProbe armorsee end");
        server.assertNoErrors();
    }

    @Test
    void readsEveryFieldFromTheReleasedSixSeriesSQLiteDatabase(RealServer server) {
        server.assertModuleLoaded("UltiEssentials");
        assertThat(server.console("essentialspaperprobe legacy"))
                .contains("EssentialsProbe read 43 fields from four legacy Essentials SQLite rows");
        server.assertNoErrors();
    }

    @Test
    void usesTheInstalledPlaceholderAndEconomyProviders(RealServer server) throws IOException {
        var file = server.directory().resolve("plugins/UltiTools/pluginConfig/UltiEssentials/config/essentials.yml").toFile();
        var yaml = YamlConfiguration.loadConfiguration(file);
        yaml.set("features.nameprefix.enabled", true);
        yaml.set("features.nameprefix.prefix-format", "&a%ultiessentialsprobe_prefix%");
        yaml.set("features.deathpunish.enabled", true);
        yaml.set("features.deathpunish.money.enabled", true);
        yaml.set("features.deathpunish.money.percent", 15.0);
        yaml.set("features.deathpunish.world-whitelist", List.of());
        yaml.save(file);
        assertThat(server.console("ul reload UltiEssentials")).contains("UltiEssentials");
        assertThat(server.console("essentialspaperprobe"))
                .contains("EssentialsProbe rendered PlaceholderAPI prefix and withdrew 15 coins via Vault");
        server.assertNoErrors();
    }
}
