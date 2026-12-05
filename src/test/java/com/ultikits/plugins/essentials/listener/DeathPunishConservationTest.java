package com.ultikits.plugins.essentials.listener;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(value = UltiEssentials.class, config = {
        @ConfigOverride(module = UltiEssentials.class, entity = EssentialsConfig.class,
                key = "features.deathpunish.enabled", value = "true"),
        @ConfigOverride(module = UltiEssentials.class, entity = EssentialsConfig.class,
                key = "features.deathpunish.item.enabled", value = "true"),
        @ConfigOverride(module = UltiEssentials.class, entity = EssentialsConfig.class,
                key = "features.deathpunish.item.whitelist", value = "[SHIELD]")
})
class DeathPunishConservationTest {
    @Autowired
    private EssentialsConfig config;

    @Autowired
    private DeathPunishListener listener;

    @ParameterizedTest
    @CsvSource({"0, true, 0", "50, true, 1", "100, true, 2", "0, false, 2"})
    void ordinaryStacksAndWhitelistedEquipmentAreAccountedFor(double chance, boolean keep, int ordinaryDrops,
                                                              ServerMock server) throws ReflectiveOperationException {
        config.setDeathPunishItemDropChance(chance);
        config.setDeathPunishKeepOtherItems(keep);
        var field = DeathPunishListener.class.getDeclaredField("random");
        field.setAccessible(true);
        ((Random) field.get(listener)).setSeed(0);
        PlayerMock player = server.addPlayer();
        ItemStack first = new ItemStack(Material.STONE, 3);
        ItemStack second = first.clone();
        ItemStack whitelist = new ItemStack(Material.SHIELD);
        player.getInventory().setItem(0, first);
        player.getInventory().setItem(1, second);
        player.getInventory().setItemInOffHand(whitelist);

        List<ItemStack> vanillaDrops = new ArrayList<>(Arrays.asList(first.clone(), second.clone(), whitelist.clone()));
        PlayerDeathEvent event = new PlayerDeathEvent(player, DamageSource.builder(DamageType.GENERIC).build(),
                vanillaDrops, 0, Component.text("died"), true);
        assertThat(event.getKeepInventory()).isFalse();
        server.getPluginManager().callEvent(event);

        assertThat(amount(event.getDrops(), Material.STONE)).isEqualTo(3 * ordinaryDrops);
        assertThat(amount(event.getDrops(), Material.SHIELD)).isEqualTo(keep ? 0 : 1);
        assertThat(amount(event.getItemsToKeep(), Material.STONE)).isEqualTo(6 - 3 * ordinaryDrops);
        assertThat(amount(event.getItemsToKeep(), Material.SHIELD)).isEqualTo(keep ? 1 : 0);
        assertThat(Stream.concat(event.getDrops().stream(), event.getItemsToKeep().stream()))
                .containsExactlyInAnyOrder(first, second, whitelist);
    }

    private static int amount(List<ItemStack> inventory, Material type) {
        return inventory.stream().filter(stack -> stack.getType() == type).mapToInt(ItemStack::getAmount).sum();
    }
}
