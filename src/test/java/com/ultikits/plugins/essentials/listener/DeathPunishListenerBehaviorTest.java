package com.ultikits.plugins.essentials.listener;

import com.ultikits.plugins.essentials.UltiEssentials;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(UltiEssentials.class)
class DeathPunishListenerBehaviorTest {
    @Autowired
    private UltiEssentials module;
    @Autowired
    private EssentialsConfig config;
    @Autowired
    private Messages messages;

    private ServerMock server;
    private PlayerMock player;

    @BeforeEach
    void enableDeathPunishment(ServerMock server) {
        this.server = server;
        config.setDeathPunishEnabled(true);
        config.setDeathPunishWorldWhitelist(List.of());
        config.setDeathPunishMoneyEnabled(false);
        config.setDeathPunishExpEnabled(false);
        config.setDeathPunishCommandEnabled(false);
        config.setDeathPunishItemDropEnabled(false);
        config.setDeathPunishItemDropChance(100.0);
        config.setDeathPunishItemWhitelist(List.of());
        config.setDeathPunishKeepOtherItems(false);
        player = server.addPlayer();
        player.setLocale(Locale.ENGLISH);
        player.setTotalExperience(1000);
        while (player.nextComponentMessage() != null) { }
    }

    @AfterEach
    void disconnectPlayer() {
        player.disconnect();
    }

    @ParameterizedTest
    @CsvSource({"en, Death penalty: 1 items dropped", "zh, 死亡惩罚: 1件物品掉落"})
    void reportsTheDropCountInThePlayersLanguage(String language, String summary) {
        config.setDeathPunishItemDropEnabled(true);
        player.setLocale(Locale.forLanguageTag(language));

        var event = death(0, new ItemStack(Material.STONE));

        assertThat(event.getDrops()).containsExactly(new ItemStack(Material.STONE));
        assertThat(event.getItemsToKeep()).isEmpty();
        var reply = player.nextComponentMessage();
        assertThat(reply).isEqualTo(Component.text().append(
                messages.render(messages.key("essentials.deathpunish.prefix"), player).color(NamedTextColor.RED),
                Component.space(), messages.render(messages.key("essentials.deathpunish.items"), player,
                        Arg.number("count", 1)).color(NamedTextColor.YELLOW)).build());
        assertThat(PlainTextComponentSerializer.plainText().serialize(reply)).isEqualTo(summary);
        assertThat(player.nextComponentMessage()).isNull();
    }

    @ParameterizedTest
    @CsvSource({"0, STONE, false", "0, STONE, true", "100, DIAMOND, false", "100, DIAMOND, true"})
    void doesNotCountWhitelistedOrUnselectedItems(double chance, Material item, boolean keepOther) {
        config.setDeathPunishItemDropEnabled(true);
        config.setDeathPunishItemDropChance(chance);
        config.setDeathPunishItemWhitelist(List.of("DIAMOND"));
        config.setDeathPunishKeepOtherItems(keepOther);
        var stack = new ItemStack(item, 2);

        var event = death(0, stack);

        assertThat(event.getDrops()).containsExactlyElementsOf(keepOther ? List.of() : List.of(stack));
        assertThat(event.getItemsToKeep()).containsExactlyElementsOf(keepOther ? List.of(stack) : List.of());
        assertThat(player.nextComponentMessage()).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"disabled", "world", "permission"})
    void skipsThePenaltyWhenItsGuardsApply(String guard) {
        config.setDeathPunishItemDropEnabled(true);
        config.setDeathPunishKeepOtherItems(true);
        config.setDeathPunishItemDropChance(0);
        switch (guard) {
            case "disabled" -> config.setDeathPunishEnabled(false);
            case "world" -> config.setDeathPunishWorldWhitelist(List.of(player.getWorld().getName()));
            case "permission" -> player.addAttachment(server.getPluginManager().getPlugin("UltiTools"),
                    "ultiessentials.deathpunish.bypass", true);
            default -> throw new AssertionError(guard);
        }
        var stack = new ItemStack(Material.STONE);

        var event = death(20, stack);

        assertThat(event.getDrops()).containsExactly(stack);
        assertThat(event.getItemsToKeep()).isEmpty();
        assertThat(event.getDroppedExp()).isEqualTo(20);
        assertThat(player.nextComponentMessage()).isNull();
    }

    @ParameterizedTest
    @CsvSource({"50, 800, 300, 500", "50, 100, 0, 100", "100, 50, 0, 50"})
    void reportsOnlyTheExperienceTakenFromTheDrop(double percent, int originalDrop, int expectedDrop, int reported) {
        config.setDeathPunishExpEnabled(true);
        config.setDeathPunishExpPercent(percent);

        assertThat(death(originalDrop).getDroppedExp()).isEqualTo(expectedDrop);
        var reply = player.nextComponentMessage();
        assertThat(reply).isNotNull();
        assertThat(PlainTextComponentSerializer.plainText().serialize(reply))
                .isEqualTo("Death penalty: -" + reported + " EXP");
    }

    @Test
    void sendsNothingWhenTheDeathDropsNoExperience() {
        config.setDeathPunishExpEnabled(true);

        assertThat(death(0).getDroppedExp()).isZero();
        assertThat(player.nextComponentMessage()).isNull();
    }

    @Test
    void leavesTheExperiencePartOutWhenOnlyItemsWereTaken() {
        config.setDeathPunishExpEnabled(true);
        config.setDeathPunishItemDropEnabled(true);

        death(0, new ItemStack(Material.STONE));

        assertThat(PlainTextComponentSerializer.plainText().serialize(player.nextComponentMessage()))
                .isEqualTo("Death penalty: 1 items dropped");
    }

    @Test
    void executesBothOperatorCommandsFromDiskWithThePlayerNameSubstituted() throws Exception {
        var entries = List.of("deathprobe {PLAYER} &cCustom", "deathprobe %player% punished");
        assertCommandsFromDisk("en", "deathprobe", entries,
                player.getName() + " &cCustom", player.getName() + " punished");
    }

    @ParameterizedTest
    @CsvSource({"en, died!", "zh, 死亡了!"})
    void rendersTheHistoricalDefaultFromDiskInTheFallbackLanguage(String fallback, String expected) throws Exception {
        player.setLocale(fallback.equals("en") ? Locale.SIMPLIFIED_CHINESE : Locale.ENGLISH);
        assertCommandsFromDisk(fallback, "say", List.of("say {PLAYER} 死亡了!"), player.getName() + " " + expected);
    }

    private void assertCommandsFromDisk(String fallback, String label, List<String> entries, String... expected)
            throws Exception {
        String commandPath = "features.deathpunish.command.commands";
        Path file = Path.of(module.getResourceFolderPath(), "config", "essentials.yml");
        byte[] before = Files.readAllBytes(file);
        var framework = (JavaPlugin) server.getPluginManager().getPlugin("UltiTools");
        var frameworkConfig = framework.getConfig();
        var priorLanguage = frameworkConfig.get("language");
        var priorFallback = frameworkConfig.get("fallback-language");
        var dispatches = new ArrayList<String>();
        var commands = server.getCommandMap();
        var probe = new Command(label) {
            @Override
            public boolean execute(CommandSender sender, String alias, String[] args) {
                assertThat(sender).isSameAs(server.getConsoleSender());
                dispatches.add(String.join(" ", args));
                return true;
            }
        };
        assertThat(commands.register("probe", probe)).isTrue();
        try {
            var yaml = YamlConfiguration.loadConfiguration(file.toFile());
            yaml.set("features.deathpunish.enabled", true);
            yaml.set("features.deathpunish.world-whitelist", List.of());
            yaml.set("features.deathpunish.command.enabled", true);
            yaml.set(commandPath, entries);
            yaml.save(file.toFile());
            frameworkConfig.set("language", "auto");
            frameworkConfig.set("fallback-language", fallback);
            assertThat(server.dispatchCommand(server.getConsoleSender(), "ul reload UltiEssentials")).isTrue();

            death(0);
            assertThat(dispatches).containsExactly(expected);
            assertThat(YamlConfiguration.loadConfiguration(file.toFile()).getStringList(commandPath))
                    .containsExactlyElementsOf(entries);
        } finally {
            commands.getKnownCommands().remove(label, probe);
            commands.getKnownCommands().remove("probe:" + label, probe);
            Files.write(file, before);
            frameworkConfig.set("language", priorLanguage);
            frameworkConfig.set("fallback-language", priorFallback);
            module.reloadSelf();
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void sendsNothingWithoutAnAppliedPenalty(boolean moneyEnabledWithoutVault) {
        assertThat(server.getPluginManager().getPlugin("Vault")).isNull();
        config.setDeathPunishMoneyEnabled(moneyEnabledWithoutVault);

        assertThat(death(20).getDroppedExp()).isEqualTo(20);
        assertThat(player.nextComponentMessage()).isNull();
    }

    private PlayerDeathEvent death(int exp, ItemStack... drops) {
        var event = new PlayerDeathEvent(player, DamageSource.builder(DamageType.GENERIC).build(),
                new ArrayList<>(List.of(drops)), exp, Component.text("died"), true);
        server.getPluginManager().callEvent(event);
        return event;
    }
}
