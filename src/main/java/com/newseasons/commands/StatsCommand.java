/*
 * Decompiled with CFR 0.152.
 */
package com.newseasons.commands;

import com.newseasons.NewSeasonsPlugin;
import com.newseasons.managers.PlayerStatsManager;
import com.newseasons.models.Season;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

public class StatsCommand
implements CommandExecutor {
    private final NewSeasonsPlugin plugin;

    public StatsCommand(NewSeasonsPlugin newSeasonsPlugin) {
        this.plugin = newSeasonsPlugin;
    }

    @Override
    public boolean onCommand(CommandSender commandSender, Command command, String string, String[] stringArray) {
        String string2;
        if (!(commandSender instanceof Player)) {
            commandSender.sendMessage("\u00a7cThis command can only be used by players!");
            return true;
        }
        Player player = (Player)commandSender;
        PlayerStatsManager playerStatsManager = this.plugin.getPlayerStatsManager();
        if (stringArray.length == 0) {
            this.showPlayerStats(player, playerStatsManager);
            return true;
        }
        switch (string2 = stringArray[0].toLowerCase()) {
            case "achievements": {
                this.showAchievements(player, playerStatsManager);
                break;
            }
            case "season": {
                if (stringArray.length < 2) {
                    player.sendMessage("\u00a7cUsage: /stats season <spring/summer/fall/winter>");
                    return true;
                }
                Season season = Season.fromString(stringArray[1]);
                if (season == null) {
                    player.sendMessage("\u00a7cInvalid season! Use: spring, summer, fall, or winter");
                    return true;
                }
                this.showSeasonStats(player, playerStatsManager, season);
                break;
            }
            case "top": {
                if (stringArray.length < 3) {
                    player.sendMessage("\u00a7cUsage: /stats top <survival/travel/farming/achievements> <season>");
                    return true;
                }
                String string3 = stringArray[1];
                Season season = Season.fromString(stringArray[2]);
                if (season == null && !stringArray[2].equalsIgnoreCase("all")) {
                    player.sendMessage("\u00a7cInvalid season! Use: spring, summer, fall, winter, or all");
                    return true;
                }
                this.showTopPlayers(player, playerStatsManager, string3, season);
                break;
            }
            default: {
                this.showHelp(player);
            }
        }
        return true;
    }

    private void showPlayerStats(Player player, PlayerStatsManager playerStatsManager) {
        PlayerStatsManager.PlayerSeasonalStats playerSeasonalStats = playerStatsManager.getPlayerStats(player);
        Season season = this.plugin.getSeasonManager().getSeasonData(player.getWorld()).getCurrentSeason();
        player.sendMessage("\u00a78\u00a7m                                    ");
        player.sendMessage("\u00a76\u00a7lYour Seasonal Statistics");
        player.sendMessage("");
        String string = season.getColor();
        player.sendMessage("\u00a77Current Season: " + string + season.getDisplayName());
        player.sendMessage("\u00a77Survival Time: \u00a7f" + this.formatTime(playerSeasonalStats.getSurvivalTime(season)));
        player.sendMessage("\u00a77Distance Traveled: \u00a7f" + String.format("%.1f blocks", playerSeasonalStats.getDistanceTraveled(season)));
        player.sendMessage("\u00a77Crops Planted: \u00a7f" + playerSeasonalStats.getCropsPlanted(season));
        player.sendMessage("\u00a77Crops Harvested: \u00a7f" + playerSeasonalStats.getCropsHarvested(season));
        player.sendMessage("");
        player.sendMessage("\u00a7e\u00a7lOverall Statistics:");
        player.sendMessage("\u00a77Total Achievements: \u00a7f" + playerSeasonalStats.getTotalAchievements());
        player.sendMessage("\u00a77Favorite Season: " + playerSeasonalStats.getFavoriteSeason().getColor() + playerSeasonalStats.getFavoriteSeason().getDisplayName());
        player.sendMessage("\u00a77Total Blocks Placed: \u00a7f" + playerSeasonalStats.getTotalBlocksPlaced());
        if (playerSeasonalStats.getColdTime() > 0 || playerSeasonalStats.getHotTime() > 0) {
            player.sendMessage("");
            player.sendMessage("\u00a7b\u00a7lTemperature Records:");
            if (playerSeasonalStats.getColdTime() > 0) {
                player.sendMessage("\u00a77Time in Extreme Cold: \u00a7f" + this.formatTime(playerSeasonalStats.getColdTime()));
            }
            if (playerSeasonalStats.getHotTime() > 0) {
                player.sendMessage("\u00a77Time in Extreme Heat: \u00a7f" + this.formatTime(playerSeasonalStats.getHotTime()));
            }
        }
        player.sendMessage("");
        player.sendMessage("\u00a77Use \u00a7e/stats achievements \u00a77to view your achievements");
        player.sendMessage("\u00a77Use \u00a7e/stats season <name> \u00a77for season-specific stats");
        player.sendMessage("\u00a78\u00a7m                                    ");
    }

    private void showAchievements(Player player, PlayerStatsManager playerStatsManager) {
        PlayerStatsManager.PlayerSeasonalStats playerSeasonalStats = playerStatsManager.getPlayerStats(player);
        Map<String, PlayerStatsManager.SeasonalAchievement> map = playerStatsManager.getAchievements();
        Map<String, Long> map2 = playerSeasonalStats.getAchievements();
        player.sendMessage("\u00a78\u00a7m                                    ");
        player.sendMessage("\u00a76\u00a7lSeasonal Achievements");
        player.sendMessage("\u00a77Progress: \u00a7e" + map2.size() + "\u00a77/\u00a7e" + map.size());
        player.sendMessage("");
        HashMap<String, List<String>> hashMap = new HashMap<String, List<String>>();
        for (Map.Entry<String, PlayerStatsManager.SeasonalAchievement> entry : map.entrySet()) {
            String achievementKey = entry.getKey();
            String category = entry.getValue().getCategory();
            hashMap.computeIfAbsent(category, key -> new ArrayList<String>()).add(achievementKey);
        }
        for (Map.Entry<String, List<String>> entry : hashMap.entrySet()) {
            String category = entry.getKey();
            player.sendMessage("\u00a7e\u00a7l" + category.toUpperCase() + ":");
            for (String string3 : entry.getValue()) {
                PlayerStatsManager.SeasonalAchievement seasonalAchievement = map.get(string3);
                boolean bl = map2.containsKey(string3);
                String string4 = bl ? "\u00a7a\u2713" : "\u00a77\u2717";
                String string5 = bl ? "\u00a7a" + seasonalAchievement.getName() : "\u00a77" + seasonalAchievement.getName();
                player.sendMessage("  " + string4 + " " + string5);
                if (bl) {
                    long l = map2.get(string3);
                    SimpleDateFormat simpleDateFormat = new SimpleDateFormat("MM/dd/yyyy");
                    player.sendMessage("    \u00a78Unlocked: " + simpleDateFormat.format(new Date(l)));
                    continue;
                }
                player.sendMessage("    \u00a78" + seasonalAchievement.getDescription());
            }
            player.sendMessage("");
        }
        player.sendMessage("\u00a78\u00a7m                                    ");
    }

    private void showSeasonStats(Player player, PlayerStatsManager playerStatsManager, Season season) {
        Map<Material, Integer> map;
        PlayerStatsManager.PlayerSeasonalStats playerSeasonalStats = playerStatsManager.getPlayerStats(player);
        player.sendMessage("\u00a78\u00a7m                                    ");
        player.sendMessage(season.getColor() + "\u00a7l" + season.getDisplayName() + " Statistics");
        player.sendMessage("");
        player.sendMessage("\u00a77Survival Time: \u00a7f" + this.formatTime(playerSeasonalStats.getSurvivalTime(season)));
        player.sendMessage("\u00a77Distance Traveled: \u00a7f" + String.format("%.1f blocks", playerSeasonalStats.getDistanceTraveled(season)));
        player.sendMessage("\u00a77Blocks Placed: \u00a7f" + playerSeasonalStats.getBlocksPlaced(season));
        player.sendMessage("");
        player.sendMessage("\u00a7a\u00a7lFarming:");
        player.sendMessage("\u00a77Crops Planted: \u00a7f" + playerSeasonalStats.getCropsPlanted(season));
        player.sendMessage("\u00a77Crops Harvested: \u00a7f" + playerSeasonalStats.getCropsHarvested(season));
        player.sendMessage("");
        int n = playerSeasonalStats.getMobsKilledMap(season).values().stream().mapToInt(Integer::intValue).sum();
        if (n > 0) {
            player.sendMessage("\u00a7c\u00a7lCombat:");
            player.sendMessage("\u00a77Total Mobs Killed: \u00a7f" + n);
            playerSeasonalStats.getMobsKilledMap(season).entrySet().stream().sorted(Map.Entry.<EntityType, Integer>comparingByValue().reversed()).limit(3L).forEach(entry -> {
                Object object = ((EntityType)entry.getKey()).name().toLowerCase().replace("_", " ");
                object = ((String)object).substring(0, 1).toUpperCase() + ((String)object).substring(1);
                player.sendMessage("\u00a77  " + (String)object + ": \u00a7f" + String.valueOf(entry.getValue()));
            });
            player.sendMessage("");
        }
        if (!(map = playerSeasonalStats.getBlocksPlacedMap(season)).isEmpty()) {
            player.sendMessage("\u00a7e\u00a7lBuilding:");
            player.sendMessage("\u00a77Total Blocks: \u00a7f" + playerSeasonalStats.getBlocksPlaced(season));
            map.entrySet().stream().sorted(Map.Entry.<Material, Integer>comparingByValue().reversed()).limit(3L).forEach(entry -> {
                Object object = ((Material)entry.getKey()).name().toLowerCase().replace("_", " ");
                object = ((String)object).substring(0, 1).toUpperCase() + ((String)object).substring(1);
                player.sendMessage("\u00a77  " + (String)object + ": \u00a7f" + String.valueOf(entry.getValue()));
            });
        }
        player.sendMessage("\u00a78\u00a7m                                    ");
    }

    private void showTopPlayers(Player player, PlayerStatsManager playerStatsManager, String string, Season season) {
        List<String> list = playerStatsManager.getTopPlayers(string, season);
        String string2 = season != null ? season.getDisplayName() : "All Seasons";
        String string3 = string.substring(0, 1).toUpperCase() + string.substring(1);
        player.sendMessage("\u00a78\u00a7m                                    ");
        player.sendMessage("\u00a76\u00a7lTop Players - " + string3 + " (" + string2 + ")");
        player.sendMessage("");
        if (list.isEmpty()) {
            player.sendMessage("\u00a77No data available for this category.");
        } else {
            for (int i = 0; i < list.size(); ++i) {
                Object object = "\u00a77" + (i + 1) + ". ";
                if (i == 0) {
                    object = "\u00a76\ud83e\udd47 ";
                } else if (i == 1) {
                    object = "\u00a77\ud83e\udd48 ";
                } else if (i == 2) {
                    object = "\u00a7c\ud83e\udd49 ";
                }
                player.sendMessage((String)object + "\u00a7f" + list.get(i));
            }
        }
        player.sendMessage("\u00a78\u00a7m                                    ");
    }

    private void showHelp(Player player) {
        player.sendMessage("\u00a78\u00a7m                                    ");
        player.sendMessage("\u00a76\u00a7lSeasonal Statistics Commands");
        player.sendMessage("");
        player.sendMessage("\u00a7e/stats \u00a77- Show your overall statistics");
        player.sendMessage("\u00a7e/stats achievements \u00a77- View your achievements");
        player.sendMessage("\u00a7e/stats season <name> \u00a77- Show season-specific stats");
        player.sendMessage("\u00a7e/stats top <type> <season> \u00a77- Show leaderboards");
        player.sendMessage("");
        player.sendMessage("\u00a77Available stat types: \u00a7esurvival, travel, farming, achievements");
        player.sendMessage("\u00a77Available seasons: \u00a7espring, summer, fall, winter, all");
        player.sendMessage("\u00a78\u00a7m                                    ");
    }

    private String formatTime(int n) {
        if (n < 60) {
            return n + "s";
        }
        if (n < 3600) {
            int n2 = n / 60;
            int n3 = n % 60;
            return n2 + "m " + n3 + "s";
        }
        int n4 = n / 3600;
        int n5 = n % 3600 / 60;
        return n4 + "h " + n5 + "m";
    }
}

