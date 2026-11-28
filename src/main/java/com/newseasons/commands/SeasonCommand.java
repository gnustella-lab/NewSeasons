/*
 * Decompiled with CFR 0.152.
 */
package com.newseasons.commands;

import com.newseasons.NewSeasonsPlugin;
import com.newseasons.models.SeasonData;
import java.util.List;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class SeasonCommand
implements CommandExecutor {
    private final NewSeasonsPlugin plugin;

    public SeasonCommand(NewSeasonsPlugin newSeasonsPlugin) {
        this.plugin = newSeasonsPlugin;
    }

    @Override
    public boolean onCommand(CommandSender commandSender, Command command, String string, String[] stringArray) {
        List<String> list;
        if (!(commandSender instanceof Player)) {
            commandSender.sendMessage("\u00a7cThis command can only be used by players!");
            return true;
        }
        Player player = (Player)commandSender;
        SeasonData seasonData = this.plugin.getSeasonManager().getSeasonData(player.getWorld());
        player.sendMessage("\u00a78\u00a7m                                    ");
        player.sendMessage("\u00a76\u00a7lSeason Information");
        player.sendMessage("");
        String string2 = seasonData.getCurrentSeason().getColor();
        player.sendMessage("\u00a77Current Season: " + string2 + seasonData.getCurrentSeason().getDisplayName());
        int n = seasonData.getDay();
        player.sendMessage("\u00a77Date: \u00a7f" + n + "/" + seasonData.getMonth() + "/" + seasonData.getYear());
        n = seasonData.getCurrentDayInSeason();
        player.sendMessage("\u00a77Day in Season: \u00a7f" + n + "/" + seasonData.getDaysInSeason());
        player.sendMessage("\u00a77Days until next season: \u00a7f" + seasonData.getDaysUntilNextSeason());
        if (seasonData.isTemperatureEnabled() && this.plugin.getTemperatureManager().isTemperatureEnabled(player)) {
            double d = this.plugin.getTemperatureManager().getPlayerTemperature(player);
            Object[] object = new Object[]{d};
            player.sendMessage("\u00a77Current Temperature: \u00a7f" + String.format("%.1f\u00b0C", object));
        }
        if (!(list = this.plugin.getEventManager().getActiveEvents(player.getWorld().getName(), seasonData.getDay(), seasonData.getMonth())).isEmpty()) {
            player.sendMessage("");
            player.sendMessage("\u00a77Active Events:");
            for (String string3 : list) {
                player.sendMessage("  \u00a7e\u2022 \u00a7f" + string3);
            }
        }
        player.sendMessage("\u00a78\u00a7m                                    ");
        return true;
    }
}

