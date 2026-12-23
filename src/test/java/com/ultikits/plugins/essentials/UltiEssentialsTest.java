package com.ultikits.plugins.essentials;

import com.ultikits.plugins.essentials.service.EntityIdBackfillService;
import com.ultikits.plugins.essentials.service.NamePrefixService;
import com.ultikits.plugins.essentials.service.ScheduledCommandService;
import com.ultikits.plugins.essentials.service.ScoreboardService;
import com.ultikits.plugins.essentials.service.TeleportService;
import com.ultikits.plugins.essentials.service.TpaService;
import com.ultikits.ultitools.abstracts.ReloadReport;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.context.SimpleContainer;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * The module's main class, constructed the way a server constructs it -- from a module jar holding
 * its {@code plugin.yml} -- and driven through its lifecycle hooks: enabling repairs stored primary
 * keys, a reload restarts the three task-owning services, and an unload shuts every service down
 * (UltiKits/UltiEssentials#21).
 */
@DisplayName("UltiEssentials main class lifecycle (#21)")
@Timeout(value = 30, unit = TimeUnit.SECONDS)
@UltiToolsTest(UltiEssentials.class)
class UltiEssentialsTest {

    @Autowired
    private UltiEssentials plugin;
    private SimpleContainer originalContainer;
    private SimpleContainer container;

    @BeforeEach
    void setUp() {
        originalContainer = (SimpleContainer) plugin.getBeanRegistry();
        container = new SimpleContainer();
        container.registerType(EntityIdBackfillService.class, mock(EntityIdBackfillService.class));
        container.registerType(ScheduledCommandService.class, mock(ScheduledCommandService.class));
        container.registerType(ScoreboardService.class, mock(ScoreboardService.class));
        container.registerType(NamePrefixService.class, mock(NamePrefixService.class));
        container.registerType(TeleportService.class, mock(TeleportService.class));
        container.registerType(TpaService.class, mock(TpaService.class));
        plugin.setContext(container);
    }

    @AfterEach
    void tearDown() {
        plugin.setContext(originalContainer);
    }

    @Test
    @DisplayName("The module is constructed from its plugin.yml, named and versioned as that file says")
    void constructedFromItsPluginYml() {
        assertThat(plugin.getPluginName()).isEqualTo("UltiEssentials");
        assertThat(plugin.getMainClass()).isEqualTo("com.ultikits.plugins.essentials.UltiEssentials");
    }

    @Test
    @DisplayName("Enabling reports success and repairs stored primary keys")
    void registerSelfRepairsStoredKeys() {
        assertThat(plugin.registerSelf()).isTrue();

        verify(container.getBean(EntityIdBackfillService.class)).run();
    }

    @Test
    @DisplayName("A reload restarts the scheduled-command, scoreboard and name-prefix services")
    void onReloadRestartsTheTaskServices() {
        plugin.onReload(new ReloadReport());

        verify(container.getBean(ScheduledCommandService.class)).reload();
        verify(container.getBean(ScoreboardService.class)).reload();
        verify(container.getBean(NamePrefixService.class)).reload();
    }

    @Test
    @DisplayName("An unload shuts every service down")
    void onUnregisterShutsEveryServiceDown() {
        plugin.onUnregister();

        verify(container.getBean(ScheduledCommandService.class)).shutdown();
        verify(container.getBean(ScoreboardService.class)).shutdown();
        verify(container.getBean(NamePrefixService.class)).shutdown();
        verify(container.getBean(TeleportService.class)).shutdown();
        verify(container.getBean(TpaService.class)).shutdown();
    }
}
