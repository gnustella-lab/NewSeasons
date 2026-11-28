/*
 * Decompiled with CFR 0.152.
 */
package com.newseasons.managers;

import com.newseasons.NewSeasonsPlugin;
import com.newseasons.models.Season;
import com.newseasons.models.SeasonData;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Animals;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.scheduler.BukkitRunnable;

public class SeasonalMobManager
implements Listener {
    private final NewSeasonsPlugin plugin;
    private final Random random;
    private final Map<Season, List<EntityType>> seasonalMobs;
    private final Map<Season, List<EntityType>> restrictedMobs;
    private final Set<EntityType> babyAnimalTypes;
    private final FileConfiguration mobsConfig;

    public SeasonalMobManager(NewSeasonsPlugin newSeasonsPlugin) {
        this.plugin = newSeasonsPlugin;
        this.random = new Random();
        this.seasonalMobs = new HashMap<Season, List<EntityType>>();
        this.restrictedMobs = new HashMap<Season, List<EntityType>>();
        this.babyAnimalTypes = new HashSet<EntityType>();
        this.mobsConfig = YamlConfiguration.loadConfiguration(new File(newSeasonsPlugin.getDataFolder(), "mobs.yml"));
        this.initializeSeasonalMobs();
        this.initializeBabyAnimals();
        this.startSeasonalSpawning();
    }

    private void initializeSeasonalMobs() {
        for (Season season : Season.values()) {
            List<EntityType> configuredMobs = this.parseEntityList(this.mobsConfig.getStringList("seasons." + season.name() + ".ALL"));
            if (configuredMobs.isEmpty()) continue;
            this.seasonalMobs.put(season, configuredMobs);
        }
        this.seasonalMobs.putIfAbsent(Season.WINTER, Arrays.asList(EntityType.POLAR_BEAR, EntityType.STRAY, EntityType.WOLF, EntityType.FOX));
        this.seasonalMobs.putIfAbsent(Season.SPRING, Arrays.asList(EntityType.RABBIT, EntityType.BEE, EntityType.CHICKEN, EntityType.PIG, EntityType.COW));
        this.seasonalMobs.putIfAbsent(Season.SUMMER, Arrays.asList(EntityType.PARROT, EntityType.OCELOT, EntityType.TROPICAL_FISH, EntityType.TURTLE, EntityType.DOLPHIN));
        this.seasonalMobs.putIfAbsent(Season.FALL, Arrays.asList(EntityType.WITCH, EntityType.BAT, EntityType.SPIDER, EntityType.ENDERMAN));
        this.restrictedMobs.put(Season.WINTER, Arrays.asList(EntityType.TROPICAL_FISH, EntityType.PARROT, EntityType.OCELOT));
        this.restrictedMobs.put(Season.SUMMER, Arrays.asList(EntityType.POLAR_BEAR, EntityType.STRAY, EntityType.SNOW_GOLEM));
    }

    private List<EntityType> parseEntityList(List<String> entityNames) {
        ArrayList<EntityType> entities = new ArrayList<EntityType>();
        for (String entityName : entityNames) {
            String normalized = entityName.toUpperCase(Locale.ROOT).replace("SNOWMAN", "SNOW_GOLEM");
            try {
                entities.add(EntityType.valueOf(normalized));
            }
            catch (IllegalArgumentException exception) {
                this.plugin.getLogger().warning("Unknown seasonal mob type in mobs.yml: " + entityName);
            }
        }
        return entities;
    }

    private void initializeBabyAnimals() {
        this.babyAnimalTypes.addAll(Arrays.asList(EntityType.COW, EntityType.PIG, EntityType.SHEEP, EntityType.CHICKEN, EntityType.RABBIT, EntityType.HORSE, EntityType.WOLF, EntityType.CAT));
    }

    private void startSeasonalSpawning() {
        new BukkitRunnable(){

            @Override
            public void run() {
                for (World world : SeasonalMobManager.this.plugin.getServer().getWorlds()) {
                    SeasonData seasonData;
                    if (!SeasonalMobManager.this.plugin.isWorldEnabled(world) || !(seasonData = SeasonalMobManager.this.plugin.getSeasonManager().getSeasonData(world)).isEnabled() || !SeasonalMobManager.this.plugin.getConfig().getBoolean("general.enable-seasonal-mobs", true) || !SeasonalMobManager.this.mobsConfig.getBoolean("enabled", true)) continue;
                    SeasonalMobManager.this.spawnSeasonalMobs(world, seasonData.getCurrentSeason());
                }
            }
        }.runTaskTimer(this.plugin, 0L, 600L);
    }

    private void spawnSeasonalMobs(World world, Season season) {
        List<EntityType> list = this.seasonalMobs.get((Object)season);
        if (list == null || list.isEmpty()) {
            return;
        }
        int attempts = this.mobsConfig.getInt("attempts-per-cycle", 3);
        int chance = this.mobsConfig.getInt("chance", 3);
        for (int i = 0; i < attempts; ++i) {
            EntityType entityType;
            Location location;
            if (this.random.nextInt(100) >= chance || (location = this.findSuitableSpawnLocation(world)) == null || !this.canSpawnInBiome(entityType = list.get(this.random.nextInt(list.size())), location.getBlock().getBiome())) continue;
            LivingEntity livingEntity = (LivingEntity)world.spawnEntity(location, entityType);
            if (season == Season.SPRING && this.babyAnimalTypes.contains(entityType) && livingEntity instanceof Animals && this.random.nextDouble() < this.plugin.getConfig().getDouble("mobs.spring-baby-animal-chance", 0.7)) {
                ((Animals)livingEntity).setBaby();
            }
            this.applySeasonalEffects(livingEntity, season);
        }
    }

    private Location findSuitableSpawnLocation(World world) {
        List<Player> players = world.getPlayers();
        if (players.isEmpty()) {
            return null;
        }
        Player anchor = players.get(this.random.nextInt(players.size()));
        int radius = this.mobsConfig.getInt("spawn-radius", 48);
        for (int i = 0; i < 10; ++i) {
            int z;
            int x = anchor.getLocation().getBlockX() + this.random.nextInt(radius * 2 + 1) - radius;
            Location location = new Location(world, (double)x + 0.5, world.getHighestBlockYAt(x, z = anchor.getLocation().getBlockZ() + this.random.nextInt(radius * 2 + 1) - radius) + 1, (double)z + 0.5);
            if (!this.isSuitableSpawnLocation(location)) continue;
            return location;
        }
        return null;
    }

    private boolean isSuitableSpawnLocation(Location location) {
        Material material = location.clone().subtract(0.0, 1.0, 0.0).getBlock().getType();
        Material material2 = location.getBlock().getType();
        Material material3 = location.clone().add(0.0, 1.0, 0.0).getBlock().getType();
        return material.isSolid() && material2 == Material.AIR && material3 == Material.AIR && location.getBlock().getLightFromSky() > 7;
    }

    private boolean canSpawnInBiome(EntityType entityType, Biome biome) {
        String string = this.plugin.getBiomeColorManager().getBiomeKeyName(biome);
        switch (entityType) {
            case POLAR_BEAR: {
                return string.contains("frozen") || string.contains("snowy") || string.contains("ice");
            }
            case TROPICAL_FISH: 
            case TURTLE: 
            case DOLPHIN: {
                return string.contains("ocean") || string.contains("beach") || string.contains("warm");
            }
            case PARROT: 
            case OCELOT: {
                return string.contains("jungle");
            }
            case FOX: {
                return string.contains("taiga") || string.contains("snow");
            }
            case RABBIT: {
                return !string.contains("desert") && !string.contains("nether");
            }
        }
        return true;
    }

    private void applySeasonalEffects(LivingEntity livingEntity, Season season) {
        String entityName = livingEntity.getType().name().toLowerCase(Locale.ROOT).replace('_', ' ');
        switch (season) {
            case WINTER: {
                if (!(this.random.nextDouble() < 0.3)) break;
                livingEntity.setCustomName("\u00a7b[Winter] " + entityName);
                livingEntity.setCustomNameVisible(false);
                break;
            }
            case SPRING: {
                if (!(this.random.nextDouble() < 0.3)) break;
                livingEntity.setCustomName("\u00a7a[Spring] " + entityName);
                livingEntity.setCustomNameVisible(false);
                break;
            }
            case SUMMER: {
                if (!(this.random.nextDouble() < 0.3)) break;
                livingEntity.setCustomName("\u00a7e[Summer] " + entityName);
                livingEntity.setCustomNameVisible(false);
                break;
            }
            case FALL: {
                if (!(this.random.nextDouble() < 0.3)) break;
                livingEntity.setCustomName("\u00a76[Fall] " + entityName);
                livingEntity.setCustomNameVisible(false);
            }
        }
    }

    @EventHandler
    public void onCreatureSpawn(CreatureSpawnEvent creatureSpawnEvent) {
        LivingEntity livingEntity;
        if (creatureSpawnEvent.getSpawnReason() != CreatureSpawnEvent.SpawnReason.NATURAL) {
            return;
        }
        World world = creatureSpawnEvent.getLocation().getWorld();
        if (world == null || !this.plugin.isWorldEnabled(world)) {
            return;
        }
        SeasonData seasonData = this.plugin.getSeasonManager().getSeasonData(world);
        if (!(seasonData.isEnabled() && this.plugin.getConfig().getBoolean("general.enable-seasonal-mobs", true) && this.mobsConfig.getBoolean("enabled", true))) {
            return;
        }
        Season season = seasonData.getCurrentSeason();
        EntityType entityType = creatureSpawnEvent.getEntityType();
        List<EntityType> list = this.restrictedMobs.get((Object)season);
        if (list != null && list.contains(entityType) && this.random.nextDouble() < this.plugin.getConfig().getDouble("mobs.seasonal-restriction-chance", 0.7)) {
            creatureSpawnEvent.setCancelled(true);
            return;
        }
        List<EntityType> list2 = this.seasonalMobs.get((Object)season);
        if (list2 != null && list2.contains(entityType)) {
            livingEntity = creatureSpawnEvent.getEntity();
            this.applySeasonalEffects(livingEntity, season);
        }
        if (season == Season.SPRING && this.babyAnimalTypes.contains(entityType) && (livingEntity = creatureSpawnEvent.getEntity()) instanceof Animals && this.random.nextDouble() < this.plugin.getConfig().getDouble("mobs.spring-baby-animal-chance", 0.7)) {
            ((Animals)livingEntity).setBaby();
        }
    }

    public void spawnSeasonalMobNear(Location location, Season season) {
        List<EntityType> list = this.seasonalMobs.get((Object)season);
        if (list == null || list.isEmpty()) {
            return;
        }
        EntityType entityType = list.get(this.random.nextInt(list.size()));
        Location location2 = location.clone().add(this.random.nextInt(20) - 10, 0.0, this.random.nextInt(20) - 10);
        location2.setY(location.getWorld().getHighestBlockYAt(location2) + 1);
        if (this.isSuitableSpawnLocation(location2) && this.canSpawnInBiome(entityType, location2.getBlock().getBiome())) {
            LivingEntity livingEntity = (LivingEntity)location.getWorld().spawnEntity(location2, entityType);
            this.applySeasonalEffects(livingEntity, season);
        }
    }

    public List<EntityType> getSeasonalMobs(Season season) {
        return new ArrayList<EntityType>(this.seasonalMobs.getOrDefault((Object)season, new ArrayList()));
    }

    public boolean isSeasonalMob(EntityType entityType, Season season) {
        List<EntityType> list = this.seasonalMobs.get((Object)season);
        return list != null && list.contains(entityType);
    }
}

