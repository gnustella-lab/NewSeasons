/*
 * Decompiled with CFR 0.152.
 */
package com.newseasons.commands;

import com.newseasons.NewSeasonsPlugin;
import com.newseasons.models.Season;
import com.newseasons.models.SeasonData;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class NSCommand
implements CommandExecutor {
    private final NewSeasonsPlugin plugin;

    public NSCommand(NewSeasonsPlugin newSeasonsPlugin) {
        this.plugin = newSeasonsPlugin;
    }

    @Override
    public boolean onCommand(CommandSender commandSender, Command command, String string, String[] stringArray) {
        if (!(commandSender instanceof Player)) {
            commandSender.sendMessage("\u00a7cThis command can only be used by players!");
            return true;
        }
        Player player = (Player)commandSender;
        World world = player.getWorld();
        if (stringArray.length == 0) {
            this.sendHelp(player);
            return true;
        }
        switch (stringArray[0].toLowerCase()) {
            case "set": {
                if (stringArray.length < 2) {
                    player.sendMessage("\u00a7cUsage: /ns set <spring/summer/fall/winter>");
                    return true;
                }
                Season season = Season.fromString(stringArray[1]);
                if (season == null) {
                    player.sendMessage("\u00a7cInvalid season! Use: spring, summer, fall, or winter");
                    return true;
                }
                this.plugin.getSeasonManager().setSeason(world, season);
                String string2 = season.getColor();
                player.sendMessage("\u00a7aSeason changed to " + string2 + season.getDisplayName() + "\u00a7a!");
                return true;
            }
            case "setdate": {
                if (stringArray.length < 2) {
                    player.sendMessage("\u00a7cUsage: /ns setdate <dd/mm/yyyy>");
                    return true;
                }
                try {
                    String[] stringArray2 = stringArray[1].split("/");
                    if (stringArray2.length != 3) {
                        throw new IllegalArgumentException("Invalid date format");
                    }
                    int n = Integer.parseInt(stringArray2[0]);
                    int n2 = Integer.parseInt(stringArray2[1]);
                    int n3 = Integer.parseInt(stringArray2[2]);
                    if (n >= 1 && n <= 30) {
                        if (n2 >= 1 && n2 <= 12) {
                            if (n3 < 1) {
                                player.sendMessage("\u00a7cYear must be at least 1!");
                                return true;
                            }
                            this.plugin.getSeasonManager().setDate(world, n, n2, n3);
                            player.sendMessage("\u00a7aDate changed to " + n + "/" + n2 + "/" + n3 + "!");
                            return true;
                        }
                        player.sendMessage("\u00a7cMonth must be between 1 and 12!");
                        return true;
                    }
                    player.sendMessage("\u00a7cDay must be between 1 and 30!");
                    return true;
                }
                catch (Exception exception) {
                    player.sendMessage("\u00a7cInvalid date format! Use: dd/mm/yyyy (e.g., 15/06/2024)");
                    return true;
                }
            }
            case "nextseason": {
                this.plugin.getSeasonManager().nextSeason(world);
                SeasonData seasonData = this.plugin.getSeasonManager().getSeasonData(world);
                String string3 = seasonData.getCurrentSeason().getColor();
                player.sendMessage("\u00a7aSeason advanced to " + string3 + seasonData.getCurrentSeason().getDisplayName() + "\u00a7a!");
                return true;
            }
            case "disable": {
                this.plugin.getSeasonManager().disableSeasons(world);
                player.sendMessage("\u00a7cSeasons disabled in this world!");
                return true;
            }
            case "restoreworld": {
                this.plugin.getSeasonManager().restoreWorld(world);
                player.sendMessage("\u00a7aWorld restored to default state!");
                return true;
            }
            case "toggletemperature": {
                this.plugin.getSeasonManager().toggleTemperature(world);
                SeasonData seasonData = this.plugin.getSeasonManager().getSeasonData(world);
                if (seasonData.isTemperatureEnabled()) {
                    player.sendMessage("\u00a7aTemperature system enabled in this world!");
                    return true;
                }
                player.sendMessage("\u00a7cTemperature system disabled in this world!");
                return true;
            }
            case "getinfo": {
                SeasonData seasonData = this.plugin.getSeasonManager().getSeasonData(world);
                player.sendMessage("\u00a78\u00a7m                                    ");
                player.sendMessage("\u00a76\u00a7lSeason Information");
                player.sendMessage("");
                String string4 = seasonData.getCurrentSeason().getColor();
                player.sendMessage("\u00a77Current Season: " + string4 + seasonData.getCurrentSeason().getDisplayName());
                int n = seasonData.getDay();
                player.sendMessage("\u00a77Date: \u00a7f" + n + "/" + seasonData.getMonth() + "/" + seasonData.getYear());
                n = seasonData.getCurrentDayInSeason();
                player.sendMessage("\u00a77Day in Season: \u00a7f" + n + "/" + seasonData.getDaysInSeason());
                n = seasonData.getDaysUntilNextSeason();
                player.sendMessage("\u00a77Days until next season: \u00a7f" + n);
                string4 = seasonData.isEnabled() ? "\u00a7aYes" : "\u00a7cNo";
                player.sendMessage("\u00a77Seasons Enabled: " + string4);
                player.sendMessage("\u00a77Temperature Enabled: " + (seasonData.isTemperatureEnabled() ? "\u00a7aYes" : "\u00a7cNo"));
                player.sendMessage("\u00a78\u00a7m                                    ");
                return true;
            }
            case "install": {
                if (stringArray.length < 2) {
                    player.sendMessage("\u00a7cUsage: /ns install <generator>");
                    player.sendMessage("\u00a77Available generators: terralith");
                    return true;
                }
                String string5 = stringArray[1].toLowerCase();
                if (string5.equals("terralith")) {
                    int installed = this.installTerralithFiles();
                    player.sendMessage("\u00a7aInstalled " + installed + " Terralith biome configuration files.");
                    player.sendMessage("\u00a77Restart the server or reload the plugin to apply biome temperature rules.");
                    return true;
                }
                player.sendMessage("\u00a7cUnknown generator! Available: terralith");
                return true;
            }
        }
        this.sendHelp(player);
        return true;
    }

    private void sendHelp(Player player) {
        player.sendMessage("\u00a78\u00a7m                                    ");
        player.sendMessage("\u00a76\u00a7lNewSeasons Admin Commands");
        player.sendMessage("");
        player.sendMessage("\u00a7e/ns set <season> \u00a77- Change current season");
        player.sendMessage("\u00a7e/ns setdate <dd/mm/yyyy> \u00a77- Change date");
        player.sendMessage("\u00a7e/ns nextseason \u00a77- Advance to next season");
        player.sendMessage("\u00a7e/ns disable \u00a77- Disable seasons");
        player.sendMessage("\u00a7e/ns restoreworld \u00a77- Restore world");
        player.sendMessage("\u00a7e/ns toggletemperature \u00a77- Toggle temperature");
        player.sendMessage("\u00a7e/ns getinfo \u00a77- Display season info");
        player.sendMessage("\u00a7e/ns install <generator> \u00a77- Install biome files");
        player.sendMessage("\u00a7e/ns help \u00a77- Show this message");
        player.sendMessage("\u00a78\u00a7m                                    ");
    }

    private int installTerralithFiles() {
        String[] files = new String[]{"badlands_deserts.yml", "forests.yml", "jungles.yml", "oceans_beaches.yml", "plains_meadows.yml", "rivers_shores.yml", "savannas_hills.yml", "swamps_mangroves.yml", "taigas_snowy.yml"};
        File targetFolder = new File(this.plugin.getDataFolder(), "biomeConfiguration");
        targetFolder.mkdirs();
        int installed = 0;
        for (String file : files) {
            String resourcePath = "terralith configuration/biomeConfiguration/" + file;
            try (InputStream inputStream = this.plugin.getResource(resourcePath);){
                if (inputStream == null) continue;
                Files.copy(inputStream, new File(targetFolder, file).toPath(), StandardCopyOption.REPLACE_EXISTING);
                ++installed;
            }
            catch (IOException exception) {
                this.plugin.getLogger().warning("Could not install Terralith biome file " + file + ": " + exception.getMessage());
            }
        }
        return installed;
    }
}

