/*
 * Decompiled with CFR 0.152.
 */
package com.newseasons.managers;

import com.newseasons.NewSeasonsPlugin;
import com.newseasons.models.Season;
import com.newseasons.models.SeasonData;
import java.io.File;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.BlockData;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockGrowEvent;
import org.bukkit.event.world.StructureGrowEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;

public class CropGrowthManager
implements Listener {
    private final NewSeasonsPlugin plugin;
    private final Random random;
    private final Map<Season, Double> growthModifiers;
    private final Map<Material, Season> optimalSeasons;
    private final Set<Material> cropTypes;
    private final Set<Material> treeTypes;
    private final Map<Season, Set<Material>> seasonalCrops;
    private final FileConfiguration cropsConfig;

    public CropGrowthManager(NewSeasonsPlugin newSeasonsPlugin) {
        this.plugin = newSeasonsPlugin;
        this.random = new Random();
        this.growthModifiers = new HashMap<Season, Double>();
        this.optimalSeasons = new HashMap<Material, Season>();
        this.cropTypes = new HashSet<Material>();
        this.treeTypes = new HashSet<Material>();
        this.seasonalCrops = new HashMap<Season, Set<Material>>();
        this.cropsConfig = YamlConfiguration.loadConfiguration(new File(newSeasonsPlugin.getDataFolder(), "crops.yml"));
        this.initializeGrowthModifiers();
        this.initializeOptimalSeasons();
        this.initializeCropTypes();
        this.initializeSeasonalCrops();
        this.startCropGrowthTick();
    }

    private void initializeGrowthModifiers() {
        this.growthModifiers.put(Season.SPRING, this.cropsConfig.getDouble("growth.SPRING", this.plugin.getConfig().getDouble("crops.spring-growth-rate", 1.5)));
        this.growthModifiers.put(Season.SUMMER, this.cropsConfig.getDouble("growth.SUMMER", this.plugin.getConfig().getDouble("crops.summer-growth-rate", 2.0)));
        this.growthModifiers.put(Season.FALL, this.cropsConfig.getDouble("growth.FALL", this.plugin.getConfig().getDouble("crops.fall-growth-rate", 1.2)));
        this.growthModifiers.put(Season.WINTER, this.cropsConfig.getDouble("growth.WINTER", this.plugin.getConfig().getDouble("crops.winter-growth-rate", 0.3)));
    }

    private void initializeOptimalSeasons() {
        this.optimalSeasons.put(Material.WHEAT, Season.SUMMER);
        this.optimalSeasons.put(Material.WHEAT_SEEDS, Season.SUMMER);
        this.optimalSeasons.put(Material.POTATOES, Season.FALL);
        this.optimalSeasons.put(Material.POTATO, Season.FALL);
        this.optimalSeasons.put(Material.CARROTS, Season.SPRING);
        this.optimalSeasons.put(Material.CARROT, Season.SPRING);
        this.optimalSeasons.put(Material.BEETROOTS, Season.FALL);
        this.optimalSeasons.put(Material.BEETROOT_SEEDS, Season.FALL);
        this.optimalSeasons.put(Material.MELON_STEM, Season.SUMMER);
        this.optimalSeasons.put(Material.PUMPKIN_STEM, Season.FALL);
        this.optimalSeasons.put(Material.SWEET_BERRY_BUSH, Season.SUMMER);
        this.optimalSeasons.put(Material.BAMBOO, Season.SUMMER);
        this.optimalSeasons.put(Material.CACTUS, Season.SUMMER);
        this.optimalSeasons.put(Material.SUGAR_CANE, Season.SUMMER);
    }

    private void initializeCropTypes() {
        this.cropTypes.addAll(Arrays.asList(Material.WHEAT, Material.POTATOES, Material.CARROTS, Material.BEETROOTS, Material.MELON_STEM, Material.PUMPKIN_STEM, Material.SWEET_BERRY_BUSH, Material.BAMBOO, Material.CACTUS, Material.SUGAR_CANE, Material.NETHER_WART, Material.COCOA));
        this.treeTypes.addAll(Arrays.asList(Material.OAK_SAPLING, Material.BIRCH_SAPLING, Material.SPRUCE_SAPLING, Material.JUNGLE_SAPLING, Material.ACACIA_SAPLING, Material.DARK_OAK_SAPLING, Material.CHERRY_SAPLING));
    }

    private void initializeSeasonalCrops() {
        HashSet<Material> hashSet = new HashSet<Material>(Arrays.asList(Material.CARROTS, Material.WHEAT, Material.SUGAR_CANE));
        this.seasonalCrops.put(Season.SPRING, hashSet);
        HashSet<Material> hashSet2 = new HashSet<Material>(Arrays.asList(Material.WHEAT, Material.MELON_STEM, Material.SWEET_BERRY_BUSH, Material.BAMBOO, Material.CACTUS));
        this.seasonalCrops.put(Season.SUMMER, hashSet2);
        HashSet<Material> hashSet3 = new HashSet<Material>(Arrays.asList(Material.POTATOES, Material.BEETROOTS, Material.PUMPKIN_STEM));
        this.seasonalCrops.put(Season.FALL, hashSet3);
        HashSet<Material> hashSet4 = new HashSet<Material>(Arrays.asList(Material.NETHER_WART));
        this.seasonalCrops.put(Season.WINTER, hashSet4);
    }

    private void startCropGrowthTick() {
        new BukkitRunnable(){

            @Override
            public void run() {
                for (World world : CropGrowthManager.this.plugin.getServer().getWorlds()) {
                    SeasonData seasonData;
                    if (!CropGrowthManager.this.plugin.isWorldEnabled(world) || !(seasonData = CropGrowthManager.this.plugin.getSeasonManager().getSeasonData(world)).isEnabled() || !CropGrowthManager.this.plugin.getConfig().getBoolean("general.enable-crop-modifiers", true) || !CropGrowthManager.this.cropsConfig.getBoolean("enabled", true)) continue;
                    CropGrowthManager.this.enhanceCropGrowth(world, seasonData.getCurrentSeason());
                }
            }
        }.runTaskTimer(this.plugin, 0L, this.plugin.getConfig().getLong("performance.crop-growth-interval", 100L));
    }

    private void enhanceCropGrowth(World world, Season season) {
        if (world.getLoadedChunks().length == 0) {
            return;
        }
        for (int i = 0; i < 3; ++i) {
            Chunk chunk = world.getLoadedChunks()[this.random.nextInt(world.getLoadedChunks().length)];
            for (int j = 0; j < 20; ++j) {
                int n = (chunk.getX() << 4) + this.random.nextInt(16);
                int n2 = (chunk.getZ() << 4) + this.random.nextInt(16);
                int n3 = world.getHighestBlockYAt(n, n2);
                for (int k = 0; k < 5; ++k) {
                    Block block = world.getBlockAt(n, n3 - k, n2);
                    if (!this.cropTypes.contains(block.getType())) continue;
                    this.tryAdvanceCropGrowth(block, season);
                }
            }
        }
    }

    private void tryAdvanceCropGrowth(Block block, Season season) {
        Material material = block.getType();
        double d = this.growthModifiers.getOrDefault((Object)season, 1.0);
        Season season2 = this.optimalSeasons.get(material);
        if (season2 == season) {
            d *= 1.3;
        }
        Set<Material> set = this.seasonalCrops.get((Object)season);
        if (season == Season.WINTER && this.cropsConfig.getBoolean("winterGrowth.basedOnConditions", true) && !this.canGrowInWinter(block)) {
            return;
        }
        if (!(season != Season.WINTER || set != null && set.contains(material))) {
            d *= 0.1;
        }
        d *= this.getEnvironmentalModifier(block);
        if (this.random.nextDouble() < d * 0.1) {
            this.advanceCropGrowth(block);
        }
    }

    private double getEnvironmentalModifier(Block block) {
        World world;
        double d = 1.0;
        byte by = block.getLightLevel();
        if (by > 9) {
            d *= this.plugin.getConfig().getDouble("crops.light-bonus", 1.2);
        } else if (by < 8) {
            d *= 0.7;
        }
        if (block.getType() != Material.CACTUS && this.hasWaterNearby(block.getLocation())) {
            d *= this.plugin.getConfig().getDouble("crops.water-bonus", 1.3);
        }
        if ((world = block.getWorld()).hasStorm()) {
            d *= this.plugin.getConfig().getDouble("crops.rain-bonus", 1.1);
        }
        return d;
    }

    private boolean canGrowInWinter(Block block) {
        if (block.getLightLevel() < 9) {
            return false;
        }
        if (!this.hasShelterAbove(block)) {
            return false;
        }
        double threshold = this.cropsConfig.getDouble("winterGrowth.tempThreshold", 10.0);
        return this.plugin.getTemperatureManager() == null || this.plugin.getTemperatureManager().getLocationTemperature(block.getLocation()) >= threshold;
    }

    private boolean hasShelterAbove(Block block) {
        int maxY = Math.min(block.getY() + 16, block.getWorld().getMaxHeight());
        for (int y = block.getY() + 1; y < maxY; ++y) {
            if (!block.getWorld().getBlockAt(block.getX(), y, block.getZ()).getType().isSolid()) continue;
            return true;
        }
        return false;
    }

    private boolean hasWaterNearby(Location location) {
        for (int i = -2; i <= 2; ++i) {
            for (int j = -1; j <= 1; ++j) {
                for (int k = -2; k <= 2; ++k) {
                    Block block = location.clone().add(i, j, k).getBlock();
                    if (block.getType() != Material.WATER) continue;
                    return true;
                }
            }
        }
        return false;
    }

    private void advanceCropGrowth(Block block) {
        BlockData blockData = block.getBlockData();
        if (blockData instanceof Ageable) {
            Ageable ageable = (Ageable)blockData;
            if (ageable.getAge() < ageable.getMaximumAge()) {
                ageable.setAge(ageable.getAge() + 1);
                block.setBlockData(ageable);
                if (this.random.nextDouble() < 0.3) {
                    this.addGrowthParticles(block.getLocation().add(0.5, 0.5, 0.5));
                }
            }
        } else {
            this.handleSpecialCropGrowth(block);
        }
    }

    private void handleSpecialCropGrowth(Block block) {
        Material material = block.getType();
        Location location = block.getLocation();
        switch (material) {
            case BAMBOO: {
                Block block2;
                if (!this.canBambooGrowUp(block) || (block2 = block.getRelative(0, 1, 0)).getType() != Material.AIR) break;
                block2.setType(Material.BAMBOO);
                this.addGrowthParticles(block2.getLocation().add(0.5, 0.5, 0.5));
                break;
            }
            case CACTUS: 
            case SUGAR_CANE: {
                Block block3;
                if (!this.canVerticalCropGrowUp(block, 3) || (block3 = block.getRelative(0, 1, 0)).getType() != Material.AIR) break;
                block3.setType(material);
                this.addGrowthParticles(block3.getLocation().add(0.5, 0.5, 0.5));
            }
        }
    }

    private boolean canBambooGrowUp(Block block) {
        int n;
        Block block2 = block;
        for (n = 0; block2.getType() == Material.BAMBOO && n < 16; ++n) {
            block2 = block2.getRelative(0, 1, 0);
        }
        return n < 16 && block2.getType() == Material.AIR;
    }

    private boolean canVerticalCropGrowUp(Block block, int n) {
        int n2;
        Block block2 = block;
        Material material = block.getType();
        for (n2 = 0; block2.getType() == material && n2 < n; ++n2) {
            block2 = block2.getRelative(0, 1, 0);
        }
        return n2 < n && block2.getType() == Material.AIR;
    }

    private void addGrowthParticles(Location location) {
        location.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, location, 3, 0.3, 0.3, 0.3, 0.1);
    }

    @EventHandler
    public void onBlockGrow(BlockGrowEvent blockGrowEvent) {
        Set<Material> set;
        Block block = blockGrowEvent.getBlock();
        World world = block.getWorld();
        SeasonData seasonData = this.plugin.getSeasonManager().getSeasonData(world);
        if (!(this.plugin.isWorldEnabled(world) && seasonData.isEnabled() && this.plugin.getConfig().getBoolean("general.enable-crop-modifiers", true) && this.cropsConfig.getBoolean("enabled", true))) {
            return;
        }
        Season season = seasonData.getCurrentSeason();
        Material material = block.getType();
        if (season == Season.WINTER && this.cropsConfig.getBoolean("winterGrowth.basedOnConditions", true) && !this.canGrowInWinter(block)) {
            blockGrowEvent.setCancelled(true);
            return;
        }
        if (season == Season.WINTER && ((set = this.seasonalCrops.get((Object)Season.WINTER)) == null || !set.contains(material)) && this.random.nextDouble() > this.plugin.getConfig().getDouble("crops.winter-crop-restriction", 0.1)) {
            blockGrowEvent.setCancelled(true);
            return;
        }
        double d = this.growthModifiers.getOrDefault((Object)season, 1.0);
        Season season2 = this.optimalSeasons.get(material);
        if (season2 == season) {
            d *= 1.2;
        }
        if (this.random.nextDouble() < d) {
            if (d > 1.5 && this.random.nextDouble() < 0.2) {
                this.plugin.getServer().getScheduler().runTaskLater((Plugin)this.plugin, () -> {
                    if (block.getBlockData() instanceof Ageable) {
                        this.advanceCropGrowth(block);
                    }
                }, 1L);
            }
        } else if (d < 1.0 && this.random.nextDouble() < 1.0 - d) {
            blockGrowEvent.setCancelled(true);
        }
    }

    @EventHandler
    public void onStructureGrow(StructureGrowEvent structureGrowEvent) {
        World world = structureGrowEvent.getWorld();
        SeasonData seasonData = this.plugin.getSeasonManager().getSeasonData(world);
        if (!(this.plugin.isWorldEnabled(world) && seasonData.isEnabled() && this.plugin.getConfig().getBoolean("general.enable-crop-modifiers", true) && this.cropsConfig.getBoolean("enabled", true))) {
            return;
        }
        Season season = seasonData.getCurrentSeason();
        switch (season) {
            case WINTER: {
                if (!(this.random.nextDouble() > 0.2)) break;
                structureGrowEvent.setCancelled(true);
                break;
            }
            case SPRING: {
                if (this.random.nextDouble() < 0.3) break;
                break;
            }
        }
    }

    public double getGrowthModifier(Season season, Material material) {
        double d = this.growthModifiers.getOrDefault((Object)season, 1.0);
        Season season2 = this.optimalSeasons.get(material);
        if (season2 == season) {
            d *= 1.3;
        }
        return d;
    }

    public boolean isOptimalSeason(Material material, Season season) {
        return season.equals((Object)this.optimalSeasons.get(material));
    }

    public Set<Material> getCropsForSeason(Season season) {
        return new HashSet<Material>(this.seasonalCrops.getOrDefault((Object)season, new HashSet()));
    }

    public void forceCropGrowth(Location location, int n) {
        for (int i = -n; i <= n; ++i) {
            for (int j = -2; j <= 2; ++j) {
                for (int k = -n; k <= n; ++k) {
                    Block block = location.clone().add(i, j, k).getBlock();
                    if (!this.cropTypes.contains(block.getType())) continue;
                    this.advanceCropGrowth(block);
                }
            }
        }
    }
}

