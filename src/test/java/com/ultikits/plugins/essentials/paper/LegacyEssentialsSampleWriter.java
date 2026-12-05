package com.ultikits.plugins.essentials.paper;

import com.ultikits.ultitools.UltiTools;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.plugin.java.JavaPlugin;

public final class LegacyEssentialsSampleWriter extends JavaPlugin {
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof ConsoleCommandSender) || args.length != 0) {
            return false;
        }
        var framework = (UltiTools) getServer().getPluginManager().getPlugin("UltiTools");
        var module = framework.getPluginManager().getPluginList().stream()
                .filter(candidate -> candidate.getPluginName().equals("UltiEssentials")).findFirst().orElseThrow();
        try {
            int rows = LegacyEssentialsRows.write(module);
            int fields = LegacyEssentialsRows.verify(module);
            sender.sendMessage("Wrote " + rows + " legacy rows and read back " + fields + " fields");
        } catch (ReflectiveOperationException | AssertionError failure) {
            throw new IllegalStateException("Cannot create the legacy Essentials fixture", failure);
        }
        return true;
    }
}
