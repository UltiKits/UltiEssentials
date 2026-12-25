package com.ultikits.plugins.essentials.listener;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.plugins.essentials.entity.BanData;
import com.ultikits.plugins.essentials.service.BanService;
import com.ultikits.plugins.essentials.utils.EssentialsTestHelper;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.interfaces.impl.data.sqlite.SQLiteDataOperator;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent.Result;
import org.bukkit.plugin.java.JavaPlugin;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.ServerMock;

import java.net.InetAddress;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;

/** Login while the ban store is failing, against a real SQL store that is broken and repaired (#153). */
@UltiToolsTest(UltiEssentials.class)
class BanLookupFailureTest {
    private static final String ADDRESS = "192.0.2.20";
    private static final String BREAK_ALL = "ALTER TABLE essentials_bans RENAME TO essentials_bans_away";
    private static final String REPAIR_ALL = "ALTER TABLE essentials_bans_away RENAME TO essentials_bans";
    private static final String BREAK_IP = "ALTER TABLE essentials_bans ALTER COLUMN ip_address RENAME TO ip_away";

    @Autowired
    private BanService bans;

    @Autowired
    private EssentialsConfig config;

    private final JdbcDataSource database = new JdbcDataSource();
    private final Captured log = new Captured();
    private final Logger logger = (Logger) LogManager.getLogger(BanListener.class);
    private Object originalStore;

    @BeforeEach
    void useSqlStore(ServerMock server) throws Exception {
        ((JavaPlugin) server.getPluginManager().getPlugin("UltiTools")).getConfig().set("fallback-language", "en");
        database.setURL("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1;MODE=MySQL");
        database.setUser("sa");
        originalStore = EssentialsTestHelper.getField(bans, "banOperator");
        EssentialsTestHelper.setField(bans, "banOperator", new SQLiteDataOperator<>(database, BanData.class));
        log.start();
        logger.addAppender(log);
    }

    @AfterEach
    void restore() throws Exception {
        logger.removeAppender(log);
        log.stop();
        config.setBanEnabled(true);
        EssentialsTestHelper.setField(bans, "banOperator", originalStore);
        sql("SHUTDOWN");
    }

    @ParameterizedTest
    @CsvSource({BREAK_ALL, BREAK_IP})
    void refusesLoginWhenEitherLookupFails(String breakage) throws Exception {
        sql(breakage);

        var login = login(UUID.randomUUID());

        assertThat(login.getLoginResult()).isEqualTo(Result.KICK_OTHER);
        assertThat(text(login)).isEqualTo("The server cannot complete your login right now. Please try again in a few minutes.");
        assertThat(log.events).singleElement().satisfies(event -> {
            assertThat(event.getLevel()).isEqualTo(Level.ERROR);
            assertThat(event.getThrown()).isNull();
            assertThat(event.getMessage().getFormattedMessage())
                    .startsWith("Could not check bans for JoiningPlayer, login refused: SQLException: ")
                    .doesNotContain("\n", "\r");
        });
    }

    @Test
    void recoversWithoutRestart() throws Exception {
        UUID banned = bannedPlayer();
        sql(BREAK_ALL);
        assertThat(login(banned).getLoginResult()).isEqualTo(Result.KICK_OTHER);
        assertThat(login(UUID.randomUUID()).getLoginResult()).isEqualTo(Result.KICK_OTHER);

        sql(REPAIR_ALL);

        assertThat(login(banned).getLoginResult()).isEqualTo(Result.KICK_BANNED);
        assertThat(login(UUID.randomUUID()).getLoginResult()).isEqualTo(Result.ALLOWED);
        assertThat(log.events).hasSize(2);
    }

    @Test
    void aFoundUuidBanStillReportsTheBanWhenTheIpLookupWouldFail() throws Exception {
        UUID banned = bannedPlayer();
        sql(BREAK_IP);

        var login = login(banned);

        assertThat(login.getLoginResult()).isEqualTo(Result.KICK_BANNED);
        assertThat(text(login)).contains("You have been banned", "UUID reason");
        assertThat(log.events).isEmpty();
    }

    @Test
    void keepsAnotherPluginsRefusal() throws Exception {
        sql(BREAK_ALL);
        var login = event(UUID.randomUUID());
        login.disallow(Result.KICK_WHITELIST, Component.text("Not on the list"));

        call(login);

        assertThat(login.getLoginResult()).isEqualTo(Result.KICK_WHITELIST);
        assertThat(text(login)).isEqualTo("Not on the list");
        assertThat(log.events).hasSize(1);
    }

    @Test
    void doesNotQueryWhenBansAreDisabled() throws Exception {
        config.setBanEnabled(false);
        sql(BREAK_ALL);

        assertThat(login(UUID.randomUUID()).getLoginResult()).isEqualTo(Result.ALLOWED);
        assertThat(log.events).isEmpty();
    }

    private UUID bannedPlayer() {
        UUID player = UUID.randomUUID();
        assertThat(bans.banPlayer(player, "JoiningPlayer", "UUID reason", null, "ProbeAdmin"))
                .isEqualTo(BanService.BanResult.SUCCESS);
        return player;
    }

    private AsyncPlayerPreLoginEvent login(UUID player) throws Exception {
        var event = event(player);
        call(event);
        return event;
    }

    private static AsyncPlayerPreLoginEvent event(UUID player) throws Exception {
        return new AsyncPlayerPreLoginEvent("JoiningPlayer", InetAddress.getByName(ADDRESS), player);
    }

    private static void call(AsyncPlayerPreLoginEvent event) {
        CompletableFuture.runAsync(event::callEvent).join();
    }

    private static String text(AsyncPlayerPreLoginEvent login) {
        return PlainTextComponentSerializer.plainText().serialize(login.kickMessage());
    }

    private void sql(String statement) throws SQLException {
        try (var connection = database.getConnection(); var sql = connection.createStatement()) {
            sql.execute(statement);
        }
    }

    private static final class Captured extends AbstractAppender {
        private final List<LogEvent> events = new CopyOnWriteArrayList<>();

        private Captured() {
            super("ban-lookup-failure", null, null, true, Property.EMPTY_ARRAY);
        }

        @Override
        public void append(LogEvent event) {
            events.add(event.toImmutable());
        }
    }
}
