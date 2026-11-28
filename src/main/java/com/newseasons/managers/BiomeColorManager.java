/*
 * Decompiled with CFR 0.152.
 */
package com.newseasons.managers;

import com.newseasons.NewSeasonsPlugin;
import com.newseasons.models.Season;
import java.io.File;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

public class BiomeColorManager {
    private final NewSeasonsPlugin plugin;
    private final Map<Biome, Double> biomeTemperatureModifiers = new HashMap<Biome, Double>();
    private final Map<Biome, Map<Season, Boolean>> biomeSnowRules = new HashMap<Biome, Map<Season, Boolean>>();
    private final Map<Biome, Boolean> winterFreezeRules = new HashMap<Biome, Boolean>();

    public BiomeColorManager(NewSeasonsPlugin plugin) {
        this.plugin = plugin;
        this.loadBiomeConfiguration();
    }

    private void loadBiomeConfiguration() {
        File folder = new File(this.plugin.getDataFolder(), "biomeConfiguration");
        if (!folder.isDirectory()) {
            return;
        }
        File[] files = folder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files == null) {
            return;
        }
        for (File file : files) {
            YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
            double temperature = config.getDouble("temperature", 0.0);
            for (String biomeName : config.getStringList("biomes")) {
                Biome biome = this.parseBiome(biomeName);
                if (biome == null) {
                    this.plugin.getLogger().warning("Unknown biome '" + biomeName + "' in " + file.getName());
                    continue;
                }
                this.biomeTemperatureModifiers.put(biome, temperature);
                this.winterFreezeRules.put(biome, config.getBoolean("seasons.winter.winter-freeze", false));
                Map snowRules = this.biomeSnowRules.computeIfAbsent(biome, key -> new EnumMap(Season.class));
                ConfigurationSection seasons = config.getConfigurationSection("seasons");
                if (seasons == null) continue;
                for (Season season : Season.values()) {
                    String key2 = season.name().toLowerCase(Locale.ROOT);
                    if (!seasons.isConfigurationSection(key2)) continue;
                    snowRules.put(season, config.getBoolean("seasons." + key2 + ".snow", false));
                }
            }
        }
        this.plugin.getLogger().info("Loaded seasonal biome settings for " + this.biomeTemperatureModifiers.size() + " biomes.");
    }

    private Biome parseBiome(String value) {
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        if (normalized.isEmpty()) {
            return null;
        }
        try {
            NamespacedKey key = normalized.contains(":") ? NamespacedKey.fromString(normalized) : NamespacedKey.minecraft(normalized);
            return key == null ? null : Registry.BIOME.get(key);
        }
        catch (IllegalArgumentException exception) {
            return null;
        }
    }

    public double getBiomeTemperatureModifier(Biome biome) {
        return this.biomeTemperatureModifiers.getOrDefault(biome, 0.0);
    }

    public boolean shouldSnow(Biome biome, Season season) {
        Map<Season, Boolean> seasonRules = this.biomeSnowRules.get(biome);
        return seasonRules != null && seasonRules.getOrDefault((Object)season, false) != false;
    }

    public boolean shouldFreezeInWinter(Biome biome) {
        return this.winterFreezeRules.getOrDefault(biome, false);
    }

    public String getBiomeKeyName(Biome biome) {
        NamespacedKey key = Registry.BIOME.getKey(biome);
        if (key != null) {
            return key.getKey();
        }
        return String.valueOf(biome).toLowerCase(Locale.ROOT);
    }

    public void updateBiomeColors(World world, Season season) {
        if (!this.plugin.getConfig().getBoolean("general.enable-biome-colors", true)) {
            return;
        }
        if (this.plugin.getConfig().getBoolean("general.debug", false)) {
            this.plugin.getLogger().info("Seasonal biome data active for " + season.getDisplayName() + " in world " + world.getName());
        }
    }
}

