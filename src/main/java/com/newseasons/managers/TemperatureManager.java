/*
 * Decompiled with CFR 0.152.
 */
package com.newseasons.managers;

import com.newseasons.NewSeasonsPlugin;
import com.newseasons.models.Season;
import com.newseasons.models.SeasonData;
import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

public class TemperatureManager {
    private final NewSeasonsPlugin plugin;
    private final Map<UUID, Boolean> temperatureToggle;
    private final Map<UUID, Double> playerTemperatures;
    private final FileConfiguration temperatureConfig;

    public TemperatureManager(NewSeasonsPlugin newSeasonsPlugin) {
        this.plugin = newSeasonsPlugin;
        this.temperatureToggle = new HashMap<UUID, Boolean>();
        this.playerTemperatures = new HashMap<UUID, Double>();
        this.temperatureConfig = YamlConfiguration.loadConfiguration(new File(newSeasonsPlugin.getDataFolder(), "temperature.yml"));
    }

    public void startTemperatureUpdates() {
        new BukkitRunnable(){

            @Override
            public void run() {
                for (Player player : TemperatureManager.this.plugin.getServer().getOnlinePlayers()) {
                    if (!TemperatureManager.this.plugin.isWorldEnabled(player.getWorld()) || !TemperatureManager.this.isTemperatureEnabled(player)) continue;
                    TemperatureManager.this.updatePlayerTemperature(player);
                }
            }
        }.runTaskTimer(this.plugin, 20L, this.plugin.getConfig().getLong("performance.temperature-update-interval", 20L));
    }

    public boolean isTemperatureEnabled(Player player) {
        if (!this.temperatureConfig.getBoolean("enabled", true) || !this.plugin.getConfig().getBoolean("temperature.enable-temperature-effects", true)) {
            return false;
        }
        SeasonData seasonData = this.plugin.getSeasonManager().getSeasonData(player.getWorld());
        return !seasonData.isTemperatureEnabled() ? false : this.temperatureToggle.getOrDefault(player.getUniqueId(), true);
    }

    public void toggleTemperature(Player player) {
        UUID uuid = player.getUniqueId();
        this.temperatureToggle.put(uuid, !this.temperatureToggle.getOrDefault(uuid, true));
    }

    private void updatePlayerTemperature(Player player) {
        double d = this.calculateTemperature(player);
        this.playerTemperatures.put(player.getUniqueId(), d);
        if (this.plugin.getConfig().getBoolean("temperature.actionbar", true)) {
            String string = this.formatActionBarTemperature(player, d);
            player.spigot().sendMessage(ChatMessageType.ACTION_BAR, (BaseComponent)new TextComponent(string));
        }
        this.applyTemperatureEffects(player, d);
        if (this.plugin.getPlayerStatsManager() != null) {
            this.plugin.getPlayerStatsManager().updatePlayerTemperatureTime(player, d);
        }
    }

    private double calculateTemperature(Player player) {
        Season season = this.plugin.getSeasonManager().getSeasonData(player.getWorld()).getCurrentSeason();
        double d = this.getLocationTemperature(player.getLocation());
        d += this.getArmorModifier(player);
        if (player.isInWater()) {
            d += season == Season.WINTER || season == Season.SUMMER ? this.temperatureConfig.getDouble("modifiers.water.winter-summer", -10.0) : this.temperatureConfig.getDouble("modifiers.water.spring-fall", -4.0);
        }
        return d;
    }

    public double getLocationTemperature(Location location) {
        World world = location.getWorld();
        if (world == null) {
            return this.temperatureConfig.getDouble("base", 18.0);
        }
        if (world.getEnvironment() == World.Environment.NETHER) {
            return this.temperatureConfig.getDouble("modifiers.nether.base-temperature", 40.0);
        }
        Season season = this.plugin.getSeasonManager().getSeasonData(world).getCurrentSeason();
        double temperature = this.temperatureConfig.getDouble("base", 18.0);
        temperature += this.getSeasonTemperatureModifier(season);
        temperature += this.getBiomeModifier(location.getBlock().getBiome());
        temperature += this.getConditionalModifier(world, location);
        if (location.getBlockY() > 64) {
            temperature -= (double)(location.getBlockY() - 64) * this.plugin.getConfig().getDouble("temperature.altitude-effect", 0.03);
        }
        return temperature;
    }

    private double getBiomeModifier(Biome biome) {
        double configured = this.plugin.getBiomeColorManager().getBiomeTemperatureModifier(biome);
        if (configured != 0.0) {
            return configured;
        }
        String string = this.plugin.getBiomeColorManager().getBiomeKeyName(biome);
        if (!(string.contains("desert") || string.contains("badlands") || string.contains("jungle"))) {
            if (string.contains("savanna")) {
                return 10.0;
            }
            if (!string.contains("mountain") && !string.contains("taiga")) {
                return !string.contains("snowy") && !string.contains("ice") && !string.contains("frozen") ? 0.0 : -12.0;
            }
            return -4.0;
        }
        return 15.0;
    }

    private double getSeasonTemperatureModifier(Season season) {
        String key = season.name();
        if (this.temperatureConfig.contains("season-modifiers." + key)) {
            return this.temperatureConfig.getDouble("season-modifiers." + key);
        }
        if (this.temperatureConfig.contains("temperature." + key)) {
            return this.temperatureConfig.getDouble("temperature." + key);
        }
        switch (season) {
            case SPRING: {
                return 2.0;
            }
            case SUMMER: {
                return 7.0;
            }
            case FALL: {
                return -2.0;
            }
            case WINTER: {
                return -25.0;
            }
        }
        return 0.0;
    }

    private double getConditionalModifier(World world, Location location) {
        long time;
        double modifier = 0.0;
        if (world.hasStorm()) {
            modifier += world.isThundering() ? this.temperatureConfig.getDouble("modifiers.weather.storm", -5.0) : this.temperatureConfig.getDouble("modifiers.weather.rain", -4.0);
        }
        modifier = (time = world.getTime()) >= 6000L && time <= 18000L ? (modifier += this.temperatureConfig.getDouble("modifiers.time.day-boost", 3.0)) : (modifier += this.temperatureConfig.getDouble("modifiers.time.night-reduction", -5.0));
        byte lightLevel = location.getBlock().getLightLevel();
        if (lightLevel > 0) {
            modifier += (double)Math.min(lightLevel, 15) * this.temperatureConfig.getDouble("modifiers.light.per-level", 0.25);
        }
        return modifier;
    }

    private double getArmorModifier(Player player) {
        double d = 0.0;
        for (ItemStack itemStack : player.getInventory().getArmorContents()) {
            if (itemStack == null || itemStack.getType() == Material.AIR) continue;
            Material material = itemStack.getType();
            if (material.name().contains("LEATHER")) {
                d += this.temperatureConfig.getDouble("modifiers.armor.leather-piece", this.temperatureConfig.getDouble("modifiers.armor.leather", 20.0) / 4.0);
                continue;
            }
            if (!(material.name().contains("IRON") || material.name().contains("GOLD") || material.name().contains("DIAMOND"))) {
                if (!material.name().contains("NETHERITE")) continue;
                d += this.temperatureConfig.getDouble("modifiers.armor.netherite-piece", this.temperatureConfig.getDouble("modifiers.armor.netherite", 3.0) / 4.0);
                continue;
            }
            d += this.temperatureConfig.getDouble("modifiers.armor.metal-piece", this.temperatureConfig.getDouble("modifiers.armor.iron", 5.0) / 4.0);
        }
        return d;
    }

    private void applyTemperatureEffects(Player player, double d) {
        if (!this.temperatureConfig.getBoolean("temperatureEventsEnabled", true)) {
            return;
        }
        if (player.getGameMode() == GameMode.CREATIVE && !this.plugin.getConfig().getBoolean("creativeTemperatureEffects", false)) {
            return;
        }
        double freezingThreshold = this.temperatureConfig.getDouble("effects.freezing.threshold", this.temperatureConfig.getDouble("temperature.freezing.threshold", -20.0));
        double veryColdThreshold = this.temperatureConfig.getDouble("effects.very-cold.threshold", this.temperatureConfig.getDouble("temperature.very-cold.threshold", -15.0));
        double coldThreshold = this.temperatureConfig.getDouble("effects.cold.threshold", this.temperatureConfig.getDouble("temperature.cold.threshold", -10.0));
        double optimalMin = this.temperatureConfig.getDouble("effects.optimal.min", this.temperatureConfig.getDouble("temperature.optimal.min", 15.0));
        double optimalMax = this.temperatureConfig.getDouble("effects.optimal.max", this.temperatureConfig.getDouble("temperature.optimal.max", 30.0));
        double veryHotThreshold = this.temperatureConfig.getDouble("effects.very-hot.threshold", this.temperatureConfig.getDouble("temperature.very-hot.threshold", 60.0));
        double burningThreshold = this.temperatureConfig.getDouble("effects.burning.threshold", this.temperatureConfig.getDouble("temperature.burning.threshold", 65.0));
        player.removePotionEffect(PotionEffectType.SLOWNESS);
        player.removePotionEffect(PotionEffectType.HUNGER);
        player.removePotionEffect(PotionEffectType.REGENERATION);
        if (d <= freezingThreshold) {
            player.damage(this.temperatureConfig.getDouble("effects.freezing.damage", this.temperatureConfig.getDouble("temperature.freezing.damage", 1.0)));
            player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 1, false, false));
        } else if (d <= veryColdThreshold) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 0, false, false));
        } else if (d <= coldThreshold) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.HUNGER, 60, 0, false, false));
        } else if (d >= optimalMin && d <= optimalMax) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 60, 0, false, false));
        } else if (d >= veryHotThreshold) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 0, false, false));
        }
        if (d >= burningThreshold) {
            player.setFireTicks(40);
        }
    }

    private String formatActionBarTemperature(Player player, double celsius) {
        boolean fahrenheit = this.plugin.getConfig().getBoolean("convertToFahrenheit", false) || this.temperatureConfig.getBoolean("display.convert-to-fahrenheit", false);
        double displayed = fahrenheit ? celsius * 9.0 / 5.0 + 32.0 : celsius;
        String unit = fahrenheit ? "F" : "C";
        Season season = this.plugin.getSeasonManager().getSeasonData(player.getWorld()).getCurrentSeason();
        return String.format("%sTemperature: \u00a7f%.1f\u00b0%s \u00a78| %s%s", season.getColor(), displayed, unit, season.getColor(), season.getDisplayName());
    }

    public double getPlayerTemperature(Player player) {
        return this.playerTemperatures.getOrDefault(player.getUniqueId(), 20.0);
    }
}

