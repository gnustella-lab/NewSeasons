/*
 * Decompiled with CFR 0.152.
 */
package com.newseasons.commands;

import com.newseasons.NewSeasonsPlugin;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class ToggleTemperatureCommand
implements CommandExecutor {
    private final NewSeasonsPlugin plugin;

    public ToggleTemperatureCommand(NewSeasonsPlugin newSeasonsPlugin) {
        this.plugin = newSeasonsPlugin;
    }

    @Override
    public boolean onCommand(CommandSender commandSender, Command command, String string, String[] stringArray) {
        if (!(commandSender instanceof Player)) {
            commandSender.sendMessage("\u00a7cThis command can only be used by players!");
            return true;
        }
        Player player = (Player)commandSender;
        this.plugin.getTemperatureManager().toggleTemperature(player);
        boolean bl = this.plugin.getTemperatureManager().isTemperatureEnabled(player);
        if (bl) {
            player.sendMessage("\u00a7aTemperature display has been \u00a7lenabled\u00a7a!");
        } else {
            player.sendMessage("\u00a7cTemperature display has been \u00a7ldisabled\u00a7c!");
        }
        return true;
    }
}

