/*
 * Decompiled with CFR 0.152.
 */
package com.newseasons.managers;

import com.newseasons.NewSeasonsPlugin;
import com.newseasons.models.Season;
import com.newseasons.models.SeasonData;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;

public class SeasonalEffectsManager {
    private final NewSeasonsPlugin plugin;
    private final Random random;
    private final Map<Season, List<Particle>> seasonalParticles;
    private final Map<Season, List<Sound>> seasonalSounds;
    private final Set<UUID> playersWithEffects;

    public SeasonalEffectsManager(NewSeasonsPlugin newSeasonsPlugin) {
        this.plugin = newSeasonsPlugin;
        this.random = new Random();
        this.seasonalParticles = new HashMap<Season, List<Particle>>();
        this.seasonalSounds = new HashMap<Season, List<Sound>>();
        this.playersWithEffects = new HashSet<UUID>();
        this.initializeSeasonalParticles();
        this.initializeSeasonalSounds();
        this.startSeasonalEffects();
    }

    private void initializeSeasonalParticles() {
        List<Particle> list = Arrays.asList(Particle.HAPPY_VILLAGER, Particle.COMPOSTER, Particle.HEART, Particle.CHERRY_LEAVES);
        this.seasonalParticles.put(Season.SPRING, list);
        List<Particle> list2 = Arrays.asList(Particle.FLAME, Particle.END_ROD, Particle.GLOW, Particle.WAX_ON, Particle.ELECTRIC_SPARK);
        this.seasonalParticles.put(Season.SUMMER, list2);
        List<Particle> list3 = Arrays.asList(Particle.FALLING_DUST, Particle.COMPOSTER, Particle.BLOCK, Particle.ITEM);
        this.seasonalParticles.put(Season.FALL, list3);
        List<Particle> list4 = Arrays.asList(Particle.SNOWFLAKE, Particle.CLOUD, Particle.WHITE_ASH, Particle.ITEM_SNOWBALL);
        this.seasonalParticles.put(Season.WINTER, list4);
    }

    private void initializeSeasonalSounds() {
        List<Sound> list = Arrays.asList(Sound.BLOCK_GRASS_STEP, Sound.ENTITY_BEE_LOOP, Sound.BLOCK_CHERRY_LEAVES_BREAK, Sound.ENTITY_CHICKEN_EGG, Sound.BLOCK_AZALEA_LEAVES_BREAK);
        this.seasonalSounds.put(Season.SPRING, list);
        List<Sound> list2 = Arrays.asList(Sound.BLOCK_FIRE_AMBIENT, Sound.ENTITY_BLAZE_AMBIENT, Sound.BLOCK_LAVA_POP, Sound.ENTITY_TROPICAL_FISH_AMBIENT, Sound.ENTITY_PARROT_AMBIENT);
        this.seasonalSounds.put(Season.SUMMER, list2);
        List<Sound> list3 = Arrays.asList(Sound.BLOCK_GRASS_BREAK, Sound.ENTITY_ITEM_PICKUP, Sound.BLOCK_COMPOSTER_READY, Sound.ENTITY_WITCH_AMBIENT, Sound.AMBIENT_CAVE);
        this.seasonalSounds.put(Season.FALL, list3);
        List<Sound> list4 = Arrays.asList(Sound.BLOCK_SNOW_STEP, Sound.ENTITY_POLAR_BEAR_AMBIENT, Sound.BLOCK_GLASS_BREAK, Sound.ENTITY_STRAY_AMBIENT, Sound.WEATHER_RAIN);
        this.seasonalSounds.put(Season.WINTER, list4);
    }

    private void startSeasonalEffects() {
        new BukkitRunnable(){

            @Override
            public void run() {
                for (Player player : SeasonalEffectsManager.this.plugin.getServer().getOnlinePlayers()) {
                    if (!SeasonalEffectsManager.this.plugin.isWorldEnabled(player.getWorld()) || !SeasonalEffectsManager.this.plugin.getConfig().getBoolean("general.enable-ambient-effects", true) || !SeasonalEffectsManager.this.playersWithEffects.contains(player.getUniqueId())) continue;
                    World world = player.getWorld();
                    SeasonData seasonData = SeasonalEffectsManager.this.plugin.getSeasonManager().getSeasonData(world);
                    if (!seasonData.isEnabled()) continue;
                    SeasonalEffectsManager.this.spawnAmbientParticles(player, seasonData.getCurrentSeason());
                }
            }
        }.runTaskTimer(this.plugin, 0L, 40L);
        new BukkitRunnable(){

            @Override
            public void run() {
                for (Player player : SeasonalEffectsManager.this.plugin.getServer().getOnlinePlayers()) {
                    if (!SeasonalEffectsManager.this.plugin.isWorldEnabled(player.getWorld()) || !SeasonalEffectsManager.this.plugin.getConfig().getBoolean("general.enable-ambient-effects", true) || !SeasonalEffectsManager.this.playersWithEffects.contains(player.getUniqueId())) continue;
                    World world = player.getWorld();
                    SeasonData seasonData = SeasonalEffectsManager.this.plugin.getSeasonManager().getSeasonData(world);
                    if (!seasonData.isEnabled() || !(SeasonalEffectsManager.this.random.nextDouble() < 0.1)) continue;
                    SeasonalEffectsManager.this.playAmbientSound(player, seasonData.getCurrentSeason());
                }
            }
        }.runTaskTimer(this.plugin, 0L, 200L);
        new BukkitRunnable(){

            @Override
            public void run() {
                for (World world : SeasonalEffectsManager.this.plugin.getServer().getWorlds()) {
                    SeasonData seasonData;
                    if (!SeasonalEffectsManager.this.plugin.isWorldEnabled(world) || !SeasonalEffectsManager.this.plugin.getConfig().getBoolean("general.enable-season-effects", true) || !(seasonData = SeasonalEffectsManager.this.plugin.getSeasonManager().getSeasonData(world)).isEnabled()) continue;
                    SeasonalEffectsManager.this.applyEnvironmentalEffects(world, seasonData.getCurrentSeason());
                }
            }
        }.runTaskTimer(this.plugin, 0L, 100L);
    }

    private void spawnAmbientParticles(Player player, Season season) {
        Location location = player.getLocation();
        List<Particle> list = this.seasonalParticles.get((Object)season);
        if (list == null || list.isEmpty()) {
            return;
        }
        if (location.getBlock().getLightFromSky() < 10) {
            return;
        }
        Particle particle = list.get(this.random.nextInt(list.size()));
        for (int i = 0; i < 3; ++i) {
            Location location2 = location.clone().add((this.random.nextDouble() - 0.5) * 10.0, this.random.nextDouble() * 3.0, (this.random.nextDouble() - 0.5) * 10.0);
            this.spawnSeasonalParticle(location2, particle, season);
        }
    }

    private void spawnSeasonalParticle(Location location, Particle particle, Season season) {
        World world = location.getWorld();
        switch (season) {
            case SPRING: {
                if (particle == Particle.CHERRY_LEAVES) {
                    world.spawnParticle(particle, location, 5, 0.5, 0.5, 0.5, 0.01);
                    break;
                }
                if (particle == Particle.HAPPY_VILLAGER) {
                    world.spawnParticle(particle, location, 2, 0.3, 0.3, 0.3, 0.1);
                    break;
                }
                world.spawnParticle(particle, location, 3, 0.4, 0.4, 0.4, 0.05);
                break;
            }
            case SUMMER: {
                if (particle == Particle.FLAME) {
                    world.spawnParticle(particle, location, 1, 0.1, 0.1, 0.1, 0.01);
                    break;
                }
                if (particle == Particle.ELECTRIC_SPARK) {
                    world.spawnParticle(particle, location, 3, 0.2, 0.2, 0.2, 0.1);
                    break;
                }
                world.spawnParticle(particle, location, 2, 0.3, 0.3, 0.3, 0.02);
                break;
            }
            case FALL: {
                if (particle == Particle.FALLING_DUST) {
                    world.spawnParticle(particle, location, 5, 0.8, 0.3, 0.8, 0.1, Material.ORANGE_TERRACOTTA.createBlockData());
                    break;
                }
                world.spawnParticle(particle, location, 4, 0.6, 0.2, 0.6, 0.05);
                break;
            }
            case WINTER: {
                if (particle == Particle.SNOWFLAKE) {
                    world.spawnParticle(particle, location, 8, 1.0, 2.0, 1.0, 0.01);
                    break;
                }
                if (particle == Particle.WHITE_ASH) {
                    world.spawnParticle(particle, location, 6, 0.7, 1.5, 0.7, 0.02);
                    break;
                }
                world.spawnParticle(particle, location, 3, 0.5, 0.5, 0.5, 0.01);
            }
        }
    }

    private void playAmbientSound(Player player, Season season) {
        List<Sound> list = this.seasonalSounds.get((Object)season);
        if (list == null || list.isEmpty()) {
            return;
        }
        Sound sound = list.get(this.random.nextInt(list.size()));
        float f = 0.3f + this.random.nextFloat() * 0.2f;
        float f2 = 0.8f + this.random.nextFloat() * 0.4f;
        player.playSound(player.getLocation(), sound, f, f2);
    }

    private void applyEnvironmentalEffects(World world, Season season) {
        Chunk[] chunkArray = world.getLoadedChunks();
        if (chunkArray.length == 0) {
            return;
        }
        for (int i = 0; i < Math.min(3, chunkArray.length); ++i) {
            Chunk chunk = chunkArray[this.random.nextInt(chunkArray.length)];
            this.applyChunkEffects(chunk, season);
        }
    }

    private void applyChunkEffects(Chunk chunk, Season season) {
        World world = chunk.getWorld();
        for (int i = 0; i < 5; ++i) {
            int n;
            int n2;
            int n3 = (chunk.getX() << 4) + this.random.nextInt(16);
            Location location = new Location(world, n3, (n2 = world.getHighestBlockYAt(n3, n = (chunk.getZ() << 4) + this.random.nextInt(16))) + 1, n);
            if (location.getBlock().getLightFromSky() < 10) continue;
            this.applySeasonalEnvironmentalEffect(location, season);
        }
    }

    private void applySeasonalEnvironmentalEffect(Location location, Season season) {
        switch (season) {
            case SPRING: {
                this.applySpringEffects(location);
                break;
            }
            case SUMMER: {
                this.applySummerEffects(location);
                break;
            }
            case FALL: {
                this.applyFallEffects(location);
                break;
            }
            case WINTER: {
                this.applyWinterEffects(location);
            }
        }
    }

    private void applySpringEffects(Location location) {
        Block block;
        Block block2;
        World world = location.getWorld();
        if (this.random.nextDouble() < 0.05 && (block2 = location.clone().subtract(0.0, 1.0, 0.0).getBlock()).getType() == Material.GRASS_BLOCK && (block = location.getBlock()).getType() == Material.AIR) {
            Material[] materialArray = new Material[]{Material.POPPY, Material.DANDELION, Material.BLUE_ORCHID, Material.ALLIUM, Material.AZURE_BLUET, Material.OXEYE_DAISY};
            block.setType(materialArray[this.random.nextInt(materialArray.length)]);
            world.spawnParticle(Particle.HAPPY_VILLAGER, location, 5, 0.5, 0.5, 0.5, 0.1);
        }
        if (this.random.nextDouble() < 0.02) {
            world.spawnParticle(Particle.DRIPPING_WATER, location.add(0.0, 5.0, 0.0), 10, 2.0, 1.0, 2.0, 0.1);
        }
    }

    private void applySummerEffects(Location location) {
        long l;
        World world = location.getWorld();
        Biome biome = location.getBlock().getBiome();
        if (this.plugin.getBiomeColorManager().getBiomeKeyName(biome).contains("desert") && this.random.nextDouble() < 0.1) {
            world.spawnParticle(Particle.END_ROD, location.add(0.0, 2.0, 0.0), 3, 1.0, 1.0, 1.0, 0.01);
        }
        if (((l = world.getTime()) > 12000L && l < 14000L || l > 22000L && l < 24000L) && this.random.nextDouble() < 0.08) {
            world.spawnParticle(Particle.GLOW, location.add(0.0, 1.0, 0.0), 2, 2.0, 2.0, 2.0, 0.05);
        }
    }

    private void applyFallEffects(Location location) {
        World world = location.getWorld();
        if (this.random.nextDouble() < 0.15) {
            Material[] leafMaterials = new Material[]{Material.OAK_LEAVES, Material.BIRCH_LEAVES, Material.JUNGLE_LEAVES};
            Material leafMaterial = leafMaterials[this.random.nextInt(leafMaterials.length)];
            world.spawnParticle(Particle.FALLING_DUST, location.clone().add(0.0, 8.0, 0.0), 10, 3.0, 2.0, 3.0, 0.1, leafMaterial.createBlockData());
        }
        Block ground = location.clone().subtract(0.0, 1.0, 0.0).getBlock();
        Block block = location.getBlock();
        if (this.random.nextDouble() < 0.03 && (ground.getType() == Material.GRASS_BLOCK || ground.getType() == Material.DIRT) && block.getType() == Material.AIR && block.getLightLevel() < 8) {
            Material material = this.random.nextBoolean() ? Material.RED_MUSHROOM : Material.BROWN_MUSHROOM;
            block.setType(material);
            world.spawnParticle(Particle.SPORE_BLOSSOM_AIR, location, 8, 0.5, 0.5, 0.5, 0.02);
        }
    }

    private void applyWinterEffects(Location location) {
        World world = location.getWorld();
        if (this.random.nextDouble() < 0.2) {
            world.spawnParticle(Particle.SNOWFLAKE, location.clone().add(0.0, 10.0, 0.0), 15, 4.0, 3.0, 4.0, 0.02);
        }
        Block ground = location.clone().subtract(0.0, 1.0, 0.0).getBlock();
        Block block = location.getBlock();
        if (this.random.nextDouble() < 0.02 && ground.getType().isSolid() && block.getType() == Material.AIR && world.getTemperature(location.getBlockX(), location.getBlockZ()) < 0.2) {
            block.setType(Material.POWDER_SNOW);
            world.spawnParticle(Particle.WHITE_ASH, location, 12, 0.3, 0.3, 0.3, 0.01);
        }
        for (Player player2 : world.getPlayers()) {
            double d;
            if (!(player2.getLocation().distance(location) < 20.0) || !((d = this.plugin.getTemperatureManager().getPlayerTemperature(player2)) < 5.0)) continue;
            Location location2 = player2.getLocation().add(player2.getLocation().getDirection().multiply(1.5));
            location2.add(0.0, 1.6, 0.0);
            if (!(this.random.nextDouble() < 0.1)) continue;
            world.spawnParticle(Particle.CLOUD, location2, 3, 0.2, 0.1, 0.2, 0.02);
        }
    }

    public void playSeasonTransitionEffect(World world, Season season, Season season2) {
        for (Player player : world.getPlayers()) {
            Location location = player.getLocation();
            switch (season2) {
                case SPRING: {
                    world.spawnParticle(Particle.CHERRY_LEAVES, location.clone().add(0.0, 2.0, 0.0), 50, 5.0, 3.0, 5.0, 0.1);
                    world.spawnParticle(Particle.HAPPY_VILLAGER, location.clone(), 30, 3.0, 2.0, 3.0, 0.1);
                    player.playSound(location, Sound.BLOCK_CHERRY_LEAVES_BREAK, 1.0f, 1.2f);
                    break;
                }
                case SUMMER: {
                    world.spawnParticle(Particle.FLAME, location.clone().add(0.0, 1.0, 0.0), 30, 2.0, 2.0, 2.0, 0.02);
                    world.spawnParticle(Particle.GLOW, location.clone(), 40, 4.0, 2.0, 4.0, 0.05);
                    player.playSound(location, Sound.BLOCK_FIRE_AMBIENT, 0.8f, 1.5f);
                    break;
                }
                case FALL: {
                    world.spawnParticle(Particle.FALLING_DUST, location.clone().add(0.0, 5.0, 0.0), 60, 4.0, 3.0, 4.0, 0.1, Material.ORANGE_TERRACOTTA.createBlockData());
                    world.spawnParticle(Particle.ITEM, location.clone(), 20, 2.0, 1.0, 2.0, 0.1, new ItemStack(Material.WHEAT));
                    player.playSound(location, Sound.BLOCK_COMPOSTER_READY, 1.0f, 0.8f);
                    break;
                }
                case WINTER: {
                    world.spawnParticle(Particle.SNOWFLAKE, location.clone().add(0.0, 6.0, 0.0), 80, 5.0, 4.0, 5.0, 0.02);
                    world.spawnParticle(Particle.WHITE_ASH, location.clone(), 40, 3.0, 2.0, 3.0, 0.01);
                    player.playSound(location, Sound.BLOCK_GLASS_BREAK, 1.0f, 0.6f);
                }
            }
            String string = season.getColor();
            String string2 = season2.getColor();
            player.sendMessage("\u00a78\u00a7m                                    ");
            player.sendMessage("\u00a76\u00a7l\u27eb Season Transition \u27ea");
            player.sendMessage("");
            player.sendMessage("\u00a77" + string + season.getDisplayName() + " \u00a78\u2192 " + string2 + season2.getDisplayName());
            player.sendMessage("\u00a77The world transforms before your eyes...");
            player.sendMessage("\u00a78\u00a7m                                    ");
        }
    }

    public void enableEffectsForPlayer(UUID uUID) {
        this.playersWithEffects.add(uUID);
    }

    public void disableEffectsForPlayer(UUID uUID) {
        this.playersWithEffects.remove(uUID);
    }

    public boolean hasEffectsEnabled(UUID uUID) {
        return this.playersWithEffects.contains(uUID);
    }

    public void spawnCustomEffect(Location location, Season season, String string) {
        switch (string.toLowerCase()) {
            case "bloom": {
                this.spawnBloomEffect(location);
                break;
            }
            case "harvest": {
                this.spawnHarvestEffect(location);
                break;
            }
            case "frost": {
                this.spawnFrostEffect(location);
                break;
            }
            case "warmth": {
                this.spawnWarmthEffect(location);
                break;
            }
            default: {
                this.spawnDefaultSeasonEffect(location, season);
            }
        }
    }

    private void spawnBloomEffect(Location location) {
        World world = location.getWorld();
        world.spawnParticle(Particle.CHERRY_LEAVES, location.add(0.0, 1.0, 0.0), 20, 2.0, 2.0, 2.0, 0.1);
        world.spawnParticle(Particle.HAPPY_VILLAGER, location, 15, 1.0, 1.0, 1.0, 0.1);
        world.playSound(location, Sound.BLOCK_CHERRY_LEAVES_BREAK, 0.8f, 1.3f);
    }

    private void spawnHarvestEffect(Location location) {
        World world = location.getWorld();
        world.spawnParticle(Particle.ITEM, location.add(0.0, 1.0, 0.0), 25, 1.5, 1.5, 1.5, 0.1, new ItemStack(Material.WHEAT));
        world.spawnParticle(Particle.COMPOSTER, location, 20, 1.0, 1.0, 1.0, 0.1);
        world.playSound(location, Sound.BLOCK_COMPOSTER_READY, 1.0f, 1.0f);
    }

    private void spawnFrostEffect(Location location) {
        World world = location.getWorld();
        world.spawnParticle(Particle.SNOWFLAKE, location.add(0.0, 1.0, 0.0), 30, 2.0, 2.0, 2.0, 0.02);
        world.spawnParticle(Particle.WHITE_ASH, location, 25, 1.5, 1.5, 1.5, 0.01);
        world.playSound(location, Sound.BLOCK_GLASS_BREAK, 0.6f, 1.8f);
    }

    private void spawnWarmthEffect(Location location) {
        World world = location.getWorld();
        world.spawnParticle(Particle.FLAME, location.add(0.0, 1.0, 0.0), 15, 1.0, 1.0, 1.0, 0.02);
        world.spawnParticle(Particle.GLOW, location, 20, 1.5, 1.5, 1.5, 0.05);
        world.playSound(location, Sound.BLOCK_FIRE_AMBIENT, 0.5f, 1.2f);
    }

    private void spawnDefaultSeasonEffect(Location location, Season season) {
        List<Particle> list = this.seasonalParticles.get((Object)season);
        if (list != null && !list.isEmpty()) {
            Particle particle = list.get(this.random.nextInt(list.size()));
            this.spawnSeasonalParticle(location, particle, season);
        }
    }
}

