package com.ultikits.plugins.essentials.listener;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.OfflinePlayer;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.plugin.ServicePriority;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** The money part of the death penalty, against an economy registered the way Vault registers one. */
@UltiToolsTest(UltiEssentials.class)
class DeathPunishMoneyTest {
    @Autowired
    private EssentialsConfig config;

    private ServerMock server;
    private PlayerMock player;
    private Economy economy;

    @BeforeEach
    void registerEconomy(ServerMock server) {
        this.server = server;
        var vault = server.getPluginManager().getPlugin("Vault");
        if (vault == null) {
            vault = MockBukkit.createMockPlugin("Vault");
        }
        economy = mock(Economy.class);
        when(economy.getBalance(any(OfflinePlayer.class))).thenReturn(500.0);
        when(economy.has(any(OfflinePlayer.class), anyDouble())).thenReturn(true);
        server.getServicesManager().register(Economy.class, economy, vault, ServicePriority.Normal);

        config.setDeathPunishEnabled(true);
        config.setDeathPunishWorldWhitelist(List.of());
        config.setDeathPunishMoneyEnabled(true);
        config.setDeathPunishMoneyPercent(10.0);
        config.setDeathPunishMoneyMax(1000.0);
        config.setDeathPunishItemDropEnabled(false);
        config.setDeathPunishExpEnabled(false);
        config.setDeathPunishCommandEnabled(false);
        player = server.addPlayer();
        player.setLocale(Locale.ENGLISH);
        player.setTotalExperience(1000);
        while (player.nextComponentMessage() != null) { }
    }

    @AfterEach
    void unregisterEconomy() {
        player.disconnect();
        server.getServicesManager().unregister(Economy.class, economy);
    }

    @Test
    void reportsTheMoneyWhenTheWithdrawalSucceeds() {
        economyAnswers(EconomyResponse.ResponseType.SUCCESS);

        death(0);

        verify(economy).withdrawPlayer(player, 50.0);
        assertThat(summary()).isEqualTo("Death penalty: -50.00 coins");
    }

    @Test
    void sendsNothingWhenTheEconomyRefusesTheWithdrawal() {
        economyAnswers(EconomyResponse.ResponseType.FAILURE);

        death(0);

        verify(economy).withdrawPlayer(player, 50.0);
        assertThat(player.nextComponentMessage()).isNull();
    }

    @Test
    void leavesTheMoneyPartOutWhenAnotherPenaltyApplied() {
        economyAnswers(EconomyResponse.ResponseType.FAILURE);
        config.setDeathPunishExpEnabled(true);
        config.setDeathPunishExpPercent(20.0);

        death(300);

        verify(economy).withdrawPlayer(player, 50.0);
        assertThat(summary()).isEqualTo("Death penalty: -200 EXP");
    }

    private void economyAnswers(EconomyResponse.ResponseType type) {
        when(economy.withdrawPlayer(any(OfflinePlayer.class), anyDouble()))
                .thenReturn(new EconomyResponse(0, 500, type, ""));
    }

    private String summary() {
        return PlainTextComponentSerializer.plainText().serialize(player.nextComponentMessage());
    }

    private void death(int exp) {
        server.getPluginManager().callEvent(new PlayerDeathEvent(player,
                DamageSource.builder(DamageType.GENERIC).build(), new ArrayList<>(), exp, Component.text("died"), true));
    }
}
