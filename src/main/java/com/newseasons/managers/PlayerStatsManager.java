/*
 * Decompiled with CFR 0.152.
 */
package com.newseasons.managers;

import com.newseasons.NewSeasonsPlugin;
import com.newseasons.models.Season;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;

public class PlayerStatsManager
implements Listener {
    private final NewSeasonsPlugin plugin;
    private final Map<UUID, PlayerSeasonalStats> playerStats;
    private final File statsFile;
    private FileConfiguration statsConfig;
    private final Map<String, SeasonalAchievement> achievements;
    private final Set<UUID> dirtyPlayers;
    private final Map<UUID, Location> lastLocations;

    public PlayerStatsManager(NewSeasonsPlugin newSeasonsPlugin) {
        this.plugin = newSeasonsPlugin;
        this.playerStats = new HashMap<UUID, PlayerSeasonalStats>();
        this.statsFile = new File(newSeasonsPlugin.getDataFolder(), "player_stats.yml");
        this.achievements = new HashMap<String, SeasonalAchievement>();
        this.dirtyPlayers = new HashSet<UUID>();
        this.lastLocations = new HashMap<UUID, Location>();
        this.initializeAchievements();
        this.loadPlayerStats();
        this.startStatsTasks();
    }

    private void startStatsTasks() {
        this.plugin.getServer().getScheduler().runTaskTimer((Plugin)this.plugin, () -> {
            if (!this.plugin.getConfig().getBoolean("general.enable-player-stats", true)) {
                return;
            }
            for (Player player : this.plugin.getServer().getOnlinePlayers()) {
                if (!this.plugin.isWorldEnabled(player.getWorld())) continue;
                this.updatePlayerSurvivalTime(player);
                this.updatePlayerTravelDistance(player);
            }
        }, 20L, 20L);
        long autosaveTicks = Math.max(20L, this.plugin.getConfig().getLong("statistics.auto-save-interval", 5L) * 1200L);
        this.plugin.getServer().getScheduler().runTaskTimer((Plugin)this.plugin, this::saveDirtyPlayerStats, autosaveTicks, autosaveTicks);
    }

    private void initializeAchievements() {
        this.achievements.put("winter_survivor", new SeasonalAchievement("Winter Survivor", "Survive 10 full days in winter", Season.WINTER, 10, "SURVIVAL"));
        this.achievements.put("summer_explorer", new SeasonalAchievement("Summer Explorer", "Walk 10,000 blocks during summer", Season.SUMMER, 10000, "TRAVEL"));
        this.achievements.put("spring_gardener", new SeasonalAchievement("Spring Gardener", "Plant 100 crops during spring", Season.SPRING, 100, "FARMING"));
        this.achievements.put("fall_harvester", new SeasonalAchievement("Fall Harvester", "Harvest 500 crops during fall", Season.FALL, 500, "FARMING"));
        this.achievements.put("ice_walker", new SeasonalAchievement("Ice Walker", "Survive temperatures below -15\u00b0C for 1 hour", Season.WINTER, 3600, "TEMPERATURE"));
        this.achievements.put("desert_nomad", new SeasonalAchievement("Desert Nomad", "Survive temperatures above 45\u00b0C for 30 minutes", Season.SUMMER, 1800, "TEMPERATURE"));
        this.achievements.put("winter_hunter", new SeasonalAchievement("Winter Hunter", "Kill 50 winter mobs", Season.WINTER, 50, "COMBAT"));
        this.achievements.put("spring_breeder", new SeasonalAchievement("Spring Breeder", "Breed 25 animals during spring", Season.SPRING, 25, "ANIMALS"));
        this.achievements.put("seasonal_builder", new SeasonalAchievement("Seasonal Builder", "Place 1000 blocks in each season", null, 4000, "BUILDING"));
        this.achievements.put("weather_resistant", new SeasonalAchievement("Weather Resistant", "Build during storms in all seasons", null, 4, "BUILDING"));
        this.achievements.put("seasonal_master", new SeasonalAchievement("Seasonal Master", "Complete 10 seasonal achievements", null, 10, "MASTER"));
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent playerJoinEvent) {
        Player player = playerJoinEvent.getPlayer();
        this.loadPlayerStats(player);
        this.lastLocations.put(player.getUniqueId(), player.getLocation().clone());
        this.plugin.getServer().getScheduler().runTaskLater((Plugin)this.plugin, () -> {
            PlayerSeasonalStats playerSeasonalStats = this.getPlayerStats(player);
            if (playerSeasonalStats.getTotalAchievements() > 0) {
                player.sendMessage("\u00a76\u00a7lSeasonal Stats:");
                player.sendMessage("\u00a77Achievements: \u00a7e" + playerSeasonalStats.getTotalAchievements());
                player.sendMessage("\u00a77Favorite Season: \u00a7e" + playerSeasonalStats.getFavoriteSeason().getColor() + playerSeasonalStats.getFavoriteSeason().getDisplayName());
            }
        }, 20L);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent playerQuitEvent) {
        this.savePlayerStats(playerQuitEvent.getPlayer());
        this.lastLocations.remove(playerQuitEvent.getPlayer().getUniqueId());
        this.dirtyPlayers.remove(playerQuitEvent.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent blockBreakEvent) {
        Player player = blockBreakEvent.getPlayer();
        Season season = this.getCurrentSeason(player);
        PlayerSeasonalStats playerSeasonalStats = this.getPlayerStats(player);
        Material material = blockBreakEvent.getBlock().getType();
        playerSeasonalStats.incrementBlocksBroken(season, material);
        if (this.isCropBlock(material)) {
            playerSeasonalStats.incrementCropsHarvested(season);
            this.checkAchievement(player, "fall_harvester", playerSeasonalStats.getCropsHarvested(Season.FALL));
        }
        this.markDirty(player);
    }

    @EventHandler
    public void onBlockPlace(BlockPlaceEvent blockPlaceEvent) {
        int n;
        Player player = blockPlaceEvent.getPlayer();
        Season season = this.getCurrentSeason(player);
        PlayerSeasonalStats playerSeasonalStats = this.getPlayerStats(player);
        Material material = blockPlaceEvent.getBlock().getType();
        playerSeasonalStats.incrementBlocksPlaced(season, material);
        if (this.isSeedBlock(material)) {
            playerSeasonalStats.incrementCropsPlanted(season);
            this.checkAchievement(player, "spring_gardener", playerSeasonalStats.getCropsPlanted(Season.SPRING));
        }
        if ((n = playerSeasonalStats.getTotalBlocksPlaced()) > 0 && n % 1000 == 0) {
            this.checkSeasonalBuildingAchievement(player, playerSeasonalStats);
        }
        this.markDirty(player);
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent entityDeathEvent) {
        if (entityDeathEvent.getEntity().getKiller() instanceof Player) {
            Player player = entityDeathEvent.getEntity().getKiller();
            Season season = this.getCurrentSeason(player);
            PlayerSeasonalStats playerSeasonalStats = this.getPlayerStats(player);
            EntityType entityType = entityDeathEvent.getEntityType();
            playerSeasonalStats.incrementMobsKilled(season, entityType);
            if (this.isWinterMob(entityType)) {
                this.checkAchievement(player, "winter_hunter", playerSeasonalStats.getWinterMobsKilled());
            }
            this.markDirty(player);
        }
    }

    public void updatePlayerLocation(Player player) {
        Season season = this.getCurrentSeason(player);
        PlayerSeasonalStats playerSeasonalStats = this.getPlayerStats(player);
        playerSeasonalStats.incrementDistanceTraveled(season, 1.0);
        this.checkAchievement(player, "summer_explorer", (int)playerSeasonalStats.getDistanceTraveled(Season.SUMMER));
        this.markDirty(player);
    }

    private void updatePlayerTravelDistance(Player player) {
        Location current;
        UUID uuid = player.getUniqueId();
        Location previous = this.lastLocations.put(uuid, current = player.getLocation().clone());
        if (previous == null || previous.getWorld() == null || !previous.getWorld().equals(current.getWorld())) {
            return;
        }
        double distance = previous.distance(current);
        if (distance < 0.05 || distance > 32.0) {
            return;
        }
        Season season = this.getCurrentSeason(player);
        PlayerSeasonalStats playerSeasonalStats = this.getPlayerStats(player);
        playerSeasonalStats.incrementDistanceTraveled(season, distance);
        this.checkAchievement(player, "summer_explorer", (int)playerSeasonalStats.getDistanceTraveled(Season.SUMMER));
        this.markDirty(player);
    }

    public void updatePlayerTemperatureTime(Player player, double d) {
        PlayerSeasonalStats playerSeasonalStats = this.getPlayerStats(player);
        if (d <= -15.0) {
            playerSeasonalStats.incrementColdTime();
            this.checkAchievement(player, "ice_walker", playerSeasonalStats.getColdTime());
        }
        if (d >= 45.0) {
            playerSeasonalStats.incrementHotTime();
            this.checkAchievement(player, "desert_nomad", playerSeasonalStats.getHotTime());
        }
        this.markDirty(player);
    }

    public void updatePlayerSurvivalTime(Player player) {
        Season season = this.getCurrentSeason(player);
        PlayerSeasonalStats playerSeasonalStats = this.getPlayerStats(player);
        playerSeasonalStats.incrementSurvivalTime(season);
        if (season == Season.WINTER) {
            int n = playerSeasonalStats.getSurvivalTime(Season.WINTER) / 1200;
            this.checkAchievement(player, "winter_survivor", n);
        }
        this.markDirty(player);
    }

    private void checkAchievement(Player player, String string, int n) {
        SeasonalAchievement seasonalAchievement = this.achievements.get(string);
        if (seasonalAchievement == null) {
            return;
        }
        PlayerSeasonalStats playerSeasonalStats = this.getPlayerStats(player);
        if (playerSeasonalStats.hasAchievement(string)) {
            return;
        }
        if (n >= seasonalAchievement.getRequiredProgress()) {
            this.awardAchievement(player, string, seasonalAchievement);
        }
    }

    private void checkSeasonalBuildingAchievement(Player player, PlayerSeasonalStats playerSeasonalStats) {
        boolean bl = true;
        for (Season season : Season.values()) {
            if (playerSeasonalStats.getBlocksPlaced(season) >= 1000) continue;
            bl = false;
            break;
        }
        if (bl) {
            this.checkAchievement(player, "seasonal_builder", playerSeasonalStats.getTotalBlocksPlaced());
        }
    }

    private void awardAchievement(Player player, String string, SeasonalAchievement seasonalAchievement) {
        PlayerSeasonalStats playerSeasonalStats = this.getPlayerStats(player);
        playerSeasonalStats.addAchievement(string, System.currentTimeMillis());
        player.sendMessage("\u00a78\u00a7m                                    ");
        player.sendMessage("\u00a76\u00a7l\u2726 Achievement Unlocked! \u2726");
        player.sendMessage("");
        player.sendMessage("\u00a7e\u00a7l" + seasonalAchievement.getName());
        player.sendMessage("\u00a77" + seasonalAchievement.getDescription());
        player.sendMessage("\u00a78\u00a7m                                    ");
        player.getWorld().spawnParticle(Particle.FIREWORK, player.getLocation().add(0.0, 2.0, 0.0), 20, 1.0, 1.0, 1.0, 0.1);
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.2f);
        if (playerSeasonalStats.getTotalAchievements() >= 10) {
            this.checkAchievement(player, "seasonal_master", playerSeasonalStats.getTotalAchievements());
        }
        this.markDirty(player);
    }

    public PlayerSeasonalStats getPlayerStats(Player player) {
        return this.playerStats.computeIfAbsent(player.getUniqueId(), uUID -> new PlayerSeasonalStats());
    }

    private void markDirty(Player player) {
        this.dirtyPlayers.add(player.getUniqueId());
    }

    private Season getCurrentSeason(Player player) {
        return this.plugin.getSeasonManager().getSeasonData(player.getWorld()).getCurrentSeason();
    }

    private boolean isCropBlock(Material material) {
        return material == Material.WHEAT || material == Material.POTATOES || material == Material.CARROTS || material == Material.BEETROOTS || material == Material.PUMPKIN || material == Material.MELON;
    }

    private boolean isSeedBlock(Material material) {
        return material == Material.WHEAT_SEEDS || material == Material.POTATO || material == Material.CARROT || material == Material.BEETROOT_SEEDS || material == Material.PUMPKIN_SEEDS || material == Material.MELON_SEEDS;
    }

    private boolean isWinterMob(EntityType entityType) {
        return entityType == EntityType.POLAR_BEAR || entityType == EntityType.STRAY || entityType == EntityType.SNOW_GOLEM || entityType == EntityType.FOX;
    }

    public void loadPlayerStats() {
        if (!this.statsFile.exists()) {
            try {
                this.statsFile.createNewFile();
            }
            catch (IOException iOException) {
                iOException.printStackTrace();
            }
        }
        this.statsConfig = YamlConfiguration.loadConfiguration(this.statsFile);
        for (String string : this.statsConfig.getKeys(false)) {
            try {
                UUID uUID = UUID.fromString(string);
                PlayerSeasonalStats playerSeasonalStats = new PlayerSeasonalStats();
                for (Season season : Season.values()) {
                    int n;
                    String string2 = string + "." + season.name().toLowerCase();
                    playerSeasonalStats.setSurvivalTime(season, this.statsConfig.getInt(string2 + ".survival_time", 0));
                    playerSeasonalStats.setDistanceTraveled(season, this.statsConfig.getDouble(string2 + ".distance_traveled", 0.0));
                    playerSeasonalStats.setCropsPlanted(season, this.statsConfig.getInt(string2 + ".crops_planted", 0));
                    playerSeasonalStats.setCropsHarvested(season, this.statsConfig.getInt(string2 + ".crops_harvested", 0));
                    if (this.statsConfig.isConfigurationSection(string2 + ".blocks_placed")) {
                        for (String string3 : this.statsConfig.getConfigurationSection(string2 + ".blocks_placed").getKeys(false)) {
                            try {
                                Material material = Material.valueOf(string3);
                                n = this.statsConfig.getInt(string2 + ".blocks_placed." + string3);
                                playerSeasonalStats.setBlocksPlaced(season, material, n);
                            }
                            catch (IllegalArgumentException material) {}
                        }
                    }
                    if (!this.statsConfig.isConfigurationSection(string2 + ".mobs_killed")) continue;
                    for (String string3 : this.statsConfig.getConfigurationSection(string2 + ".mobs_killed").getKeys(false)) {
                        try {
                            EntityType entityType = EntityType.valueOf(string3);
                            n = this.statsConfig.getInt(string2 + ".mobs_killed." + string3);
                            playerSeasonalStats.setMobsKilled(season, entityType, n);
                        }
                        catch (IllegalArgumentException illegalArgumentException) {}
                    }
                }
                playerSeasonalStats.setColdTime(this.statsConfig.getInt(string + ".cold_time", 0));
                playerSeasonalStats.setHotTime(this.statsConfig.getInt(string + ".hot_time", 0));
                if (this.statsConfig.isConfigurationSection(string + ".achievements")) {
                    for (String string4 : this.statsConfig.getConfigurationSection(string + ".achievements").getKeys(false)) {
                        long l = this.statsConfig.getLong(string + ".achievements." + string4);
                        playerSeasonalStats.addAchievement(string4, l);
                    }
                }
                this.playerStats.put(uUID, playerSeasonalStats);
            }
            catch (IllegalArgumentException illegalArgumentException) {
                this.plugin.getLogger().warning("Invalid UUID in stats file: " + string);
            }
        }
    }

    public void loadPlayerStats(Player player) {
        if (this.playerStats.containsKey(player.getUniqueId())) {
            return;
        }
        String string = player.getUniqueId().toString();
        if (this.statsConfig.isConfigurationSection(string)) {
            PlayerSeasonalStats playerSeasonalStats = new PlayerSeasonalStats();
            for (Season season : Season.values()) {
                String string2 = string + "." + season.name().toLowerCase();
                playerSeasonalStats.setSurvivalTime(season, this.statsConfig.getInt(string2 + ".survival_time", 0));
                playerSeasonalStats.setDistanceTraveled(season, this.statsConfig.getDouble(string2 + ".distance_traveled", 0.0));
                playerSeasonalStats.setCropsPlanted(season, this.statsConfig.getInt(string2 + ".crops_planted", 0));
                playerSeasonalStats.setCropsHarvested(season, this.statsConfig.getInt(string2 + ".crops_harvested", 0));
            }
            this.playerStats.put(player.getUniqueId(), playerSeasonalStats);
        }
    }

    public void savePlayerStats(Player player) {
        this.savePlayerStats(player.getUniqueId(), this.playerStats.get(player.getUniqueId()));
    }

    private void savePlayerStats(UUID uuid, PlayerSeasonalStats playerSeasonalStats) {
        if (playerSeasonalStats == null) {
            return;
        }
        String string = uuid.toString();
        for (Season season : Season.values()) {
            String string2 = string + "." + season.name().toLowerCase();
            this.statsConfig.set(string2 + ".survival_time", playerSeasonalStats.getSurvivalTime(season));
            this.statsConfig.set(string2 + ".distance_traveled", playerSeasonalStats.getDistanceTraveled(season));
            this.statsConfig.set(string2 + ".crops_planted", playerSeasonalStats.getCropsPlanted(season));
            this.statsConfig.set(string2 + ".crops_harvested", playerSeasonalStats.getCropsHarvested(season));
            Map<Material, Integer> map = playerSeasonalStats.getBlocksPlacedMap(season);
            for (Map.Entry<Material, Integer> entry : map.entrySet()) {
                this.statsConfig.set(string2 + ".blocks_placed." + entry.getKey().name(), entry.getValue());
            }
            Map<EntityType, Integer> map2 = playerSeasonalStats.getMobsKilledMap(season);
            for (Map.Entry<EntityType, Integer> entry : map2.entrySet()) {
                this.statsConfig.set(string2 + ".mobs_killed." + entry.getKey().name(), entry.getValue());
            }
        }
        this.statsConfig.set(string + ".cold_time", playerSeasonalStats.getColdTime());
        this.statsConfig.set(string + ".hot_time", playerSeasonalStats.getHotTime());
        Map<String, Long> map = playerSeasonalStats.getAchievements();
        for (Map.Entry<String, Long> entry : map.entrySet()) {
            this.statsConfig.set(string + ".achievements." + entry.getKey(), entry.getValue());
        }
        try {
            this.statsConfig.save(this.statsFile);
            this.dirtyPlayers.remove(uuid);
        }
        catch (IOException iOException) {
            iOException.printStackTrace();
        }
    }

    public void saveAllPlayerStats() {
        for (Map.Entry<UUID, PlayerSeasonalStats> entry : this.playerStats.entrySet()) {
            this.savePlayerStats(entry.getKey(), entry.getValue());
        }
    }

    private void saveDirtyPlayerStats() {
        for (UUID uuid : new HashSet<UUID>(this.dirtyPlayers)) {
            this.savePlayerStats(uuid, this.playerStats.get(uuid));
        }
    }

    public Map<String, SeasonalAchievement> getAchievements() {
        return new HashMap<String, SeasonalAchievement>(this.achievements);
    }

    public List<String> getTopPlayers(String string, Season season) {
        ArrayList<String> arrayList = new ArrayList<String>();
        this.playerStats.entrySet().stream().sorted((entry, entry2) -> {
            int n = this.getStatValue((PlayerSeasonalStats)entry.getValue(), string, season);
            int n2 = this.getStatValue((PlayerSeasonalStats)entry2.getValue(), string, season);
            return Integer.compare(n2, n);
        }).limit(10L).forEach(entry -> {
            Player player = this.plugin.getServer().getPlayer((UUID)entry.getKey());
            String string2 = player != null ? player.getName() : "Unknown";
            int n = this.getStatValue((PlayerSeasonalStats)entry.getValue(), string, season);
            arrayList.add(string2 + ": " + n);
        });
        return arrayList;
    }

    private int getStatValue(PlayerSeasonalStats playerSeasonalStats, String string, Season season) {
        switch (string.toLowerCase()) {
            case "survival": {
                if (season == null) {
                    int total = 0;
                    for (Season value : Season.values()) {
                        total += playerSeasonalStats.getSurvivalTime(value);
                    }
                    return total;
                }
                return playerSeasonalStats.getSurvivalTime(season);
            }
            case "travel": {
                if (season == null) {
                    double total = 0.0;
                    for (Season value : Season.values()) {
                        total += playerSeasonalStats.getDistanceTraveled(value);
                    }
                    return (int)total;
                }
                return (int)playerSeasonalStats.getDistanceTraveled(season);
            }
            case "farming": {
                if (season == null) {
                    int total = 0;
                    for (Season value : Season.values()) {
                        total += playerSeasonalStats.getCropsPlanted(value) + playerSeasonalStats.getCropsHarvested(value);
                    }
                    return total;
                }
                return playerSeasonalStats.getCropsPlanted(season) + playerSeasonalStats.getCropsHarvested(season);
            }
            case "achievements": {
                return playerSeasonalStats.getTotalAchievements();
            }
        }
        return 0;
    }

    public static class SeasonalAchievement {
        private final String name;
        private final String description;
        private final Season season;
        private final int requiredProgress;
        private final String category;

        public SeasonalAchievement(String string, String string2, Season season, int n, String string3) {
            this.name = string;
            this.description = string2;
            this.season = season;
            this.requiredProgress = n;
            this.category = string3;
        }

        public String getName() {
            return this.name;
        }

        public String getDescription() {
            return this.description;
        }

        public Season getSeason() {
            return this.season;
        }

        public int getRequiredProgress() {
            return this.requiredProgress;
        }

        public String getCategory() {
            return this.category;
        }
    }

    public static class PlayerSeasonalStats {
        private final Map<Season, Integer> survivalTime = new EnumMap<Season, Integer>(Season.class);
        private final Map<Season, Double> distanceTraveled = new EnumMap<Season, Double>(Season.class);
        private final Map<Season, Integer> cropsPlanted = new EnumMap<Season, Integer>(Season.class);
        private final Map<Season, Integer> cropsHarvested = new EnumMap<Season, Integer>(Season.class);
        private final Map<Season, Map<Material, Integer>> blocksPlaced = new EnumMap<Season, Map<Material, Integer>>(Season.class);
        private final Map<Season, Map<Material, Integer>> blocksBroken = new EnumMap<Season, Map<Material, Integer>>(Season.class);
        private final Map<Season, Map<EntityType, Integer>> mobsKilled = new EnumMap<Season, Map<EntityType, Integer>>(Season.class);
        private final Map<String, Long> achievements = new HashMap<String, Long>();
        private int coldTime = 0;
        private int hotTime = 0;

        public PlayerSeasonalStats() {
            for (Season season : Season.values()) {
                this.survivalTime.put(season, 0);
                this.distanceTraveled.put(season, 0.0);
                this.cropsPlanted.put(season, 0);
                this.cropsHarvested.put(season, 0);
                this.blocksPlaced.put(season, new HashMap());
                this.blocksBroken.put(season, new HashMap());
                this.mobsKilled.put(season, new HashMap());
            }
        }

        public int getSurvivalTime(Season season) {
            return this.survivalTime.get((Object)season);
        }

        public void setSurvivalTime(Season season, int n) {
            this.survivalTime.put(season, n);
        }

        public void incrementSurvivalTime(Season season) {
            this.survivalTime.put(season, this.survivalTime.get((Object)season) + 1);
        }

        public double getDistanceTraveled(Season season) {
            return this.distanceTraveled.get((Object)season);
        }

        public void setDistanceTraveled(Season season, double d) {
            this.distanceTraveled.put(season, d);
        }

        public void incrementDistanceTraveled(Season season, double d) {
            this.distanceTraveled.put(season, this.distanceTraveled.get((Object)season) + d);
        }

        public int getCropsPlanted(Season season) {
            return this.cropsPlanted.get((Object)season);
        }

        public void setCropsPlanted(Season season, int n) {
            this.cropsPlanted.put(season, n);
        }

        public void incrementCropsPlanted(Season season) {
            this.cropsPlanted.put(season, this.cropsPlanted.get((Object)season) + 1);
        }

        public int getCropsHarvested(Season season) {
            return this.cropsHarvested.get((Object)season);
        }

        public void setCropsHarvested(Season season, int n) {
            this.cropsHarvested.put(season, n);
        }

        public void incrementCropsHarvested(Season season) {
            this.cropsHarvested.put(season, this.cropsHarvested.get((Object)season) + 1);
        }

        public int getBlocksPlaced(Season season) {
            return this.blocksPlaced.get((Object)season).values().stream().mapToInt(Integer::intValue).sum();
        }

        public void setBlocksPlaced(Season season, Material material, int n) {
            this.blocksPlaced.get((Object)season).put(material, n);
        }

        public void incrementBlocksPlaced(Season season, Material material) {
            Map<Material, Integer> map = this.blocksPlaced.get((Object)season);
            map.put(material, map.getOrDefault(material, 0) + 1);
        }

        public Map<Material, Integer> getBlocksPlacedMap(Season season) {
            return this.blocksPlaced.get((Object)season);
        }

        public void incrementBlocksBroken(Season season, Material material) {
            Map<Material, Integer> map = this.blocksBroken.get((Object)season);
            map.put(material, map.getOrDefault(material, 0) + 1);
        }

        public void setMobsKilled(Season season, EntityType entityType, int n) {
            this.mobsKilled.get((Object)season).put(entityType, n);
        }

        public void incrementMobsKilled(Season season, EntityType entityType) {
            Map<EntityType, Integer> map = this.mobsKilled.get((Object)season);
            map.put(entityType, map.getOrDefault(entityType, 0) + 1);
        }

        public Map<EntityType, Integer> getMobsKilledMap(Season season) {
            return this.mobsKilled.get((Object)season);
        }

        public int getWinterMobsKilled() {
            return this.mobsKilled.get((Object)Season.WINTER).values().stream().mapToInt(Integer::intValue).sum();
        }

        public int getColdTime() {
            return this.coldTime;
        }

        public void setColdTime(int n) {
            this.coldTime = n;
        }

        public void incrementColdTime() {
            ++this.coldTime;
        }

        public int getHotTime() {
            return this.hotTime;
        }

        public void setHotTime(int n) {
            this.hotTime = n;
        }

        public void incrementHotTime() {
            ++this.hotTime;
        }

        public void addAchievement(String string, long l) {
            this.achievements.put(string, l);
        }

        public boolean hasAchievement(String string) {
            return this.achievements.containsKey(string);
        }

        public Map<String, Long> getAchievements() {
            return new HashMap<String, Long>(this.achievements);
        }

        public int getTotalAchievements() {
            return this.achievements.size();
        }

        public int getTotalBlocksPlaced() {
            return this.blocksPlaced.values().stream().mapToInt(map -> map.values().stream().mapToInt(Integer::intValue).sum()).sum();
        }

        public Season getFavoriteSeason() {
            return this.survivalTime.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(Season.SPRING);
        }
    }
}

