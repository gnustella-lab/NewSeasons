/*
 * Decompiled with CFR 0.152.
 */
package com.newseasons.managers;

import com.newseasons.NewSeasonsPlugin;
import com.newseasons.models.Season;
import com.newseasons.models.SeasonData;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.scheduler.BukkitRunnable;

public class SeasonManager {
    private final NewSeasonsPlugin plugin;
    private final Map<String, SeasonData> worldSeasons;
    private final Map<String, Long> lastCheckedTime;
    private final File dataFile;
    private FileConfiguration dataConfig;
    private final FileConfiguration weatherConfig;
    private final Random random;

    public SeasonManager(NewSeasonsPlugin newSeasonsPlugin) {
        this.plugin = newSeasonsPlugin;
        this.worldSeasons = new HashMap<String, SeasonData>();
        this.lastCheckedTime = new HashMap<String, Long>();
        this.dataFile = new File(newSeasonsPlugin.getDataFolder(), "seasons.yml");
        this.weatherConfig = YamlConfiguration.loadConfiguration(new File(newSeasonsPlugin.getDataFolder(), "weather.yml"));
        this.random = new Random();
        this.loadData();
    }

    public void startSeasonTick() {
        new BukkitRunnable(){

            @Override
            public void run() {
                for (World world : SeasonManager.this.plugin.getServer().getWorlds()) {
                    long l;
                    long l2;
                    SeasonData seasonData;
                    if (!SeasonManager.this.plugin.isWorldEnabled(world) || !(seasonData = SeasonManager.this.getSeasonData(world)).isEnabled() || (l2 = world.getFullTime()) - (l = SeasonManager.this.lastCheckedTime.getOrDefault(world.getName(), 0L).longValue()) < 24000L) continue;
                    Season previousSeason = seasonData.getCurrentSeason();
                    seasonData.advanceDay();
                    SeasonManager.this.playTransitionIfNeeded(world, previousSeason, seasonData.getCurrentSeason());
                    SeasonManager.this.applySeasonEffects(world, seasonData);
                    SeasonManager.this.lastCheckedTime.put(world.getName(), l2);
                    SeasonManager.this.saveData();
                }
            }
        }.runTaskTimer(this.plugin, 0L, 20L);
        new BukkitRunnable(){

            @Override
            public void run() {
                for (World world : SeasonManager.this.plugin.getServer().getWorlds()) {
                    SeasonData seasonData;
                    if (!SeasonManager.this.plugin.isWorldEnabled(world) || !(seasonData = SeasonManager.this.getSeasonData(world)).isEnabled()) continue;
                    Season season = seasonData.getCurrentSeason();
                    if (season == Season.WINTER) {
                        SeasonManager.this.freezeWaterInWorld(world);
                        continue;
                    }
                    if (season != Season.SPRING) continue;
                    SeasonManager.this.meltIceInWorld(world);
                }
            }
        }.runTaskTimer(this.plugin, 100L, 200L);
    }

    public void setSeason(World world, Season season) {
        SeasonData seasonData = this.getSeasonData(world);
        Season previousSeason = seasonData.getCurrentSeason();
        seasonData.setCurrentSeason(season);
        seasonData.setCurrentDayInSeason(1);
        this.playTransitionIfNeeded(world, previousSeason, season);
        this.applySeasonEffects(world, seasonData);
        this.saveData();
    }

    public void nextSeason(World world) {
        SeasonData seasonData = this.getSeasonData(world);
        Season previousSeason = seasonData.getCurrentSeason();
        seasonData.setCurrentSeason(seasonData.getCurrentSeason().next());
        seasonData.setCurrentDayInSeason(1);
        this.playTransitionIfNeeded(world, previousSeason, seasonData.getCurrentSeason());
        this.applySeasonEffects(world, seasonData);
        this.saveData();
    }

    public void setDate(World world, int n, int n2, int n3) {
        SeasonData seasonData = this.getSeasonData(world);
        seasonData.setDay(n);
        seasonData.setMonth(n2);
        seasonData.setYear(n3);
        if (n2 >= 3 && n2 <= 5) {
            seasonData.setCurrentSeason(Season.SPRING);
        } else if (n2 >= 6 && n2 <= 8) {
            seasonData.setCurrentSeason(Season.SUMMER);
        } else if (n2 >= 9 && n2 <= 11) {
            seasonData.setCurrentSeason(Season.FALL);
        } else {
            seasonData.setCurrentSeason(Season.WINTER);
        }
        this.saveData();
    }

    public void disableSeasons(World world) {
        SeasonData seasonData = this.getSeasonData(world);
        seasonData.setEnabled(false);
        this.saveData();
    }

    public void toggleTemperature(World world) {
        SeasonData seasonData = this.getSeasonData(world);
        seasonData.setTemperatureEnabled(!seasonData.isTemperatureEnabled());
        this.saveData();
    }

    private void applySeasonEffects(World world, SeasonData seasonData) {
        Season season = seasonData.getCurrentSeason();
        this.plugin.getBiomeColorManager().updateBiomeColors(world, season);
        this.updateWeather(world, season);
    }

    private void playTransitionIfNeeded(World world, Season previousSeason, Season currentSeason) {
        if (previousSeason == currentSeason || this.plugin.getSeasonalEffectsManager() == null || !this.plugin.getConfig().getBoolean("effects.enable-season-transitions", true)) {
            return;
        }
        this.plugin.getSeasonalEffectsManager().playSeasonTransitionEffect(world, previousSeason, currentSeason);
    }

    private void updateWeather(World world, Season season) {
        int precipitationChance = this.weatherConfig.getInt("chanceOfPrecipitation." + season.name(), this.defaultPrecipitationChance(season));
        if (this.random.nextInt(100) < precipitationChance) {
            world.setStorm(true);
            world.setWeatherDuration(this.plugin.getConfig().getInt("weather.storm-duration-min", 3000) + this.random.nextInt(this.plugin.getConfig().getInt("weather.storm-duration-random", 5000)));
            world.setThundering(season == Season.SUMMER && this.random.nextDouble() < this.plugin.getConfig().getDouble("weather.summer-thunder-chance", 0.15));
            return;
        }
        if (world.hasStorm() && this.random.nextInt(100) >= precipitationChance) {
            world.setStorm(false);
            world.setThundering(false);
            world.setClearWeatherDuration(this.plugin.getConfig().getInt("weather.clear-duration", 12000));
        }
    }

    private int defaultPrecipitationChance(Season season) {
        switch (season) {
            case SPRING: {
                return 60;
            }
            case SUMMER: {
                return 10;
            }
            case FALL: {
                return 50;
            }
            case WINTER: {
                return 80;
            }
        }
        return 30;
    }

    private void freezeWaterInWorld(World world) {
        Chunk[] chunkArray = world.getLoadedChunks();
        if (chunkArray.length == 0) {
            return;
        }
        int n = Math.min(5, chunkArray.length);
        for (int i = 0; i < n; ++i) {
            Chunk chunk = chunkArray[this.random.nextInt(chunkArray.length)];
            for (int j = 0; j < 10; ++j) {
                Block block;
                int n2;
                int n3;
                int n4 = (chunk.getX() << 4) + this.random.nextInt(16);
                Block block2 = world.getBlockAt(n4, n3 = world.getHighestBlockYAt(n4, n2 = (chunk.getZ() << 4) + this.random.nextInt(16)), n2);
                if (block2.getType() != Material.WATER || !this.plugin.getBiomeColorManager().shouldFreezeInWinter(block2.getBiome()) || (block = block2.getRelative(0, 1, 0)).getType() != Material.AIR || block2.getLightFromSky() <= 10) continue;
                block2.setType(Material.ICE);
            }
        }
    }

    private void meltIceInWorld(World world) {
        Chunk[] chunkArray = world.getLoadedChunks();
        if (chunkArray.length == 0) {
            return;
        }
        int n = Math.min(3, chunkArray.length);
        for (int i = 0; i < n; ++i) {
            Chunk chunk = chunkArray[this.random.nextInt(chunkArray.length)];
            for (int j = 0; j < 5; ++j) {
                Block block;
                int n2;
                int n3;
                int n4 = (chunk.getX() << 4) + this.random.nextInt(16);
                Block block2 = world.getBlockAt(n4, n3 = world.getHighestBlockYAt(n4, n2 = (chunk.getZ() << 4) + this.random.nextInt(16)), n2);
                if (block2.getType() != Material.ICE || (block = block2.getRelative(0, 1, 0)).getType() != Material.AIR || block2.getLightFromSky() <= 10) continue;
                block2.setType(Material.WATER);
            }
        }
    }

    public void restoreWorld(World world) {
        this.worldSeasons.remove(world.getName());
        this.saveData();
    }

    public void loadData() {
        if (!this.dataFile.exists()) {
            try {
                this.dataFile.createNewFile();
            }
            catch (IOException iOException) {
                iOException.printStackTrace();
            }
        }
        this.dataConfig = YamlConfiguration.loadConfiguration(this.dataFile);
        for (String string : this.dataConfig.getKeys(false)) {
            SeasonData seasonData = new SeasonData();
            try {
                String string2 = this.dataConfig.getString(string + ".season", "SPRING");
                seasonData.setCurrentSeason(Season.valueOf(string2));
            }
            catch (IllegalArgumentException illegalArgumentException) {
                this.plugin.getLogger().warning("Invalid season name in config for world " + string + ", defaulting to SPRING");
                seasonData.setCurrentSeason(Season.SPRING);
            }
            seasonData.setYear(this.dataConfig.getInt(string + ".year", 1));
            seasonData.setMonth(this.dataConfig.getInt(string + ".month", 1));
            seasonData.setDay(this.dataConfig.getInt(string + ".day", 1));
            seasonData.setCurrentDayInSeason(this.dataConfig.getInt(string + ".dayInSeason", 1));
            seasonData.setEnabled(this.dataConfig.getBoolean(string + ".enabled", true));
            seasonData.setTemperatureEnabled(this.dataConfig.getBoolean(string + ".temperatureEnabled", true));
            this.configureCalendar(seasonData);
            this.worldSeasons.put(string, seasonData);
        }
    }

    public void saveData() {
        for (Map.Entry<String, SeasonData> entry : this.worldSeasons.entrySet()) {
            String string = entry.getKey();
            SeasonData seasonData = entry.getValue();
            this.dataConfig.set(string + ".season", seasonData.getCurrentSeason().name());
            this.dataConfig.set(string + ".year", seasonData.getYear());
            this.dataConfig.set(string + ".month", seasonData.getMonth());
            this.dataConfig.set(string + ".day", seasonData.getDay());
            this.dataConfig.set(string + ".dayInSeason", seasonData.getCurrentDayInSeason());
            this.dataConfig.set(string + ".enabled", seasonData.isEnabled());
            this.dataConfig.set(string + ".temperatureEnabled", seasonData.isTemperatureEnabled());
        }
        try {
            this.dataConfig.save(this.dataFile);
        }
        catch (IOException iOException) {
            iOException.printStackTrace();
        }
    }

    public SeasonData getSeasonData(World world) {
        return this.worldSeasons.computeIfAbsent(world.getName(), string -> {
            SeasonData seasonData = new SeasonData();
            this.configureCalendar(seasonData);
            return seasonData;
        });
    }

    private void configureCalendar(SeasonData seasonData) {
        if (this.plugin.getCalendarManager() == null) {
            return;
        }
        seasonData.setDaysPerMonth(this.plugin.getCalendarManager().getDaysInMonth(seasonData.getMonth()));
        seasonData.setDaysInSeason(this.plugin.getCalendarManager().getDaysInSeason());
    }
}

