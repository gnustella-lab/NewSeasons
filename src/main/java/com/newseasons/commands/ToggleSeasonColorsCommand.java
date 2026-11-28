/*
 * Decompiled with CFR 0.152.
 */
package com.newseasons.commands;

import com.newseasons.NewSeasonsPlugin;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class ToggleSeasonColorsCommand
implements CommandExecutor {
    private final NewSeasonsPlugin plugin;
    private final Map<UUID, Boolean> colorToggle = new HashMap<UUID, Boolean>();

    public ToggleSeasonColorsCommand(NewSeasonsPlugin newSeasonsPlugin) {
        this.plugin = newSeasonsPlugin;
    }

    @Override
    public boolean onCommand(CommandSender commandSender, Command command, String string, String[] stringArray) {
        if (!(commandSender instanceof Player)) {
            commandSender.sendMessage("\u00a7cThis command can only be used by players!");
            return true;
        }
        Player player = (Player)commandSender;
        UUID uUID = player.getUniqueId();
        boolean bl = this.colorToggle.getOrDefault(uUID, true) == false;
        this.colorToggle.put(uUID, bl);
        if (bl) {
            player.sendMessage("\u00a7aSeason colors have been \u00a7lenabled\u00a7a!");
        } else {
            player.sendMessage("\u00a7cSeason colors have been \u00a7ldisabled\u00a7c!");
        }
        return true;
    }
}

