package com.ultikits.plugins.essentials.listener;

import com.ultikits.plugins.essentials.config.ConfigTextDefaults;
import com.ultikits.plugins.essentials.config.EssentialsConfig;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.annotations.EventListener;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import com.ultikits.ultitools.utils.EconomyUtils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;

import java.util.*;

/**
 * Listener for death punishment.
 *
 * @author wisdomme
 * @version 1.0.0
 */
@EventListener
public class DeathPunishListener implements Listener {
    
    @Autowired
    private EssentialsConfig config;

    @Autowired
    private Messages messages;
    
    private final Random random = new Random();
    
    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onPlayerDeath(PlayerDeathEvent event) {
        if (!config.isDeathPunishEnabled()) {
            return;
        }
        
        Player player = event.getEntity();
        
        // Check if player is in whitelisted world
        if (config.getDeathPunishWorldWhitelist().contains(player.getWorld().getName())) {
            return;
        }
        
        // Check bypass permission
        if (player.hasPermission("ultiessentials.deathpunish.bypass")) {
            return;
        }
        
        var message = Component.text().append(messages.render(messages.key("essentials.deathpunish.prefix"), player)
                .colorIfAbsent(NamedTextColor.RED));
        // Whether any penalty was applied: the summary is sent only then. (The line used to be sent
        // when the builder grew past 10 characters, which depended on the prefix's length.)
        boolean punished = false;
        
        // Money loss
        if (config.isDeathPunishMoneyEnabled() && EconomyUtils.isAvailable()) {
            double balance = EconomyUtils.getBalance(player);
            double lossPercent = config.getDeathPunishMoneyPercent();
            double maxLoss = config.getDeathPunishMoneyMax();
            
            double loss = balance * (lossPercent / 100.0);
            if (maxLoss > 0 && loss > maxLoss) {
                loss = maxLoss;
            }
            
            // The economy plugin can refuse the withdrawal: report the money only when it was taken.
            if (loss > 0 && EconomyUtils.withdraw(player, loss)) {
                message.append(Component.space()).append(messages.render(messages.key("essentials.deathpunish.money"),
                        player, Arg.number("amount", loss)).colorIfAbsent(NamedTextColor.GOLD));
                punished = true;
            }
        }
        
        // Item drop
        if (config.isDeathPunishItemDropEnabled()) {
            int dropCount = processItemDrop(event);
            if (dropCount > 0) {
                message.append(Component.space()).append(messages.render(messages.key("essentials.deathpunish.items"),
                        player, Arg.number("count", dropCount)).colorIfAbsent(NamedTextColor.YELLOW));
                punished = true;
            }
        }
        
        // Experience loss
        if (config.isDeathPunishExpEnabled()) {
            // The penalty comes out of the dropped orbs, so it can take no more than the death drops.
            int expLoss = Math.min(event.getDroppedExp(),
                    (int) (player.getTotalExperience() * (config.getDeathPunishExpPercent() / 100.0)));
            if (expLoss > 0) {
                event.setDroppedExp(event.getDroppedExp() - expLoss);
                message.append(Component.space()).append(messages.render(messages.key("essentials.deathpunish.exp"),
                        player, Arg.number("experience", expLoss)).colorIfAbsent(NamedTextColor.GREEN));
                punished = true;
            }
        }
        
        // Execute command punishment
        if (config.isDeathPunishCommandEnabled()) {
            executeCommands(player);
        }
        
        // Send message
        if (punished) {
            player.sendMessage(message.build());
        }
    }
    
    /**
     * Processes item drop punishment.
     * @return number of items dropped
     */
    private int processItemDrop(PlayerDeathEvent event) {
        double dropChance = config.getDeathPunishItemDropChance();
        List<String> whitelist = config.getDeathPunishItemWhitelist();
        boolean keepOther = config.isDeathPunishKeepOtherItems();

        int dropCount = 0;
        Iterator<ItemStack> drops = event.getDrops().iterator();
        while (drops.hasNext()) {
            ItemStack item = drops.next();
            if (item == null) {
                if (keepOther) {
                    drops.remove();
                }
                continue;
            }

            if (!whitelist.contains(item.getType().name()) && random.nextDouble() * 100 < dropChance) {
                dropCount++;
            } else if (keepOther) {
                event.getItemsToKeep().add(item);
                drops.remove();
            }
        }

        return dropCount;
    }
    
    /**
     * Executes punishment commands.
     */
    private void executeCommands(Player player) {
        List<String> commands = ConfigTextDefaults.commands(messages, "essentials.deathpunish.default_commands",
                config.getDeathPunishCommands());
        
        for (String command : commands) {
            String parsed = command.replace("{PLAYER}", player.getName())
                                   .replace("%player%", player.getName());
            
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), parsed);
        }
    }
}
