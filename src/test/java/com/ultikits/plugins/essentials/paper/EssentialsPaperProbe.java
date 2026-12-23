package com.ultikits.plugins.essentials.paper;

import com.ultikits.ultitools.UltiTools;
import com.ultikits.ultitools.abstracts.UltiToolsPlugin;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.Team;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Locale;
import java.util.UUID;

public final class EssentialsPaperProbe extends JavaPlugin {
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1 && args[0].equals("console")) {
            getLogger().info("EssentialsProbe armorsee start");
            boolean registered = getServer().getCommandMap().dispatch(getServer().getConsoleSender(), "armorsee");
            getLogger().info("EssentialsProbe armorsee end");
            sender.sendMessage("EssentialsProbe player-only command present: " + registered);
            return true;
        }
        try {
            if (args.length == 1 && args[0].equals("legacy")) {
                int fields = LegacyEssentialsRows.verify(essentialsModule());
                sender.sendMessage("EssentialsProbe read " + fields + " fields from four legacy Essentials SQLite rows");
                return true;
            }
            verifyDependencies();
            sender.sendMessage("EssentialsProbe rendered PlaceholderAPI prefix and withdrew 15 coins via Vault");
        } catch (Exception | AssertionError failure) {
            Throwable cause = failure;
            while (cause instanceof InvocationTargetException invocation && invocation.getCause() != null) {
                cause = invocation.getCause();
            }
            sender.sendMessage("EssentialsProbe failed: " + cause);
        }
        return true;
    }

    private UltiToolsPlugin essentialsModule() {
        var framework = (UltiTools) getServer().getPluginManager().getPlugin("UltiTools");
        return framework.getPluginManager().getPluginList().stream()
                .filter(candidate -> candidate.getPluginName().equals("UltiEssentials")).findFirst().orElseThrow();
    }

    private void verifyDependencies() throws ReflectiveOperationException {
        UltiToolsPlugin module = essentialsModule();
        var world = getServer().getWorlds().getFirst();
        var id = UUID.randomUUID();
        Player player = (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class},
                (proxy, method, arguments) -> switch (method.getName()) {
                    case "getName" -> "EssentialsProbe";
                    case "getUniqueId" -> id;
                    case "getWorld" -> world;
                    case "locale" -> Locale.US;
                    case "hasPermission" -> false;
                    case "sendMessage" -> null;
                    default -> {
                        if (!method.isDefault()) {
                            throw new UnsupportedOperationException(method.getName());
                        }
                        yield InvocationHandler.invokeDefault(proxy, method, arguments);
                    }
                });
        var expansion = new PlaceholderExpansion() {
            @Override
            public String getIdentifier() { return "ultiessentialsprobe"; }

            @Override
            public String getAuthor() { return "UltiEssentials tests"; }

            @Override
            public String getVersion() { return "1.0.0"; }

            @Override
            public String onRequest(OfflinePlayer viewer, String parameter) {
                return "prefix".equals(parameter) ? "Probe:" + viewer.getName() : null;
            }
        };
        if (!expansion.register()) {
            throw new AssertionError("PlaceholderAPI expansion failed to register");
        }

        var withdrawals = new ArrayList<Double>();
        double startingBalance = 100.0;
        Economy economy = (Economy) Proxy.newProxyInstance(Economy.class.getClassLoader(), new Class<?>[]{Economy.class},
                (proxy, method, arguments) -> switch (method.getName()) {
                    case "getName" -> "Essentials probe economy";
                    case "getBalance" -> startingBalance;
                    case "has" -> (double) arguments[1] <= startingBalance;
                    case "withdrawPlayer" -> {
                        double amount = (double) arguments[1];
                        withdrawals.add(amount);
                        yield new EconomyResponse(amount, startingBalance - amount, EconomyResponse.ResponseType.SUCCESS, null);
                    }
                    default -> throw new UnsupportedOperationException(method.getName());
                });
        var services = getServer().getServicesManager();
        try {
            services.register(Economy.class, economy, this, ServicePriority.Highest);
            var loader = module.getClass().getClassLoader();
            Class<?> prefixes = loader.loadClass("com.ultikits.plugins.essentials.service.NamePrefixService");
            Object prefixService = module.getBeanRegistry().getBean(prefixes);
            prefixes.getMethod("updatePlayer", Player.class).invoke(prefixService, player);
            Team team = getServer().getScoreboardManager().getMainScoreboard().getEntryTeam(player.getName());
            if (team == null || !team.prefix().compact().equals(Component.text("Probe:EssentialsProbe", NamedTextColor.GREEN))) {
                throw new AssertionError("PlaceholderAPI prefix was not applied to the main scoreboard");
            }
            try {
                Class<?> punish = loader.loadClass("com.ultikits.plugins.essentials.listener.DeathPunishListener");
                var event = new PlayerDeathEvent(player, DamageSource.builder(DamageType.GENERIC).build(),
                        new ArrayList<>(), 0, Component.text("Probe death"), true);
                punish.getMethod("onPlayerDeath", PlayerDeathEvent.class).invoke(module.getBeanRegistry().getBean(punish), event);
                if (!withdrawals.equals(java.util.List.of(15.0))) {
                    throw new AssertionError("Expected one 15-coin withdrawal; received " + withdrawals);
                }
            } finally {
                prefixes.getMethod("removePlayer", Player.class).invoke(prefixService, player);
            }
        } finally {
            services.unregisterAll(this);
            expansion.unregister();
        }
    }
}
